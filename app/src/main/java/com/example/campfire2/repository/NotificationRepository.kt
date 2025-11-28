package com.example.campfire2.repository

import com.example.campfire2.data.Notification
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

/**
 * Repository for managing notification data in Firestore
 * Handles CRUD operations for user notifications
 */
class NotificationRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val notificationsCollection = firestore.collection("notifications")

    /**
     * Get all notifications for a specific user
     * @param userId ID of the user
     * @param callback Callback function to handle the list of notifications
     */
    fun getNotificationsForUser(userId: String, callback: (List<Notification>) -> Unit) {
        notificationsCollection
            .whereEqualTo("userId", userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    callback(emptyList())
                    return@addSnapshotListener
                }

                val notifications = snapshot?.documents?.mapNotNull { document ->
                    try {
                        document.toObject(Notification::class.java)
                    } catch (e: Exception) {
                        null
                    }
                } ?: emptyList()

                callback(notifications)
            }
    }

    /**
     * Mark a notification as read
     * @param notificationId ID of the notification to mark as read
     * @return Result indicating success or failure
     */
    suspend fun markNotificationAsRead(notificationId: String): Result<Unit> {
        return try {
            notificationsCollection.document(notificationId)
                .update("isRead", true)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Mark all notifications as read for a user
     * @param userId ID of the user
     * @return Result indicating success or failure
     */
    suspend fun markAllNotificationsAsRead(userId: String): Result<Unit> {
        return try {
            val batch = firestore.batch()
            val notifications = notificationsCollection
                .whereEqualTo("userId", userId)
                .whereEqualTo("isRead", false)
                .get()
                .await()

            notifications.documents.forEach { document ->
                batch.update(document.reference, "isRead", true)
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Delete a notification
     * @param notificationId ID of the notification to delete
     * @return Result indicating success or failure
     */
    suspend fun deleteNotification(notificationId: String): Result<Unit> {
        return try {
            notificationsCollection.document(notificationId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Helper function to create and send a notification
     * @param userId User to notify
     * @param type Type of notification
     * @param title Notification title
     * @param message Notification message
     * @param groupId Optional group ID for navigation
     * @param fromUserId Optional ID of user who triggered the notification
     * @param fromUsername Optional username of user who triggered the notification
     */
    suspend fun sendNotification(
        userId: String,
        type: String,
        title: String,
        message: String,
        groupId: String? = null,
        fromUserId: String? = null,
        fromUsername: String? = null
    ): Result<String> {
        return try {
            val documentRef = notificationsCollection.document()
            val notification = Notification(
                id = documentRef.id,
                userId = userId,
                type = type,
                title = title,
                message = message,
                groupId = groupId,
                fromUserId = fromUserId,
                fromUsername = fromUsername,
                isRead = false,
                createdAt = System.currentTimeMillis()
            )

            documentRef.set(notification.toMap()).await()
            Result.success(documentRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
