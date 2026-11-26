package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "wang_ai_prefs")

class AppPreferences(private val context: Context) {
    private val keyBackendUrl = stringPreferencesKey("backend_url")
    private val keyLanguage = stringPreferencesKey("app_language")
    private val keyProfileName = stringPreferencesKey("profile_name")
    private val keyProfilePhotoPath = stringPreferencesKey("profile_photo_path")
    private val keyProfilePhotoUpdatedAt = longPreferencesKey("profile_photo_updated_at")

    val backendUrl: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[keyBackendUrl]?.takeIf { it.isNotBlank() } ?: BuildConfig.API_BASE_URL
    }

    val languageCode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[keyLanguage] ?: "en"
    }

    val profileName: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[keyProfileName]?.takeIf { it.isNotBlank() } ?: "Wang Creator"
    }

    val profilePhotoPath: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[keyProfilePhotoPath]?.takeIf { it.isNotBlank() }
    }

    val profilePhotoUpdatedAt: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[keyProfilePhotoUpdatedAt] ?: 0L
    }

    suspend fun setBackendUrl(url: String) {
        val normalized = normalizeUrl(url)
        context.dataStore.edit { prefs ->
            prefs[keyBackendUrl] = normalized
        }
    }

    suspend fun setLanguageCode(code: String) {
        context.dataStore.edit { prefs ->
            prefs[keyLanguage] = code
        }
    }

    suspend fun setProfileName(name: String) {
        context.dataStore.edit { prefs ->
            prefs[keyProfileName] = name.trim().ifBlank { "Wang Creator" }
        }
    }

    suspend fun setProfilePhoto(path: String?, updatedAt: Long) {
        context.dataStore.edit { prefs ->
            if (path.isNullOrBlank()) {
                prefs.remove(keyProfilePhotoPath)
            } else {
                prefs[keyProfilePhotoPath] = path
            }
            prefs[keyProfilePhotoUpdatedAt] = updatedAt
        }
    }

    companion object {
        fun normalizeUrl(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return BuildConfig.API_BASE_URL
            val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "http://$trimmed"
            }
            return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
        }
    }
}
