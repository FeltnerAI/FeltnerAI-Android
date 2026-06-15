package ai.feltner.portal.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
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
}
