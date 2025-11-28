package com.example.campfire2.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campfire2.data.Notification
import com.example.campfire2.repository.NotificationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for managing Notification-related UI state and business logic
 * Handles real notification data from Firestore
 */
class NotificationViewModel : ViewModel() {
    private val notificationRepository = NotificationRepository()

    // StateFlow for observing notifications list
    private val _notifications = MutableStateFlow<List<Notification>>(emptyList())
    val notifications: StateFlow<List<Notification>> = _notifications.asStateFlow()

    // StateFlow for loading state
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // StateFlow for error messages
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    /**
     * Fetch notifications for a specific user from Firestore
     * @param userId ID of the user to fetch notifications for
     */
    fun fetchNotifications(userId: String) {
        if (userId.isBlank()) return

        _isLoading.value = true
        notificationRepository.getNotificationsForUser(userId) { notificationsList ->
            _notifications.value = notificationsList
            _isLoading.value = false
        }
    }

    /**
     * Mark a specific notification as read
     * @param notificationId ID of the notification to mark as read
     */
    fun markAsRead(notificationId: String) {
        viewModelScope.launch {
            val result = notificationRepository.markNotificationAsRead(notificationId)
            result.onFailure { exception ->
                _errorMessage.value = "Failed to mark notification as read: ${exception.message}"
            }
        }
    }

    /**
     * Mark all notifications as read for the current user
     * @param userId ID of the user
     */
    fun markAllAsRead(userId: String) {
        viewModelScope.launch {
            val result = notificationRepository.markAllNotificationsAsRead(userId)
            result.onFailure { exception ->
                _errorMessage.value = "Failed to mark all notifications as read: ${exception.message}"
            }
        }
    }

    /**
     * Delete a notification
     * @param notificationId ID of the notification to delete
     */
    fun deleteNotification(notificationId: String) {
        viewModelScope.launch {
            val result = notificationRepository.deleteNotification(notificationId)
            result.onFailure { exception ->
                _errorMessage.value = "Failed to delete notification: ${exception.message}"
            }
        }
    }

    /**
     * Get unread notification count
     * @return Number of unread notifications
     */
    fun getUnreadCount(): Int {
        return _notifications.value.count { !it.isRead }
    }

    /**
     * Send a notification to a user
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
    ) {
        val result = notificationRepository.sendNotification(
            userId = userId,
            type = type,
            title = title,
            message = message,
            groupId = groupId,
            fromUserId = fromUserId,
            fromUsername = fromUsername
        )

        result.onFailure { exception ->
            _errorMessage.value = "Failed to send notification: ${exception.message}"
        }
    }

    /**
     * Clear error message
     */
    fun clearError() {
        _errorMessage.value = null
    }
}
