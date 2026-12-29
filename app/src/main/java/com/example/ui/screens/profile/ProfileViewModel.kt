package com.example.ui.screens.profile

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.FeedRepository
import com.example.data.firebase.KinoAiService
import com.example.data.firebase.KinoRepository
import com.example.data.firebase.StorageRepository
import com.example.data.firebase.userFriendlyFirestoreMessage
import com.example.data.local.DraftEntity
import com.example.data.local.KinoDatabase
import com.example.data.model.BookmarkRecord
import com.example.data.model.FollowRecord
import com.example.data.model.FollowerRecord
import com.example.data.model.KinoPost
import com.example.data.model.LikedPostRecord
import com.example.data.model.LiveChatMessage
import com.example.data.model.LiveSession
import com.example.data.model.ModerationReport
import com.example.data.model.PrivateUserInfo
import com.example.data.model.RepostRecord
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.ui.screens.auth.PendingSignUpProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    private val kinoRepo: KinoRepository,
    private val feedRepo: FeedRepository,
    private val aiService: KinoAiService,
    private val localDb: KinoDatabase,
    val currentUserId: String,
    private val pendingSignUpProfile: PendingSignUpProfile? = null,
    private val storageRepo: StorageRepository = StorageRepository(),
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _creatorIdeas = MutableStateFlow<String?>(null)
    val creatorIdeas: StateFlow<String?> = _creatorIdeas.asStateFlow()

    private val _ideasLoading = MutableStateFlow(false)
    val ideasLoading: StateFlow<Boolean> = _ideasLoading.asStateFlow()

    private val _liveChat = MutableStateFlow<List<LiveChatMessage>>(emptyList())
    val liveChat: StateFlow<List<LiveChatMessage>> = _liveChat.asStateFlow()

    private val _postsLimit = MutableStateFlow(18L)
    val postsLimit: StateFlow<Long> = _postsLimit.asStateFlow()

    private val _profileSaving = MutableStateFlow(false)
    val profileSaving: StateFlow<Boolean> = _profileSaving.asStateFlow()

    private val _usernameAvailable = MutableStateFlow<Boolean?>(null)
    val usernameAvailable: StateFlow<Boolean?> = _usernameAvailable.asStateFlow()

    private val _usernameChecking = MutableStateFlow(false)
    val usernameChecking: StateFlow<Boolean> = _usernameChecking.asStateFlow()

    private val _uploadError = MutableStateFlow<String?>(null)
    val uploadError: StateFlow<String?> = _uploadError.asStateFlow()

    val isAdmin: Boolean = kinoRepo.isCurrentUserVerifiedAdmin()

    val profile: StateFlow<UserProfile?> = kinoRepo.observeUserProfile(currentUserId)
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val privateSettings: StateFlow<PrivateUserInfo?> = kinoRepo.observePrivateSettings(currentUserId)
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val myPosts: StateFlow<List<KinoPost>> = _postsLimit
        .flatMapLatest { limit -> feedRepo.observeUserPosts(currentUserId, limit) }
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val reposts: StateFlow<List<RepostRecord>> = feedRepo.observeUserReposts(currentUserId)
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val likedPosts: StateFlow<List<LikedPostRecord>> = feedRepo.observeUserLikedPosts(currentUserId)
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val bookmarks: StateFlow<List<BookmarkRecord>> = kinoRepo.observeBookmarks(currentUserId)
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val following: StateFlow<List<FollowRecord>> = kinoRepo.observeFollowing(currentUserId)
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val followers: StateFlow<List<FollowerRecord>> = kinoRepo.observeFollowers(currentUserId)
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val drafts: StateFlow<List<DraftEntity>> = localDb.draftDao().observeDrafts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val transactions: StateFlow<List<WalletTransaction>> = kinoRepo.observeTransactions(currentUserId)
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val liveSessions: StateFlow<List<LiveSession>> = feedRepo.observeLiveSessions()
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminReports: StateFlow<List<ModerationReport>> = (if (isAdmin) kinoRepo.observeAdminReports() else kinoRepo.observeMyReports(currentUserId))
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allPublicCreators: StateFlow<List<UserProfile>> = kinoRepo.observePublicProfiles()
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Preserve vertical scroll indices across full-screen video viewer round trips
    var savedGridScrollIndex: Int = 0
    var savedGridScrollOffset: Int = 0

    init {
        viewModelScope.launch {
            kinoRepo.ensureUserProfileExists(
                preferredDisplayName = pendingSignUpProfile?.displayName,
                preferredUsername = pendingSignUpProfile?.username,
                preferredInterests = pendingSignUpProfile?.interests.orEmpty(),
                preferredPhoneNumber = pendingSignUpProfile?.phoneNumber.orEmpty(),
                preferredDateOfBirth = pendingSignUpProfile?.dateOfBirth.orEmpty(),
                preferredGender = pendingSignUpProfile?.gender.orEmpty(),
                termsAccepted = pendingSignUpProfile?.termsAccepted ?: false,
                privacyAccepted = pendingSignUpProfile?.privacyAccepted ?: false,
            )
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    fun clearUploadError() {
        _uploadError.value = null
    }

    fun loadMoreMyPosts() {
        _postsLimit.value += 18L
    }

    fun checkUsernameAvailability(rawUsername: String) {
        val clean = rawUsername.trim().lowercase().removePrefix("@")
        val current = profile.value?.normalizedUsername?.ifBlank { profile.value?.username.orEmpty().lowercase() }.orEmpty()
        if (clean == current) {
            _usernameAvailable.value = true
            _usernameChecking.value = false
            return
        }
        if (clean.length < 3 || !clean.matches(Regex("^[a-z0-9._]{3,30}$"))) {
            _usernameAvailable.value = false
            _usernameChecking.value = false
            return
        }
        viewModelScope.launch {
            _usernameChecking.value = true
            val res = kinoRepo.checkUsernameAvailable(clean)
            _usernameChecking.value = false
            _usernameAvailable.value = res.getOrNull()
        }
    }

    fun saveProfile(
        context: Context? = null,
        displayName: String,
        username: String,
        bio: String,
        website: String,
        location: String,
        avatarUrl: String,
        coverUrl: String,
        pickedAvatarUri: Uri? = null,
        pickedCoverUri: Uri? = null,
        accountPrivate: Boolean,
        showLikedVideos: Boolean,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _profileSaving.value = true
            _uploadError.value = null
            var finalAvatar = avatarUrl.trim()
            var finalCover = coverUrl.trim()

            if (pickedAvatarUri != null && context != null) {
                val res = storageRepo.uploadProfileImage(context.applicationContext, pickedAvatarUri, "avatar")
                if (res.isSuccess) {
                    finalAvatar = res.getOrThrow().downloadUrl
                } else {
                    _profileSaving.value = false
                    _uploadError.value = res.exceptionOrNull()?.message ?: "Avatar upload failed."
                    return@launch
                }
            }

            if (pickedCoverUri != null && context != null) {
                val res = storageRepo.uploadProfileImage(context.applicationContext, pickedCoverUri, "cover")
                if (res.isSuccess) {
                    finalCover = res.getOrThrow().downloadUrl
                } else {
                    _profileSaving.value = false
                    _uploadError.value = res.exceptionOrNull()?.message ?: "Cover upload failed."
                    return@launch
                }
            }

            val prevNorm = profile.value?.normalizedUsername?.ifBlank { profile.value?.username.orEmpty().lowercase() }.orEmpty()
            val saveRes = kinoRepo.updateProfile(
                displayName = displayName,
                username = username,
                bio = bio,
                website = website,
                location = location,
                avatarUrl = finalAvatar,
                coverUrl = finalCover,
                accountPrivate = accountPrivate,
                showLikedVideos = showLikedVideos,
                previousNormalizedUsername = prevNorm,
            )
            _profileSaving.value = false
            saveRes.onSuccess {
                _message.value = "Profile updated"
                onDone()
            }.onFailure {
                _message.value = userFriendlyFirestoreMessage(it)
            }
        }
    }

    fun savePrivateSettings(info: PrivateUserInfo) {
        viewModelScope.launch {
            kinoRepo.updatePrivateSettings(info)
                .onSuccess { _message.value = "Preferences saved" }
                .onFailure { _message.value = userFriendlyFirestoreMessage(it) }
        }
    }

    fun updatePostDetails(
        postId: String,
        caption: String,
        hashtagsText: String,
        visibility: String,
        allowComments: Boolean,
        allowDownloads: Boolean,
        onDone: () -> Unit = {},
    ) {
        val tags = hashtagsText
            .split(Regex("[\\s,#]+"))
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(10)
        viewModelScope.launch {
            feedRepo.updatePostDetails(postId, caption, tags, visibility, allowComments, allowDownloads)
                .onSuccess {
                    _message.value = "Video updated"
                    onDone()
                }
                .onFailure { _message.value = userFriendlyFirestoreMessage(it) }
        }
    }

    fun togglePinPost(post: KinoPost) {
        val currentPinned = myPosts.value.count { it.isPinned }
        viewModelScope.launch {
            feedRepo.togglePinPost(post, currentPinned)
                .onSuccess { pinned ->
                    _message.value = if (pinned) "Pinned to top of profile" else "Unpinned from profile"
                }
                .onFailure { _message.value = it.message ?: userFriendlyFirestoreMessage(it) }
        }
    }

    fun deletePost(post: KinoPost) {
        viewModelScope.launch {
            feedRepo.deletePost(
                postId = post.id,
                storagePath = post.storagePath,
                thumbnailStoragePath = post.thumbnailStoragePath,
                storageRepo = storageRepo,
            )
                .onSuccess { _message.value = "Video deleted" }
                .onFailure { _message.value = userFriendlyFirestoreMessage(it) }
        }
    }

    fun deleteDraft(draft: DraftEntity) {
        viewModelScope.launch {
            localDb.draftDao().delete(draft)
        }
    }

    fun requestPayout(amountText: String, provider: String, note: String) {
        val amount = amountText.toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            _message.value = "Enter a valid amount in GHS."
            return
        }
        viewModelScope.launch {
            kinoRepo.requestPayout(amount, provider, note)
                .onSuccess { _message.value = "Payout request recorded as PENDING (requires backend settlement)." }
                .onFailure { _message.value = userFriendlyFirestoreMessage(it) }
        }
    }

    fun generateCreatorIdeas(niche: String) {
        viewModelScope.launch {
            _ideasLoading.value = true
            _creatorIdeas.value = ""
            val res = aiService.generateCreatorIdeas(niche.ifBlank { "short-form lifestyle & comedy" }) { partial ->
                _creatorIdeas.value = partial
            }
            _ideasLoading.value = false
            res.onFailure {
                _message.value = it.localizedMessage ?: "Failed to generate ideas."
                _creatorIdeas.value = null
            }
        }
    }

    fun startLive(title: String, category: String, onStarted: (String) -> Unit) {
        viewModelScope.launch {
            val host = profile.value?.displayName ?: "Creator"
            feedRepo.startLiveSession(host, title, category)
                .onSuccess(onStarted)
                .onFailure { _message.value = userFriendlyFirestoreMessage(it) }
        }
    }

    fun endLive(sessionId: String) {
        viewModelScope.launch {
            feedRepo.endLiveSession(sessionId)
                .onSuccess { _message.value = "Live session ended" }
                .onFailure { _message.value = userFriendlyFirestoreMessage(it) }
        }
    }

    fun observeLiveChat(sessionId: String) {
        viewModelScope.launch {
            feedRepo.observeLiveChat(sessionId)
                .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e }
                .collect { _liveChat.value = it }
        }
    }

    fun sendLiveChat(sessionId: String, hostId: String, text: String, giftLabel: String = "") {
        viewModelScope.launch {
            val sender = profile.value?.displayName ?: "Viewer"
            feedRepo.sendLiveChat(sessionId, hostId, sender, text, giftLabel)
        }
    }

    fun updateReportStatus(reportId: String, status: String) {
        viewModelScope.launch {
            kinoRepo.updateReportStatus(reportId, status)
                .onSuccess { _message.value = "Report marked $status" }
                .onFailure { _message.value = userFriendlyFirestoreMessage(it) }
        }
    }

    fun resetWatchHistory() {
        viewModelScope.launch {
            localDb.watchHistoryDao().clearAll()
            localDb.searchHistoryDao().clearAll()
            _message.value = "Recommendation & search history cleared"
        }
    }

    fun saveInterests(interests: List<String>) {
        viewModelScope.launch {
            kinoRepo.saveUserInterests(interests)
                .onFailure { _message.value = userFriendlyFirestoreMessage(it) }
        }
    }

    fun toggleFollowCreator(target: UserProfile, currentlyFollowing: Boolean) {
        viewModelScope.launch {
            kinoRepo.toggleFollow(target, currentlyFollowing, actor = profile.value)
                .onFailure { _message.value = userFriendlyFirestoreMessage(it) }
        }
    }

    fun deleteAccountWithData(
        onDeleted: () -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val handle = profile.value?.normalizedUsername.orEmpty()
                .ifBlank { profile.value?.username.orEmpty().lowercase() }
            kinoRepo.deleteOwnProfileData(handle)
            val result = com.example.data.firebase.deleteCurrentFirebaseUser()
            result.onSuccess {
                localDb.watchHistoryDao().clearAll()
                localDb.searchHistoryDao().clearAll()
                onDeleted()
            }.onFailure { err ->
                onError(com.example.data.auth.AuthValidators.mapAuthErrorMessage(err))
            }
        }
    }

    private fun hasFsCause(e: Throwable): Boolean =
        generateSequence(e) { it.cause }.any { it is FirebaseFirestoreException }
}
