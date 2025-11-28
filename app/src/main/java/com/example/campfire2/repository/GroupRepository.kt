package com.example.campfire2.repository

import android.util.Log
import com.example.campfire2.data.Group
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

/**
 * Repository class for managing Group data in Firestore
 * Handles CRUD operations and destruction rule enforcement
 */
class GroupRepository {
    private val db = FirebaseFirestore.getInstance()
    private val groupsCollection = db.collection("groups")
    private val messageRepository = MessageRepository()
    
    companion object {
        private const val TAG = "GroupRepository"
    }

    /**
     * Create a new group in Firestore
     * @param group Group object to create
     * @return Result with group ID if successful, or exception if failed
     */
    suspend fun createGroup(group: Group): Result<String> {
        return try {
            val docRef = groupsCollection.add(group.toMap()).await()
            val groupWithId = group.copy(id = docRef.id)
            groupsCollection.document(docRef.id).set(groupWithId.toMap()).await()
            Log.d(TAG, "Group created successfully with ID: ${docRef.id}")
            Result.success(docRef.id)
        } catch (e: Exception) {
            Log.e(TAG, "Error creating group", e)
            Result.failure(e)
        }
    }

    /**
     * Get all groups from Firestore with real-time updates
     * @param callback Function to call with updated list of groups
     */
    fun getGroups(callback: (List<Group>) -> Unit) {
        groupsCollection.addSnapshotListener { snapshot, e ->
            if (e != null) {
                Log.w(TAG, "Listen failed.", e)
                callback(emptyList())
                return@addSnapshotListener
            }

            val groups = snapshot?.documents?.mapNotNull { doc ->
                try {
                    doc.toObject<Group>()?.copy(id = doc.id)
                } catch (ex: Exception) {
                    Log.e(TAG, "Error parsing group document: ${doc.id}", ex)
                    null
                }
            } ?: emptyList()
            
            Log.d(TAG, "Retrieved ${groups.size} groups")
            callback(groups)
        }
    }

    /**
     * Update an existing group in Firestore
     * @param group Updated group object
     * @return Result indicating success or failure
     */
    suspend fun updateGroup(group: Group): Result<Unit> {
        return try {
            groupsCollection.document(group.id).set(group.toMap()).await()
            Log.d(TAG, "Group updated successfully: ${group.id}")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error updating group", e)
            Result.failure(e)
        }
    }

    /**
     * Delete a group from Firestore
     * @param groupId ID of the group to delete
     * @return Result indicating success or failure
     */
    suspend fun deleteGroup(groupId: String): Result<Unit> {
        return try {
            groupsCollection.document(groupId).delete().await()
            Log.d(TAG, "Group deleted successfully: $groupId")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting group", e)
            Result.failure(e)
        }
    }

    /**
     * Check destruction rules for all groups and delete those that meet criteria
     * This function should be called periodically to enforce group destruction rules
     */
    suspend fun checkDestructionRules(): Result<List<String>> {
        return try {
            val currentTime = System.currentTimeMillis()
            val deletedGroupIds = mutableListOf<String>()
            
            val snapshot = groupsCollection.get().await()
            
            for (document in snapshot.documents) {
                val group = document.toObject<Group>()?.copy(id = document.id)
                if (group != null && shouldDeleteGroup(group, currentTime)) {
                    deleteGroup(group.id).onSuccess {
                        deletedGroupIds.add(group.id)
                        Log.d(TAG, "Group ${group.name} deleted due to destruction rule: ${group.destructionRuleType}")
                    }
                }
            }
            
            Result.success(deletedGroupIds)
        } catch (e: Exception) {
            Log.e(TAG, "Error checking destruction rules", e)
            Result.failure(e)
        }
    }

    /**
     * Determine if a group should be deleted based on its destruction rules
     * @param group Group to check
     * @param currentTime Current timestamp in milliseconds
     * @return true if group should be deleted, false otherwise
     */
    private suspend fun shouldDeleteGroup(group: Group, currentTime: Long): Boolean {
        return when (group.destructionRuleType) {
            "message_limit" -> {
                if (group.ruleValue <= 0) return false
                val messageCountResult = messageRepository.getMessageCount(group.id)
                val messageCount = messageCountResult.getOrNull() ?: 0
                messageCount >= group.ruleValue
            }
            "time_limit" -> {
                val timeLimit = TimeUnit.HOURS.toMillis(group.ruleValue.toLong())
                val groupAge = currentTime - group.createdAt
                groupAge > timeLimit
            }
            "inactivity" -> {
                val inactivityLimit = TimeUnit.DAYS.toMillis(group.ruleValue.toLong())
                val lastActivity = group.lastMessageAt ?: group.createdAt
                val timeSinceLastActivity = currentTime - lastActivity
                timeSinceLastActivity > inactivityLimit
            }
            else -> {
                Log.w(TAG, "Unknown destruction rule type: ${group.destructionRuleType}")
                false
            }
        }
    }

    /**
     * Update the last message timestamp for a group
     * This should be called whenever a new message is added to the group
     * @param groupId ID of the group
     * @return Result indicating success or failure
     */
    suspend fun updateLastMessageTime(groupId: String): Result<Unit> {
        return try {
            groupsCollection.document(groupId)
                .update("lastMessageAt", System.currentTimeMillis())
                .await()
            Log.d(TAG, "Last message time updated for group: $groupId")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error updating last message time", e)
            Result.failure(e)
        }
    }
}
