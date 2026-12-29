package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.BookmarkRecord
import com.example.data.model.FollowRecord
import com.example.data.model.FollowerRecord
import com.example.data.model.ModerationReport
import com.example.data.model.PrivateUserInfo
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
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

class KinoRepository(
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
            ?: throw IllegalStateException("User must be signed in with Google before accessing KINO.")

    private fun sanitizeHandle(raw: String, fallbackUid: String): String {
        val cleaned = raw.lowercase().replace(Regex("[^a-z0-9._]"), "")
        return when {
            cleaned.length >= 3 -> cleaned.take(28)
            else -> "kino_${fallbackUid.take(6).lowercase()}"
        }
    }

    suspend fun checkUsernameAvailable(rawUsername: String): Result<Boolean> {
        val normalized = rawUsername.trim().lowercase().removePrefix("@")
        if (normalized.length < 3) return Result.success(false)
        return try {
            val snap = db.collection("usernames").document(normalized).get().await()
            Result.success(!snap.exists())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun ensureUserProfileExists(
        preferredDisplayName: String? = null,
        preferredUsername: String? = null,
        preferredInterests: List<String> = emptyList(),
        preferredPhoneNumber: String = "",
        preferredDateOfBirth: String = "",
        preferredGender: String = "",
        termsAccepted: Boolean = false,
        privacyAccepted: Boolean = false,
    ): Result<UserProfile> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val existing = snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                if (existing != null) return Result.success(existing)
            }
            val cleanedPreferredName = preferredDisplayName?.trim()?.takeIf { it.isNotBlank() }
            val displayName = (cleanedPreferredName ?: user.displayName?.takeIf { it.isNotBlank() } ?: "KINO Creator").take(60)
            val emailPrefix = user.email?.substringBefore("@").orEmpty()
            val cleanedPreferredHandle = preferredUsername?.trim()?.removePrefix("@")?.takeIf { it.length >= 3 }
            var username = sanitizeHandle(cleanedPreferredHandle ?: emailPrefix.ifBlank { displayName }, uid)

            // Reserve normalized username without exposing any email or private info
            val handleDoc = db.collection("usernames").document(username)
            val handleSnap = try { handleDoc.get().await() } catch (_: Exception) { null }
            if (handleSnap != null && handleSnap.exists() && handleSnap.getString("uid") != uid) {
                username = sanitizeHandle("${username.take(20)}_${uid.take(5).lowercase()}", uid)
            }
            val sanitizedInterests = preferredInterests.take(16)
            val bio = if (sanitizedInterests.isNotEmpty()) {
                "Creating on KINO • ${sanitizedInterests.take(3).joinToString(" · ")}".take(250)
            } else {
                "Creating on KINO"
            }

            val payload = mapOf(
                "userId" to uid,
                "username" to username,
                "normalizedUsername" to username.lowercase(),
                "displayName" to displayName,
                "bio" to bio,
                "website" to "",
                "location" to "",
                "avatarUrl" to (user.photoUrl?.toString() ?: ""),
                "coverUrl" to "",
                "verified" to false,
                "accountPrivate" to false,
                "showLikedVideos" to false,
                "accountType" to "standard",
                "accountStatus" to "active",
                "interests" to sanitizedInterests,
                "followersCount" to 0L,
                "followingCount" to 0L,
                "likesCount" to 0L,
                "videosCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()

            try {
                db.collection("usernames").document(username.lowercase())
                    .set(mapOf("uid" to uid, "createdAt" to FieldValue.serverTimestamp()))
                    .await()
            } catch (_: Exception) {
                // Non-fatal if another client raced on this exact handle
            }

            val privatePayload = mapOf(
                "email" to (user.email ?: ""),
                "phoneNumber" to (preferredPhoneNumber.ifBlank { user.phoneNumber.orEmpty() }).take(24),
                "dateOfBirth" to preferredDateOfBirth.take(20),
                "gender" to preferredGender.take(40),
                "emailVerified" to user.isEmailVerified,
                "phoneVerified" to !user.phoneNumber.isNullOrBlank(),
                "termsAccepted" to termsAccepted,
                "privacyAccepted" to privacyAccepted,
                "allowMessages" to true,
                "allowComments" to true,
                "allowDuets" to true,
                "allowStitches" to true,
                "notifyLikes" to true,
                "notifyComments" to true,
                "notifyFollows" to true,
                "notifyMessages" to true,
                "personalizedFeed" to true,
                "hiddenCategories" to emptyList<String>(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("users").document(uid).collection("private").document("settings")
                .set(privatePayload).await()

            Result.success(
                UserProfile(
                    id = uid,
                    userId = uid,
                    username = username,
                    normalizedUsername = username.lowercase(),
                    displayName = displayName,
                    bio = bio,
                    avatarUrl = user.photoUrl?.toString() ?: "",
                    accountType = "standard",
                    accountStatus = "active",
                    interests = sanitizedInterests,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveUserInterests(interests: List<String>): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "interests" to interests.take(16),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun deleteOwnProfileData(normalizedUsername: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            try {
                db.collection("users").document(uid).collection("private").document("settings").delete().await()
            } catch (_: Exception) {}
            if (normalizedUsername.isNotBlank()) {
                try {
                    db.collection("usernames").document(normalizedUsername.lowercase()).delete().await()
                } catch (_: Exception) {}
            }
            db.collection("users").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId).snapshots()
            .map { snapshot ->
                snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logStreamError(error, OperationType.GET, "users/$userId", userId)
                throw error
            }

    fun observePublicProfiles(): Flow<List<UserProfile>> =
        db.collection("users")
            .whereEqualTo("accountPrivate", false)
            .limit(40)
            .snapshots()
            .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "users", auth.currentUser?.uid)
                throw error
            }

    fun observePrivateSettings(userId: String): Flow<PrivateUserInfo?> =
        db.collection("users").document(userId).collection("private").document("settings")
            .snapshots()
            .map { it.toObject(PrivateUserInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                logStreamError(error, OperationType.GET, "users/$userId/private/settings", userId)
                throw error
            }

    suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        website: String,
        location: String,
        avatarUrl: String,
        coverUrl: String,
        accountPrivate: Boolean,
        showLikedVideos: Boolean = false,
        previousNormalizedUsername: String = "",
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanName = displayName.trim().take(60)
        val cleanHandle = sanitizeHandle(username.trim(), uid)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Display name cannot be empty."))
        val path = "users/$uid"
        return try {
            val normalized = cleanHandle.lowercase()
            val prevNorm = previousNormalizedUsername.trim().lowercase()
            if (normalized != prevNorm) {
                val handleSnap = db.collection("usernames").document(normalized).get().await()
                if (handleSnap.exists() && handleSnap.getString("uid") != uid) {
                    return Result.failure(IllegalArgumentException("That username is already taken."))
                }
                db.collection("usernames").document(normalized)
                    .set(mapOf("uid" to uid, "createdAt" to FieldValue.serverTimestamp()))
                    .await()
                if (prevNorm.isNotBlank()) {
                    runCatching { db.collection("usernames").document(prevNorm).delete().await() }
                }
            }
            val updates = mapOf(
                "displayName" to cleanName,
                "username" to cleanHandle,
                "normalizedUsername" to normalized,
                "bio" to bio.trim().take(250),
                "website" to website.trim().take(200),
                "location" to location.trim().take(80),
                "avatarUrl" to avatarUrl.trim().take(600),
                "coverUrl" to coverUrl.trim().take(600),
                "accountPrivate" to accountPrivate,
                "showLikedVideos" to showLikedVideos,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePrivateSettings(info: PrivateUserInfo): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/private/settings"
        return try {
            val payload = mapOf(
                "email" to (auth.currentUser?.email ?: info.email).take(160),
                "allowMessages" to info.allowMessages,
                "allowComments" to info.allowComments,
                "allowDuets" to info.allowDuets,
                "allowStitches" to info.allowStitches,
                "notifyLikes" to info.notifyLikes,
                "notifyComments" to info.notifyComments,
                "notifyFollows" to info.notifyFollows,
                "notifyMessages" to info.notifyMessages,
                "personalizedFeed" to info.personalizedFeed,
                "hiddenCategories" to info.hiddenCategories.take(20),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeFollowing(userId: String): Flow<List<FollowRecord>> =
        db.collection("users").document(userId).collection("following")
            .snapshots()
            .map { it.toObjects(FollowRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "users/$userId/following", userId)
                throw error
            }

    fun observeFollowers(userId: String): Flow<List<FollowerRecord>> =
        db.collection("users").document(userId).collection("followers")
            .snapshots()
            .map { it.toObjects(FollowerRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "users/$userId/followers", userId)
                throw error
            }

    suspend fun toggleFollow(
        target: UserProfile,
        currentlyFollowing: Boolean,
        actor: UserProfile? = null,
    ): Result<Boolean> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (target.userId.isBlank() || target.userId == uid) {
            return Result.failure(IllegalArgumentException("Cannot follow your own account."))
        }
        val followRef = db.collection("users").document(uid)
            .collection("following").document(target.userId)
        val followerRef = db.collection("users").document(target.userId)
            .collection("followers").document(uid)
        return try {
            if (currentlyFollowing) {
                followRef.delete().await()
                runCatching { followerRef.delete().await() }
                runCatching {
                    db.collection("users").document(uid).update(
                        mapOf("followingCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp()),
                    ).await()
                }
                runCatching {
                    db.collection("users").document(target.userId).update(
                        mapOf("followersCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp()),
                    ).await()
                }
                Result.success(false)
            } else {
                val meName = actor?.displayName?.ifBlank { null }
                    ?: auth.currentUser?.displayName?.ifBlank { null }
                    ?: "KINO Creator"
                val meHandle = actor?.username?.ifBlank { null }
                    ?: "kino_${uid.take(6).lowercase()}"
                val meAvatar = actor?.avatarUrl ?: auth.currentUser?.photoUrl?.toString().orEmpty()

                followRef.set(
                    mapOf(
                        "targetUid" to target.userId,
                        "targetDisplayName" to target.displayName.ifBlank { "KINO Creator" }.take(60),
                        "targetUsername" to target.username.ifBlank { "creator" }.take(35),
                        "targetAvatarUrl" to target.avatarUrl.take(600),
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
                runCatching {
                    followerRef.set(
                        mapOf(
                            "followerUid" to uid,
                            "followerDisplayName" to meName.take(60),
                            "followerUsername" to meHandle.take(35),
                            "followerAvatarUrl" to meAvatar.take(600),
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                }
                runCatching {
                    db.collection("users").document(uid).update(
                        mapOf("followingCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp()),
                    ).await()
                }
                runCatching {
                    db.collection("users").document(target.userId).update(
                        mapOf("followersCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp()),
                    ).await()
                }
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, followRef.path)
            Result.failure(e)
        }
    }

    suspend fun getUserProfileOnce(userId: String): UserProfile? = try {
        db.collection("users").document(userId).get().await()
            .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    } catch (_: Exception) {
        null
    }

    suspend fun isFollowing(userId: String, targetUid: String): Boolean = try {
        db.collection("users").document(userId).collection("following").document(targetUid).get().await().exists()
    } catch (_: Exception) {
        false
    }

    suspend fun isFollowedBy(userId: String, otherUid: String): Boolean = try {
        db.collection("users").document(userId).collection("followers").document(otherUid).get().await().exists()
    } catch (_: Exception) {
        false
    }

    fun observeBookmarks(userId: String): Flow<List<BookmarkRecord>> =
        db.collection("users").document(userId).collection("bookmarks")
            .snapshots()
            .map { it.toObjects(BookmarkRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "users/$userId/bookmarks", userId)
                throw error
            }

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> =
        db.collection("users").document(userId).collection("transactions")
            .snapshots()
            .map { list ->
                list.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "users/$userId/transactions", userId)
                throw error
            }

    suspend fun requestPayout(amountGhs: Double, provider: String, note: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (amountGhs <= 0.0) return Result.failure(IllegalArgumentException("Enter an amount greater than 0 GHS."))
        val docRef = db.collection("users").document(uid).collection("transactions").document()
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "type" to "PAYOUT_REQUEST",
                    "amountGhs" to amountGhs,
                    "provider" to provider.take(50),
                    "note" to note.trim().take(200),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        reason: String,
        details: String,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection("reports").document()
        return try {
            docRef.set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId.take(128),
                    "reason" to reason.trim().take(80),
                    "details" to details.trim().take(500),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeMyReports(userId: String): Flow<List<ModerationReport>> =
        db.collection("reports")
            .whereEqualTo("reporterId", userId)
            .snapshots()
            .map { it.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "reports", userId)
                throw error
            }

    fun isCurrentUserVerifiedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals("jnrconnor56@gmail.com", ignoreCase = true) && user.isEmailVerified
    }

    fun observeAdminReports(): Flow<List<ModerationReport>> =
        db.collection("reports")
            .limit(50)
            .snapshots()
            .map { it.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "reports", auth.currentUser?.uid)
                throw error
            }

    suspend fun updateReportStatus(reportId: String, status: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            db.document(path).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String?) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) return
        val toLog = fsError ?: (error as? Exception) ?: return
        if (expectedUid == null || auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(toLog, op, path)
        }
    }
}
