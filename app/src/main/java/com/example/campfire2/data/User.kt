package com.example.campfire2.data

data class User(
    val id: String = "",
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    // Default constructor for Firestore
    constructor() : this("", "", "", "", 0L)

    // Convert to map for Firestore
    fun toMap(): Map<String, Any> {
        return mapOf(
            "id" to id,
            "username" to username,
            "email" to email,
            "password" to password,
            "createdAt" to createdAt
        )
    }
}
