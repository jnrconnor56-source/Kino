package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class FeedCategory(val label: String) {
    FOR_YOU("For You"),
    FOLLOWING("Following"),
    FRIENDS("Friends"),
    TRENDING("Trending"),
    LATEST("Latest"),
}

enum class PostVisibility(val label: String) {
    PUBLIC("Public"),
    FOLLOWERS("Followers"),
    FRIENDS("Friends"),
    PRIVATE("Private");

    companion object {
        fun fromRaw(raw: String): PostVisibility =
            entries.firstOrNull { it.name == raw } ?: PUBLIC
    }
}

enum class NotificationType {
    LIKE, COMMENT, REPLY, FOLLOW, REPOST, MESSAGE, LIVE, MENTION, SYSTEM;

    companion object {
        fun fromRaw(raw: String): NotificationType =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

val KINO_CATEGORIES = listOf(
    "Entertainment",
    "Music & Dance",
    "Comedy",
    "Lifestyle",
    "Food & Travel",
    "Sports",
    "Tech & Gaming",
    "Education",
    "Fashion",
    "Cinema & Art",
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val normalizedUsername: String = "",
    val displayName: String = "",
    val bio: String = "",
    val website: String = "",
    val location: String = "",
    val avatarUrl: String = "",
    val coverUrl: String = "",
    val verified: Boolean = false,
    val accountPrivate: Boolean = false,
    val showLikedVideos: Boolean = false,
    val accountType: String = "standard",
    val accountStatus: String = "active",
    val interests: List<String> = emptyList(),
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val likesCount: Long = 0L,
    val videosCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PrivateUserInfo(
    @DocumentId val id: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val dateOfBirth: String = "",
    val gender: String = "",
    val emailVerified: Boolean = false,
    val phoneVerified: Boolean = false,
    val termsAccepted: Boolean = false,
    val privacyAccepted: Boolean = false,
    val allowMessages: Boolean = true,
    val allowComments: Boolean = true,
    val allowDuets: Boolean = true,
    val allowStitches: Boolean = true,
    val notifyLikes: Boolean = true,
    val notifyComments: Boolean = true,
    val notifyFollows: Boolean = true,
    val notifyMessages: Boolean = true,
    val personalizedFeed: Boolean = true,
    val hiddenCategories: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class KinoPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorAvatarUrl: String = "",
    val authorVerified: Boolean = false,
    val caption: String = "",
    val category: String = "Entertainment",
    val hashtags: List<String> = emptyList(),
    val soundTitle: String = "",
    val soundArtist: String = "",
    val mediaUrl: String = "",
    val mediaType: String = "VIDEO",
    val thumbnailUrl: String = "",
    val storagePath: String = "",
    val thumbnailStoragePath: String = "",
    val processingStatus: String = "READY",
    val isPinned: Boolean = false,
    val pinnedAt: Timestamp? = null,
    val location: String = "",
    val visibility: String = "PUBLIC",
    val allowComments: Boolean = true,
    val allowDownloads: Boolean = true,
    val allowDuet: Boolean = true,
    val allowStitch: Boolean = true,
    val repostOfId: String = "",
    val repostAuthorName: String = "",
    val filterName: String = "Original",
    val overlayText: String = "",
    val aiGeneratedCaption: Boolean = false,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val bookmarksCount: Long = 0L,
    val viewsCount: Long = 0L,
    val durationMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val postAuthorId: String = "",
    val postVisibility: String = "PUBLIC",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatarUrl: String = "",
    val text: String = "",
    val replyToId: String = "",
    val pinned: Boolean = false,
    val likesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FollowRecord(
    @DocumentId val id: String = "",
    val targetUid: String = "",
    val targetDisplayName: String = "",
    val targetUsername: String = "",
    val targetAvatarUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FollowerRecord(
    @DocumentId val id: String = "",
    val followerUid: String = "",
    val followerDisplayName: String = "",
    val followerUsername: String = "",
    val followerAvatarUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RepostRecord(
    @DocumentId val id: String = "",
    val postId: String = "",
    val originalAuthorId: String = "",
    val originalAuthorName: String = "",
    val originalAuthorUsername: String = "",
    val originalCaption: String = "",
    val originalThumbnailUrl: String = "",
    val originalMediaUrl: String = "",
    val originalMediaType: String = "VIDEO",
    val originalVisibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LikedPostRecord(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val caption: String = "",
    val thumbnailUrl: String = "",
    val mediaUrl: String = "",
    val mediaType: String = "VIDEO",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BookmarkRecord(
    @DocumentId val id: String = "",
    val postId: String = "",
    val collectionName: String = "Favorites",
    val caption: String = "",
    val authorName: String = "",
    val mediaUrl: String = "",
    val thumbnailUrl: String = "",
    val mediaType: String = "VIDEO",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class KinoNotification(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val type: String = "SYSTEM",
    val message: String = "",
    val targetId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val groupChat: Boolean = false,
    val lastMessage: String = "",
    val lastSenderId: String = "",
    val requestPending: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val messageType: String = "TEXT",
    val sharedPostId: String = "",
    val replyToText: String = "",
    val reactionEmoji: String = "",
    val deletedText: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SoundTrack(
    @DocumentId val id: String = "",
    val title: String = "",
    val artist: String = "",
    val creatorId: String = "",
    val durationSec: Long = 30L,
    val category: String = "Original",
    val licensed: Boolean = true,
    val usageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LiveSession(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val title: String = "",
    val category: String = "Entertainment",
    val status: String = "LIVE",
    val streamProvider: String = "LiveKit (unconfigured)",
    val viewerCount: Long = 0L,
    val likesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LiveChatMessage(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val sessionPublic: Boolean = true,
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val giftLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "PAYOUT_REQUEST",
    val amountGhs: Double = 0.0,
    val provider: String = "Paystack MoMo",
    val note: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "POST",
    val targetId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
