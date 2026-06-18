package ai.feltner.portal.ui

import ai.feltner.portal.data.Outcome
import ai.feltner.portal.data.PortalRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val busy: Boolean = false,
    val error: String? = null,
    val passwordChanged: Boolean = false,
)

/** Backs the account Settings screen's voluntary password change. */
class SettingsViewModel(private val repository: PortalRepository) : ViewModel() {
    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    fun clearError() = _state.update { it.copy(error = null) }

    fun acknowledgeChanged() = _state.update { it.copy(passwordChanged = false) }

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
                is Outcome.Success ->
                    _state.update { it.copy(busy = false, passwordChanged = true) }
                is Outcome.Failure ->
                    _state.update { it.copy(busy = false, error = result.message) }
            }
        }
    }
}
