package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.KinoPost
import com.example.data.model.LikedPostRecord
import com.example.data.model.LiveChatMessage
import com.example.data.model.LiveSession
import com.example.data.model.PostComment
import com.example.data.model.RepostRecord
import com.example.data.model.SoundTrack
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FeedRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing posts.")

    // Aligned with firestore.rules: resource.data.visibility == 'PUBLIC'
    fun observePublicPosts(): Flow<List<KinoPost>> =
        db.collection("posts")
            .whereEqualTo("visibility", "PUBLIC")
            .limit(60)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(KinoPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "posts")
                throw error
            }

    // Aligned with firestore.rules: resource.data.authorId == request.auth.uid (owner sees all)
    fun observeUserPosts(userId: String, limit: Long = 30L): Flow<List<KinoPost>> =
        db.collection("posts")
            .whereEqualTo("authorId", userId)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                sortProfilePosts(
                    snapshot.toObjects(KinoPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                )
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "posts")
                throw error
            }

    /**
     * Privacy-aware creator video stream aligned with backend Firestore rules.
     * Visitors only query visibilities permitted by their relationship with the creator.
     */
    fun observeEligibleCreatorPosts(
        creatorId: String,
        isOwner: Boolean,
        isFollower: Boolean,
        isMutualFriend: Boolean,
        limit: Long = 30L,
    ): Flow<List<KinoPost>> {
        val query = when {
            isOwner -> db.collection("posts").whereEqualTo("authorId", creatorId)
            isMutualFriend -> db.collection("posts")
                .whereEqualTo("authorId", creatorId)
                .whereIn("visibility", listOf("PUBLIC", "FOLLOWERS", "FRIENDS"))
            isFollower -> db.collection("posts")
                .whereEqualTo("authorId", creatorId)
                .whereIn("visibility", listOf("PUBLIC", "FOLLOWERS"))
            else -> db.collection("posts")
                .whereEqualTo("authorId", creatorId)
                .whereEqualTo("visibility", "PUBLIC")
        }.limit(limit)

        return query.snapshots()
            .map { snapshot ->
                sortProfilePosts(
                    snapshot.toObjects(KinoPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                )
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "posts")
                throw error
            }
    }

    suspend fun getPostById(postId: String): Result<KinoPost?> = try {
        val snap = db.collection("posts").document(postId).get().await()
        Result.success(snap.toObject(KinoPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun sortProfilePosts(posts: List<KinoPost>): List<KinoPost> =
        posts.sortedWith(
            compareByDescending<KinoPost> { it.isPinned }
                .thenByDescending { if (it.isPinned) (it.pinnedAt?.seconds ?: 0L) else 0L }
                .thenByDescending { it.createdAt?.seconds ?: 0L },
        )

    suspend fun publishPost(
        author: UserProfile,
        caption: String,
        category: String,
        hashtags: List<String>,
        soundTitle: String,
        soundArtist: String,
        mediaUrl: String,
        mediaType: String,
        location: String,
        visibility: String,
        allowComments: Boolean,
        allowDownloads: Boolean,
        allowDuet: Boolean,
        allowStitch: Boolean,
        filterName: String,
        overlayText: String,
        aiGeneratedCaption: Boolean,
        durationMs: Long,
        repostOfId: String = "",
        repostAuthorName: String = "",
        thumbnailUrl: String = "",
        storagePath: String = "",
        thumbnailStoragePath: String = "",
        processingStatus: String = "READY",
        reservedPostId: String? = null,
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = if (!reservedPostId.isNullOrBlank()) {
            db.collection("posts").document(reservedPostId)
        } else {
            db.collection("posts").document()
        }
        return try {
            val cleanTags = hashtags.map { it.trim().removePrefix("#").lowercase() }
                .filter { it.isNotBlank() }
                .distinct()
                .take(10)
            val resolvedThumb = thumbnailUrl.ifBlank { if (mediaType == "IMAGE") mediaUrl else "" }
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to author.displayName.ifBlank { "KINO Creator" }.take(60),
                "authorUsername" to author.username.ifBlank { "creator" }.take(35),
                "authorAvatarUrl" to author.avatarUrl.take(600),
                "authorVerified" to author.verified,
                "caption" to caption.trim().take(500),
                "category" to category.ifBlank { "Entertainment" }.take(40),
                "hashtags" to cleanTags,
                "soundTitle" to soundTitle.take(120),
                "soundArtist" to soundArtist.take(80),
                "mediaUrl" to mediaUrl.take(1000),
                "mediaType" to if (mediaType == "IMAGE") "IMAGE" else "VIDEO",
                "thumbnailUrl" to resolvedThumb.take(1000),
                "storagePath" to storagePath.take(400),
                "thumbnailStoragePath" to thumbnailStoragePath.take(400),
                "processingStatus" to processingStatus,
                "isPinned" to false,
                "pinnedAt" to null,
                "location" to location.trim().take(80),
                "visibility" to visibility,
                "allowComments" to allowComments,
                "allowDownloads" to allowDownloads,
                "allowDuet" to allowDuet,
                "allowStitch" to allowStitch,
                "repostOfId" to repostOfId.take(128),
                "repostAuthorName" to repostAuthorName.take(60),
                "filterName" to filterName.take(40),
                "overlayText" to overlayText.take(120),
                "aiGeneratedCaption" to aiGeneratedCaption,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "bookmarksCount" to 0L,
                "viewsCount" to 0L,
                "durationMs" to durationMs.coerceIn(0L, 600_000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            runCatching {
                db.collection("users").document(uid).update(
                    mapOf("videosCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp()),
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    fun allocatePostId(): String = db.collection("posts").document().id

    suspend fun updatePostDetails(
        postId: String,
        caption: String,
        hashtags: List<String>,
        visibility: String,
        allowComments: Boolean,
        allowDownloads: Boolean,
    ): Result<Unit> {
        val docRef = db.collection("posts").document(postId)
        val cleanTags = hashtags.map { it.trim().removePrefix("#").lowercase() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(10)
        return try {
            docRef.update(
                mapOf(
                    "caption" to caption.trim().take(500),
                    "hashtags" to cleanTags,
                    "visibility" to visibility,
                    "allowComments" to allowComments,
                    "allowDownloads" to allowDownloads,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun togglePinPost(post: KinoPost, currentPinnedCount: Int): Result<Boolean> {
        val newPinned = !post.isPinned
        if (newPinned && currentPinnedCount >= 3) {
            return Result.failure(IllegalStateException("You can pin up to 3 videos on your profile. Unpin one first."))
        }
        val docRef = db.collection("posts").document(post.id)
        return try {
            docRef.update(
                mapOf(
                    "isPinned" to newPinned,
                    "pinnedAt" to if (newPinned) FieldValue.serverTimestamp() else null,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(newPinned)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(
        postId: String,
        storagePath: String = "",
        thumbnailStoragePath: String = "",
        storageRepo: StorageRepository? = null,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection("posts").document(postId)
        return try {
            docRef.delete().await()
            storageRepo?.let {
                it.deleteStoragePath(storagePath)
                it.deleteStoragePath(thumbnailStoragePath)
            }
            runCatching {
                db.collection("users").document(uid).update(
                    mapOf("videosCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp()),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun isPostLikedByMe(postId: String): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        return try {
            db.collection("posts").document(postId).collection("likes").document(uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun toggleLike(post: KinoPost, currentlyLiked: Boolean): Result<Boolean> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val postRef = db.collection("posts").document(post.id)
        val likeRef = postRef.collection("likes").document(uid)
        val likedIndexRef = db.collection("users").document(uid).collection("liked_posts").document(post.id)
        val authorRef = db.collection("users").document(post.authorId)
        return try {
            if (currentlyLiked) {
                likeRef.delete().await()
                runCatching { likedIndexRef.delete().await() }
                if (post.likesCount > 0L) {
                    runCatching {
                        postRef.update(
                            mapOf("likesCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp()),
                        ).await()
                    }
                    runCatching {
                        authorRef.update(
                            mapOf("likesCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp()),
                        ).await()
                    }
                }
                Result.success(false)
            } else {
                likeRef.set(
                    mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
                runCatching {
                    likedIndexRef.set(
                        mapOf(
                            "postId" to post.id,
                            "authorId" to post.authorId,
                            "authorName" to post.authorName.take(60),
                            "authorUsername" to post.authorUsername.take(35),
                            "caption" to post.caption.take(500),
                            "thumbnailUrl" to post.thumbnailUrl.take(1000),
                            "mediaUrl" to post.mediaUrl.take(1000),
                            "mediaType" to if (post.mediaType == "IMAGE") "IMAGE" else "VIDEO",
                            "visibility" to post.visibility,
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                }
                runCatching {
                    postRef.update(
                        mapOf("likesCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp()),
                    ).await()
                }
                runCatching {
                    authorRef.update(
                        mapOf("likesCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp()),
                    ).await()
                }
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, likeRef.path)
            Result.failure(e)
        }
    }

    fun observeUserLikedPosts(userId: String): Flow<List<LikedPostRecord>> =
        db.collection("users").document(userId).collection("liked_posts")
            .limit(60)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(LikedPostRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "users/$userId/liked_posts")
                throw error
            }

    fun observeUserReposts(userId: String): Flow<List<RepostRecord>> =
        db.collection("users").document(userId).collection("reposts")
            .limit(60)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(RepostRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "users/$userId/reposts")
                throw error
            }

    suspend fun toggleRepost(post: KinoPost, currentlyReposted: Boolean): Result<Boolean> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val repostRef = db.collection("users").document(uid).collection("reposts").document(post.id)
        return try {
            if (currentlyReposted) {
                repostRef.delete().await()
                Result.success(false)
            } else {
                repostRef.set(
                    mapOf(
                        "postId" to post.id,
                        "originalAuthorId" to post.authorId,
                        "originalAuthorName" to post.authorName.take(60),
                        "originalAuthorUsername" to post.authorUsername.take(35),
                        "originalCaption" to post.caption.take(500),
                        "originalThumbnailUrl" to post.thumbnailUrl.take(1000),
                        "originalMediaUrl" to post.mediaUrl.take(1000),
                        "originalMediaType" to if (post.mediaType == "IMAGE") "IMAGE" else "VIDEO",
                        "originalVisibility" to post.visibility,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, repostRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(post: KinoPost, currentlyBookmarked: Boolean, collectionName: String = "Favorites"): Result<Boolean> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val bmRef = db.collection("users").document(uid).collection("bookmarks").document(post.id)
        val postRef = db.collection("posts").document(post.id)
        return try {
            if (currentlyBookmarked) {
                bmRef.delete().await()
                if (post.bookmarksCount > 0L) {
                    runCatching {
                        postRef.update(
                            mapOf("bookmarksCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp()),
                        ).await()
                    }
                }
                Result.success(false)
            } else {
                bmRef.set(
                    mapOf(
                        "postId" to post.id,
                        "collectionName" to collectionName.take(50),
                        "caption" to post.caption.take(500),
                        "authorName" to post.authorName.take(60),
                        "mediaUrl" to post.mediaUrl.take(1000),
                        "thumbnailUrl" to post.thumbnailUrl.take(1000),
                        "mediaType" to if (post.mediaType == "IMAGE") "IMAGE" else "VIDEO",
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
                runCatching {
                    postRef.update(
                        mapOf("bookmarksCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp()),
                    ).await()
                }
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, bmRef.path)
            Result.failure(e)
        }
    }

    suspend fun recordShare(postId: String): Result<Unit> {
        val docRef = db.collection("posts").document(postId)
        return try {
            docRef.update(
                mapOf("sharesCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp()),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun recordView(postId: String) {
        runCatching {
            db.collection("posts").document(postId).update(
                mapOf("viewsCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp()),
            ).await()
        }
    }

    // Aligned with firestore.rules: postVisibility == 'PUBLIC'
    fun observeComments(postId: String, postVisibility: String = "PUBLIC"): Flow<List<PostComment>> {
        val query = if (postVisibility == "PUBLIC") {
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("postVisibility", "PUBLIC")
        } else {
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("authorId", auth.currentUser?.uid.orEmpty())
        }
        return query.snapshots()
            .map { snapshot ->
                snapshot.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareByDescending<PostComment> { it.pinned }.thenByDescending { it.createdAt?.seconds ?: 0L })
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "posts/$postId/comments")
                throw error
            }
    }

    suspend fun addComment(
        post: KinoPost,
        author: UserProfile,
        text: String,
        replyToId: String = "",
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val clean = text.trim()
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Comment cannot be empty."))
        val postRef = db.collection("posts").document(post.id)
        val commentRef = postRef.collection("comments").document()
        return try {
            val payload = mapOf(
                "postId" to post.id,
                "postAuthorId" to post.authorId,
                "postVisibility" to post.visibility,
                "authorId" to uid,
                "authorName" to author.displayName.ifBlank { "Creator" }.take(60),
                "authorAvatarUrl" to author.avatarUrl.take(600),
                "text" to clean.take(500),
                "replyToId" to replyToId.take(128),
                "pinned" to false,
                "likesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            commentRef.set(payload).await()
            runCatching {
                postRef.update(
                    mapOf("commentsCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp()),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, commentRef.path)
            Result.failure(e)
        }
    }

    suspend fun pinComment(postId: String, commentId: String, pinned: Boolean): Result<Unit> {
        val ref = db.collection("posts").document(postId).collection("comments").document(commentId)
        return try {
            ref.update(mapOf("pinned" to pinned, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(post: KinoPost, commentId: String): Result<Unit> {
        val ref = db.collection("posts").document(post.id).collection("comments").document(commentId)
        return try {
            ref.delete().await()
            if (post.commentsCount > 0L) {
                runCatching {
                    db.collection("posts").document(post.id).update(
                        mapOf("commentsCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp()),
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    fun observeSounds(): Flow<List<SoundTrack>> =
        db.collection("sounds")
            .whereEqualTo("licensed", true)
            .limit(40)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(SoundTrack::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.usageCount }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "sounds")
                throw error
            }

    suspend fun addOriginalSound(title: String, artist: String, durationSec: Long, category: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val ref = db.collection("sounds").document()
        return try {
            ref.set(
                mapOf(
                    "title" to title.trim().take(100),
                    "artist" to artist.trim().take(80),
                    "creatorId" to uid,
                    "durationSec" to durationSec.coerceIn(1L, 600L),
                    "category" to category.take(40),
                    "licensed" to true,
                    "usageCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    fun observeLiveSessions(): Flow<List<LiveSession>> =
        db.collection("live_sessions")
            .whereEqualTo("status", "LIVE")
            .limit(30)
            .snapshots()
            .map { it.toObjects(LiveSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "live_sessions")
                throw error
            }

    suspend fun startLiveSession(hostName: String, title: String, category: String): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val ref = db.collection("live_sessions").document()
        return try {
            ref.set(
                mapOf(
                    "hostId" to uid,
                    "hostName" to hostName.take(60),
                    "title" to title.trim().take(100),
                    "category" to category.take(40),
                    "status" to "LIVE",
                    "streamProvider" to "LiveKit (configure endpoint)",
                    "viewerCount" to 0L,
                    "likesCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun endLiveSession(sessionId: String): Result<Unit> {
        val ref = db.collection("live_sessions").document(sessionId)
        return try {
            ref.update(mapOf("status" to "ENDED", "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    fun observeLiveChat(sessionId: String): Flow<List<LiveChatMessage>> =
        db.collection("live_sessions").document(sessionId).collection("chat")
            .whereEqualTo("sessionPublic", true)
            .limit(80)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(LiveChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "live_sessions/$sessionId/chat")
                throw error
            }

    suspend fun sendLiveChat(sessionId: String, hostId: String, senderName: String, text: String, giftLabel: String = ""): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val ref = db.collection("live_sessions").document(sessionId).collection("chat").document()
        return try {
            ref.set(
                mapOf(
                    "hostId" to hostId,
                    "sessionPublic" to true,
                    "senderId" to uid,
                    "senderName" to senderName.take(60),
                    "text" to text.trim().take(240),
                    "giftLabel" to giftLabel.take(40),
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) return
        val toLog = fsError ?: (error as? Exception) ?: return
        handleFirestoreError(toLog, op, path)
    }
}
