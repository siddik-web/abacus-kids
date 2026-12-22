package com.rockscoder.abacuskids

import android.app.Application
import androidx.room.Room
import com.rockscoder.abacuskids.data.local.AbacusDatabase
import com.rockscoder.abacuskids.data.repository.ProfileRepository
import com.rockscoder.abacuskids.data.repository.SettingsRepository
import com.rockscoder.abacuskids.domain.ChildProfile
import com.rockscoder.abacuskids.domain.ProfileRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AbacusKidsApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        val database = Room.databaseBuilder(this, AbacusDatabase::class.java, "abacus-kids.db").build()
        container = AppContainer(
            profiles = ProfileRepository(database.childProfileDao()),
            settings = SettingsRepository(this)
        )
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            container.initialize()
        }
    }
}

class AppContainer(
    val profiles: ProfileRepository,
    val settings: SettingsRepository
) {
    suspend fun initialize() {
        val first = profiles.ensureInitialProfile()
        val activeId = settings.settings.first().activeProfileId
        if (profiles.profile(activeId) == null) settings.setActiveProfile(first.id)
    }

    fun observeActiveProfile(): Flow<ChildProfile?> =
        combine(profiles.observeProfiles(), settings.settings) { all, prefs ->
            all.firstOrNull { it.id == prefs.activeProfileId } ?: all.firstOrNull()
        }

    suspend fun selectActiveProfile(id: String): Boolean {
        if (profiles.profile(id) == null) return false
        settings.setActiveProfile(id)
        return true
    }

    /** Removes a child only when another profile remains and repairs the active selection. */
    suspend fun removeProfile(id: String): Boolean {
        val activeId = settings.settings.first().activeProfileId
        if (!profiles.removeProfile(id)) return false
        if (activeId == id) {
            val fallback = profiles.profiles().firstOrNull()
                ?: profiles.ensureInitialProfile()
            settings.setActiveProfile(fallback.id)
        }
        return true
    }
}
