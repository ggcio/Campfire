package com.example.campfire2.data

/**
 * Data class representing a Self-Destruct Rule for groups
 * Contains rule information and criteria for automatic group deletion
 */
data class Rule(
    val id: String = "",
    val groupId: String = "",
    val type: String = "message_limit", // "message_limit", "time_limit", "inactivity"
    val value: Int = 0
) {
    /**
     * Default constructor required by Firestore
     */
    constructor() : this("", "", "message_limit", 0)

    /**
     * Convert Rule object to Map for Firestore storage
     * @return Map representation of the Rule
     */
    fun toMap(): Map<String, Any> {
        return mapOf(
            "id" to id,
            "groupId" to groupId,
            "type" to type,
            "value" to value
        )
    }

    /**
     * Get a human-readable description of the rule
     * @return String describing the rule
     */
    fun getRuleDescription(): String {
        return when (type) {
            "message_limit" -> "Auto-delete after $value messages"
            "time_limit" -> "Auto-delete after $value hours"
            "inactivity" -> "Auto-delete after $value days of inactivity"
            else -> "Unknown rule type"
        }
    }

    /**
     * Get the rule type display name
     * @return Human-readable rule type name
     */
    fun getTypeDisplayName(): String {
        return when (type) {
            "message_limit" -> "Message Limit"
            "time_limit" -> "Time Limit"
            "inactivity" -> "Inactivity"
            else -> "Unknown"
        }
    }

    /**
     * Get the unit for the rule value
     * @return Unit string for the value
     */
    fun getValueUnit(): String {
        return when (type) {
            "message_limit" -> "messages"
            "time_limit" -> "hours"
            "inactivity" -> "days"
            else -> "units"
        }
    }
}
