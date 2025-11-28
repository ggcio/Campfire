package com.example.campfire2.repository

import android.util.Log
import com.example.campfire2.data.Message
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.tasks.await

/**
 * Repository class for managing Message data in Firestore
 * Handles CRUD operations for messages within groups
 */
class MessageRepository {
    private val db = FirebaseFirestore.getInstance()

    companion object {
        private const val TAG = "MessageRepository"
        private const val GROUPS_COLLECTION = "groups"
        private const val MESSAGES_COLLECTION = "messages"
    }

    /**
     * Send a new message to a group
     * @param message Message object to send
     * @return Result with message ID if successful, or exception if failed
     */
    suspend fun sendMessage(message: Message): Result<String> {
        return try {
            val messagesRef = db.collection(GROUPS_COLLECTION)
                .document(message.groupId)
                .collection(MESSAGES_COLLECTION)

            val docRef = messagesRef.add(message).await()
            val messageWithId = message.copy(id = docRef.id)
            messagesRef.document(docRef.id).set(messageWithId).await()

            // Update group's last message timestamp
            updateGroupLastMessageTime(message.groupId)

            Log.d(TAG, "Message sent successfully with ID: ${docRef.id}")
            Result.success(docRef.id)
        } catch (e: Exception) {
            Log.e(TAG, "Error sending message", e)
            Result.failure(e)
        }
    }

    /**
     * Get all messages for a specific group with real-time updates
     * @param groupId ID of the group to fetch messages from
     * @param callback Function to call with updated list of messages
     */
    fun getMessages(groupId: String, callback: (List<Message>) -> Unit) {
        val messagesRef = db.collection(GROUPS_COLLECTION)
            .document(groupId)
            .collection(MESSAGES_COLLECTION)
            .orderBy("createdAt", Query.Direction.ASCENDING)

        messagesRef.addSnapshotListener { snapshot, e ->
            if (e != null) {
                Log.w(TAG, "Listen failed for group: $groupId", e)
                callback(emptyList())
                return@addSnapshotListener
            }

            val messages = snapshot?.documents?.mapNotNull { doc ->
                try {
                    doc.toObject<Message>()?.copy(id = doc.id)
                } catch (ex: Exception) {
                    Log.e(TAG, "Error parsing message document: ${doc.id}", ex)
                    null
                }
            } ?: emptyList()

            Log.d(TAG, "Retrieved ${messages.size} messages for group: $groupId")
            callback(messages)
        }
    }

    /**
     * Update an existing message
     * @param message Updated message object
     * @return Result indicating success or failure
     */
    suspend fun updateMessage(message: Message): Result<Unit> {
        return try {
            db.collection(GROUPS_COLLECTION)
                .document(message.groupId)
                .collection(MESSAGES_COLLECTION)
                .document(message.id)
                .set(message)
                .await()

            Log.d(TAG, "Message updated successfully: ${message.id}")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error updating message", e)
            Result.failure(e)
        }
    }

    /**
     * Delete a message from a group
     * @param messageId ID of the message to delete
     * @param groupId ID of the group containing the message
     * @return Result indicating success or failure
     */
    suspend fun deleteMessage(messageId: String, groupId: String): Result<Unit> {
        return try {
            db.collection(GROUPS_COLLECTION)
                .document(groupId)
                .collection(MESSAGES_COLLECTION)
                .document(messageId)
                .delete()
                .await()

            Log.d(TAG, "Message deleted successfully: $messageId")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting message", e)
            Result.failure(e)
        }
    }

    /**
     * Get the total number of messages in a group
     * Used for checking message limits in group destruction rules
     * @param groupId ID of the group
     * @return Result with message count
     */
    suspend fun getMessageCount(groupId: String): Result<Int> {
        return try {
            val snapshot = db.collection(GROUPS_COLLECTION)
                .document(groupId)
                .collection(MESSAGES_COLLECTION)
                .get()
                .await()

            Result.success(snapshot.size())
        } catch (e: Exception) {
            Log.e(TAG, "Error getting message count", e)
            Result.failure(e)
        }
    }

    /**
     * Update the last message timestamp for a group
     * This is used for group inactivity tracking
     * @param groupId ID of the group
     */
    private suspend fun updateGroupLastMessageTime(groupId: String) {
        try {
            db.collection(GROUPS_COLLECTION)
                .document(groupId)
                .update("lastMessageAt", System.currentTimeMillis())
                .await()
        } catch (e: Exception) {
            Log.e(TAG, "Error updating group last message time", e)
        }
    }

    /**
     * Delete all messages in a group
     * Used when a group is deleted
     * @param groupId ID of the group
     * @return Result indicating success or failure
     */
    suspend fun deleteAllMessages(groupId: String): Result<Unit> {
        return try {
            val messagesRef = db.collection(GROUPS_COLLECTION)
                .document(groupId)
                .collection(MESSAGES_COLLECTION)

            val snapshot = messagesRef.get().await()

            // Delete messages in batches
            val batch = db.batch()
            snapshot.documents.forEach { doc ->
                batch.delete(doc.reference)
            }
            batch.commit().await()

            Log.d(TAG, "All messages deleted for group: $groupId")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting all messages for group: $groupId", e)
            Result.failure(e)
        }
    }
}
