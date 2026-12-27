package com.marley.kepler.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.dataStore by preferencesDataStore(name = "kepler_settings")

data class PairingConfig(
    val serverUrl: String = "ws://100.64.0.1:8765/ws",
    val token: String = "",
    val autoConnect: Boolean = false,
    val ttsEnabled: Boolean = true,
    val hostName: String = "",
    val deviceId: String = "",
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val SERVER_URL = stringPreferencesKey("server_url")
        val TOKEN = stringPreferencesKey("pairing_token")
        val AUTO_CONNECT = booleanPreferencesKey("auto_connect")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val HOST_NAME = stringPreferencesKey("host_name")
        val DEVICE_ID = stringPreferencesKey("device_id")
    }

    val configFlow: Flow<PairingConfig> = context.dataStore.data.map { prefs ->
        val rawStored = prefs[Keys.TOKEN].orEmpty()
        PairingConfig(
            serverUrl = prefs[Keys.SERVER_URL] ?: "ws://100.64.0.1:8765/ws",
            token = TokenVault.decrypt(rawStored),
            autoConnect = prefs[Keys.AUTO_CONNECT] ?: false,
            ttsEnabled = prefs[Keys.TTS_ENABLED] ?: true,
            hostName = prefs[Keys.HOST_NAME].orEmpty(),
            deviceId = prefs[Keys.DEVICE_ID].orEmpty(),
        )
    }

    suspend fun migrateLegacyTokenIfNeeded() {
        context.dataStore.edit { prefs ->
            val cur = prefs[Keys.TOKEN].orEmpty()
            if (cur.isNotBlank() && !TokenVault.isEncrypted(cur)) {
                val enc = TokenVault.encrypt(cur)
                if (enc.isNotBlank()) prefs[Keys.TOKEN] = enc
            }
        }
    }

    suspend fun ensureDeviceId(): String {
        var existing = ""
        context.dataStore.edit { prefs ->
            val cur = prefs[Keys.DEVICE_ID].orEmpty()
            existing = if (cur.isNotBlank()) cur else {
                val created = "android-" + UUID.randomUUID().toString().take(12)
                prefs[Keys.DEVICE_ID] = created
                created
            }
        }
        return existing
    }

    suspend fun save(serverUrl: String, token: String, autoConnect: Boolean, hostName: String = "") {
        val cleanToken = token.trim()
        val encrypted = if (cleanToken.isBlank()) "" else TokenVault.encrypt(cleanToken)
        context.dataStore.edit { prefs ->
            prefs[Keys.SERVER_URL] = serverUrl.trim()
            prefs[Keys.TOKEN] = encrypted
            prefs[Keys.AUTO_CONNECT] = autoConnect
            if (hostName.isNotBlank()) {
                prefs[Keys.HOST_NAME] = hostName.trim()
            }
        }
    }

    suspend fun setTtsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TTS_ENABLED] = enabled
        }
    }
}
