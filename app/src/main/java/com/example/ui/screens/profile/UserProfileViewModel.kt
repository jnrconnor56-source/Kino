package com.example.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.FeedRepository
import com.example.data.firebase.KinoRepository
import com.example.data.firebase.MessagingRepository
import com.example.data.firebase.userFriendlyFirestoreMessage
import com.example.data.model.FollowRecord
import com.example.data.model.FollowerRecord
import com.example.data.model.KinoPost
import com.example.data.model.LikedPostRecord
import com.example.data.model.RepostRecord
import com.example.data.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class UserProfileViewModel(
    val targetUserId: String,
    val currentUserId: String,
    private val kinoRepo: KinoRepository,
    private val feedRepo: FeedRepository,
    private val messagingRepo: MessagingRepository,
) : ViewModel() {

    val isOwner: Boolean = targetUserId == currentUserId

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _postsLimit = MutableStateFlow(18L)

    private val _isFollowing = MutableStateFlow(false)
    val isFollowing: StateFlow<Boolean> = _isFollowing.asStateFlow()

    private val _isFollowedBy = MutableStateFlow(false)
    val isFollowedBy: StateFlow<Boolean> = _isFollowedBy.asStateFlow()

    val myProfile: StateFlow<UserProfile?> = kinoRepo.observeUserProfile(currentUserId)
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val profile: StateFlow<UserProfile?> = kinoRepo.observeUserProfile(targetUserId)
        .catch { e ->
            if (e is CancellationException && !hasFsCause(e)) throw e
            _message.value = "This account is private or unavailable."
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val posts: StateFlow<List<KinoPost>> = combine(
        _isFollowing,
        _isFollowedBy,
        _postsLimit,
    ) { following, followedBy, limit ->
        Triple(following, followedBy, limit)
    }.flatMapLatest { (following, followedBy, limit) ->
        feedRepo.observeEligibleCreatorPosts(
            creatorId = targetUserId,
            isOwner = isOwner,
            isFollower = following,
            isMutualFriend = following && followedBy,
            limit = limit,
        )
    }
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val reposts: StateFlow<List<RepostRecord>> = feedRepo.observeUserReposts(targetUserId)
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val likedPosts: StateFlow<List<LikedPostRecord>> = profile
        .flatMapLatest { p ->
            if (isOwner || (p != null && !p.accountPrivate && p.showLikedVideos)) {
                feedRepo.observeUserLikedPosts(targetUserId)
            } else {
                flowOf(emptyList())
            }
        }
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val followers: StateFlow<List<FollowerRecord>> = kinoRepo.observeFollowers(targetUserId)
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val following: StateFlow<List<FollowRecord>> = kinoRepo.observeFollowing(targetUserId)
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    var savedGridScrollIndex: Int = 0
    var savedGridScrollOffset: Int = 0

    init {
        if (!isOwner) {
            viewModelScope.launch {
                _isFollowing.value = kinoRepo.isFollowing(currentUserId, targetUserId)
                _isFollowedBy.value = kinoRepo.isFollowedBy(currentUserId, targetUserId)
            }
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    fun loadMorePosts() {
        _postsLimit.value += 18L
    }

    fun toggleFollow() {
        val target = profile.value ?: return
        val currently = _isFollowing.value
        viewModelScope.launch {
            _isFollowing.value = !currently
            kinoRepo.toggleFollow(target, currently, actor = myProfile.value)
                .onSuccess { nowFollowing ->
                    _isFollowing.value = nowFollowing
                    if (nowFollowing) {
                        val meName = myProfile.value?.displayName ?: "Someone"
                        messagingRepo.sendNotification(targetUserId, meName, "FOLLOW", "$meName started following you.")
                    }
                    _message.value = if (nowFollowing) "Following ${target.displayName}" else "Unfollowed ${target.displayName}"
                }
                .onFailure {
                    _isFollowing.value = currently
                    _message.value = userFriendlyFirestoreMessage(it)
                }
        }
    }

    fun startDirectMessage(onOpenChat: (String) -> Unit) {
        val target = profile.value ?: return
        viewModelScope.launch {
            messagingRepo.createConversation(
                targetUids = listOf(target.userId),
                title = target.displayName.ifBlank { "@${target.username}" },
                isGroup = false,
            ).onSuccess(onOpenChat)
                .onFailure { _message.value = userFriendlyFirestoreMessage(it) }
        }
    }

    fun reportUser(reason: String) {
        viewModelScope.launch {
            kinoRepo.submitReport("USER", targetUserId, reason, "Reported from user profile")
                .onSuccess { _message.value = "Report submitted for moderation review." }
                .onFailure { _message.value = userFriendlyFirestoreMessage(it) }
        }
    }

    private fun hasFsCause(e: Throwable): Boolean =
        generateSequence(e) { it.cause }.any { it is FirebaseFirestoreException }
}
