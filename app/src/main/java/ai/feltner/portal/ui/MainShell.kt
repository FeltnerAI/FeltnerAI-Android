package ai.feltner.portal.ui

import ai.feltner.portal.data.remote.Branding
import ai.feltner.portal.data.remote.Theme
import ai.feltner.portal.data.remote.User
import ai.feltner.portal.ui.admin.AdminViewModel
import ai.feltner.portal.ui.admin.LmStudioScreen
import ai.feltner.portal.ui.admin.ModelsScreen
import ai.feltner.portal.ui.admin.ProvidersScreen
import ai.feltner.portal.ui.admin.ServerScreen
import ai.feltner.portal.ui.admin.UsersScreen
import ai.feltner.portal.ui.chat.ChatScreen
import ai.feltner.portal.ui.chat.ChatViewModel
import ai.feltner.portal.ui.screens.SettingsScreen
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

/**
 * Hosts the authenticated experience: the chat home plus the settings and admin
 * destinations reached from the chat drawer. A single [AdminViewModel] is shared
 * across the admin destinations so their data survives back-stack navigation.
 */
@Composable
fun MainShell(
    user: User?,
    branding: Branding,
    isAdmin: Boolean,
    onSetTheme: (Theme) -> Unit,
    onLogout: () -> Unit,
    onDisconnect: () -> Unit,
) {
    val navController = rememberNavController()
    val chatViewModel: ChatViewModel = viewModel(factory = PortalViewModelFactory.factory)
    val adminViewModel: AdminViewModel = viewModel(factory = PortalViewModelFactory.factory)
    val settingsViewModel: SettingsViewModel = viewModel(factory = PortalViewModelFactory.factory)
    val back: () -> Unit = { navController.popBackStack() }

    NavHost(navController = navController, startDestination = "chat") {
        composable("chat") {
            ChatScreen(
                chatViewModel = chatViewModel,
                branding = branding,
                isAdmin = isAdmin,
                onNavigate = { route -> navController.navigate(route) },
            )
        }
        composable("settings") {
            SettingsScreen(
                user = user,
                viewModel = settingsViewModel,
                onSetTheme = onSetTheme,
                onLogout = onLogout,
                onDisconnect = onDisconnect,
                onBack = back,
            )
        }
        composable("admin/users") { UsersScreen(adminViewModel, back) }
        composable("admin/providers") { ProvidersScreen(adminViewModel, back) }
        composable("admin/models") { ModelsScreen(adminViewModel, back) }
        composable("admin/lmstudio") { LmStudioScreen(adminViewModel, back) }
        composable("admin/server") { ServerScreen(adminViewModel, back) }
    }
}
