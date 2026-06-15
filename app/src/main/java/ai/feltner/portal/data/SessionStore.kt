package ai.feltner.portal.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "feltner_session")

/** A persisted portal session: which server, and the bearer token (if logged in). */
data class Session(
    val baseUrl: String,
    val token: String?,
) {
    val isAuthenticated: Boolean get() = !token.isNullOrEmpty()
}

/**
 * Persists the active server URL and portal bearer token across launches using
 * DataStore. The token is opaque and server-issued; clearing it logs out locally.
 */
class SessionStore(private val context: Context) {
    private val baseUrlKey = stringPreferencesKey("base_url")
    private val tokenKey = stringPreferencesKey("bearer_token")

    val session: Flow<Session?> = context.dataStore.data.map { prefs ->
        val baseUrl = prefs[baseUrlKey] ?: return@map null
        Session(baseUrl = baseUrl, token = prefs[tokenKey])
    }

    suspend fun current(): Session? = session.first()

    suspend fun setBaseUrl(baseUrl: String) {
        context.dataStore.edit { prefs ->
            prefs[baseUrlKey] = baseUrl
            prefs.remove(tokenKey)
        }
    }

    suspend fun setToken(token: String) {
        context.dataStore.edit { prefs -> prefs[tokenKey] = token }
    }

    suspend fun clearToken() {
        context.dataStore.edit { prefs -> prefs.remove(tokenKey) }
    }

    suspend fun clearAll() {
        context.dataStore.edit { prefs -> prefs.clear() }
    }
}
