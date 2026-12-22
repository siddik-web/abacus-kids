package com.rockscoder.abacuskids

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rockscoder.abacuskids.data.repository.DeviceSettings
import com.rockscoder.abacuskids.domain.ChildProfile
import com.rockscoder.abacuskids.domain.Curriculum
import com.rockscoder.abacuskids.domain.ProfileRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class ParentDashboardState(
    val profiles: List<ChildProfile> = emptyList(),
    val active: ChildProfile? = null,
    val settings: DeviceSettings = DeviceSettings(),
    val error: String? = null,
    val notice: String? = null
)

class ParentDashboardViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(ParentDashboardState())
    val state: StateFlow<ParentDashboardState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { container.initialize() }
                .onFailure { _state.value = _state.value.copy(error = it.message ?: "Could not load parent settings.") }
            combine(container.profiles.observeProfiles(), container.settings.settings) { profiles, settings ->
                ParentDashboardState(
                    profiles = profiles,
                    active = profiles.firstOrNull { it.id == settings.activeProfileId } ?: profiles.firstOrNull(),
                    settings = settings
                )
            }.collect { next -> _state.value = next.copy(error = _state.value.error, notice = _state.value.notice) }
        }
    }

    fun select(id: String) = action { check(container.selectActiveProfile(id)) { "That child profile is no longer available." } }
    fun add(name: String) = action {
        val profile = container.profiles.createProfile(name) ?: error("You can have up to six child profiles.")
        container.selectActiveProfile(profile.id)
        notice("${profile.name} was added.")
    }
    fun rename(name: String, avatar: String) = action {
        val active = requireActive()
        container.profiles.renameProfile(active.id, name, avatar)
    }
    fun remove(id: String) = action {
        check(container.removeProfile(id)) { "At least one child profile must remain." }
        notice("Child profile removed.")
    }
    fun resetChild() = action {
        val active = requireActive()
        container.profiles.save(ProfileRules.newProfile(active.id, active.name, active.avatar))
        notice("${active.name}'s learning progress was reset.")
    }
    fun resetAll() = action {
        container.profiles.replaceProfiles(listOf(ProfileRules.newProfile("kid-1", "Explorer")))
        container.settings.setActiveProfile("kid-1")
        notice("All child profiles and progress were reset.")
    }
    fun setDailyLimit(minutes: Int?) = action {
        val active = requireActive()
        require(minutes == null || minutes in ProfileRules.limitOptions) { "Choose a supported daily limit." }
        container.profiles.save(active.copy(dailyLimitMin = minutes))
    }
    fun toggleUnlock(lessonId: String) = action {
        val active = requireActive()
        val overrides = if (lessonId in active.unlockedOverride) active.unlockedOverride - lessonId else active.unlockedOverride + lessonId
        container.profiles.save(active.copy(unlockedOverride = overrides))
    }
    fun unlockAll() = action {
        val active = requireActive()
        val ids = Curriculum.forTrack(active.track).map { it.id }
        container.profiles.save(active.copy(unlockedOverride = (active.unlockedOverride + ids).distinct()))
        notice("All ${active.track.name.lowercase()} lessons are unlocked.")
    }
    fun setSound(value: Boolean) = action { container.settings.setSound(value) }
    fun setVoice(value: Boolean) = action { container.settings.setVoice(value) }
    fun setVoiceName(value: String) = action { container.settings.setVoiceName(value) }
    fun setReduceMotion(value: Boolean) = action { container.settings.setReduceMotion(value) }
    fun dismissMessage() { _state.value = _state.value.copy(error = null, notice = null) }

    private fun requireActive(): ChildProfile = _state.value.active ?: error("No active child profile.")
    private fun notice(message: String) { _state.value = _state.value.copy(notice = message) }
    private fun action(block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }.onFailure {
                _state.value = _state.value.copy(error = it.message ?: "The change could not be saved.")
            }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(ParentDashboardViewModel::class.java))
            return ParentDashboardViewModel(container) as T
        }
    }
}
