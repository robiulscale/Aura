package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.voice.VoiceLanguageMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.auraDataStore: DataStore<Preferences> by preferencesDataStore(name = "aura_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val VOICE_OUTPUT_ENABLED = booleanPreferencesKey("voice_output_enabled")
        val VOICE_LANGUAGE_MODE = stringPreferencesKey("voice_language_mode")
    }

    val voiceOutputEnabled: Flow<Boolean> = context.auraDataStore.data.map { prefs ->
        prefs[Keys.VOICE_OUTPUT_ENABLED] ?: true
    }

    val voiceLanguageMode: Flow<VoiceLanguageMode> = context.auraDataStore.data.map { prefs ->
        val raw = prefs[Keys.VOICE_LANGUAGE_MODE]
        VoiceLanguageMode.entries.firstOrNull { it.name == raw } ?: VoiceLanguageMode.AUTO
    }

    suspend fun setVoiceOutputEnabled(enabled: Boolean) {
        context.auraDataStore.edit { prefs ->
            prefs[Keys.VOICE_OUTPUT_ENABLED] = enabled
        }
    }

    suspend fun setVoiceLanguageMode(mode: VoiceLanguageMode) {
        context.auraDataStore.edit { prefs ->
            prefs[Keys.VOICE_LANGUAGE_MODE] = mode.name
        }
    }
}
