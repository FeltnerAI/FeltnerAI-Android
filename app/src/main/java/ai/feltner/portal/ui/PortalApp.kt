package ai.feltner.portal.ui

import ai.feltner.portal.ui.screens.ChangePasswordScreen
import ai.feltner.portal.ui.screens.ConnectScreen
import ai.feltner.portal.ui.screens.LoadingScreen
import ai.feltner.portal.ui.screens.LoginScreen
import ai.feltner.portal.ui.screens.SetupScreen
import ai.feltner.portal.ui.theme.FeltnerPortalTheme
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun PortalApp() {
    val appViewModel: AppViewModel = viewModel(factory = PortalViewModelFactory.factory)
    val state by appViewModel.state.collectAsStateWithLifecycle()

    FeltnerPortalTheme(appTheme = state.appTheme, accentHex = state.branding.accentColor) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            AnimatedContent(
                targetState = state.gate,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "gate",
            ) { gate ->
                when (gate) {
                    Gate.LOADING -> LoadingScreen()

                    Gate.CONNECT -> ConnectScreen(
                        busy = state.busy,
                        error = state.error,
                        onConnect = appViewModel::connect,
                        onDismissError = appViewModel::clearError,
                    )

                    Gate.SETUP -> SetupScreen(
                        branding = state.branding,
                        baseUrl = state.baseUrl,
                        busy = state.busy,
                        error = state.error,
                        testResult = state.setupTest,
                        onTestProvider = appViewModel::testSetupProvider,
                        onSubmit = appViewModel::completeSetup,
                        onChangeServer = appViewModel::disconnect,
                        onDismissError = appViewModel::clearError,
                    )

                    Gate.LOGIN -> LoginScreen(
                        branding = state.branding,
                        baseUrl = state.baseUrl,
                        busy = state.busy,
                        error = state.error,
                        onLogin = appViewModel::login,
                        onChangeServer = appViewModel::disconnect,
                        onDismissError = appViewModel::clearError,
                    )

                    Gate.CHANGE_PASSWORD -> ChangePasswordScreen(
                        username = state.user?.username.orEmpty(),
                        busy = state.busy,
                        error = state.error,
                        onSubmit = appViewModel::changePassword,
                        onDismissError = appViewModel::clearError,
                    )

                    Gate.CHAT -> MainShell(
                        user = state.user,
                        branding = state.branding,
                        isAdmin = state.isAdmin,
                        onSetTheme = appViewModel::setTheme,
                        onLogout = appViewModel::logout,
                        onDisconnect = appViewModel::disconnect,
                    )
                }
            }
        }
    }
}
