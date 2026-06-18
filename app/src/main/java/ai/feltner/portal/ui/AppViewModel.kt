package ai.feltner.portal.ui

import ai.feltner.portal.data.Outcome
import ai.feltner.portal.data.PortalRepository
import ai.feltner.portal.data.remote.Branding
import ai.feltner.portal.data.remote.ConnectionTestResponse
import ai.feltner.portal.data.remote.ProviderDraft
import ai.feltner.portal.data.remote.SetupRequest
import ai.feltner.portal.data.remote.Theme
import ai.feltner.portal.data.remote.User
import ai.feltner.portal.ui.theme.AppTheme
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Which top-level screen the app should display. */
enum class Gate { LOADING, CONNECT, SETUP, LOGIN, CHANGE_PASSWORD, CHAT }

data class AppUiState(
    val gate: Gate = Gate.LOADING,
    val baseUrl: String? = null,
    val branding: Branding = Branding(),
    val user: User? = null,
    val busy: Boolean = false,
    val error: String? = null,
    /** Result of the most recent setup provider test, shown on the Setup screen. */
    val setupTest: ConnectionTestResponse? = null,
) {
    val isAdmin: Boolean get() = user?.role == ai.feltner.portal.data.remote.Role.ADMIN

    val appTheme: AppTheme
        get() = when (user?.theme) {
            Theme.LIGHT -> AppTheme.LIGHT
            Theme.DARK -> AppTheme.DARK
            else -> AppTheme.SYSTEM
        }
}

/**
 * Owns the high-level navigation gate (connect → login → password change → chat)
 * and shared session/branding/theme state. Screen-specific state lives in dedicated
 * view models; this one decides which screen is shown.
 */
class AppViewModel(private val repository: PortalRepository) : ViewModel() {
    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { bootstrap() }
    }

    private suspend fun bootstrap() {
        val session = repository.restore()
        if (session == null) {
            _state.update { it.copy(gate = Gate.CONNECT) }
            return
        }
        _state.update { it.copy(baseUrl = session.baseUrl) }
        // Refresh branding for the login/header regardless of auth state, and
        // learn whether first-run setup is still pending.
        val setupComplete = refreshBranding(session.baseUrl)
        if (!session.isAuthenticated) {
            _state.update { it.copy(gate = if (setupComplete) Gate.LOGIN else Gate.SETUP) }
            return
        }
        when (val result = repository.currentUser()) {
            is Outcome.Success -> applyUser(result.value)
            is Outcome.Failure -> {
                // Token expired or invalid: fall back to the login screen.
                repository.logout()
                _state.update { it.copy(gate = Gate.LOGIN, user = null) }
            }
        }
    }

    /** Refreshes branding from the handshake; returns whether setup is complete. */
    private suspend fun refreshBranding(baseUrl: String): Boolean {
        // Read-only: must not touch the stored token (unlike connect()).
        return when (val result = repository.handshake(baseUrl)) {
            is Outcome.Success -> {
                _state.update { it.copy(branding = result.value.branding, baseUrl = baseUrl) }
                result.value.setupComplete
            }
            is Outcome.Failure -> true // keep defaults; surfaced when the user retries
        }
    }

    private fun applyUser(user: User) {
        _state.update {
            it.copy(
                user = user,
                gate = if (user.mustChangePassword) Gate.CHANGE_PASSWORD else Gate.CHAT,
            )
        }
    }

    fun clearError() = _state.update { it.copy(error = null) }

    // ---- First-run setup ------------------------------------------------------

    /** Tests an upstream provider during setup; result lands in [AppUiState.setupTest]. */
    fun testSetupProvider(token: String, draft: ProviderDraft) {
        if (token.isBlank()) {
            _state.update { it.copy(error = "Enter the setup token first.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, setupTest = null) }
            when (val result = repository.setupTestProvider(token, draft)) {
                is Outcome.Success -> _state.update { it.copy(busy = false, setupTest = result.value) }
                is Outcome.Failure -> _state.update { it.copy(busy = false, error = result.message) }
            }
        }
    }

    /** Completes first-run setup, then returns to the login screen to sign in. */
    fun completeSetup(token: String, request: SetupRequest) {
        when {
            token.isBlank() -> return _state.update { it.copy(error = "Enter the setup token.") }
            request.serverName.isBlank() || request.username.isBlank() || request.password.isBlank() ->
                return _state.update { it.copy(error = "Server name, username, and password are required.") }
            request.password.length < 8 ->
                return _state.update { it.copy(error = "Use at least 8 characters for the password.") }
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            when (val result = repository.completeSetup(token, request)) {
                is Outcome.Success -> {
                    val baseUrl = _state.value.baseUrl
                    if (baseUrl != null) refreshBranding(baseUrl)
                    _state.update { it.copy(busy = false, gate = Gate.LOGIN, setupTest = null) }
                }
                is Outcome.Failure -> _state.update { it.copy(busy = false, error = result.message) }
            }
        }
    }

    fun connect(rawUrl: String) {
        if (rawUrl.isBlank()) {
            _state.update { it.copy(error = "Enter a server address.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            when (val result = repository.connect(rawUrl)) {
                is Outcome.Success -> _state.update {
                    it.copy(
                        busy = false,
                        gate = if (result.value.setupComplete) Gate.LOGIN else Gate.SETUP,
                        baseUrl = it.baseUrl ?: rawUrl,
                        branding = result.value.branding,
                    )
                }
                is Outcome.Failure -> _state.update {
                    it.copy(busy = false, error = "Could not reach the server: ${result.message}")
                }
            }
        }
    }

    fun login(login: String, password: String) {
        if (login.isBlank() || password.isBlank()) {
            _state.update { it.copy(error = "Enter your username and password.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            when (val result = repository.login(login, password)) {
                is Outcome.Success -> {
                    _state.update { it.copy(busy = false) }
                    applyUser(result.value)
                }
                is Outcome.Failure -> _state.update {
                    it.copy(busy = false, error = result.message)
                }
            }
        }
    }

    fun changePassword(current: String, replacement: String, confirm: String) {
        when {
            current.isBlank() || replacement.isBlank() ->
                return _state.update { it.copy(error = "Fill in every field.") }
            replacement != confirm ->
                return _state.update { it.copy(error = "The new passwords do not match.") }
            replacement.length < 8 ->
                return _state.update { it.copy(error = "Use at least 8 characters.") }
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            when (val result = repository.changePassword(current, replacement)) {
                is Outcome.Success -> {
                    when (val refreshed = repository.currentUser()) {
                        is Outcome.Success -> {
                            _state.update { it.copy(busy = false) }
                            applyUser(refreshed.value)
                        }
                        is Outcome.Failure -> _state.update {
                            it.copy(busy = false, error = refreshed.message)
                        }
                    }
                }
                is Outcome.Failure -> _state.update { it.copy(busy = false, error = result.message) }
            }
        }
    }

    fun setTheme(theme: Theme) {
        viewModelScope.launch {
            // Optimistically apply, then persist server-side.
            _state.update { it.copy(user = it.user?.copy(theme = theme)) }
            when (val result = repository.updateTheme(theme)) {
                is Outcome.Success -> _state.update { it.copy(user = result.value) }
                is Outcome.Failure -> _state.update { it.copy(error = result.message) }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            repository.logout()
            _state.update { it.copy(busy = false, gate = Gate.LOGIN, user = null) }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            repository.disconnect()
            _state.update { AppUiState(gate = Gate.CONNECT) }
        }
    }
}
