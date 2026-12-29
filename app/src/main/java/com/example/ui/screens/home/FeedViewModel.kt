package com.example.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AiModerationResult
import com.example.data.firebase.FeedRepository
import com.example.data.firebase.KinoAiService
import com.example.data.firebase.KinoRepository
import com.example.data.firebase.MessagingRepository
import com.example.data.firebase.userFriendlyFirestoreMessage
import com.example.data.local.KinoDatabase
import com.example.data.local.WatchHistoryEntity
import com.example.data.model.BookmarkRecord
import com.example.data.model.FeedCategory
import com.example.data.model.FollowRecord
import com.example.data.model.KinoPost
import com.example.data.model.PostComment
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FeedViewModel(
    private val feedRepo: FeedRepository,
    private val kinoRepo: KinoRepository,
    private val messagingRepo: MessagingRepository,
    private val aiService: KinoAiService,
    private val localDb: KinoDatabase,
    val currentUserId: String,
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow(FeedCategory.FOR_YOU)
    val selectedCategory: StateFlow<FeedCategory> = _selectedCategory.asStateFlow()

    private val _likedPostIds = MutableStateFlow<Set<String>>(emptySet())
    val likedPostIds: StateFlow<Set<String>> = _likedPostIds.asStateFlow()

    private val _hiddenPostIds = MutableStateFlow<Set<String>>(emptySet())

    private val _comments = MutableStateFlow<UiState<List<PostComment>>>(UiState.Success(emptyList()))
    val comments: StateFlow<UiState<List<PostComment>>> = _comments.asStateFlow()

    private val _moderationBanner = MutableStateFlow<AiModerationResult?>(null)
    val moderationBanner: StateFlow<AiModerationResult?> = _moderationBanner.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val isGuest: Boolean get() = currentUserId.isBlank()

    private fun requireAccountToast() {
        _toastMessage.value = "Open Profile and sign in or create an account first."
    }

    val currentUserProfile: StateFlow<UserProfile?> = (
        if (isGuest) flowOf(null) else kinoRepo.observeUserProfile(currentUserId)
        )
        .catch { e ->
            if (e is CancellationException && !hasFirestoreCause(e)) throw e
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val followingFlow: StateFlow<List<FollowRecord>> = (
        if (isGuest) flowOf(emptyList()) else kinoRepo.observeFollowing(currentUserId)
        )
        .catch { e ->
            if (e is CancellationException && !hasFirestoreCause(e)) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val followingIds: StateFlow<Set<String>> = followingFlow
        .map { list -> list.map { it.targetUid }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val bookmarks: StateFlow<List<BookmarkRecord>> = (
        if (isGuest) flowOf(emptyList()) else kinoRepo.observeBookmarks(currentUserId)
        )
        .catch { e ->
            if (e is CancellationException && !hasFirestoreCause(e)) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val bookmarkedPostIds: StateFlow<Set<String>> = bookmarks
        .map { list -> list.map { it.postId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val repostedPostIds: StateFlow<Set<String>> = (
        if (isGuest) flowOf(emptyList()) else feedRepo.observeUserReposts(currentUserId)
        )
        .map { list -> list.map { it.postId }.toSet() }
        .catch { e ->
            if (e is CancellationException && !hasFirestoreCause(e)) throw e
            emit(emptySet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    private val rawPostsState: StateFlow<UiState<List<KinoPost>>> = feedRepo.observePublicPosts()
        .map<List<KinoPost>, UiState<List<KinoPost>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error(userFriendlyFirestoreMessage(fsError ?: error)))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val feedState: StateFlow<UiState<List<KinoPost>>> = combine(
        rawPostsState,
        _selectedCategory,
        followingIds,
        _hiddenPostIds,
    ) { state, category, following, hidden ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val visible = state.data.filterNot { it.id in hidden }
                val ranked = when (category) {
                    FeedCategory.FOR_YOU -> visible.sortedByDescending {
                        it.likesCount * 3 + it.commentsCount * 4 + it.viewsCount
                    }
                    FeedCategory.FOLLOWING -> visible.filter { it.authorId in following || it.authorId == currentUserId }
                    FeedCategory.FRIENDS -> visible.filter { it.authorId in following }
                    FeedCategory.TRENDING -> visible.sortedByDescending { it.likesCount + it.sharesCount * 2 + it.viewsCount }
                    FeedCategory.LATEST -> visible.sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                UiState.Success(ranked)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun selectCategory(category: FeedCategory) {
        _selectedCategory.value = category
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun clearModerationBanner() {
        _moderationBanner.value = null
    }

    fun recordPostViewed(post: KinoPost) {
        viewModelScope.launch {
            localDb.watchHistoryDao().record(
                WatchHistoryEntity(
                    postId = post.id,
                    category = post.category,
                    authorId = post.authorId,
                    completed = true,
                ),
            )
            if (isGuest) return@launch
            val liked = feedRepo.isPostLikedByMe(post.id)
            if (liked) {
                _likedPostIds.value = _likedPostIds.value + post.id
            }
            if (post.authorId != currentUserId) {
                feedRepo.recordView(post.id)
            }
        }
    }

    fun toggleLike(post: KinoPost) {
        if (isGuest) {
            requireAccountToast()
            return
        }
        viewModelScope.launch {
            val currentlyLiked = post.id in _likedPostIds.value
            _likedPostIds.value = if (currentlyLiked) _likedPostIds.value - post.id else _likedPostIds.value + post.id
            val result = feedRepo.toggleLike(post, currentlyLiked)
            result.onFailure {
                _likedPostIds.value = if (currentlyLiked) _likedPostIds.value + post.id else _likedPostIds.value - post.id
                _toastMessage.value = userFriendlyFirestoreMessage(it)
            }.onSuccess { likedNow ->
                if (likedNow && post.authorId != currentUserId) {
                    val actorName = currentUserProfile.value?.displayName ?: "Someone"
                    messagingRepo.sendNotification(
                        recipientUid = post.authorId,
                        actorName = actorName,
                        type = "LIKE",
                        message = "$actorName liked your video.",
                        targetId = post.id,
                    )
                }
            }
        }
    }

    fun toggleBookmark(post: KinoPost) {
        if (isGuest) {
            requireAccountToast()
            return
        }
        viewModelScope.launch {
            val currentlySaved = post.id in bookmarkedPostIds.value
            val result = feedRepo.toggleBookmark(post, currentlySaved)
            result.onSuccess {
                _toastMessage.value = if (it) "Saved to Favorites" else "Removed from Favorites"
            }.onFailure {
                _toastMessage.value = userFriendlyFirestoreMessage(it)
            }
        }
    }

    fun toggleFollow(authorId: String, authorName: String, authorUsername: String, authorAvatarUrl: String = "") {
        if (isGuest) {
            requireAccountToast()
            return
        }
        viewModelScope.launch {
            val target = UserProfile(
                userId = authorId,
                displayName = authorName,
                username = authorUsername,
                avatarUrl = authorAvatarUrl,
            )
            val isFollowing = authorId in followingIds.value
            kinoRepo.toggleFollow(target, isFollowing, actor = currentUserProfile.value).onSuccess { nowFollowing ->
                _toastMessage.value = if (nowFollowing) "Following $authorName" else "Unfollowed $authorName"
                if (nowFollowing) {
                    val me = currentUserProfile.value?.displayName ?: "Someone"
                    messagingRepo.sendNotification(authorId, me, "FOLLOW", "$me started following you.")
                }
            }.onFailure {
                _toastMessage.value = userFriendlyFirestoreMessage(it)
            }
        }
    }

    fun sharePost(post: KinoPost) {
        if (isGuest) {
            requireAccountToast()
            return
        }
        viewModelScope.launch {
            feedRepo.recordShare(post.id)
            _toastMessage.value = "Share count updated & link copied"
        }
    }

    fun repost(post: KinoPost) {
        if (isGuest) {
            requireAccountToast()
            return
        }
        viewModelScope.launch {
            val me = currentUserProfile.value ?: return@launch
            val currentlyReposted = post.id in repostedPostIds.value
            feedRepo.toggleRepost(post, currentlyReposted).onSuccess { nowReposted ->
                _toastMessage.value = if (nowReposted) "Reposted to your profile" else "Removed from your reposts"
                if (nowReposted && post.authorId != currentUserId) {
                    messagingRepo.sendNotification(post.authorId, me.displayName, "REPOST", "${me.displayName} reposted your clip.", post.id)
                }
            }.onFailure {
                _toastMessage.value = userFriendlyFirestoreMessage(it)
            }
        }
    }

    fun markNotInterested(postId: String) {
        _hiddenPostIds.value = _hiddenPostIds.value + postId
        _toastMessage.value = "Hidden from your feed recommendations"
    }

    fun reportPost(post: KinoPost, reason: String) {
        if (isGuest) {
            requireAccountToast()
            return
        }
        viewModelScope.launch {
            kinoRepo.submitReport("POST", post.id, reason, "Reported from Home feed").onSuccess {
                _toastMessage.value = "Report submitted for human moderation review."
            }.onFailure {
                _toastMessage.value = userFriendlyFirestoreMessage(it)
            }
        }
    }

    fun loadComments(post: KinoPost) {
        _comments.value = UiState.Loading
        _moderationBanner.value = null
        viewModelScope.launch {
            feedRepo.observeComments(post.id, post.visibility)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    _comments.value = UiState.Error(userFriendlyFirestoreMessage(fsError ?: error))
                }
                .collect { list ->
                    _comments.value = UiState.Success(list)
                }
        }
    }

    fun postComment(post: KinoPost, text: String, replyToId: String = "", onPosted: () -> Unit) {
        if (isGuest) {
            requireAccountToast()
            return
        }
        viewModelScope.launch {
            val me = currentUserProfile.value ?: UserProfile(userId = currentUserId, displayName = "KINO User")
            // Advisory AI safety check before posting (non-punitive)
            val check = aiService.checkCommentSafety(text)
            check.onSuccess { mod ->
                if (mod.flagged && (mod.severity == "HIGH" || mod.severity == "MEDIUM")) {
                    _moderationBanner.value = mod
                    return@launch
                }
            }
            feedRepo.addComment(post, me, text, replyToId).onSuccess {
                _moderationBanner.value = null
                onPosted()
                if (post.authorId != currentUserId) {
                    messagingRepo.sendNotification(
                        post.authorId,
                        me.displayName,
                        if (replyToId.isBlank()) "COMMENT" else "REPLY",
                        "${me.displayName}: ${text.take(80)}",
                        post.id,
                    )
                }
            }.onFailure {
                _toastMessage.value = userFriendlyFirestoreMessage(it)
            }
        }
    }

    fun pinComment(postId: String, comment: PostComment) {
        if (isGuest) {
            requireAccountToast()
            return
        }
        viewModelScope.launch {
            feedRepo.pinComment(postId, comment.id, !comment.pinned)
        }
    }

    fun deleteComment(post: KinoPost, commentId: String) {
        if (isGuest) {
            requireAccountToast()
            return
        }
        viewModelScope.launch {
            feedRepo.deleteComment(post, commentId)
        }
    }

    private fun hasFirestoreCause(e: Throwable): Boolean =
        generateSequence(e) { it.cause }.any { it is FirebaseFirestoreException }
}
