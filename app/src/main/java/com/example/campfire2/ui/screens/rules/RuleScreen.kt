package com.example.campfire2.ui.screens.rules

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campfire2.data.Rule
import com.example.campfire2.viewmodel.RuleViewModel

/**
 * Screen for managing self-destruct rules for a group
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuleScreen(
    groupId: String,
    groupName: String,
    onBackClick: () -> Unit = {},
    ruleViewModel: RuleViewModel = viewModel()
) {
    var showAddRuleDialog by remember { mutableStateOf(false) }
    var showEditRuleDialog by remember { mutableStateOf<Rule?>(null) }
    var showDeleteDialog by remember { mutableStateOf<Rule?>(null) }

    val rules by ruleViewModel.rules.collectAsState()
    val isLoading by ruleViewModel.isLoading.collectAsState()
    val errorMessage by ruleViewModel.errorMessage.collectAsState()
    val successMessage by ruleViewModel.successMessage.collectAsState()

    // Fetch rules when entering the screen
    LaunchedEffect(groupId) {
        ruleViewModel.fetchRules(groupId)
    }

    // Handle success/error messages
    LaunchedEffect(successMessage) {
        successMessage?.let {
            ruleViewModel.clearSuccess()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Top App Bar
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = "Self-Destruct Rules",
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = groupName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(onClick = { showAddRuleDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Rule")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        )

        // Error message
        errorMessage?.let { message ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { ruleViewModel.clearError() }) {
                        Text("Dismiss")
                    }
                }
            }
        }

        // Success message
        successMessage?.let { message ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { ruleViewModel.clearSuccess() }) {
                        Text("Dismiss")
                    }
                }
            }
        }

        // Content
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            } else if (rules.isEmpty()) {
                // Empty state
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = "No rules",
                        modifier = Modifier
                            .size(64.dp)
                            .padding(bottom = 16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "No self-destruct rules",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Tap + to add your first rule",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            } else {
                // Rules list
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(rules) { rule ->
                        RuleCard(
                            rule = rule,
                            onEdit = { showEditRuleDialog = rule },
                            onDelete = { showDeleteDialog = rule }
                        )
                    }
                }
            }
        }
    }

    // Add Rule Dialog
    if (showAddRuleDialog) {
        AddEditRuleDialog(
            rule = null,
            onConfirm = { type, value ->
                ruleViewModel.addRule(type, value)
                showAddRuleDialog = false
            },
            onDismiss = { showAddRuleDialog = false },
            ruleViewModel = ruleViewModel
        )
    }

    // Edit Rule Dialog
    showEditRuleDialog?.let { rule ->
        AddEditRuleDialog(
            rule = rule,
            onConfirm = { type, value ->
                val updatedRule = rule.copy(type = type, value = value)
                ruleViewModel.updateRule(updatedRule)
                showEditRuleDialog = null
            },
            onDismiss = { showEditRuleDialog = null },
            ruleViewModel = ruleViewModel
        )
    }

    // Delete Confirmation Dialog
    showDeleteDialog?.let { rule ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("Delete Rule") },
            text = {
                Text("Are you sure you want to delete this rule? This action cannot be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        ruleViewModel.deleteRule(rule.id)
                        showDeleteDialog = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Individual rule card component
 */
@Composable
private fun RuleCard(
    rule: Rule,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rule.getTypeDisplayName(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = rule.getRuleDescription(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    Text(
                        text = "${rule.value} ${rule.getValueUnit()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit Rule",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete Rule",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dialog for adding or editing a rule
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditRuleDialog(
    rule: Rule?,
    onConfirm: (String, Int) -> Unit,
    onDismiss: () -> Unit,
    ruleViewModel: RuleViewModel
) {
    var selectedType by remember { mutableStateOf(rule?.type ?: "message_limit") }
    var value by remember { mutableStateOf(rule?.value?.toString() ?: "") }
    var showDropdown by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val availableTypes = ruleViewModel.getAvailableRuleTypes()
    val rules by ruleViewModel.rules.collectAsState()
    val existingRuleTypes = rules.map { it.type }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (rule == null) "Add Rule" else "Edit Rule")
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Rule Type Dropdown
                ExposedDropdownMenuBox(
                    expanded = showDropdown,
                    onExpandedChange = { showDropdown = !showDropdown }
                ) {
                    OutlinedTextField(
                        value = availableTypes.find { it.first == selectedType }?.second ?: "",
                        onValueChange = { },
                        readOnly = true,
                        label = { Text("Rule Type") },
                        trailingIcon = {
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )

                    ExposedDropdownMenu(
                        expanded = showDropdown,
                        onDismissRequest = { showDropdown = false }
                    ) {
                        availableTypes.forEach { (type, description) ->
                            DropdownMenuItem(
                                text = { Text(description) },
                                onClick = {
                                    selectedType = type
                                    showDropdown = false
                                    validationError = null
                                },
                                enabled = rule != null || !existingRuleTypes.contains(type)
                            )
                        }
                    }
                }

                // Value Input
                OutlinedTextField(
                    value = value,
                    onValueChange = {
                        value = it
                        validationError = null
                    },
                    label = { Text(ruleViewModel.getLabelForType(selectedType)) },
                    placeholder = { Text(ruleViewModel.getPlaceholderForType(selectedType)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    isError = validationError != null,
                    supportingText = {
                        validationError?.let { error ->
                            Text(
                                text = error,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val validation = ruleViewModel.validateRuleInput(selectedType, value)
                    if (validation != null) {
                        validationError = validation
                    } else {
                        onConfirm(selectedType, value.toInt())
                    }
                }
            ) {
                Text(if (rule == null) "Add" else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
