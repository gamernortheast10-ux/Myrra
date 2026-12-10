package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vibeDataStore by preferencesDataStore(name = "vibelink_prefs")

class ThemePreferences(private val context: Context) {
    private val darkModeKey = booleanPreferencesKey("dark_mode_enabled")
    private val preferredLanguageKey = stringPreferencesKey("preferred_language")
    private val offlineReelsKey = stringSetPreferencesKey("offline_reel_ids")

    val isDarkMode: Flow<Boolean> = context.vibeDataStore.data.map { prefs ->
        prefs[darkModeKey] ?: false
    }

    val preferredLanguage: Flow<String> = context.vibeDataStore.data.map { prefs ->
        prefs[preferredLanguageKey] ?: "English"
    }

    val offlineReelIds: Flow<Set<String>> = context.vibeDataStore.data.map { prefs ->
        prefs[offlineReelsKey] ?: emptySet()
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.vibeDataStore.edit { prefs ->
            prefs[darkModeKey] = enabled
        }
    }

    suspend fun setPreferredLanguage(language: String) {
        context.vibeDataStore.edit { prefs ->
            prefs[preferredLanguageKey] = language
        }
    }

    suspend fun markReelOffline(reelId: String) {
        context.vibeDataStore.edit { prefs ->
            val current = prefs[offlineReelsKey] ?: emptySet()
            prefs[offlineReelsKey] = current + reelId
        }
    }
}
