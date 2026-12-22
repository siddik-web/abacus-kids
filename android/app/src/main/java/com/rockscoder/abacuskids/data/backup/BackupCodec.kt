package com.rockscoder.abacuskids.data.backup

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.rockscoder.abacuskids.domain.ChildProfile
import com.rockscoder.abacuskids.domain.DayTime
import com.rockscoder.abacuskids.domain.DrillRecord
import com.rockscoder.abacuskids.domain.LessonStat
import com.rockscoder.abacuskids.domain.ProfileRules
import com.rockscoder.abacuskids.domain.Streak
import com.rockscoder.abacuskids.domain.Track
import java.time.LocalDate

data class BackupImport(val profiles: List<ChildProfile>, val activeId: String)
sealed interface BackupResult {
    data class Success(val backup: BackupImport) : BackupResult
    data class Failure(val reason: String) : BackupResult
}

object BackupCodec {
    const val APP = "abacus-kids"
    const val VERSION = 2
    private val gson = GsonBuilder().setPrettyPrinting().create()

    fun export(profiles: List<ChildProfile>, activeId: String, exportedAt: String = java.time.Instant.now().toString()): String {
        require(profiles.isNotEmpty() && profiles.size <= ProfileRules.MAX_CHILDREN)
        require(profiles.any { it.id == activeId })
        val root = JsonObject().apply {
            addProperty("app", APP)
            addProperty("version", VERSION)
            addProperty("exportedAt", exportedAt)
            addProperty("activeId", activeId)
            add("profiles", gson.toJsonTree(profiles))
        }
        return gson.toJson(root)
    }

    fun parse(text: String): BackupResult {
        val root = runCatching { JsonParser.parseString(text) }.getOrElse {
            return BackupResult.Failure("This file is not valid JSON.")
        }
        if (!root.isJsonObject) return BackupResult.Failure("This is not an Abacus Kids backup file.")
        val json = root.asJsonObject
        if (json.string("app") != APP) return BackupResult.Failure("This is not an Abacus Kids backup file.")
        val version = json.int("version", -1)
        if (version < 0 || version > VERSION) return BackupResult.Failure("This backup was made by a newer version of the app.")
        val array = json.get("profiles")
        if (array == null || !array.isJsonArray || array.asJsonArray.size() == 0)
            return BackupResult.Failure("The backup has no children in it.")

        val profiles = mutableListOf<ChildProfile>()
        val seen = mutableSetOf<String>()
        array.asJsonArray.take(ProfileRules.MAX_CHILDREN).forEachIndexed { index, item ->
            if (!item.isJsonObject) return@forEachIndexed
            val profile = sanitize(item.asJsonObject, "child-${index + 1}") ?: return@forEachIndexed
            var id = profile.id
            while (!seen.add(id)) id = "${id}-${index + 1}"
            profiles += profile.copy(id = id)
        }
        if (profiles.isEmpty()) return BackupResult.Failure("The backup has no readable children in it.")
        val requested = json.string("activeId")
        val active = profiles.firstOrNull { it.id == requested }?.id ?: profiles.first().id
        return BackupResult.Success(BackupImport(profiles, active))
    }

    private fun sanitize(raw: JsonObject, fallbackId: String): ChildProfile? {
        val id = raw.string("id").trim().take(40).ifBlank { fallbackId }
        val name = raw.string("name", "Explorer").trim().take(20).ifBlank { "Explorer" }
        val avatar = raw.string("avatar").takeIf { it in ProfileRules.avatars } ?: ProfileRules.avatars.first()
        val track = if (raw.string("track") == "senior") Track.SENIOR else Track.JUNIOR
        val completed = raw.stringList("completed")
        val stars = raw.objectOrEmpty("stars").entrySet().take(500).mapNotNull { (key, value) ->
            if (value.isJsonPrimitive && value.asJsonPrimitive.isNumber) key to value.asInt.coerceIn(0, 3) else null
        }.toMap()
        val lessonStats = raw.objectOrEmpty("lessonStats").entrySet().take(500).mapNotNull { (key, value) ->
            if (!value.isJsonObject) null else {
                val obj = value.asJsonObject
                key to LessonStat(obj.int("correct", 0).coerceIn(0, 10_000_000), obj.int("total", 0).coerceIn(0, 10_000_000), obj.int("sessions", 0).coerceIn(0, 10_000_000))
            }
        }.toMap()
        val drills = raw.objectOrEmpty("drills").entrySet().take(100).mapNotNull { (key, value) ->
            if (!value.isJsonObject) null else {
                val obj = value.asJsonObject
                key to DrillRecord(
                    obj.int("sessions", 0).coerceIn(0, 10_000_000),
                    obj.int("bestCorrect", 0).coerceIn(0, 10_000_000),
                    obj.int("bestStars", 0).coerceIn(0, 3),
                    obj.int("level", 1).coerceIn(1, 5),
                    obj.int("totalCorrect", 0).coerceIn(0, 10_000_000),
                    obj.int("totalAnswered", 0).coerceIn(0, 10_000_000)
                )
            }
        }.toMap()
        val streakJson = raw.objectOrEmpty("streak")
        val last = streakJson.string("last").takeIf(::validDate)
        val time = raw.objectOrEmpty("time").entrySet().take(ProfileRules.KEEP_DAYS * 2).mapNotNull { (date, value) ->
            if (!validDate(date) || !value.isJsonObject) null else {
                val obj = value.asJsonObject
                date to DayTime(obj.int("seconds", 0).coerceIn(0, 86400), obj.int("sessions", 0).coerceIn(0, 1000))
            }
        }.toMap()
        val limit = raw.int("dailyLimitMin", -1).takeIf { it in ProfileRules.limitOptions }
        return ChildProfile(
            id = id, name = name, avatar = avatar, track = track, completed = completed,
            stars = stars, lessonStats = lessonStats, drills = drills,
            starsEarned = raw.int("starsEarned", 0).coerceIn(0, 10_000_000),
            unlockedOverride = raw.stringList("unlockedOverride"),
            streak = Streak(streakJson.int("current", 0).coerceIn(0, 10_000), streakJson.int("best", 0).coerceIn(0, 10_000), last),
            time = time, dailyLimitMin = limit
        )
    }

    private fun validDate(value: String): Boolean = runCatching { LocalDate.parse(value) }.isSuccess
    private fun JsonObject.string(key: String, fallback: String = ""): String =
        get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString ?: fallback
    private fun JsonObject.int(key: String, fallback: Int): Int =
        get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.let { runCatching { it.asInt }.getOrNull() } ?: fallback
    private fun JsonObject.stringList(key: String): List<String> =
        get(key)?.takeIf { it.isJsonArray }?.asJsonArray?.filter { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.take(500)?.map { it.asString } ?: emptyList()
    private fun JsonObject.objectOrEmpty(key: String): JsonObject =
        get(key)?.takeIf { it.isJsonObject }?.asJsonObject ?: JsonObject()
}
