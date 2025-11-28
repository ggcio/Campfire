package com.example.campfire2.repository

import android.util.Log
import com.example.campfire2.data.User
import com.example.campfire2.utils.PasswordUtils
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.tasks.await

class UserRepository {
    private val db = FirebaseFirestore.getInstance()
    private val usersCollection = db.collection("users")

    suspend fun registerUser(user: User): Result<String> {
        return try {
            // Hash the password before storing
            val hashedPassword = PasswordUtils.hashPassword(user.password)
            val secureUser = user.copy(password = hashedPassword)

            val docRef = usersCollection.add(secureUser.toMap()).await()
            val userWithId = secureUser.copy(id = docRef.id)
            usersCollection.document(docRef.id).set(userWithId.toMap()).await()
            Log.d("UserRepository", "User registered with hashed password")
            Result.success(docRef.id)
        } catch (e: Exception) {
            Log.e("UserRepository", "Error registering user", e)
            Result.failure(e)
        }
    }

    fun getUsers(callback: (List<User>) -> Unit) {
        usersCollection.addSnapshotListener { snapshot, e ->
            if (e != null) {
                Log.w("UserRepository", "Listen failed.", e)
                callback(emptyList())
                return@addSnapshotListener
            }

            val users = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject<User>()?.copy(id = doc.id)
            } ?: emptyList()
            
            callback(users)
        }
    }

    suspend fun updateUser(user: User): Result<Unit> {
        return try {
            // Get the current user from database to compare passwords
            val currentUserResult = getUserById(user.id)
            val currentUser = currentUserResult.getOrNull()

            val updatedUser = if (currentUser != null && user.password != currentUser.password) {
                // Password has been changed - hash the new password
                // Check if it's already hashed (contains salt:hash format)
                if (user.password.contains(":") && user.password.split(":").size == 2) {
                    // Already hashed, use as is
                    user
                } else {
                    // Plain text password, needs hashing
                    user.copy(password = PasswordUtils.hashPassword(user.password))
                }
            } else {
                // Password unchanged or user not found, use existing user data
                user
            }

            usersCollection.document(updatedUser.id).set(updatedUser.toMap()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("UserRepository", "Error updating user", e)
            Result.failure(e)
        }
    }

    suspend fun deleteUser(userId: String): Result<Unit> {
        return try {
            usersCollection.document(userId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("UserRepository", "Error deleting user", e)
            Result.failure(e)
        }
    }

    suspend fun getUserById(userId: String): Result<User?> {
        return try {
            val document = usersCollection.document(userId).get().await()
            val user = document.toObject<User>()?.copy(id = document.id)
            Result.success(user)
        } catch (e: Exception) {
            Log.e("UserRepository", "Error getting user by ID", e)
            Result.failure(e)
        }
    }

    suspend fun getUsernamesByIds(userIds: List<String>): Map<String, String> {
        val usernamesMap = mutableMapOf<String, String>()
        try {
            for (userId in userIds) {
                val result = getUserById(userId)
                result.getOrNull()?.let { user ->
                    usernamesMap[userId] = user.username.ifEmpty { "Unknown User" }
                }
            }
        } catch (e: Exception) {
            Log.e("UserRepository", "Error fetching usernames", e)
        }
        return usernamesMap
    }

    suspend fun loginUser(email: String, password: String): Result<User?> {
        return try {
            // First, get user by email only
            val querySnapshot = usersCollection
                .whereEqualTo("email", email)
                .get()
                .await()

            val userDocument = querySnapshot.documents.firstOrNull()
            if (userDocument == null) {
                Log.d("UserRepository", "No user found with email: $email")
                return Result.success(null)
            }

            val user = userDocument.toObject<User>()?.copy(id = userDocument.id)
            if (user == null) {
                Log.e("UserRepository", "Error parsing user document")
                return Result.success(null)
            }

            // Verify the password using secure comparison
            val isPasswordValid = PasswordUtils.verifyPassword(password, user.password)

            if (isPasswordValid) {
                Log.d("UserRepository", "Login successful for user: ${user.email}")
                // Return user without password for security
                Result.success(user.copy(password = ""))
            } else {
                Log.d("UserRepository", "Invalid password for user: $email")
                Result.success(null)
            }

        } catch (e: Exception) {
            Log.e("UserRepository", "Error during login", e)
            Result.failure(e)
        }
    }
}