package com.rockscoder.abacuskids.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rockscoder.abacuskids.data.local.AbacusDatabase
import com.rockscoder.abacuskids.AppContainer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppContainerProfileLifecycleTest {
    @Test
    fun deletingActiveChildSelectsAnotherExistingProfile() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, AbacusDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            val profiles = ProfileRepository(database.childProfileDao())
            val settings = SettingsRepository(context)
            val container = AppContainer(profiles, settings)
            val first = profiles.ensureInitialProfile()
            val second = profiles.createProfile("Second")!!
            settings.setActiveProfile(first.id)

            assertTrue(container.removeProfile(first.id))
            assertEquals(second.id, settings.settings.first().activeProfileId)
            assertEquals(second.id, container.observeActiveProfile().first()?.id)
            assertFalse(container.removeProfile("missing-profile"))
        } finally {
            database.close()
        }
    }

    @Test
    fun deletingOnlyChildIsRejectedWithoutChangingActiveProfile() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, AbacusDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            val profiles = ProfileRepository(database.childProfileDao())
            val settings = SettingsRepository(context)
            val container = AppContainer(profiles, settings)
            val only = profiles.ensureInitialProfile()
            settings.setActiveProfile(only.id)

            assertFalse(container.removeProfile(only.id))
            assertEquals(only.id, settings.settings.first().activeProfileId)
            assertEquals(1, profiles.profiles().size)
        } finally {
            database.close()
        }
    }
}
