package com.example.campfire2.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campfire2.data.Message
import com.example.campfire2.repository.MessageRepository
import com.example.campfire2.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for managing Message-related UI state and business logic
 * Coordinates between UI and MessageRepository
 */
class MessageViewModel : ViewModel() {
    private val messageRepository = MessageRepository()
    private val userRepository = UserRepository()

    // StateFlow for observing messages list
    private val _messages = MutableStateFlow<List<Message>>(emptyList())
    val messages: StateFlow<List<Message>> = _messages.asStateFlow()

    // StateFlow for loading state
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // StateFlow for error messages
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // StateFlow for operation success messages
    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    // Cache for usernames to avoid repeated Firestore calls
    private val _usernames = MutableStateFlow<Map<String, String>>(emptyMap())
    val usernames: StateFlow<Map<String, String>> = _usernames.asStateFlow()

    // Current group ID being viewed
    private var currentGroupId: String = ""

    /**
     * Send a new message to the current group
     * @param content Message content to send
     * @param senderId ID of the user sending the message
     */
    fun sendMessage(content: String, senderId: String) {
        if (currentGroupId.isEmpty()) {
            _errorMessage.value = "No group selected"
            return
        }

        if (content.isBlank()) {
            _errorMessage.value = "Message cannot be empty"
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val message = Message(
                groupId = currentGroupId,
                senderId = senderId,
                content = content.trim(),
                createdAt = System.currentTimeMillis()
            )

            val result = messageRepository.sendMessage(message)
            result.onFailure { exception ->
                _errorMessage.value = "Failed to send message: ${exception.message}"
            }

            _isLoading.value = false
        }
    }

    /**
     * Fetch messages for a specific group
     * Sets up real-time listener for messages collection
     * @param groupId ID of the group to fetch messages from
     */
    fun fetchMessages(groupId: String) {
        currentGroupId = groupId
        messageRepository.getMessages(groupId) { messagesList ->
            _messages.value = messagesList
        }
    }

    fun orderAscendingMessages(messages: List<Message>) {
        _messages.value = messages.sortedBy { it.createdAt }
    }

    /**
     * Update an existing message
     * @param message Updated message object
     */
    fun updateMessage(message: Message) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val result = messageRepository.updateMessage(message)
            result.onSuccess {
                _successMessage.value = "Message updated successfully"
            }.onFailure { exception ->
                _errorMessage.value = "Failed to update message: ${exception.message}"
            }

            _isLoading.value = false
        }
    }

    /**
     * Delete a message
     * @param messageId ID of the message to delete
     * @param groupId ID of the group containing the message
     */
    fun deleteMessage(messageId: String, groupId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val result = messageRepository.deleteMessage(messageId, groupId)
            result.onSuccess {
                _successMessage.value = "Message deleted successfully"
            }.onFailure { exception ->
                _errorMessage.value = "Failed to delete message: ${exception.message}"
            }

            _isLoading.value = false
        }
    }

    /**
     * Get the current group ID
     * @return Current group ID being viewed
     */
    fun getCurrentGroupId(): String = currentGroupId

    /**
     * Clear error message
     */
    fun clearError() {
        _errorMessage.value = null
    }

    /**
     * Clear success message
     */
    fun clearSuccess() {
        _successMessage.value = null
    }

    /**
     * Validate message content before sending
     * @param content Message content to validate
     * @return Error message if validation fails, null if valid
     */
    fun validateMessageContent(content: String): String? {
        return when {
            content.isBlank() -> "Message cannot be empty"
            content.length > 1000 -> "Message cannot exceed 1000 characters"
            else -> null
        }
    }

    /**
     * Check if a user can edit a specific message
     * @param message The message to check
     * @param userId The user ID to check permissions for
     * @return True if the user can edit the message
     */
    fun canEditMessage(message: Message, userId: String): Boolean {
        return message.senderId == userId
    }

    /**
     * Check if a user can delete a specific message
     * @param message The message to check
     * @param userId The user ID to check permissions for
     * @return True if the user can delete the message
     */
    fun canDeleteMessage(message: Message, userId: String): Boolean {
        return message.senderId == userId
    }

    /**
     * Get message count for the current group
     * Used for debugging and analytics
     */
    fun getMessageCount(): Int {
        return _messages.value.size
    }

    /**
     * Fetch and cache usernames for a list of user IDs
     * @param userIds List of user IDs to fetch usernames for
     */
    fun fetchAndCacheUsernames(userIds: List<String>) {
        viewModelScope.launch {
            val usernamesMap = userRepository.getUsernamesByIds(userIds)
            _usernames.value = _usernames.value + usernamesMap
        }
    }
}
