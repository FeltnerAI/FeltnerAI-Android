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

// ---- Setup (first-run) --------------------------------------------------------

@Serializable
data class SetupStatus(
    val complete: Boolean,
)

@Serializable
data class ProviderDraft(
    val name: String,
    @SerialName("base_url") val baseUrl: String,
    @SerialName("api_key") val apiKey: String? = null,
    @SerialName("additional_headers") val additionalHeaders: Map<String, String>? = null,
)

@Serializable
data class SetupRequest(
    @SerialName("server_name") val serverName: String,
    @SerialName("public_url") val publicUrl: String? = null,
    @SerialName("accent_color") val accentColor: String? = null,
    val username: String,
    val email: String? = null,
    val password: String,
    val provider: ProviderDraft? = null,
)

// ---- Admin: users -------------------------------------------------------------

@Serializable
data class CreateUserRequest(
    val username: String,
    val email: String? = null,
    val password: String,
    val role: Role,
)

@Serializable
data class UpdateUserRequest(
    val username: String? = null,
    val email: String? = null,
    val role: Role? = null,
    val disabled: Boolean? = null,
    @SerialName("replacement_password") val replacementPassword: String? = null,
)

// ---- Admin: providers ---------------------------------------------------------

@Serializable
data class Provider(
    val id: String,
    val name: String,
    @SerialName("base_url") val baseUrl: String,
    @SerialName("has_api_key") val hasApiKey: Boolean,
    @SerialName("additional_header_names") val additionalHeaderNames: List<String> = emptyList(),
    val enabled: Boolean,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class CreateProviderRequest(
    val name: String,
    @SerialName("base_url") val baseUrl: String,
    @SerialName("api_key") val apiKey: String? = null,
    @SerialName("additional_headers") val additionalHeaders: Map<String, String> = emptyMap(),
    val enabled: Boolean = true,
)

@Serializable
data class UpdateProviderRequest(
    val name: String? = null,
    @SerialName("base_url") val baseUrl: String? = null,
    @SerialName("api_key") val apiKey: String? = null,
    @SerialName("clear_api_key") val clearApiKey: Boolean? = null,
    @SerialName("additional_headers") val additionalHeaders: Map<String, String>? = null,
    val enabled: Boolean? = null,
)

@Serializable
data class ConnectionTestResponse(
    val ok: Boolean,
    val message: String,
    val models: List<String> = emptyList(),
)

// ---- Admin: models ------------------------------------------------------------

@Serializable
data class ConfigureModelRequest(
    @SerialName("upstream_id") val upstreamId: String,
    @SerialName("display_name") val displayName: String,
    val enabled: Boolean = true,
    @SerialName("is_default") val isDefault: Boolean = false,
)

@Serializable
data class UpdateModelRequest(
    @SerialName("upstream_id") val upstreamId: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    val enabled: Boolean? = null,
    @SerialName("is_default") val isDefault: Boolean? = null,
)

// ---- Admin: server settings ---------------------------------------------------

@Serializable
data class ServerSettings(
    @SerialName("public_url") val publicUrl: String? = null,
    @SerialName("trusted_proxies") val trustedProxies: List<String> = emptyList(),
    @SerialName("data_dir") val dataDir: String,
    @SerialName("startup_supported") val startupSupported: Boolean,
    @SerialName("start_at_login") val startAtLogin: Boolean,
    @SerialName("lmstudio_cli_path") val lmstudioCliPath: String? = null,
)

@Serializable
data class UpdateServerSettingsRequest(
    @SerialName("public_url") val publicUrl: String? = null,
    @SerialName("trusted_proxies") val trustedProxies: List<String>? = null,
    @SerialName("start_at_login") val startAtLogin: Boolean? = null,
    @SerialName("lmstudio_cli_path") val lmstudioCliPath: String? = null,
)

// ---- Admin: LM Studio ---------------------------------------------------------

@Serializable
data class LmStudioModel(
    val id: String,
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("size_bytes") val sizeBytes: Long? = null,
)

@Serializable
data class LmStudioStatus(
    @SerialName("cli_available") val cliAvailable: Boolean,
    @SerialName("cli_path") val cliPath: String? = null,
    val version: String? = null,
    @SerialName("server_running") val serverRunning: Boolean,
    @SerialName("server_url") val serverUrl: String? = null,
    val downloaded: List<LmStudioModel> = emptyList(),
    val loaded: List<LmStudioModel> = emptyList(),
    val message: String? = null,
)

@Serializable
enum class LmStudioServerAction {
    @SerialName("start") START,
    @SerialName("stop") STOP,
}

@Serializable
data class LmStudioServerRequest(
    val action: LmStudioServerAction,
)

@Serializable
data class LmStudioLoadRequest(
    val model: String,
    @SerialName("context_length") val contextLength: Int? = null,
)

@Serializable
data class LmStudioUnloadRequest(
    val model: String? = null,
)
