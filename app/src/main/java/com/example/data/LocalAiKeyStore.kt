package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.noctisLocalDataStore by preferencesDataStore(name = "noctis_local_prefs")

enum class RefreshRateMode(val label: String) {
    AUTO("Otomatis"),
    HZ_120("120 Hz"),
    HZ_90("90 Hz"),
    HZ_60("60 Hz");

    companion object {
        fun fromRaw(raw: String?): RefreshRateMode =
            entries.firstOrNull { it.name == raw } ?: AUTO
    }
}

/**
 * Penyimpanan lokal khusus perangkat untuk kunci API Gemini pribadi milik pengguna
 * serta preferensi refresh rate layar (adaptif per perangkat).
 * Data ini TIDAK pernah disinkronkan ke cloud Firestore, TIDAK dicatat di log,
 * dan TIDAK pernah ditanamkan di dalam APK.
 */
class LocalAiKeyStore(private val context: Context) {

    private val appContext = context.applicationContext

    companion object {
        private val KEY_GEMINI_API = stringPreferencesKey("user_gemini_api_key")
        private val KEY_REFRESH_RATE_MODE = stringPreferencesKey("display_refresh_rate_mode")
    }

    val apiKeyFlow: Flow<String> = appContext.noctisLocalDataStore.data.map { prefs ->
        prefs[KEY_GEMINI_API]?.trim().orEmpty()
    }

    val refreshRateModeFlow: Flow<RefreshRateMode> = appContext.noctisLocalDataStore.data.map { prefs ->
        RefreshRateMode.fromRaw(prefs[KEY_REFRESH_RATE_MODE])
    }

    suspend fun saveApiKey(rawKey: String) {
        val trimmed = rawKey.trim()
        appContext.noctisLocalDataStore.edit { prefs ->
            if (trimmed.isEmpty()) {
                prefs.remove(KEY_GEMINI_API)
            } else {
                prefs[KEY_GEMINI_API] = trimmed
            }
        }
    }

    suspend fun clearApiKey() {
        appContext.noctisLocalDataStore.edit { prefs ->
            prefs.remove(KEY_GEMINI_API)
        }
    }

    suspend fun saveRefreshRateMode(mode: RefreshRateMode) {
        appContext.noctisLocalDataStore.edit { prefs ->
            prefs[KEY_REFRESH_RATE_MODE] = mode.name
        }
    }
}
