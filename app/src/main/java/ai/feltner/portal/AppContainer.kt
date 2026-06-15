package ai.feltner.portal

import ai.feltner.portal.data.PortalRepository
import ai.feltner.portal.data.SessionStore
import ai.feltner.portal.data.remote.NetworkFactory
import ai.feltner.portal.data.remote.SseClient
import ai.feltner.portal.data.remote.TokenHolder
import android.content.Context
import kotlinx.serialization.json.Json

/**
 * Lightweight manual dependency container. Avoids a DI framework for a small app;
 * everything is constructed once and shared from [PortalApplication].
 */
class AppContainer(context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    private val tokenHolder = TokenHolder()
    private val networkFactory = NetworkFactory(json, tokenHolder)
    private val sessionStore = SessionStore(context.applicationContext)
    private val sseClient = SseClient(networkFactory.streamingClient, json)

    val repository = PortalRepository(
        sessionStore = sessionStore,
        networkFactory = networkFactory,
        sseClient = sseClient,
        tokenHolder = tokenHolder,
        json = json,
    )
}
