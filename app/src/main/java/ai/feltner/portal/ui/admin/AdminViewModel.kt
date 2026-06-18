package ai.feltner.portal.ui.admin

import ai.feltner.portal.data.Outcome
import ai.feltner.portal.data.PortalRepository
import ai.feltner.portal.data.remote.ConfigureModelRequest
import ai.feltner.portal.data.remote.CreateProviderRequest
import ai.feltner.portal.data.remote.CreateUserRequest
import ai.feltner.portal.data.remote.LmStudioServerAction
import ai.feltner.portal.data.remote.LmStudioStatus
import ai.feltner.portal.data.remote.Model
import ai.feltner.portal.data.remote.Provider
import ai.feltner.portal.data.remote.ServerSettings
import ai.feltner.portal.data.remote.UpdateModelRequest
import ai.feltner.portal.data.remote.UpdateProviderRequest
import ai.feltner.portal.data.remote.UpdateServerSettingsRequest
import ai.feltner.portal.data.remote.UpdateUserRequest
import ai.feltner.portal.data.remote.User
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUiState(
    val users: List<User> = emptyList(),
    val providers: List<Provider> = emptyList(),
    val models: List<Model> = emptyList(),
    val lmStudio: LmStudioStatus? = null,
    val serverSettings: ServerSettings? = null,
    val busy: Boolean = false,
    val error: String? = null,
    /** Transient success/info message (e.g. a provider connection test result). */
    val notice: String? = null,
)

/**
 * Shared backing for every admin screen. Each screen loads its slice on entry and
 * issues mutations that reload that slice on success. Errors and one-off notices
 * surface through [AdminUiState].
 */
class AdminViewModel(private val repository: PortalRepository) : ViewModel() {
    private val _state = MutableStateFlow(AdminUiState())
    val state: StateFlow<AdminUiState> = _state.asStateFlow()

    fun clearError() = _state.update { it.copy(error = null) }
    fun clearNotice() = _state.update { it.copy(notice = null) }

    private fun <T> perform(
        call: suspend () -> Outcome<T>,
        reduce: (AdminUiState, T) -> AdminUiState = { state, _ -> state },
    ) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            when (val result = call()) {
                is Outcome.Success -> _state.update { reduce(it.copy(busy = false), result.value) }
                is Outcome.Failure -> _state.update { it.copy(busy = false, error = result.message) }
            }
        }
    }

    // ---- Users ----------------------------------------------------------------

    fun loadUsers() = perform({ repository.adminUsers() }) { s, v -> s.copy(users = v) }

    fun createUser(request: CreateUserRequest) =
        perform({ repository.createUser(request) }) { s, _ -> loadUsers(); s }

    fun updateUser(id: String, request: UpdateUserRequest) =
        perform({ repository.updateUser(id, request) }) { s, _ -> loadUsers(); s }

    fun deleteUser(id: String) =
        perform({ repository.deleteUser(id) }) { s, _ -> loadUsers(); s }

    // ---- Providers ------------------------------------------------------------

    fun loadProviders() = perform({ repository.adminProviders() }) { s, v -> s.copy(providers = v) }

    fun createProvider(request: CreateProviderRequest) =
        perform({ repository.createProvider(request) }) { s, _ -> loadProviders(); s }

    fun updateProvider(id: String, request: UpdateProviderRequest) =
        perform({ repository.updateProvider(id, request) }) { s, _ -> loadProviders(); s }

    fun deleteProvider(id: String) =
        perform({ repository.deleteProvider(id) }) { s, _ -> loadProviders(); s }

    fun testProvider(id: String) = perform({ repository.testProvider(id) }) { s, v ->
        val detail = if (v.models.isEmpty()) v.message else "${v.message}\n${v.models.joinToString(", ")}"
        s.copy(notice = detail)
    }

    fun configureModel(providerId: String, request: ConfigureModelRequest) =
        perform({ repository.configureModel(providerId, request) }) { s, _ -> loadModels(); s }

    // ---- Models ---------------------------------------------------------------

    fun loadModels() = perform({ repository.adminModels() }) { s, v -> s.copy(models = v) }

    fun updateModel(id: String, request: UpdateModelRequest) =
        perform({ repository.updateModel(id, request) }) { s, _ -> loadModels(); s }

    fun deleteModel(id: String) =
        perform({ repository.deleteModel(id) }) { s, _ -> loadModels(); s }

    // ---- LM Studio ------------------------------------------------------------

    fun loadLmStudio() = perform({ repository.lmStudioStatus() }) { s, v -> s.copy(lmStudio = v) }

    fun lmStudioServer(action: LmStudioServerAction) =
        perform({ repository.lmStudioServer(action) }) { s, v -> s.copy(lmStudio = v) }

    fun lmStudioLoad(model: String, contextLength: Int?) =
        perform({ repository.lmStudioLoad(model, contextLength) }) { s, v -> s.copy(lmStudio = v) }

    fun lmStudioUnload(model: String?) =
        perform({ repository.lmStudioUnload(model) }) { s, v -> s.copy(lmStudio = v) }

    // ---- Server settings ------------------------------------------------------

    fun loadServer() = perform({ repository.serverSettings() }) { s, v -> s.copy(serverSettings = v) }

    fun saveServer(request: UpdateServerSettingsRequest) =
        perform({ repository.updateServerSettings(request) }) { s, v ->
            s.copy(serverSettings = v, notice = "Saved.")
        }
}
