package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.KinoNotification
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

class MessagingRepository(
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
            ?: throw IllegalStateException("User must be signed in with Google before messaging.")

    // Aligned with firestore.rules: request.auth.uid in resource.data.memberUids
    fun observeConversations(userId: String): Flow<List<Conversation>> =
        db.collection("conversations")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "conversations")
                throw error
            }

    fun observeMessages(conversationId: String, userId: String): Flow<List<ChatMessage>> =
        db.collection("conversations").document(conversationId).collection("messages")
            .whereArrayContains("memberUids", userId)
            .limit(100)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "conversations/$conversationId/messages")
                throw error
            }

    suspend fun createConversation(
        targetUids: List<String>,
        title: String,
        isGroup: Boolean,
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val members = (listOf(uid) + targetUids).distinct().take(20)
        if (members.size < 2) {
            return Result.failure(IllegalArgumentException("Choose at least one other KINO user."))
        }
        val ref = db.collection("conversations").document()
        return try {
            ref.set(
                mapOf(
                    "memberUids" to members,
                    "title" to title.trim().ifBlank { "Direct Message" }.take(80),
                    "groupChat" to isGroup,
                    "lastMessage" to "Started a conversation",
                    "lastSenderId" to uid,
                    "requestPending" to false,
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

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        text: String,
        messageType: String = "TEXT",
        sharedPostId: String = "",
        replyToText: String = "",
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val clean = text.trim()
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Message cannot be empty."))
        val convRef = db.collection("conversations").document(conversation.id)
        val msgRef = convRef.collection("messages").document()
        return try {
            msgRef.set(
                mapOf(
                    "memberUids" to conversation.memberUids,
                    "senderId" to uid,
                    "senderName" to senderName.ifBlank { "KINO User" }.take(60),
                    "text" to clean.take(1000),
                    "messageType" to messageType,
                    "sharedPostId" to sharedPostId.take(128),
                    "replyToText" to replyToText.take(200),
                    "reactionEmoji" to "",
                    "deletedText" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            runCatching {
                convRef.update(
                    mapOf(
                        "lastMessage" to clean.take(500),
                        "lastSenderId" to uid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun reactToMessage(conversationId: String, messageId: String, emoji: String): Result<Unit> {
        val ref = db.collection("conversations").document(conversationId).collection("messages").document(messageId)
        return try {
            ref.update(mapOf("reactionEmoji" to emoji.take(16))).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(conversationId: String, messageId: String): Result<Unit> {
        val ref = db.collection("conversations").document(conversationId).collection("messages").document(messageId)
        return try {
            ref.update(mapOf("text" to "", "deletedText" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    fun observeNotifications(userId: String): Flow<List<KinoNotification>> =
        db.collection("users").document(userId).collection("notifications")
            .limit(60)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(KinoNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamError(error, OperationType.LIST, "users/$userId/notifications")
                throw error
            }

    suspend fun sendNotification(
        recipientUid: String,
        actorName: String,
        type: String,
        message: String,
        targetId: String = "",
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        if (recipientUid.isBlank() || recipientUid == uid) return Result.success(Unit)
        val ref = db.collection("users").document(recipientUid).collection("notifications").document()
        return try {
            ref.set(
                mapOf(
                    "actorId" to uid,
                    "actorName" to actorName.ifBlank { "Someone" }.take(60),
                    "type" to type,
                    "message" to message.take(240),
                    "targetId" to targetId.take(128),
                    "read" to false,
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

    suspend fun markNotificationRead(userId: String, notifId: String): Result<Unit> {
        val ref = db.collection("users").document(userId).collection("notifications").document(notifId)
        return try {
            ref.update(mapOf("read" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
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
