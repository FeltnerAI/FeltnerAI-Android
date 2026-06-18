package ai.feltner.portal.data

import ai.feltner.portal.data.remote.Chat
import ai.feltner.portal.data.remote.ChangePasswordRequest
import ai.feltner.portal.data.remote.ConfigureModelRequest
import ai.feltner.portal.data.remote.ConnectionTestResponse
import ai.feltner.portal.data.remote.CreateChatRequest
import ai.feltner.portal.data.remote.CreateProviderRequest
import ai.feltner.portal.data.remote.CreateUserRequest
import ai.feltner.portal.data.remote.FeltnerApi
import ai.feltner.portal.data.remote.GenerateRequest
import ai.feltner.portal.data.remote.LmStudioLoadRequest
import ai.feltner.portal.data.remote.LmStudioServerAction
import ai.feltner.portal.data.remote.LmStudioServerRequest
import ai.feltner.portal.data.remote.LmStudioStatus
import ai.feltner.portal.data.remote.LmStudioUnloadRequest
import ai.feltner.portal.data.remote.LoginRequest
import ai.feltner.portal.data.remote.Message
import ai.feltner.portal.data.remote.Model
import ai.feltner.portal.data.remote.NetworkFactory
import ai.feltner.portal.data.remote.Provider
import ai.feltner.portal.data.remote.ProviderDraft
import ai.feltner.portal.data.remote.ServerHandshake
import ai.feltner.portal.data.remote.ServerSettings
import ai.feltner.portal.data.remote.SetupRequest
import ai.feltner.portal.data.remote.SseClient
import ai.feltner.portal.data.remote.StreamEvent
import ai.feltner.portal.data.remote.Theme
import ai.feltner.portal.data.remote.TokenHolder
import ai.feltner.portal.data.remote.UpdateChatRequest
import ai.feltner.portal.data.remote.UpdateModelRequest
import ai.feltner.portal.data.remote.UpdatePreferencesRequest
import ai.feltner.portal.data.remote.UpdateProviderRequest
import ai.feltner.portal.data.remote.UpdateServerSettingsRequest
import ai.feltner.portal.data.remote.UpdateUserRequest
import ai.feltner.portal.data.remote.User
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * Single point of access to the FeltnerAI server for the UI layer. Owns the active
 * server URL and bearer token, exposes typed [Outcome]-returning calls, and streams
 * generations. Switching servers or logging in/out is handled here so view models
 * only deal with results.
 */
class PortalRepository(
    private val sessionStore: SessionStore,
    private val networkFactory: NetworkFactory,
    private val sseClient: SseClient,
    private val tokenHolder: TokenHolder,
    private val json: Json,
) {
    @Volatile
    private var cachedBaseUrl: String? = null

    @Volatile
    private var cachedApi: FeltnerApi? = null

    private fun apiFor(baseUrl: String): FeltnerApi {
        val existing = cachedApi
        if (existing != null && cachedBaseUrl == baseUrl) return existing
        val api = networkFactory.api(baseUrl)
        cachedApi = api
        cachedBaseUrl = baseUrl
        return api
    }

    /** Loads any persisted session into the token holder on startup. */
    suspend fun restore(): Session? {
        val session = sessionStore.current()
        tokenHolder.token = session?.token
        if (session != null) apiFor(session.baseUrl)
        return session
    }

    val session: Flow<Session?> get() = sessionStore.session

    private suspend fun requireApi(): FeltnerApi {
        val session = sessionStore.current()
            ?: throw IllegalStateException("No server configured.")
        return apiFor(session.baseUrl)
    }

    private suspend fun baseUrl(): String =
        sessionStore.current()?.baseUrl ?: throw IllegalStateException("No server configured.")

    // ---- Connection & auth ----------------------------------------------------

    /** Fetches the server handshake/branding without altering the stored session. */
    suspend fun handshake(baseUrl: String): Outcome<ServerHandshake> =
        runApi(json) { apiFor(NetworkFactory.normalizeBaseUrl(baseUrl)).handshake() }

    /**
     * Points the client at [rawBaseUrl] for a fresh login: persists the URL and
     * discards any previous token. Use [handshake] to refresh branding for an
     * already-authenticated session.
     */
    suspend fun connect(rawBaseUrl: String): Outcome<ServerHandshake> {
        val baseUrl = NetworkFactory.normalizeBaseUrl(rawBaseUrl)
        val result = handshake(baseUrl)
        result.onSuccess { sessionStore.setBaseUrl(baseUrl); tokenHolder.token = null }
        return result
    }

    suspend fun login(login: String, password: String): Outcome<User> {
        val api = requireApi()
        val result = runApi(json) { api.login(LoginRequest(login = login, password = password, portal = true)) }
        return when (result) {
            is Outcome.Success -> {
                val token = result.value.bearerToken
                if (token.isNullOrEmpty()) {
                    Outcome.Failure("The server did not return a portal token.")
                } else {
                    tokenHolder.token = token
                    sessionStore.setToken(token)
                    Outcome.Success(result.value.user)
                }
            }
            is Outcome.Failure -> result
        }
    }

    suspend fun currentUser(): Outcome<User> = runApi(json) { requireApi().session() }

    suspend fun changePassword(current: String, replacement: String): Outcome<Unit> =
        runApi(json) { requireApi().changePassword(ChangePasswordRequest(current, replacement)) }

    suspend fun updateTheme(theme: Theme): Outcome<User> =
        runApi(json) { requireApi().updatePreferences(UpdatePreferencesRequest(theme)) }

    suspend fun logout() {
        runCatching { requireApi().logout() }
        tokenHolder.token = null
        sessionStore.clearToken()
    }

    /** Forgets the server entirely, returning to the connect screen. */
    suspend fun disconnect() {
        runCatching { requireApi().logout() }
        tokenHolder.token = null
        cachedApi = null
        cachedBaseUrl = null
        sessionStore.clearAll()
    }

    // ---- Models & chats -------------------------------------------------------

    suspend fun models(): Outcome<List<Model>> = runApi(json) { requireApi().models() }

    suspend fun chats(): Outcome<List<Chat>> = runApi(json) { requireApi().chats() }

    suspend fun createChat(modelId: String?): Outcome<Chat> =
        runApi(json) { requireApi().createChat(CreateChatRequest(modelId = modelId)) }

    suspend fun renameChat(chatId: String, title: String): Outcome<Chat> =
        runApi(json) { requireApi().updateChat(chatId, UpdateChatRequest(title = title)) }

    suspend fun setChatModel(chatId: String, modelId: String): Outcome<Chat> =
        runApi(json) { requireApi().updateChat(chatId, UpdateChatRequest(modelId = modelId)) }

    suspend fun deleteChat(chatId: String): Outcome<Unit> =
        runApi(json) { requireApi().deleteChat(chatId) }

    suspend fun messages(chatId: String): Outcome<List<Message>> =
        runApi(json) { requireApi().messages(chatId) }

    suspend fun stop(chatId: String): Outcome<Unit> =
        runApi(json) { requireApi().stop(chatId) }

    // ---- Setup (first-run) ----------------------------------------------------

    suspend fun setupTestProvider(
        token: String,
        draft: ProviderDraft,
    ): Outcome<ConnectionTestResponse> =
        runApi(json) { apiFor(baseUrl()).setupTestProvider(token, draft) }

    suspend fun completeSetup(token: String, request: SetupRequest): Outcome<Unit> =
        runApi(json) { apiFor(baseUrl()).completeSetup(token, request) }

    // ---- Admin: users ---------------------------------------------------------

    suspend fun adminUsers(): Outcome<List<User>> = runApi(json) { requireApi().adminUsers() }

    suspend fun createUser(request: CreateUserRequest): Outcome<User> =
        runApi(json) { requireApi().createUser(request) }

    suspend fun updateUser(id: String, request: UpdateUserRequest): Outcome<User> =
        runApi(json) { requireApi().updateUser(id, request) }

    suspend fun deleteUser(id: String): Outcome<Unit> =
        runApi(json) { requireApi().deleteUser(id) }

    // ---- Admin: providers -----------------------------------------------------

    suspend fun adminProviders(): Outcome<List<Provider>> =
        runApi(json) { requireApi().adminProviders() }

    suspend fun createProvider(request: CreateProviderRequest): Outcome<Provider> =
        runApi(json) { requireApi().createProvider(request) }

    suspend fun updateProvider(id: String, request: UpdateProviderRequest): Outcome<Provider> =
        runApi(json) { requireApi().updateProvider(id, request) }

    suspend fun deleteProvider(id: String): Outcome<Unit> =
        runApi(json) { requireApi().deleteProvider(id) }

    suspend fun testProvider(id: String): Outcome<ConnectionTestResponse> =
        runApi(json) { requireApi().testProvider(id) }

    suspend fun configureModel(providerId: String, request: ConfigureModelRequest): Outcome<Model> =
        runApi(json) { requireApi().configureModel(providerId, request) }

    // ---- Admin: models --------------------------------------------------------

    suspend fun adminModels(): Outcome<List<Model>> = runApi(json) { requireApi().adminModels() }

    suspend fun updateModel(id: String, request: UpdateModelRequest): Outcome<Model> =
        runApi(json) { requireApi().updateModel(id, request) }

    suspend fun deleteModel(id: String): Outcome<Unit> =
        runApi(json) { requireApi().deleteModel(id) }

    // ---- Admin: server settings -----------------------------------------------

    suspend fun serverSettings(): Outcome<ServerSettings> =
        runApi(json) { requireApi().serverSettings() }

    suspend fun updateServerSettings(
        request: UpdateServerSettingsRequest,
    ): Outcome<ServerSettings> = runApi(json) { requireApi().updateServerSettings(request) }

    // ---- Admin: LM Studio -----------------------------------------------------

    suspend fun lmStudioStatus(): Outcome<LmStudioStatus> =
        runApi(json) { requireApi().lmStudioStatus() }

    suspend fun lmStudioServer(action: LmStudioServerAction): Outcome<LmStudioStatus> =
        runApi(json) { requireApi().lmStudioServer(LmStudioServerRequest(action)) }

    suspend fun lmStudioLoad(model: String, contextLength: Int?): Outcome<LmStudioStatus> =
        runApi(json) { requireApi().lmStudioLoad(LmStudioLoadRequest(model, contextLength)) }

    suspend fun lmStudioUnload(model: String?): Outcome<LmStudioStatus> =
        runApi(json) { requireApi().lmStudioUnload(LmStudioUnloadRequest(model)) }

    // ---- Streaming generation -------------------------------------------------

    suspend fun generate(
        chatId: String,
        content: String,
        modelId: String?,
        regenerate: Boolean = false,
    ): Flow<StreamEvent> {
        val request = GenerateRequest(
            requestId = UUID.randomUUID().toString(),
            content = content,
            modelId = modelId,
        )
        val body = json.encodeToString(GenerateRequest.serializer(), request)
        return sseClient.generate(baseUrl(), chatId, body, regenerate)
    }
}
