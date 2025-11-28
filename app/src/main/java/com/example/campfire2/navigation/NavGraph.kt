package com.example.campfire2.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.campfire2.data.Group
import com.example.campfire2.data.User
import com.example.campfire2.ui.screens.*
import com.example.campfire2.ui.screens.chat.ChatScreen
import com.example.campfire2.ui.screens.groups.*
import com.example.campfire2.ui.screens.notifications.NotificationScreen
import com.example.campfire2.ui.screens.profile.ProfileScreen
import com.example.campfire2.ui.screens.rules.RuleScreen
import com.example.campfire2.viewmodel.*

/**
 * Main navigation graph for the Campfire app
 * Handles all navigation between screens with bottom navigation integration
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavGraph() {
    val navController = rememberNavController()
    val userViewModel: UserViewModel = viewModel()
    val groupViewModel: GroupViewModel = viewModel()
    val messageViewModel: MessageViewModel = viewModel()
    val ruleViewModel: RuleViewModel = viewModel()
    val notificationViewModel: NotificationViewModel = viewModel()

    // Observe user login state to determine start destination
    val currentUser by userViewModel.currentUser.collectAsState()
    val startDestination = if (currentUser != null) Routes.GROUPS else Routes.LOGIN

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // Authentication routes (no bottom navigation)
        composable(Routes.LOGIN) {
            LoginScreen(
                onLoginSuccess = {
                    // Navigate to main app after successful login
                    navController.navigate(Routes.GROUPS) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onRegisterClick = {
                    navController.navigate(Routes.REGISTER)
                },
                userViewModel = userViewModel
            )
        }

        composable(Routes.REGISTER) {
            RegisterUserScreen(
                onRegisterSuccess = {
                    // Navigate back to login after successful registration
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.REGISTER) { inclusive = true }
                    }
                },
                onBackClick = {
                    navController.popBackStack()
                },
                userViewModel = userViewModel
            )
        }

        // Main app routes with bottom navigation
        composable(Routes.GROUPS) {
            MainScreenWithBottomNav(
                navController = navController,
                userViewModel = userViewModel,
                groupViewModel = groupViewModel,
                messageViewModel = messageViewModel,
                ruleViewModel = ruleViewModel,
                notificationViewModel = notificationViewModel
            )
        }

        composable(Routes.NOTIFICATIONS) {
            MainScreenWithBottomNav(
                navController = navController,
                userViewModel = userViewModel,
                groupViewModel = groupViewModel,
                messageViewModel = messageViewModel,
                ruleViewModel = ruleViewModel,
                notificationViewModel = notificationViewModel
            )
        }

        composable(Routes.PROFILE) {
            MainScreenWithBottomNav(
                navController = navController,
                userViewModel = userViewModel,
                groupViewModel = groupViewModel,
                messageViewModel = messageViewModel,
                ruleViewModel = ruleViewModel,
                notificationViewModel = notificationViewModel
            )
        }

        // Group management routes (no bottom navigation)
        composable(Routes.GROUP_ADD) {
            AddGroupScreen(
                onSaveSuccess = {
                    navController.popBackStack()
                },
                onBackClick = {
                    navController.popBackStack()
                },
                groupViewModel = groupViewModel,
                userViewModel = userViewModel
            )
        }

        composable(
            route = Routes.GROUP_EDIT,
            arguments = listOf(navArgument("groupId") { type = NavType.StringType })
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: ""

            // Find the group from the ViewModel
            val groups by groupViewModel.groups.collectAsState()
            val group = groups.find { it.id == groupId }

            group?.let {
                EditGroupScreen(
                    group = it,
                    onUpdateSuccess = {
                        navController.popBackStack()
                    },
                    onBackClick = {
                        navController.popBackStack()
                    },
                    groupViewModel = groupViewModel
                )
            }
        }

        // Chat screen route
        composable(
            route = Routes.CHAT,
            arguments = listOf(navArgument("groupId") { type = NavType.StringType })
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: ""
            val groups by groupViewModel.groups.collectAsState()
            val group = groups.find { it.id == groupId }
            val currentUser by userViewModel.currentUser.collectAsState()

            ChatScreen(
                groupId = groupId,
                groupName = group?.name ?: "Chat",
                currentUserId = currentUser?.id ?: "anonymous",
                onBackClick = {
                    navController.popBackStack()
                },
                messageViewModel = messageViewModel
            )
        }

        // Rules screen route
        composable(
            route = Routes.RULES,
            arguments = listOf(navArgument("groupId") { type = NavType.StringType })
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: ""
            val groups by groupViewModel.groups.collectAsState()
            val group = groups.find { it.id == groupId }

            RuleScreen(
                groupId = groupId,
                groupName = group?.name ?: "Rules",
                onBackClick = {
                    navController.popBackStack()
                },
                ruleViewModel = ruleViewModel
            )
        }
    }
}

/**
 * Main screen wrapper with bottom navigation
 * Displays the appropriate content based on the current route
 */
@Composable
private fun MainScreenWithBottomNav(
    navController: NavHostController,
    userViewModel: UserViewModel,
    groupViewModel: GroupViewModel,
    messageViewModel: MessageViewModel,
    ruleViewModel: RuleViewModel,
    notificationViewModel: NotificationViewModel
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                bottomNavItems.forEach { item ->
                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                        selected = currentDestination?.hierarchy?.any { it.route == item.route } == true,
                        onClick = {
                            navController.navigate(item.route) {
                                // Pop up to the start destination to avoid building up a large stack
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                // Avoid multiple copies of the same destination when reselecting
                                launchSingleTop = true
                                // Restore state when reselecting a previously selected item
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        // Display content based on current route
        when (currentDestination?.route) {
            Routes.GROUPS -> {
                GroupListScreen(
                    onAddGroup = {
                        navController.navigate(Routes.GROUP_ADD)
                    },
                    onEditGroup = { group ->
                        navController.navigate(Routes.groupEdit(group.id))
                    },
                    onOpenChat = { group ->
                        navController.navigate(Routes.chat(group.id))
                    },
                    onManageRules = { group ->
                        navController.navigate(Routes.rules(group.id))
                    },
                    groupViewModel = groupViewModel,
                    modifier = Modifier.padding(innerPadding)
                )
            }
            Routes.NOTIFICATIONS -> {
                NotificationScreen(
                    onNotificationClick = { groupId ->
                        // Navigate to chat when notification is clicked
                        navController.navigate(Routes.chat(groupId))
                    },
                    notificationViewModel = notificationViewModel,
                    userViewModel = userViewModel,
                    modifier = Modifier.padding(innerPadding)
                )
            }
            Routes.PROFILE -> {
                ProfileScreen(
                    onEditProfile = {
                        // Navigate to edit profile (could be implemented later)
                        // navController.navigate(Routes.EDIT_PROFILE)
                    },
                    onLogout = {
                        // Navigate back to login screen
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    userViewModel = userViewModel,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

/**
 * Bottom navigation item data class
 */
data class BottomNavItem(
    val route: String,
    val icon: ImageVector,
    val label: String
)

/**
 * List of bottom navigation items
 */
private val bottomNavItems = listOf(
    BottomNavItem(
        route = Routes.GROUPS,
        icon = Icons.Default.Person,
        label = BottomNavItems.GROUPS_LABEL
    ),
    BottomNavItem(
        route = Routes.NOTIFICATIONS,
        icon = Icons.Default.Notifications,
        label = BottomNavItems.NOTIFICATIONS_LABEL
    ),
    BottomNavItem(
        route = Routes.PROFILE,
        icon = Icons.Default.Person,
        label = BottomNavItems.PROFILE_LABEL
    )
)
