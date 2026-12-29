package com.example.data.firebase

import android.content.Context
import android.net.Uri
import android.util.Log
import android.webkit.MimeTypeMap
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

data class UploadedMediaResult(
    val downloadUrl: String,
    val storagePath: String,
    val thumbnailUrl: String = "",
    val thumbnailStoragePath: String = "",
)

/**
 * Shared Cloudinary media gateway for KINO videos, thumbnails, avatars, and cover images.
 * Uses HTTPS unsigned upload presets configured via BuildConfig (AI Studio Secrets panel).
 * Never stores or sends CLOUDINARY_API_SECRET from the Android client.
 */
class StorageRepository(
    private val auth: FirebaseAuth = Firebase.auth,
    private val httpClient: OkHttpClient = defaultHttpClient,
) {
    private val tag = "StorageRepository"

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in to upload media.")

    private fun requireCloudinaryConfig(): Pair<String, String> {
        val cloudName = BuildConfig.CLOUDINARY_CLOUD_NAME.trim()
        val preset = BuildConfig.CLOUDINARY_UPLOAD_PRESET.trim()
        val invalidCloud = cloudName.isBlank() ||
            cloudName.startsWith("YOUR_", ignoreCase = true) ||
            !CLOUD_NAME_REGEX.matches(cloudName)
        val invalidPreset = preset.isBlank() ||
            preset.startsWith("YOUR_", ignoreCase = true)
        if (invalidCloud || invalidPreset) {
            throw IllegalStateException(
                "Cloudinary isn't configured yet. Add CLOUDINARY_CLOUD_NAME and CLOUDINARY_UPLOAD_PRESET (unsigned upload preset) in AI Studio Secrets.",
            )
        }
        return cloudName to preset
    }

    suspend fun uploadProfileImage(
        context: Context,
        localUri: Uri,
        kind: String, // "avatar" or "cover"
    ): Result<UploadedMediaResult> {
        val uid = try {
            requireUid()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val (cloudName, uploadPreset) = try {
            requireCloudinaryConfig()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val (mime, ext) = resolveMimeAndExtension(context, localUri, isVideo = false)
        val folder = "kino/users/$uid/profile"
        val publicId = "${kind}_${UUID.randomUUID()}"
        var tempFile: File? = null
        return try {
            tempFile = copyUriToTempFile(context, localUri, dirName = "kino_upload_tmp", ext = ext)
                ?: return Result.failure(
                    IllegalArgumentException("Could not read the selected image from your device. Please pick it again."),
                )
            val uploaded = executeCloudinaryUpload(
                cloudName = cloudName,
                uploadPreset = uploadPreset,
                resourceType = "image",
                file = tempFile,
                mime = mime,
                fileName = "$publicId.$ext",
                folder = folder,
                publicId = publicId,
            )
            Result.success(
                UploadedMediaResult(
                    downloadUrl = uploaded.secureUrl,
                    storagePath = uploaded.publicId,
                    thumbnailUrl = uploaded.secureUrl,
                    thumbnailStoragePath = uploaded.publicId,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(tag, "uploadProfileImage failed folder=$folder", e)
            Result.failure(Exception(mapUploadError(e), e))
        } finally {
            tempFile?.let { runCatching { it.delete() } }
        }
    }

    suspend fun uploadPostMedia(
        context: Context,
        localUri: Uri,
        mediaType: String,
        postId: String,
    ): Result<UploadedMediaResult> {
        val uid = try {
            requireUid()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val (cloudName, uploadPreset) = try {
            requireCloudinaryConfig()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val isVideo = mediaType == "VIDEO"
        val resourceType = if (isVideo) "video" else "image"
        val (contentMime, ext) = resolveMimeAndExtension(context, localUri, isVideo = isVideo)
        val folder = "kino/users/$uid/posts/$postId"
        val publicId = "media"
        var tempFile: File? = null
        return try {
            // Stage content:// URIs into a local temp file so Photo Picker grants never drop mid-upload.
            tempFile = copyUriToTempFile(context, localUri, dirName = "kino_upload_tmp", ext = ext)
                ?: return Result.failure(
                    IllegalArgumentException("Could not read the selected ${if (isVideo) "video" else "photo"} from your device. Please pick it again."),
                )
            Log.d(tag, "Uploading to Cloudinary resource=$resourceType folder=$folder mime=$contentMime bytes=${tempFile.length()}")
            val uploaded = executeCloudinaryUpload(
                cloudName = cloudName,
                uploadPreset = uploadPreset,
                resourceType = resourceType,
                file = tempFile,
                mime = contentMime,
                fileName = "$publicId.$ext",
                folder = folder,
                publicId = publicId,
            )
            val thumbUrl = if (isVideo) {
                buildCloudinaryVideoThumbnailUrl(uploaded.secureUrl)
            } else {
                uploaded.secureUrl
            }
            Result.success(
                UploadedMediaResult(
                    downloadUrl = uploaded.secureUrl,
                    storagePath = uploaded.publicId,
                    thumbnailUrl = thumbUrl,
                    thumbnailStoragePath = if (isVideo) "" else uploaded.publicId,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(tag, "uploadPostMedia failed folder=$folder", e)
            Result.failure(Exception(mapUploadError(e), e))
        } finally {
            tempFile?.let { runCatching { it.delete() } }
        }
    }

    private data class CloudinaryUploadResponse(
        val secureUrl: String,
        val publicId: String,
    )

    private suspend fun executeCloudinaryUpload(
        cloudName: String,
        uploadPreset: String,
        resourceType: String,
        file: File,
        mime: String,
        fileName: String,
        folder: String,
        publicId: String,
    ): CloudinaryUploadResponse = withContext(Dispatchers.IO) {
        val endpoint = "https://api.cloudinary.com/v1_1/$cloudName/$resourceType/upload"
        val mediaType = mime.toMediaType()
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", uploadPreset)
            .addFormDataPart("folder", folder)
            .addFormDataPart("public_id", publicId)
            .addFormDataPart("file", fileName, file.asRequestBody(mediaType))
            .build()

        val request = Request.Builder()
            .url(endpoint)
            .post(body)
            .build()

        httpClient.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val apiError = parseCloudinaryErrorMessage(rawBody)
                val msg = if (!apiError.isNullOrBlank()) {
                    "Cloudinary upload failed (HTTP ${response.code}): $apiError"
                } else {
                    "Cloudinary upload failed (HTTP ${response.code}). Check CLOUDINARY_CLOUD_NAME and unsigned CLOUDINARY_UPLOAD_PRESET."
                }
                throw IOException(msg)
            }
            val json = JSONObject(rawBody)
            val secureUrl = json.optString("secure_url")
                .ifBlank { json.optString("url").replaceFirst("http://", "https://") }
            val returnedPublicId = json.optString("public_id").ifBlank { "$folder/$publicId" }
            if (secureUrl.isBlank()) {
                throw IOException("Cloudinary did not return a media URL.")
            }
            CloudinaryUploadResponse(secureUrl = secureUrl, publicId = returnedPublicId)
        }
    }

    private fun parseCloudinaryErrorMessage(rawBody: String): String? =
        runCatching {
            JSONObject(rawBody).optJSONObject("error")?.optString("message")
        }.getOrNull()?.takeIf { it.isNotBlank() }

    suspend fun resolveDownloadUrl(storagePath: String, fallbackUrl: String): String =
        fallbackUrl

    /**
     * Deleting Cloudinary assets requires a signed request using api_secret, which must not
     * be embedded in an Android APK. Firestore post deletion still removes the item from KINO;
     * perform permanent media cleanup from a trusted backend/webhook or Cloudinary console.
     */
    suspend fun deleteStoragePath(storagePath: String) {
        if (storagePath.isBlank()) return
        Log.i(tag, "Skipping client-side delete for Cloudinary public_id=$storagePath (requires signed server API)")
    }

    companion object {
        private val CLOUD_NAME_REGEX = Regex("^[a-zA-Z0-9_-]+$")

        private val defaultHttpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(180, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .build()
        }

        fun isRemoteUrl(url: String): Boolean =
            url.startsWith("https://") || url.startsWith("http://")

        fun isLocalContentUri(url: String): Boolean =
            url.startsWith("content://") || url.startsWith("file://")

        /**
         * Derives a lightweight JPEG poster frame URL directly from a Cloudinary video URL
         * so profile grids and feed placeholders load quickly without a second upload.
         */
        fun buildCloudinaryVideoThumbnailUrl(videoSecureUrl: String): String {
            val uploadMarker = "/video/upload/"
            if (!videoSecureUrl.contains(uploadMarker)) return ""
            val withTransform = videoSecureUrl.replaceFirst(
                uploadMarker,
                "${uploadMarker}so_0,w_540,f_jpg,q_auto/",
            )
            val queryIdx = withTransform.indexOf('?')
            val base = if (queryIdx >= 0) withTransform.substring(0, queryIdx) else withTransform
            val query = if (queryIdx >= 0) withTransform.substring(queryIdx) else ""
            val dotIdx = base.lastIndexOf('.')
            val slashIdx = base.lastIndexOf('/')
            val jpgBase = if (dotIdx > slashIdx) base.substring(0, dotIdx) + ".jpg" else "$base.jpg"
            return jpgBase + query
        }

        /**
         * Copies a picked content:// URI into an app-owned cache directory so video previews
         * and later uploads survive screen navigation and temporary Photo Picker grants.
         */
        suspend fun copyMediaToAppCache(
            context: Context,
            sourceUri: Uri,
            isVideo: Boolean,
        ): Uri? {
            val (_, ext) = resolveMimeAndExtension(context, sourceUri, isVideo)
            val file = copyUriToTempFile(context, sourceUri, dirName = "kino_pending", ext = ext)
            return file?.let { Uri.fromFile(it) }
        }

        private suspend fun copyUriToTempFile(
            context: Context,
            sourceUri: Uri,
            dirName: String,
            ext: String,
        ): File? = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, dirName).apply { mkdirs() }
            val dest = File(dir, "media_${UUID.randomUUID()}.$ext")
            try {
                val input = if (sourceUri.scheme == "file" && sourceUri.path != null) {
                    File(sourceUri.path!!).takeIf { it.exists() && it.canRead() }?.inputStream()
                } else {
                    context.contentResolver.openInputStream(sourceUri)
                } ?: return@withContext null

                input.use { ins ->
                    dest.outputStream().use { out ->
                        ins.copyTo(out, bufferSize = 64 * 1024)
                    }
                }
                if (dest.length() <= 0L) {
                    runCatching { dest.delete() }
                    return@withContext null
                }
                dest
            } catch (_: Exception) {
                runCatching { dest.delete() }
                null
            }
        }

        private fun resolveMimeAndExtension(
            context: Context,
            uri: Uri,
            isVideo: Boolean,
        ): Pair<String, String> {
            val resolverMime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
            val guessedFromPath = uri.lastPathSegment
                ?.substringAfterLast('.', missingDelimiterValue = "")
                ?.lowercase()
                ?.takeIf { it in setOf("mp4", "mov", "webm", "3gp", "m4v", "jpg", "jpeg", "png", "webp") }
            val mime = when {
                !resolverMime.isNullOrBlank() && (resolverMime.startsWith("video/") || resolverMime.startsWith("image/")) ->
                    resolverMime
                guessedFromPath != null ->
                    MimeTypeMap.getSingleton().getMimeTypeFromExtension(guessedFromPath)
                        ?: if (isVideo) "video/mp4" else "image/jpeg"
                else -> if (isVideo) "video/mp4" else "image/jpeg"
            }
            val ext = when (mime.lowercase()) {
                "video/quicktime" -> "mov"
                "video/webm" -> "webm"
                "video/3gpp" -> "3gp"
                "video/mp4" -> "mp4"
                "image/png" -> "png"
                "image/webp" -> "webp"
                "image/jpeg", "image/jpg" -> "jpg"
                else -> MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
                    ?: guessedFromPath
                    ?: if (isVideo) "mp4" else "jpg"
            }
            return mime to ext
        }

        private fun mapUploadError(error: Throwable): String {
            val msg = error.message.orEmpty()
            return when {
                msg.contains("Cloudinary", ignoreCase = true) -> msg
                msg.contains("Unable to resolve host", ignoreCase = true) ||
                    msg.contains("Failed to connect", ignoreCase = true) ->
                    "Couldn't reach Cloudinary. Check your internet connection and try again."
                msg.contains("timeout", ignoreCase = true) ->
                    "Upload to Cloudinary timed out. Try a smaller clip or check your connection."
                else -> error.localizedMessage ?: "Could not upload media to Cloudinary."
            }
        }
    }
}
