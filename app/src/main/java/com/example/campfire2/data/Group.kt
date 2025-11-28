package com.example.campfire2.data

/**
 * Data class representing a Group in the Campfire app
 * Contains group information and destruction rules
 */
data class Group(
    val id: String = "",
    val name: String = "",
    val destructionRuleType: String = "", // "message_limit", "time_limit", "inactivity"
    val ruleValue: Int = 0, // e.g. 50 messages, 24 hours, 7 days inactivity
    val createdAt: Long = System.currentTimeMillis(),
    val lastMessageAt: Long? = null // Optional timestamp for last message
) {
    /**
     * Default constructor required by Firestore
     */
    constructor() : this("", "", "", 0, 0L, null)

    /**
     * Convert Group object to Map for Firestore storage
     * @return Map representation of the Group
     */
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "id" to id,
            "name" to name,
            "destructionRuleType" to destructionRuleType,
            "ruleValue" to ruleValue,
            "createdAt" to createdAt,
            "lastMessageAt" to lastMessageAt
        )
    }

    /**
     * Get a human-readable description of the destruction rule
     * @return String describing the rule
     */
    fun getRuleDescription(): String {
        if (destructionRuleType.isBlank() || ruleValue <= 0) {
            return "No self-destruct rule set"
        }
        return when (destructionRuleType) {
            "message_limit" -> "Deletes after $ruleValue messages"
            "time_limit" -> "Deletes after $ruleValue hours"
            "inactivity" -> "Deletes after $ruleValue days of inactivity"
            else -> "Unknown rule"
        }
    }
}
