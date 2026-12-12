package com.solitaire.freecell.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.solitaire.freecell.domain.model.PlayerProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.solitaireDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "freecell_solitaire_prefs",
)

class SolitaireStorage(
    private val context: Context,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val PROFILE = stringPreferencesKey("player_profile_json")
        val SETTINGS = stringPreferencesKey("app_settings_v2_json")
        val SAVED_GAME = stringPreferencesKey("saved_game_session_json")
    }

    val profileFlow: Flow<PlayerProfile> = context.solitaireDataStore.data.map { prefs ->
        prefs[Keys.PROFILE]?.let { raw ->
            runCatching { json.decodeFromString<PlayerProfile>(raw) }.getOrNull()
        } ?: PlayerProfile()
    }

    val settingsFlow: Flow<AppSettings> = context.solitaireDataStore.data.map { prefs ->
        prefs[Keys.SETTINGS]?.let { raw ->
            runCatching { json.decodeFromString<AppSettings>(raw) }.getOrNull()
        } ?: AppSettings()
    }

    val savedGameFlow: Flow<SavedGameSession?> = context.solitaireDataStore.data.map { prefs ->
        prefs[Keys.SAVED_GAME]?.let { raw ->
            runCatching { json.decodeFromString<SavedGameSession>(raw) }.getOrNull()
        }
    }

    suspend fun updateProfile(transform: (PlayerProfile) -> PlayerProfile) {
        context.solitaireDataStore.edit { prefs ->
            val current = prefs[Keys.PROFILE]?.let { raw ->
                runCatching { json.decodeFromString<PlayerProfile>(raw) }.getOrNull()
            } ?: PlayerProfile()
            val updated = transform(current)
            prefs[Keys.PROFILE] = json.encodeToString(updated)
        }
    }

    suspend fun resetStats() {
        context.solitaireDataStore.edit { prefs ->
            prefs[Keys.PROFILE] = json.encodeToString(PlayerProfile())
        }
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.solitaireDataStore.edit { prefs ->
            val current = prefs[Keys.SETTINGS]?.let { raw ->
                runCatching { json.decodeFromString<AppSettings>(raw) }.getOrNull()
            } ?: AppSettings()
            val updated = transform(current)
            prefs[Keys.SETTINGS] = json.encodeToString(updated)
        }
    }

    suspend fun saveGame(session: SavedGameSession) {
        val trimmed = session.copy(
            undoStack = session.undoStack.takeLast(SavedGameSession.MAX_SAVED_UNDO_HISTORY),
        )
        context.solitaireDataStore.edit { prefs ->
            prefs[Keys.SAVED_GAME] = json.encodeToString(trimmed)
        }
    }

    suspend fun clearSavedGame() {
        context.solitaireDataStore.edit { prefs ->
            prefs.remove(Keys.SAVED_GAME)
        }
    }
}
