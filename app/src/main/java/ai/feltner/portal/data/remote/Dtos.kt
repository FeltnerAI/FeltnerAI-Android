package ai.feltner.portal.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Data transfer objects mirroring the FeltnerAI server's `feltnerai-api-types` crate.
 * Field names and snake_case discriminants match the Rust definitions exactly so the
 * JSON contract stays in sync with the server.
 */

@Serializable
enum class Role {
    @SerialName("admin") ADMIN,
    @SerialName("user") USER,
}

@Serializable
enum class Theme {
    @SerialName("light") LIGHT,
    @SerialName("dark") DARK,
    @SerialName("system") SYSTEM,
}

@Serializable
data class Capabilities(
    @SerialName("chat_streaming") val chatStreaming: Boolean = true,
    @SerialName("portal_sessions") val portalSessions: Boolean = true,
    @SerialName("custom_branding") val customBranding: Boolean = true,
)

@Serializable
data class Branding(
    @SerialName("server_name") val serverName: String = "FeltnerAI",
    @SerialName("accent_color") val accentColor: String = "#6d5dfc",
    @SerialName("logo_url") val logoUrl: String? = null,
    @SerialName("favicon_url") val faviconUrl: String? = null,
    @SerialName("custom_css_url") val customCssUrl: String? = null,
)

@Serializable
data class ServerHandshake(
    @SerialName("server_uuid") val serverUuid: String,
    @SerialName("api_major") val apiMajor: Int,
    val version: String,
    @SerialName("setup_complete") val setupComplete: Boolean,
    @SerialName("public_url") val publicUrl: String? = null,
    val capabilities: Capabilities = Capabilities(),
    val branding: Branding = Branding(),
)

@Serializable
data class HealthResponse(
    val status: String,
    val version: String,
)

@Serializable
data class LoginRequest(
    val login: String,
    val password: String,
    val portal: Boolean = false,
)

@Serializable
data class SessionResponse(
    val user: User,
    @SerialName("csrf_token") val csrfToken: String? = null,
    @SerialName("bearer_token") val bearerToken: String? = null,
    @SerialName("expires_at") val expiresAt: String,
)

@Serializable
data class ChangePasswordRequest(
    @SerialName("current_password") val currentPassword: String,
    @SerialName("new_password") val newPassword: String,
)

@Serializable
data class User(
    val id: String,
    val username: String,
    val email: String? = null,
    val role: Role,
    val disabled: Boolean,
    @SerialName("must_change_password") val mustChangePassword: Boolean,
    val theme: Theme,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class UpdatePreferencesRequest(
    val theme: Theme,
)

@Serializable
data class Model(
    val id: String,
    @SerialName("provider_id") val providerId: String,
    @SerialName("provider_name") val providerName: String,
    @SerialName("upstream_id") val upstreamId: String,
    @SerialName("display_name") val displayName: String,
    val enabled: Boolean,
    @SerialName("is_default") val isDefault: Boolean,
)

@Serializable
data class Chat(
    val id: String,
    val title: String,
    @SerialName("model_id") val modelId: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
)

@Serializable
data class CreateChatRequest(
    val title: String? = null,
    @SerialName("model_id") val modelId: String? = null,
)

@Serializable
data class UpdateChatRequest(
    val title: String? = null,
    @SerialName("model_id") val modelId: String? = null,
)

@Serializable
enum class MessageRole {
    @SerialName("user") USER,
    @SerialName("assistant") ASSISTANT,
}

@Serializable
enum class MessageStatus {
    @SerialName("complete") COMPLETE,
    @SerialName("streaming") STREAMING,
    @SerialName("canceled") CANCELED,
    @SerialName("error") ERROR,
}

@Serializable
data class Message(
    val id: String,
    @SerialName("chat_id") val chatId: String,
    val role: MessageRole,
    val content: String,
    val status: MessageStatus,
    @SerialName("model_id") val modelId: String? = null,
    @SerialName("provider_name") val providerName: String? = null,
    @SerialName("model_name") val modelName: String? = null,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class GenerateRequest(
    @SerialName("request_id") val requestId: String,
    val content: String,
    @SerialName("model_id") val modelId: String? = null,
)

@Serializable
data class ApiError(
    val code: String,
    val message: String,
)
