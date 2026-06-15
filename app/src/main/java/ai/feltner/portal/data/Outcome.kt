package ai.feltner.portal.data

import ai.feltner.portal.data.remote.ApiError
import kotlinx.serialization.json.Json
import retrofit2.Response

/** Result of an API call: either a value or a user-presentable error message. */
sealed interface Outcome<out T> {
    data class Success<T>(val value: T) : Outcome<T>
    data class Failure(val message: String, val code: String? = null, val status: Int? = null) : Outcome<Nothing>

    val isSuccess: Boolean get() = this is Success

    fun valueOrNull(): T? = (this as? Success)?.value
}

inline fun <T> Outcome<T>.onSuccess(block: (T) -> Unit): Outcome<T> {
    if (this is Outcome.Success) block(value)
    return this
}

inline fun <T> Outcome<T>.onFailure(block: (Outcome.Failure) -> Unit): Outcome<T> {
    if (this is Outcome.Failure) block(this)
    return this
}

/** Runs a Retrofit call, mapping HTTP/IO failures into [Outcome.Failure]. */
suspend fun <T> runApi(json: Json, call: suspend () -> Response<T>): Outcome<T> = try {
    val response = call()
    if (response.isSuccessful) {
        @Suppress("UNCHECKED_CAST")
        val body = response.body() ?: Unit as T
        Outcome.Success(body)
    } else {
        val error = parseError(json, response)
        Outcome.Failure(
            message = error?.message ?: defaultMessage(response.code()),
            code = error?.code,
            status = response.code(),
        )
    }
} catch (e: Exception) {
    Outcome.Failure(message = e.message ?: "Network error. Check the server address and try again.")
}

private fun <T> parseError(json: Json, response: Response<T>): ApiError? = runCatching {
    val raw = response.errorBody()?.string()
    if (raw.isNullOrBlank()) null else json.decodeFromString(ApiError.serializer(), raw)
}.getOrNull()

private fun defaultMessage(code: Int): String = when (code) {
    401 -> "Authentication failed."
    403 -> "You don't have permission to do that."
    404 -> "Not found."
    409 -> "That action conflicts with the current state."
    429 -> "Too many attempts. Try again later."
    in 500..599 -> "The server encountered an error."
    else -> "Request failed ($code)."
}
