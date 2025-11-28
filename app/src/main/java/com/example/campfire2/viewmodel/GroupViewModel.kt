package com.example.campfire2.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campfire2.data.Group
import com.example.campfire2.repository.GroupRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for managing Group-related UI state and business logic
 * Coordinates between UI and GroupRepository
 */
class GroupViewModel : ViewModel() {
    private val groupRepository = GroupRepository()

    // StateFlow for observing groups list
    private val _groups = MutableStateFlow<List<Group>>(emptyList())
    val groups: StateFlow<List<Group>> = _groups.asStateFlow()

    // StateFlow for loading state
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // StateFlow for error messages
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // StateFlow for operation success messages
    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    init {
        // Fetch groups when ViewModel is created
        fetchGroups()
        // Check destruction rules periodically
        checkDestructionRules()
    }

    /**
     * Add a new group to Firestore (simplified - no rules during creation)
     * @param name Group name
     */
    fun addGroup(name: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val group = Group(
                name = name.trim(),
                destructionRuleType = "", // Default rule
                ruleValue = 0, // Default value
                createdAt = System.currentTimeMillis()
            )

            val result = groupRepository.createGroup(group)
            result.onSuccess {
                _successMessage.value = "Group '${group.name}' created successfully"
                // Fetch updated groups list
                fetchGroups()
            }.onFailure { exception ->
                _errorMessage.value = "Failed to create group: ${exception.message}"
            }

            _isLoading.value = false
        }
    }

    /**
     * Fetch all groups from Firestore
     * Sets up real-time listener for groups collection
     */
    fun fetchGroups() {
        groupRepository.getGroups { groupsList ->
            _groups.value = groupsList.sortedByDescending { it.createdAt }
        }
    }

    /**
     * Update an existing group in Firestore
     * @param group Updated group object
     */
    fun updateGroup(group: Group) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val result = groupRepository.updateGroup(group)
            result.onSuccess {
                _successMessage.value = "Group '${group.name}' updated successfully"
            }.onFailure { exception ->
                _errorMessage.value = "Failed to update group: ${exception.message}"
            }

            _isLoading.value = false
        }
    }

    /**
     * Delete a group from Firestore
     * @param groupId ID of the group to delete
     * @param groupName Name of the group (for success message)
     */
    fun deleteGroup(groupId: String, groupName: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val result = groupRepository.deleteGroup(groupId)
            result.onSuccess {
                _successMessage.value = "Group '$groupName' deleted successfully"
            }.onFailure { exception ->
                _errorMessage.value = "Failed to delete group: ${exception.message}"
            }

            _isLoading.value = false
        }
    }

    /**
     * Check and enforce destruction rules for all groups
     * This will automatically delete groups that meet their destruction criteria
     */
    fun checkDestructionRules() {
        viewModelScope.launch {
            val result = groupRepository.checkDestructionRules()
            result.onSuccess { deletedGroupIds ->
                if (deletedGroupIds.isNotEmpty()) {
                    _successMessage.value = "${deletedGroupIds.size} group(s) automatically deleted due to destruction rules"
                }
            }.onFailure { exception ->
                _errorMessage.value = "Error checking destruction rules: ${exception.message}"
            }
        }
    }

    /**
     * Update the last message timestamp for a group
     * Should be called when a new message is added to the group
     * @param groupId ID of the group
     */
    fun updateLastMessageTime(groupId: String) {
        viewModelScope.launch {
            groupRepository.updateLastMessageTime(groupId)
        }
    }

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
     * Validate group input before creating/updating
     * @param name Group name
     * @param ruleValue Rule value
     * @return Error message if validation fails, null if valid
     */
    fun validateGroupInput(name: String, ruleValue: String): String? {
        return when {
            name.isBlank() -> "Group name cannot be empty"
            name.length < 3 -> "Group name must be at least 3 characters"
            name.length > 50 -> "Group name cannot exceed 50 characters"
            ruleValue.isBlank() -> "Rule value cannot be empty"
            ruleValue.toIntOrNull() == null -> "Rule value must be a valid number"
            ruleValue.toInt() <= 0 -> "Rule value must be greater than 0"
            ruleValue.toInt() > 1000 -> "Rule value cannot exceed 1000"
            else -> null
        }
    }

    /**
     * Get available destruction rule types
     * @return List of rule types with their descriptions
     */
    fun getDestructionRuleTypes(): List<Pair<String, String>> {
        return listOf(
            "message_limit" to "Delete after X messages",
            "time_limit" to "Delete after X hours",
            "inactivity" to "Delete after X days of inactivity"
        )
    }
}
