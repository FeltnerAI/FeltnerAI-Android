package ai.feltner.portal.data.remote

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Normalized SSE generation events emitted by `POST /chats/{id}/generate` and
 * `/regenerate`. The server names each event (`started`, `delta`, `completed`,
 * `error`) and repeats the discriminator inside the JSON payload under `event`.
 */
sealed interface StreamEvent {
    data class Started(val messageId: String) : StreamEvent
    data class Delta(val content: String) : StreamEvent
    data class Completed(val messageId: String) : StreamEvent
    data class Error(val message: String) : StreamEvent

    companion object {
        /**
         * Parses a single SSE record. [eventName] is the `event:` field reported by
         * the SSE transport; [data] is the raw JSON payload. The JSON `event`
         * discriminator is used as the source of truth, falling back to [eventName].
         */
        fun parse(json: Json, eventName: String?, data: String): StreamEvent? {
            val obj = runCatching { json.parseToJsonElement(data).jsonObject }.getOrNull() ?: return null
            fun field(name: String): String? =
                obj[name]?.let { runCatching { it.jsonPrimitive.content }.getOrNull() }
            return when (field("event") ?: eventName) {
                "started" -> field("message_id")?.let(::Started)
                "delta" -> Delta(field("content").orEmpty())
                "completed" -> field("message_id")?.let(::Completed)
                "error" -> Error(field("message") ?: "Generation failed.")
                else -> null
            }
        }
    }
}
