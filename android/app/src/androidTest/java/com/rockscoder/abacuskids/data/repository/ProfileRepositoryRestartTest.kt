package com.rockscoder.abacuskids.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rockscoder.abacuskids.data.local.AbacusDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfileRepositoryRestartTest {
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()
    private val databaseName = "profile-restart-test.db"
    private var database: AbacusDatabase? = null

    @Before
    fun cleanDatabase() {
        context.deleteDatabase(databaseName)
    }

    @After
    fun closeDatabase() {
        database?.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun profileAndProgressSurviveDatabaseReopen() = runBlocking {
        val firstDatabase = openDatabase()
        val firstRepository = ProfileRepository(firstDatabase.childProfileDao())
        val profile = firstRepository.ensureInitialProfile()
        val second = firstRepository.createProfile("Second")!!
        firstRepository.save(profile.copy(
            completed = listOf("j-01"),
            stars = mapOf("j-01" to 3),
            starsEarned = 3
        ))
        firstRepository.save(second.copy(starsEarned = 8))
        firstDatabase.close()
        database = null

        val reopened = openDatabase()
        val restored = ProfileRepository(reopened.childProfileDao())
        assertEquals(2, restored.profiles().size)
        val restoredFirst = restored.profile(profile.id)
        assertNotNull(restoredFirst)
        assertEquals(listOf("j-01"), restoredFirst?.completed)
        assertEquals(3, restoredFirst?.stars?.get("j-01"))
        assertEquals(3, restoredFirst?.starsEarned)
        assertEquals(8, restored.profile(second.id)?.starsEarned)
    }

    private fun openDatabase(): AbacusDatabase =
        Room.databaseBuilder(context, AbacusDatabase::class.java, databaseName)
            .allowMainThreadQueries()
            .build()
            .also { database = it }
}
