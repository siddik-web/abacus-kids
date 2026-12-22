package com.rockscoder.abacuskids.data.backup

import com.rockscoder.abacuskids.domain.*
import org.junit.Assert.*
import org.junit.Test

class BackupCodecTest {
    @Test fun exportsAndImportsPwaV2Shape() {
        val profile = ProfileRules.newProfile("kid-1", "Explorer").copy(
            track = Track.SENIOR,
            completed = listOf("s-01-two-digit-numbers"),
            stars = mapOf("s-01-two-digit-numbers" to 3),
            starsEarned = 3,
            streak = Streak(2, 4, "2026-12-22"),
            dailyLimitMin = 20
        )
        val json = BackupCodec.export(listOf(profile), "kid-1", "2026-12-22T12:00:00Z")
        assertTrue(json.contains("\"app\": \"abacus-kids\""))
        assertTrue(json.contains("\"version\": 2"))
        val parsed = BackupCodec.parse(json) as BackupResult.Success
        assertEquals("kid-1", parsed.backup.activeId)
        assertEquals(profile, parsed.backup.profiles.single())
    }

    @Test fun rejectsMalformedWrongAppAndFutureVersions() {
        assertTrue(BackupCodec.parse("{").let { it is BackupResult.Failure })
        assertTrue(BackupCodec.parse("{\"app\":\"other\",\"version\":2}").let { it is BackupResult.Failure })
        assertTrue(BackupCodec.parse("{\"app\":\"abacus-kids\",\"version\":3,\"profiles\":[]}").let { it is BackupResult.Failure })
    }

    @Test fun sanitizesUntrustedProfileValuesAndDuplicateIds() {
        val json = """{"app":"abacus-kids","version":2,"activeId":"same","profiles":[
            {"id":"same","name":"  Child  ","avatar":"bad","track":"unknown","stars":{"x":99},"dailyLimitMin":11},
            {"id":"same","name":"Second","track":"senior"}
        ]}"""
        val parsed = BackupCodec.parse(json) as BackupResult.Success
        assertEquals(2, parsed.backup.profiles.size)
        assertEquals("same", parsed.backup.profiles[0].id)
        assertEquals("same-2", parsed.backup.profiles[1].id)
        assertEquals("Child", parsed.backup.profiles[0].name)
        assertEquals(ProfileRules.avatars.first(), parsed.backup.profiles[0].avatar)
        assertEquals(3, parsed.backup.profiles[0].stars["x"])
        assertNull(parsed.backup.profiles[0].dailyLimitMin)
    }

    @Test fun enforcesSixProfileMaximumAndActiveProfileFallback() {
        val profiles = (1..7).map { ProfileRules.newProfile("kid-$it", "Kid $it") }
        assertTrue(runCatching { BackupCodec.export(profiles, "kid-1") }.isFailure)
        val parsed = BackupCodec.parse("""{"app":"abacus-kids","version":2,"activeId":"missing","profiles":[{"id":"kid-1","name":"One"}]}""") as BackupResult.Success
        assertEquals("kid-1", parsed.backup.activeId)
    }
}
