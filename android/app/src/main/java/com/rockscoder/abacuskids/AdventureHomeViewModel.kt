package com.rockscoder.abacuskids

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rockscoder.abacuskids.domain.ChildProfile
import com.rockscoder.abacuskids.domain.Curriculum
import com.rockscoder.abacuskids.domain.LessonDefinition
import com.rockscoder.abacuskids.domain.LessonEngine
import com.rockscoder.abacuskids.domain.ProfileRules
import com.rockscoder.abacuskids.domain.LessonResultData
import com.rockscoder.abacuskids.domain.LessonSessionResult
import com.rockscoder.abacuskids.domain.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.max

data class AdventureHomeState(
    val loading: Boolean = true,
    val profiles: List<ChildProfile> = emptyList(),
    val activeProfile: ChildProfile? = null,
    val nextLesson: LessonDefinition? = null,
    val trackLessons: List<LessonDefinition> = emptyList(),
    val visibleStreak: Int = 0,
    val todayMinutes: Int = 0,
    val error: String? = null
) {
    val completedCount: Int get() = activeProfile?.completed?.count { id -> trackLessons.any { it.id == id } } ?: 0
    val progressPercent: Int get() = if (trackLessons.isEmpty()) 0 else (completedCount * 100 / trackLessons.size)
    val remainingSeconds: Int get() = activeProfile?.let { profile ->
        val limit = profile.dailyLimitMin ?: return Int.MAX_VALUE
        max(0, limit * 60 - (profile.time[LocalDate.now().toString()]?.seconds ?: 0))
    } ?: Int.MAX_VALUE
    val dailyLimitReached: Boolean get() = remainingSeconds <= 0
}

class AdventureHomeViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(AdventureHomeState())
    val state: StateFlow<AdventureHomeState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { container.initialize() }
                .onFailure { _state.value = AdventureHomeState(loading = false, error = it.message ?: "Could not load profiles.") }
            combine(container.profiles.observeProfiles(), container.settings.settings) { profiles, settings ->
                val active = profiles.firstOrNull { it.id == settings.activeProfileId } ?: profiles.firstOrNull()
                val today = LocalDate.now().toString()
                val lessons = active?.let { Curriculum.forTrack(it.track) }.orEmpty()
                val unlocked = active?.let {
                    LessonEngine.unlockedIds(lessons, it.completed.toSet()) + it.unlockedOverride
                }.orEmpty()
                AdventureHomeState(
                    loading = false,
                    profiles = profiles,
                    activeProfile = active,
                    nextLesson = lessons.firstOrNull { it.id !in active?.completed.orEmpty() && it.id in unlocked },
                    trackLessons = lessons,
                    visibleStreak = active?.let { ProfileRules.visibleStreak(it.streak, today) } ?: 0,
                    todayMinutes = ((active?.time?.get(today)?.seconds ?: 0) / 60)
                )
            }.collect { _state.value = it }
        }
    }

    fun selectProfile(id: String) {
        viewModelScope.launch {
            if (!container.selectActiveProfile(id)) _state.value = _state.value.copy(error = "That profile is no longer available.")
        }
    }

    fun createProfile(name: String) {
        viewModelScope.launch {
            if (_state.value.profiles.size >= ProfileRules.MAX_CHILDREN) {
                _state.value = _state.value.copy(error = "You can create up to six child profiles.")
                return@launch
            }
            val created = container.profiles.createProfile(name)
            if (created == null) _state.value = _state.value.copy(error = "Could not create this profile.")
            else container.selectActiveProfile(created.id)
        }
    }

    fun setTrack(track: Track) {
        viewModelScope.launch {
            val profile = _state.value.activeProfile ?: return@launch
            if (profile.track != track) container.profiles.save(profile.copy(track = track))
        }
    }

    fun recordLessonResult(lessonId: String, result: LessonSessionResult, elapsedSeconds: Int) {
        viewModelScope.launch {
            val profile = container.profiles.profile(_state.value.activeProfile?.id ?: return@launch) ?: return@launch
            val updated = ProfileRules.applyLesson(
                profile,
                lessonId,
                LessonResultData(result.stars, result.mastered, result.correctCount, result.total),
                LocalDate.now().toString()
            )
            val timed = ProfileRules.addTime(updated, LocalDate.now().toString(), elapsedSeconds)
            container.profiles.save(timed)
        }
    }

    fun recordTimeSpent(elapsedSeconds: Int) {
        viewModelScope.launch {
            val id = _state.value.activeProfile?.id ?: return@launch
            val profile = container.profiles.profile(id) ?: return@launch
            container.profiles.save(ProfileRules.addTime(profile, LocalDate.now().toString(), elapsedSeconds))
        }
    }

    fun dismissError() { _state.value = _state.value.copy(error = null) }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(AdventureHomeViewModel::class.java))
            return AdventureHomeViewModel(container) as T
        }
    }
}
