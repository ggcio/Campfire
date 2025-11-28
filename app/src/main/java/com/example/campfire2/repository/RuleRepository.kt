package com.example.campfire2.repository

import android.util.Log
import com.example.campfire2.data.Rule
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.tasks.await

/**
 * Repository class for managing Rule data in Firestore
 * Handles CRUD operations for self-destruct rules within groups
 */
class RuleRepository {
    private val db = FirebaseFirestore.getInstance()

    companion object {
        private const val TAG = "RuleRepository"
        private const val GROUPS_COLLECTION = "groups"
        private const val RULES_COLLECTION = "rules"
    }

    /**
     * Add a new rule to a group
     * @param rule Rule object to add
     * @return Result with rule ID if successful, or exception if failed
     */
    suspend fun addRule(rule: Rule): Result<String> {
        return try {
            val rulesRef = db.collection(GROUPS_COLLECTION)
                .document(rule.groupId)
                .collection(RULES_COLLECTION)

            val docRef = rulesRef.add(rule.toMap()).await()
            val ruleWithId = rule.copy(id = docRef.id)
            rulesRef.document(docRef.id).set(ruleWithId.toMap()).await()

            // Update group document to include rule reference
            updateGroupWithRule(rule)

            Log.d(TAG, "Rule added successfully with ID: ${docRef.id}")
            Result.success(docRef.id)
        } catch (e: Exception) {
            Log.e(TAG, "Error adding rule", e)
            Result.failure(e)
        }
    }

    /**
     * Get all rules for a specific group with real-time updates
     * @param groupId ID of the group to fetch rules from
     * @param callback Function to call with updated list of rules
     */
    fun getRules(groupId: String, callback: (List<Rule>) -> Unit) {
        val rulesRef = db.collection(GROUPS_COLLECTION)
            .document(groupId)
            .collection(RULES_COLLECTION)

        rulesRef.addSnapshotListener { snapshot, e ->
            if (e != null) {
                Log.w(TAG, "Listen failed for group rules: $groupId", e)
                callback(emptyList())
                return@addSnapshotListener
            }

            val rules = snapshot?.documents?.mapNotNull { doc ->
                try {
                    doc.toObject<Rule>()?.copy(id = doc.id)
                } catch (ex: Exception) {
                    Log.e(TAG, "Error parsing rule document: ${doc.id}", ex)
                    null
                }
            } ?: emptyList()

            Log.d(TAG, "Retrieved ${rules.size} rules for group: $groupId")
            callback(rules)
        }
    }

    /**
     * Update an existing rule
     * @param rule Updated rule object
     * @return Result indicating success or failure
     */
    suspend fun updateRule(rule: Rule): Result<Unit> {
        return try {
            db.collection(GROUPS_COLLECTION)
                .document(rule.groupId)
                .collection(RULES_COLLECTION)
                .document(rule.id)
                .set(rule.toMap())
                .await()

            updateGroupWithRule(rule)

            Log.d(TAG, "Rule updated successfully: ${rule.id}")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error updating rule", e)
            Result.failure(e)
        }
    }

    /**
     * Delete a rule from a group
     * @param ruleId ID of the rule to delete
     * @param groupId ID of the group containing the rule
     * @return Result indicating success or failure
     */
    suspend fun deleteRule(ruleId: String, groupId: String): Result<Unit> {
        return try {
            db.collection(GROUPS_COLLECTION)
                .document(groupId)
                .collection(RULES_COLLECTION)
                .document(ruleId)
                .delete()
                .await()

            // Update group document to remove rule reference
            clearGroupRule(groupId)

            Log.d(TAG, "Rule deleted successfully: $ruleId")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting rule", e)
            Result.failure(e)
        }
    }

    /**
     * Get all rules for a group (synchronous version for checking)
     * @param groupId ID of the group
     * @return Result with list of rules
     */
    suspend fun getRulesSync(groupId: String): Result<List<Rule>> {
        return try {
            val snapshot = db.collection(GROUPS_COLLECTION)
                .document(groupId)
                .collection(RULES_COLLECTION)
                .get()
                .await()

            val rules = snapshot.documents.mapNotNull { doc ->
                try {
                    doc.toObject<Rule>()?.copy(id = doc.id)
                } catch (ex: Exception) {
                    Log.e(TAG, "Error parsing rule document: ${doc.id}", ex)
                    null
                }
            }

            Result.success(rules)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting rules sync", e)
            Result.failure(e)
        }
    }

    /**
     * Delete all rules for a group
     * Used when a group is deleted
     * @param groupId ID of the group
     * @return Result indicating success or failure
     */
    suspend fun deleteAllRules(groupId: String): Result<Unit> {
        return try {
            val rulesRef = db.collection(GROUPS_COLLECTION)
                .document(groupId)
                .collection(RULES_COLLECTION)

            val snapshot = rulesRef.get().await()

            // Delete rules in batches
            val batch = db.batch()
            snapshot.documents.forEach { doc ->
                batch.delete(doc.reference)
            }
            batch.commit().await()

            Log.d(TAG, "All rules deleted for group: $groupId")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting all rules for group: $groupId", e)
            Result.failure(e)
        }
    }

    /**
     * Update the group document with the new rule.
     * @param rule The rule that was just added/updated.
     */
    private suspend fun updateGroupWithRule(rule: Rule) {
        try {
            db.collection(GROUPS_COLLECTION)
                .document(rule.groupId)
                .update(
                    "destructionRuleType", rule.type,
                    "ruleValue", rule.value
                )
                .await()
        } catch (e: Exception) {
            Log.e(TAG, "Error updating group with rule", e)
        }
    }

    /**
     * Clear the rule from the group document.
     * @param groupId The ID of the group to update.
     */
    private suspend fun clearGroupRule(groupId: String) {
        try {
            db.collection(GROUPS_COLLECTION)
                .document(groupId)
                .update(
                    "destructionRuleType", "",
                    "ruleValue", 0
                )
                .await()
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing group rule", e)
        }
    }


    /**
     * Get available rule types with their descriptions
     * @return List of rule types with descriptions
     */
    fun getAvailableRuleTypes(): List<Pair<String, String>> {
        return listOf(
            "message_limit" to "Delete after X messages",
            "time_limit" to "Delete after X hours",
            "inactivity" to "Delete after X days of inactivity"
        )
    }
}
