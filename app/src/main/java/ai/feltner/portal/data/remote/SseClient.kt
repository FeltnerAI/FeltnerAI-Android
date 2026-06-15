package ai.feltner.portal.data.remote

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources

/**
 * Streams a chat generation as a flow of [StreamEvent]s over Server-Sent Events.
 *
 * The server replies to `POST /chats/{id}/generate` (and `/regenerate`) with an SSE
 * body of named events. This opens that connection with the bearer token attached
 * and emits parsed events until the stream completes, errors, or the flow is
 * cancelled (which closes the underlying connection).
 */
class SseClient(
    private val streamingClient: OkHttpClient,
    private val json: Json,
) {
    private val mediaType = "application/json".toMediaType()

    fun generate(
        baseUrl: String,
        chatId: String,
        body: String,
        regenerate: Boolean = false,
    ): Flow<StreamEvent> = callbackFlow {
        val endpoint = if (regenerate) "regenerate" else "generate"
        val url = NetworkFactory.normalizeBaseUrl(baseUrl) + "api/v1/chats/$chatId/$endpoint"
        val request = Request.Builder()
            .url(url)
            .header("Accept", "text/event-stream")
            .post(body.toRequestBody(mediaType))
            .build()

        val listener = object : EventSourceListener() {
            override fun onEvent(
                eventSource: EventSource,
                id: String?,
                type: String?,
                data: String,
            ) {
                val event = StreamEvent.parse(json, type, data) ?: return
                trySend(event)
                if (event is StreamEvent.Completed || event is StreamEvent.Error) {
                    close()
                }
            }

            override fun onClosed(eventSource: EventSource) {
                close()
            }

            override fun onFailure(eventSource: EventSource, t: Throwable?, response: Response?) {
                val message = when {
                    response != null -> "Stream failed (${response.code})."
                    t != null -> t.message ?: "Connection lost."
                    else -> "Connection lost."
                }
                trySend(StreamEvent.Error(message))
                close()
            }
        }

        val source = EventSources.createFactory(streamingClient).newEventSource(request, listener)
        awaitClose { source.cancel() }
    }
}
