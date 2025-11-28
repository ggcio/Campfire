package com.example.campfire2.data

/**
 * Data class representing a notification in the app
 * Stores information about various app events that users should be notified about
 */
data class Notification(
    val id: String = "",
    val userId: String = "", // ID of the user who should receive this notification
    val type: String = "", // Type of notification (group_created, message_received, etc.)
    val title: String = "",
    val message: String = "",
    val groupId: String? = null, // Optional: related group ID for navigation
    val fromUserId: String? = null, // Optional: ID of user who triggered the notification
    val fromUsername: String? = null, // Optional: username of user who triggered the notification
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    // Default constructor for Firestore
    constructor() : this("", "", "", "", "", null, null, null, false, 0L)

    /**
     * Convert notification to map for Firestore storage
     */
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "id" to id,
            "userId" to userId,
            "type" to type,
            "title" to title,
            "message" to message,
            "groupId" to groupId,
            "fromUserId" to fromUserId,
            "fromUsername" to fromUsername,
            "isRead" to isRead,
            "createdAt" to createdAt
        )
    }

    /**
     * Get formatted time string for display
     */
    fun getFormattedTime(): String {
        val now = System.currentTimeMillis()
        val diff = now - createdAt

        return when {
            diff < 60_000 -> "Just now"
            diff < 3600_000 -> "${diff / 60_000}m ago"
            diff < 86400_000 -> "${diff / 3600_000}h ago"
            diff < 604800_000 -> "${diff / 86400_000}d ago"
            else -> "1w+ ago"
        }
    }

    companion object {
        // Notification types
        const val TYPE_GROUP_CREATED = "group_created"
        const val TYPE_GROUP_DELETED = "group_deleted"
        const val TYPE_MESSAGE_RECEIVED = "message_received"
        const val TYPE_USER_JOINED = "user_joined"
        const val TYPE_USER_LEFT = "user_left"
        const val TYPE_RULE_TRIGGERED = "rule_triggered"
        const val TYPE_PROFILE_UPDATED = "profile_updated"
    }
}
