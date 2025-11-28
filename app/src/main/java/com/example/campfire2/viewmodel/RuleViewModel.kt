package com.example.campfire2.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campfire2.data.Rule
import com.example.campfire2.repository.RuleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for managing Rule-related UI state and business logic
 * Coordinates between UI and RuleRepository
 */
class RuleViewModel : ViewModel() {
    private val ruleRepository = RuleRepository()

    // StateFlow for observing rules list
    private val _rules = MutableStateFlow<List<Rule>>(emptyList())
    val rules: StateFlow<List<Rule>> = _rules.asStateFlow()

    // StateFlow for loading state
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // StateFlow for error messages
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // StateFlow for operation success messages
    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    // Current group ID being viewed
    private var currentGroupId: String = ""

    /**
     * Add a new rule to the current group
     * @param type Rule type (message_limit, time_limit, inactivity)
     * @param value Rule value
     */
    fun addRule(type: String, value: Int) {
        if (currentGroupId.isEmpty()) {
            _errorMessage.value = "No group selected"
            return
        }

        if (_rules.value.any { it.type == type }) {
            _errorMessage.value = "A rule of this type already exists for this group."
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val rule = Rule(
                groupId = currentGroupId,
                type = type,
                value = value
            )

            val result = ruleRepository.addRule(rule)
            result.onSuccess {
                _successMessage.value = "Rule added successfully"
            }.onFailure { exception ->
                _errorMessage.value = "Failed to add rule: ${exception.message}"
            }

            _isLoading.value = false
        }
    }

    /**
     * Fetch rules for a specific group
     * Sets up real-time listener for rules collection
     * @param groupId ID of the group to fetch rules from
     */
    fun fetchRules(groupId: String) {
        currentGroupId = groupId
        ruleRepository.getRules(groupId) { rulesList ->
            _rules.value = rulesList
        }
    }

    /**
     * Update an existing rule
     * @param rule Updated rule object
     */
    fun updateRule(rule: Rule) {
        if (_rules.value.any { it.type == rule.type && it.id != rule.id }) {
            _errorMessage.value = "A rule of this type already exists for this group."
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val result = ruleRepository.updateRule(rule)
            result.onSuccess {
                _successMessage.value = "Rule updated successfully"
            }.onFailure { exception ->
                _errorMessage.value = "Failed to update rule: ${exception.message}"
            }

            _isLoading.value = false
        }
    }

    /**
     * Delete a rule
     * @param ruleId ID of the rule to delete
     */
    fun deleteRule(ruleId: String) {
        if (currentGroupId.isEmpty()) {
            _errorMessage.value = "No group selected"
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val result = ruleRepository.deleteRule(ruleId, currentGroupId)
            result.onSuccess {
                _successMessage.value = "Rule deleted successfully"
            }.onFailure { exception ->
                _errorMessage.value = "Failed to delete rule: ${exception.message}"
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
     * Validate rule input before creating/updating
     * @param type Rule type
     * @param value Rule value as string
     * @return Error message if validation fails, null if valid
     */
    fun validateRuleInput(type: String, value: String): String? {
        return when {
            type.isBlank() -> "Please select a rule type"
            value.isBlank() -> "Rule value cannot be empty"
            value.toIntOrNull() == null -> "Rule value must be a valid number"
            value.toInt() <= 0 -> "Rule value must be greater than 0"
            value.toInt() > getMaxValueForType(type) -> "Rule value exceeds maximum allowed for this type"
            else -> null
        }
    }

    /**
     * Get maximum allowed value for a rule type
     * @param type Rule type
     * @return Maximum value allowed
     */
    private fun getMaxValueForType(type: String): Int {
        return when (type) {
            "message_limit" -> 10000 // Max 10,000 messages
            "time_limit" -> 8760 // Max 1 year (365 * 24 hours)
            "inactivity" -> 365 // Max 1 year
            else -> 1000
        }
    }

    /**
     * Get available rule types
     * @return List of rule types with their descriptions
     */
    fun getAvailableRuleTypes(): List<Pair<String, String>> {
        return ruleRepository.getAvailableRuleTypes()
    }

    /**
     * Get placeholder text for rule value input based on type
     * @param type Rule type
     * @return Placeholder text
     */
    fun getPlaceholderForType(type: String): String {
        return when (type) {
            "message_limit" -> "e.g., 100"
            "time_limit" -> "e.g., 24"
            "inactivity" -> "e.g., 7"
            else -> "Enter value"
        }
    }

    /**
     * Get label text for rule value input based on type
     * @param type Rule type
     * @return Label text
     */
    fun getLabelForType(type: String): String {
        return when (type) {
            "message_limit" -> "Number of Messages"
            "time_limit" -> "Hours"
            "inactivity" -> "Days"
            else -> "Value"
        }
    }

    /**
     * Check if there are any rules for the current group
     * @return true if rules exist
     */
    fun hasRules(): Boolean {
        return _rules.value.isNotEmpty()
    }

    /**
     * Get rule count for the current group
     * @return Number of rules
     */
    fun getRuleCount(): Int {
        return _rules.value.size
    }
}
