package com.example.campfire2.data

/**
 * Data class representing a Message in the chat app
 * Contains message content and metadata
 */
data class Message(
    val id: String = "",
    val groupId: String = "",
    val senderId: String = "",
    val content: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    /**
     * Default constructor required by Firestore
     */
    constructor() : this("", "", "", "", 0L)

    /**
     * Convert Message object to Map for Firestore storage
     * @return Map representation of the Message
     */
    fun toMap(): Map<String, Any> {
        return mapOf(
            "id" to id,
            "groupId" to groupId,
            "senderId" to senderId,
            "content" to content,
            "createdAt" to createdAt
        )
    }

    /**
     * Check if this message was sent by the current user
     * @param currentUserId ID of the current user
     * @return true if current user is the sender
     */
    fun isSentByCurrentUser(currentUserId: String): Boolean {
        return senderId == currentUserId
    }

    /**
     * Get formatted time for display
     * @return formatted time string
     */
    fun getFormattedTime(): String {
        val sdf = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
        return sdf.format(java.util.Date(createdAt))
    }
}
