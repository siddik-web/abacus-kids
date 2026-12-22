package com.rockscoder.abacuskids

import android.app.Application
import androidx.room.Room
import com.rockscoder.abacuskids.data.local.AbacusDatabase
import com.rockscoder.abacuskids.data.repository.ProfileRepository
import com.rockscoder.abacuskids.data.repository.SettingsRepository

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
    }
}

data class AppContainer(
    val profiles: ProfileRepository,
    val settings: SettingsRepository
)
