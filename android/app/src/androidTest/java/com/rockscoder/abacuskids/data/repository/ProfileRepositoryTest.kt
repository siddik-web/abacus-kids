package com.rockscoder.abacuskids.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import com.rockscoder.abacuskids.data.local.AbacusDatabase
import com.rockscoder.abacuskids.domain.ProfileRules
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfileRepositoryTest {
    private lateinit var database: AbacusDatabase
    private lateinit var repository: ProfileRepository

    @Before fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AbacusDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = ProfileRepository(database.childProfileDao())
    }

    @After fun tearDown() = database.close()

    @Test fun createsAndRestoresInitialProfile() = runBlocking {
        val created = repository.ensureInitialProfile()
        assertEquals("kid-1", created.id)
        assertEquals("Explorer", repository.profile("kid-1")?.name)
        assertEquals(1, repository.profiles().size)
    }

    @Test fun supportsSixProfilesAndRejectsSeventh() = runBlocking {
        repository.ensureInitialProfile()
        repeat(5) { index -> assertNotNull(repository.createProfile("Child ${index + 2}")) }
        assertEquals(6, repository.profiles().size)
        assertNull(repository.createProfile("Too many"))
    }

    @Test fun progressIsIsolatedBetweenProfiles() = runBlocking {
        val first = repository.ensureInitialProfile()
        val second = repository.createProfile("Second")!!
        repository.save(first.copy(starsEarned = 12, completed = listOf("j-01")))
        repository.save(second.copy(starsEarned = 2))
        assertEquals(12, repository.profile(first.id)?.starsEarned)
        assertEquals(emptyList<String>(), repository.profile(second.id)?.completed)
        assertEquals(2, repository.profile(second.id)?.starsEarned)
    }

    @Test fun replacementIsAtomicAndRequiresValidProfileSet() = runBlocking {
        val first = repository.ensureInitialProfile()
        val second = ProfileRules.newProfile("kid-2", "Second")
        repository.replaceProfiles(listOf(first, second))
        assertEquals(setOf("kid-1", "kid-2"), repository.profiles().map { it.id }.toSet())
        assertTrue(runCatching { repository.replaceProfiles(emptyList()) }.isFailure)
        assertEquals(2, repository.profiles().size)
    }

    @Test fun lastProfileCannotBeRemoved() = runBlocking {
        val first = repository.ensureInitialProfile()
        repository.removeProfile(first.id)
        assertEquals(1, repository.profiles().size)
    }
}
