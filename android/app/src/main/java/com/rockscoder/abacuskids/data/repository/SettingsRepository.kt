package com.rockscoder.abacuskids.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.abacusSettings by preferencesDataStore(name = "abacus-kids-settings")

data class DeviceSettings(
    val sound: Boolean = true,
    val voice: Boolean = true,
    val voiceName: String = "Kore",
    val reduceMotion: Boolean = false,
    val activeProfileId: String = "kid-1"
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val sound = booleanPreferencesKey("sound")
        val voice = booleanPreferencesKey("voice")
        val voiceName = stringPreferencesKey("voiceName")
        val reduceMotion = booleanPreferencesKey("reduceMotion")
        val activeProfileId = stringPreferencesKey("activeProfileId")
    }

    val settings: Flow<DeviceSettings> = context.abacusSettings.data.map { prefs ->
        DeviceSettings(
            sound = prefs[Keys.sound] ?: true,
            voice = prefs[Keys.voice] ?: true,
            voiceName = (prefs[Keys.voiceName] ?: "Kore").takeIf { it in setOf("Kore", "Puck", "Zephyr", "Aoede") } ?: "Kore",
            reduceMotion = prefs[Keys.reduceMotion] ?: false,
            activeProfileId = prefs[Keys.activeProfileId] ?: "kid-1"
        )
    }

    suspend fun setSound(enabled: Boolean) = context.abacusSettings.edit { it[Keys.sound] = enabled }
    suspend fun setVoice(enabled: Boolean) = context.abacusSettings.edit { it[Keys.voice] = enabled }
    suspend fun setVoiceName(name: String) {
        require(name in setOf("Kore", "Puck", "Zephyr", "Aoede"))
        context.abacusSettings.edit { it[Keys.voiceName] = name }
    }
    suspend fun setReduceMotion(enabled: Boolean) = context.abacusSettings.edit { it[Keys.reduceMotion] = enabled }
    suspend fun setActiveProfile(id: String) {
        require(id.isNotBlank())
        context.abacusSettings.edit { it[Keys.activeProfileId] = id }
    }
}
