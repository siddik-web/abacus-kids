package com.rockscoder.abacuskids.data.repository

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class SettingsRepositoryTest {
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun settingsPersistAcrossRepositoryInstances() = runBlocking {
        val first = SettingsRepository(context)
        first.setSound(false)
        first.setVoice(false)
        first.setVoiceName("Zephyr")
        first.setReduceMotion(true)
        first.setActiveProfile("child-two")

        val restored = SettingsRepository(context).settings.first()
        assertFalse(restored.sound)
        assertFalse(restored.voice)
        assertEquals("Zephyr", restored.voiceName)
        assertTrue(restored.reduceMotion)
        assertEquals("child-two", restored.activeProfileId)
    }

    @Test
    fun invalidVoiceNameIsRejected() = runBlocking {
        val repository = SettingsRepository(context)
        try {
            repository.setVoiceName("Unknown")
            throw AssertionError("An unsupported voice name should be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected: only bundled PWA voice choices are accepted.
        }
    }

    @Test
    fun blankActiveProfileIdIsRejected() = runBlocking {
        val repository = SettingsRepository(context)
        try {
            repository.setActiveProfile("  ")
            throw AssertionError("A blank active profile ID should be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected: an active profile must have a stable identifier.
        }
    }
}
