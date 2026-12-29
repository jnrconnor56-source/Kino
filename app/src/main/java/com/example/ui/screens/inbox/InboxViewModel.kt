package com.example.ui.screens.inbox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.KinoRepository
import com.example.data.firebase.MessagingRepository
import com.example.data.firebase.userFriendlyFirestoreMessage
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.KinoNotification
import com.example.data.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class InboxViewModel(
    private val messagingRepo: MessagingRepository,
    private val kinoRepo: KinoRepository,
    val currentUserId: String,
) : ViewModel() {

    private val _activeMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val activeMessages: StateFlow<List<ChatMessage>> = _activeMessages.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    val conversations: StateFlow<List<Conversation>> = messagingRepo.observeConversations(currentUserId)
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<KinoNotification>> = messagingRepo.observeNotifications(currentUserId)
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val directory: StateFlow<List<UserProfile>> = kinoRepo.observePublicProfiles()
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myProfile: StateFlow<UserProfile?> = kinoRepo.observeUserProfile(currentUserId)
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val followingIds: StateFlow<Set<String>> = kinoRepo.observeFollowing(currentUserId)
        .map { list -> list.map { it.targetUid }.toSet() }
        .catch { e -> if (e is CancellationException && !hasFsCause(e)) throw e; emit(emptySet()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    fun clearError() {
        _error.value = null
    }

    fun startConversation(targetUids: List<String>, title: String, isGroup: Boolean, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            messagingRepo.createConversation(targetUids, title, isGroup)
                .onSuccess(onCreated)
                .onFailure { _error.value = userFriendlyFirestoreMessage(it) }
        }
    }

    fun observeMessages(conversationId: String) {
        viewModelScope.launch {
            messagingRepo.observeMessages(conversationId, currentUserId)
                .catch { e ->
                    if (e is CancellationException && !hasFsCause(e)) throw e
                    _error.value = userFriendlyFirestoreMessage(e)
                }
                .collect { _activeMessages.value = it }
        }
    }

    fun sendMessage(conversation: Conversation, text: String, replyToText: String = "", onSent: () -> Unit) {
        viewModelScope.launch {
            val senderName = myProfile.value?.displayName ?: "KINO User"
            messagingRepo.sendMessage(conversation, senderName, text, replyToText = replyToText)
                .onSuccess {
                    onSent()
                    conversation.memberUids.filter { it != currentUserId }.forEach { uid ->
                        messagingRepo.sendNotification(uid, senderName, "MESSAGE", "$senderName: ${text.take(80)}", conversation.id)
                    }
                }
                .onFailure { _error.value = userFriendlyFirestoreMessage(it) }
        }
    }

    fun react(conversationId: String, messageId: String, emoji: String) {
        viewModelScope.launch {
            messagingRepo.reactToMessage(conversationId, messageId, emoji)
        }
    }

    fun deleteMessage(conversationId: String, messageId: String) {
        viewModelScope.launch {
            messagingRepo.deleteMessage(conversationId, messageId)
        }
    }

    fun markRead(notifId: String) {
        viewModelScope.launch {
            messagingRepo.markNotificationRead(currentUserId, notifId)
        }
    }

    fun toggleFollowActor(actorId: String, actorName: String) {
        if (actorId.isBlank() || actorId == currentUserId) return
        viewModelScope.launch {
            val currentlyFollowing = actorId in followingIds.value
            val target = directory.value.firstOrNull { it.userId == actorId }
                ?: UserProfile(userId = actorId, displayName = actorName, username = actorName.lowercase().replace(" ", ""))
            kinoRepo.toggleFollow(target = target, currentlyFollowing = currentlyFollowing, actor = myProfile.value)
                .onFailure { _error.value = userFriendlyFirestoreMessage(it) }
        }
    }

    private fun hasFsCause(e: Throwable): Boolean =
        generateSequence(e) { it.cause }.any { it is FirebaseFirestoreException }
}
