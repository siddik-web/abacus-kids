package com.rockscoder.abacuskids.data.repository

import com.rockscoder.abacuskids.data.DomainGson
import com.rockscoder.abacuskids.data.local.ChildProfileDao
import com.rockscoder.abacuskids.data.local.ChildProfileEntity
import com.rockscoder.abacuskids.domain.ChildProfile
import com.rockscoder.abacuskids.domain.ProfileRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProfileRepository(private val dao: ChildProfileDao, private val gson: com.google.gson.Gson = DomainGson.gson) {
    fun observeProfiles(): Flow<List<ChildProfile>> =
        dao.observeAll().map { rows -> rows.mapNotNull(::decode) }

    suspend fun profiles(): List<ChildProfile> = dao.getAll().mapNotNull(::decode)

    suspend fun profile(id: String): ChildProfile? = dao.getById(id)?.let(::decode)

    suspend fun ensureInitialProfile(): ChildProfile {
        val existing = profiles().firstOrNull()
        if (existing != null) return existing
        val initial = ProfileRules.newProfile("kid-1", "Explorer")
        dao.upsert(encode(initial))
        return initial
    }

    suspend fun save(profile: ChildProfile) = dao.upsert(encode(profile))

    suspend fun createProfile(name: String, avatar: String? = null): ChildProfile? {
        val current = profiles()
        if (current.size >= ProfileRules.MAX_CHILDREN) return null
        val selectedAvatar = avatar ?: ProfileRules.avatars.firstOrNull { candidate -> current.none { it.avatar == candidate } }
            ?: ProfileRules.avatars.first()
        val id = "kid-" + java.util.UUID.randomUUID().toString()
        return ProfileRules.newProfile(id, name, selectedAvatar).also { dao.upsert(encode(it)) }
    }

    suspend fun renameProfile(id: String, name: String, avatar: String) {
        val current = profile(id) ?: return
        val safeAvatar = avatar.takeIf { it in ProfileRules.avatars } ?: current.avatar
        save(current.copy(name = name.trim().take(20).ifBlank { current.name }, avatar = safeAvatar))
    }

    suspend fun removeProfile(id: String): Boolean {
        if (dao.count() <= 1 || profile(id) == null) return false
        dao.deleteById(id)
        return true
    }

    suspend fun replaceProfiles(profiles: List<ChildProfile>) {
        require(profiles.isNotEmpty()) { "At least one child profile must remain." }
        require(profiles.size <= ProfileRules.MAX_CHILDREN) { "A maximum of six child profiles is supported." }
        require(profiles.map { it.id }.distinct().size == profiles.size) { "Profile IDs must be unique." }
        dao.replaceAll(profiles.map(::encode))
    }

    private fun encode(profile: ChildProfile) = ChildProfileEntity(
        id = profile.id, name = profile.name, avatar = profile.avatar,
        track = profile.track.name, payload = gson.toJson(profile),
        updatedAtEpochMs = System.currentTimeMillis()
    )

    private fun decode(entity: ChildProfileEntity): ChildProfile? =
        runCatching { gson.fromJson(entity.payload, ChildProfile::class.java) }.getOrNull()
}
