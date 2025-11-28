package com.example.campfire2.navigation

/**
 * Navigation route constants for the Campfire app
 * Centralized location for all navigation routes to maintain consistency
 */
object Routes {
    // Authentication routes
    const val LOGIN = "login"
    const val REGISTER = "register"

    // Main app routes with bottom navigation
    const val GROUPS = "groups"
    const val NOTIFICATIONS = "notifications"
    const val PROFILE = "profile"

    // Group management routes
    const val GROUP_ADD = "group_add"
    const val GROUP_EDIT = "group_edit/{groupId}"
    const val GROUP_EDIT_WITH_ARGS = "group_edit"

    // Chat and rules routes
    const val CHAT = "chat/{groupId}"
    const val CHAT_WITH_ARGS = "chat"
    const val RULES = "rules/{groupId}"
    const val RULES_WITH_ARGS = "rules"

    // Route builders for parameterized routes
    fun groupEdit(groupId: String) = "group_edit/$groupId"
    fun chat(groupId: String) = "chat/$groupId"
    fun rules(groupId: String) = "rules/$groupId"
}

/**
 * Bottom navigation items configuration
 */
object BottomNavItems {
    const val GROUPS_LABEL = "Groups"
    const val NOTIFICATIONS_LABEL = "Notifications"
    const val PROFILE_LABEL = "Profile"
}
