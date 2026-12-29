package com.example.ui.screens.create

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
import com.example.data.model.PostVisibility
import com.example.data.model.SoundTrack
import com.example.data.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CreateDraftState(
    val mediaUri: String = "",
    val mediaType: String = "IMAGE",
    val clips: List<String> = emptyList(),
    val caption: String = "",
    val description: String = "",
    val hashtagsText: String = "kino viral",
    val category: String = "Entertainment",
    val location: String = "",
    val soundTitle: String = "",
    val soundArtist: String = "",
    val filterName: String = "Original",
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val rotationDeg: Float = 0f,
    val speed: Float = 1f,
    val overlayText: String = "",
    val subtitleScript: String = "",
    val visibility: PostVisibility = PostVisibility.PUBLIC,
    val allowComments: Boolean = true,
    val allowDownloads: Boolean = true,
    val allowDuet: Boolean = true,
    val allowStitch: Boolean = true,
    val aiGeneratedCaption: Boolean = false,
)

class CreateViewModel(
    private val feedRepo: FeedRepository,
    private val kinoRepo: KinoRepository,
    private val aiService: KinoAiService,
    private val localDb: KinoDatabase,
    val currentUserId: String,
    private val storageRepo: StorageRepository = StorageRepository(),
) : ViewModel() {

    private val _draft = MutableStateFlow(CreateDraftState())
    val draft: StateFlow<CreateDraftState> = _draft.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _publishing = MutableStateFlow(false)
    val publishing: StateFlow<Boolean> = _publishing.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _publishError = MutableStateFlow<String?>(null)
    val publishError: StateFlow<String?> = _publishError.asStateFlow()

    val savedDrafts: StateFlow<List<DraftEntity>> = localDb.draftDao().observeDrafts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sounds: StateFlow<List<SoundTrack>> = feedRepo.observeSounds()
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myProfile: StateFlow<UserProfile?> = kinoRepo.observeUserProfile(currentUserId)
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    fun consumeStatus() {
        _statusMessage.value = null
    }

    fun clearPublishError() {
        _publishError.value = null
    }

    fun setMedia(uri: String, type: String) {
        _publishError.value = null
        _draft.update { it.copy(mediaUri = uri, mediaType = type, clips = (it.clips + uri).distinct()) }
    }

    fun updateDraft(transform: (CreateDraftState) -> CreateDraftState) {
        _draft.update(transform)
    }

    fun selectSound(sound: SoundTrack) {
        _draft.update { it.copy(soundTitle = sound.title, soundArtist = sound.artist) }
        _statusMessage.value = "Selected sound: ${sound.title}"
    }

    fun addOriginalSound(title: String, artist: String, category: String) {
        viewModelScope.launch {
            feedRepo.addOriginalSound(title, artist, 30L, category)
                .onSuccess {
                    _draft.update { it.copy(soundTitle = title, soundArtist = artist) }
                    _statusMessage.value = "Original sound added to KINO library"
                }
                .onFailure { _statusMessage.value = userFriendlyFirestoreMessage(it) }
        }
    }

    fun generateAiCaptionBundle(topicHint: String) {
        val state = _draft.value
        val topic = topicHint.ifBlank { state.caption }.ifBlank { "Creative short video on KINO" }
        viewModelScope.launch {
            _aiLoading.value = true
            val result = aiService.generateCaptionBundle(topic, state.category)
            _aiLoading.value = false
            result.onSuccess { suggestion ->
                _draft.update {
                    it.copy(
                        caption = suggestion.caption,
                        description = suggestion.description,
                        category = suggestion.category,
                        hashtagsText = suggestion.hashtags.joinToString(" "),
                        subtitleScript = suggestion.subtitleScript,
                        aiGeneratedCaption = true,
                    )
                }
                _statusMessage.value = "Gemini generated caption, hashtags & subtitles!"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "AI caption generation failed."
            }
        }
    }

    fun saveLocalDraft() {
        val d = _draft.value
        viewModelScope.launch {
            localDb.draftDao().upsert(
                DraftEntity(
                    mediaUri = d.mediaUri,
                    mediaType = d.mediaType,
                    caption = d.caption,
                    hashtagsCsv = d.hashtagsText,
                    category = d.category,
                    filterName = d.filterName,
                    brightness = d.brightness,
                    contrast = d.contrast,
                    saturation = d.saturation,
                    rotationDeg = d.rotationDeg,
                    speed = d.speed,
                    overlayText = d.overlayText,
                    soundTitle = d.soundTitle,
                    soundArtist = d.soundArtist,
                    visibility = d.visibility.name,
                ),
            )
            _statusMessage.value = "Draft saved locally on device"
        }
    }

    fun loadDraft(entity: DraftEntity) {
        _draft.value = CreateDraftState(
            mediaUri = entity.mediaUri,
            mediaType = entity.mediaType,
            caption = entity.caption,
            hashtagsText = entity.hashtagsCsv,
            category = entity.category,
            filterName = entity.filterName,
            brightness = entity.brightness,
            contrast = entity.contrast,
            saturation = entity.saturation,
            rotationDeg = entity.rotationDeg,
            speed = entity.speed,
            overlayText = entity.overlayText,
            soundTitle = entity.soundTitle,
            soundArtist = entity.soundArtist,
            visibility = PostVisibility.fromRaw(entity.visibility),
        )
    }

    fun deleteDraft(entity: DraftEntity) {
        viewModelScope.launch {
            localDb.draftDao().delete(entity)
        }
    }

    fun publish(context: Context? = null, onPublished: () -> Unit) {
        val d = _draft.value
        if (d.caption.isBlank() && d.mediaUri.isBlank()) {
            _statusMessage.value = "Add media or a caption before publishing."
            return
        }
        viewModelScope.launch {
            _publishing.value = true
            _publishError.value = null
            val author = myProfile.value ?: UserProfile(
                userId = currentUserId,
                displayName = "KINO Creator",
                username = "kino_${currentUserId.take(6).lowercase()}",
            )
            val tags = d.hashtagsText
                .split(Regex("[\\s,#]+"))
                .map { it.trim().lowercase() }
                .filter { it.isNotBlank() }
                .distinct()
                .take(10)

            val reservedId = feedRepo.allocatePostId()
            var finalMediaUrl = d.mediaUri
            var finalThumbUrl = if (d.mediaType == "IMAGE") d.mediaUri else ""
            var finalStoragePath = ""
            var finalThumbPath = ""
            var processingStatus = "READY"

            if (context != null && StorageRepository.isLocalContentUri(d.mediaUri)) {
                val uploadRes = storageRepo.uploadPostMedia(
                    context = context.applicationContext,
                    localUri = Uri.parse(d.mediaUri),
                    mediaType = d.mediaType,
                    postId = reservedId,
                )
                if (uploadRes.isSuccess) {
                    val uploaded = uploadRes.getOrThrow()
                    finalMediaUrl = uploaded.downloadUrl
                    finalThumbUrl = uploaded.thumbnailUrl
                    finalStoragePath = uploaded.storagePath
                    finalThumbPath = uploaded.thumbnailStoragePath
                } else {
                    val err = uploadRes.exceptionOrNull()?.message
                        ?: "Media upload failed. Configure Cloudinary in AI Studio Secrets before publishing videos."
                    _publishing.value = false
                    _publishError.value = err
                    return@launch
                }
            }

            val result = feedRepo.publishPost(
                author = author,
                caption = d.caption.ifBlank { d.overlayText.ifBlank { "New on KINO" } },
                category = d.category,
                hashtags = tags,
                soundTitle = d.soundTitle,
                soundArtist = d.soundArtist,
                mediaUrl = finalMediaUrl,
                mediaType = d.mediaType,
                location = d.location,
                visibility = d.visibility.name,
                allowComments = d.allowComments,
                allowDownloads = d.allowDownloads,
                allowDuet = d.allowDuet,
                allowStitch = d.allowStitch,
                filterName = d.filterName,
                overlayText = d.overlayText,
                aiGeneratedCaption = d.aiGeneratedCaption,
                durationMs = 15_000L,
                thumbnailUrl = finalThumbUrl,
                storagePath = finalStoragePath,
                thumbnailStoragePath = finalThumbPath,
                processingStatus = processingStatus,
                reservedPostId = reservedId,
            )
            _publishing.value = false
            result.onSuccess {
                _publishError.value = null
                _draft.value = CreateDraftState()
                _statusMessage.value = "Published live to KINO!"
                onPublished()
            }.onFailure {
                _publishError.value = userFriendlyFirestoreMessage(it)
            }
        }
    }

    private fun hasFsCause(e: Throwable): Boolean =
        generateSequence(e) { it.cause }.any { it is FirebaseFirestoreException }
}
