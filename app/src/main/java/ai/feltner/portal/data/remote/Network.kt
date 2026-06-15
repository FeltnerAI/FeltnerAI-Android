package ai.feltner.portal.data.remote

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

/**
 * Holds the bearer token shared between the API and SSE clients. The token is set
 * after a portal login and cleared on logout; interceptors read it per-request.
 */
class TokenHolder {
    @Volatile
    var token: String? = null
}

/** Attaches `Authorization: Bearer <token>` when a token is present. */
class AuthInterceptor(private val holder: TokenHolder) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = holder.token
        val request = if (token.isNullOrEmpty()) {
            chain.request()
        } else {
            chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        return chain.proceed(request)
    }
}

/**
 * Builds Retrofit/OkHttp clients for a given server base URL. A single shared
 * [OkHttpClient] is reused; a separate timeout-free variant is exposed for SSE
 * streaming where the connection stays open for the duration of a generation.
 */
class NetworkFactory(
    val json: Json,
    val tokenHolder: TokenHolder,
) {
    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
        redactHeader("Authorization")
    }

    val client: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor(tokenHolder))
        .addInterceptor(logging)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /** A client tuned for SSE: no read timeout so streams are not cut off. */
    val streamingClient: OkHttpClient = client.newBuilder()
        .readTimeout(0, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val converter = json.asConverterFactory("application/json".toMediaType())

    fun api(baseUrl: String): FeltnerApi = Retrofit.Builder()
        .baseUrl(normalizeBaseUrl(baseUrl))
        .client(client)
        .addConverterFactory(converter)
        .build()
        .create(FeltnerApi::class.java)

    companion object {
        /** Ensures the URL has a scheme and a trailing slash, as Retrofit requires. */
        fun normalizeBaseUrl(raw: String): String {
            var url = raw.trim()
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                url = "http://$url"
            }
            if (!url.endsWith("/")) url += "/"
            return url
        }
    }
}
