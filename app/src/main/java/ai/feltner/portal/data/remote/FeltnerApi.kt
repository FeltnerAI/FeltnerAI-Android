package ai.feltner.portal.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Retrofit description of the FeltnerAI client API under `/api/v1`.
 *
 * Portal clients authenticate with an opaque bearer token (see [LoginRequest.portal]),
 * so CSRF tokens are never required. The [AuthInterceptor] attaches the bearer header.
 * Streaming generation is handled separately by [SseClient].
 */
interface FeltnerApi {

    @GET("api/v1/server")
    suspend fun handshake(): Response<ServerHandshake>

    @GET("api/v1/health")
    suspend fun health(): Response<HealthResponse>

    @POST("api/v1/auth/login")
    suspend fun login(@Body body: LoginRequest): Response<SessionResponse>

    @POST("api/v1/auth/logout")
    suspend fun logout(): Response<Unit>

    @GET("api/v1/auth/session")
    suspend fun session(): Response<User>

    @PUT("api/v1/auth/password")
    suspend fun changePassword(@Body body: ChangePasswordRequest): Response<Unit>

    @PUT("api/v1/auth/preferences")
    suspend fun updatePreferences(@Body body: UpdatePreferencesRequest): Response<User>

    @GET("api/v1/models")
    suspend fun models(): Response<List<Model>>

    @GET("api/v1/chats")
    suspend fun chats(): Response<List<Chat>>

    @POST("api/v1/chats")
    suspend fun createChat(@Body body: CreateChatRequest): Response<Chat>

    @GET("api/v1/chats/{id}")
    suspend fun chat(@Path("id") id: String): Response<Chat>

    @PATCH("api/v1/chats/{id}")
    suspend fun updateChat(@Path("id") id: String, @Body body: UpdateChatRequest): Response<Chat>

    @DELETE("api/v1/chats/{id}")
    suspend fun deleteChat(@Path("id") id: String): Response<Unit>

    @GET("api/v1/chats/{id}/messages")
    suspend fun messages(@Path("id") id: String): Response<List<Message>>

    @POST("api/v1/chats/{id}/stop")
    suspend fun stop(@Path("id") id: String): Response<Unit>

    // ---- Setup (first-run) ----------------------------------------------------

    @GET("api/v1/setup/status")
    suspend fun setupStatus(): Response<SetupStatus>

    @POST("api/v1/setup/test-provider")
    suspend fun setupTestProvider(
        @Header("x-setup-token") token: String,
        @Body body: ProviderDraft,
    ): Response<ConnectionTestResponse>

    @POST("api/v1/setup/complete")
    suspend fun completeSetup(
        @Header("x-setup-token") token: String,
        @Body body: SetupRequest,
    ): Response<Unit>

    // ---- Admin: users ---------------------------------------------------------

    @GET("api/v1/admin/users")
    suspend fun adminUsers(): Response<List<User>>

    @POST("api/v1/admin/users")
    suspend fun createUser(@Body body: CreateUserRequest): Response<User>

    @PATCH("api/v1/admin/users/{id}")
    suspend fun updateUser(@Path("id") id: String, @Body body: UpdateUserRequest): Response<User>

    @DELETE("api/v1/admin/users/{id}")
    suspend fun deleteUser(@Path("id") id: String): Response<Unit>

    // ---- Admin: providers -----------------------------------------------------

    @GET("api/v1/admin/providers")
    suspend fun adminProviders(): Response<List<Provider>>

    @POST("api/v1/admin/providers")
    suspend fun createProvider(@Body body: CreateProviderRequest): Response<Provider>

    @PATCH("api/v1/admin/providers/{id}")
    suspend fun updateProvider(
        @Path("id") id: String,
        @Body body: UpdateProviderRequest,
    ): Response<Provider>

    @DELETE("api/v1/admin/providers/{id}")
    suspend fun deleteProvider(@Path("id") id: String): Response<Unit>

    @POST("api/v1/admin/providers/{id}/test")
    suspend fun testProvider(@Path("id") id: String): Response<ConnectionTestResponse>

    @POST("api/v1/admin/providers/{id}/models")
    suspend fun configureModel(
        @Path("id") id: String,
        @Body body: ConfigureModelRequest,
    ): Response<Model>

    // ---- Admin: models --------------------------------------------------------

    @GET("api/v1/admin/models")
    suspend fun adminModels(): Response<List<Model>>

    @PATCH("api/v1/admin/models/{id}")
    suspend fun updateModel(@Path("id") id: String, @Body body: UpdateModelRequest): Response<Model>

    @DELETE("api/v1/admin/models/{id}")
    suspend fun deleteModel(@Path("id") id: String): Response<Unit>

    // ---- Admin: server settings -----------------------------------------------

    @GET("api/v1/admin/server")
    suspend fun serverSettings(): Response<ServerSettings>

    @PUT("api/v1/admin/server")
    suspend fun updateServerSettings(
        @Body body: UpdateServerSettingsRequest,
    ): Response<ServerSettings>

    // ---- Admin: LM Studio -----------------------------------------------------

    @GET("api/v1/admin/lmstudio/status")
    suspend fun lmStudioStatus(): Response<LmStudioStatus>

    @POST("api/v1/admin/lmstudio/server")
    suspend fun lmStudioServer(@Body body: LmStudioServerRequest): Response<LmStudioStatus>

    @POST("api/v1/admin/lmstudio/models/load")
    suspend fun lmStudioLoad(@Body body: LmStudioLoadRequest): Response<LmStudioStatus>

    @POST("api/v1/admin/lmstudio/models/unload")
    suspend fun lmStudioUnload(@Body body: LmStudioUnloadRequest): Response<LmStudioStatus>
}
