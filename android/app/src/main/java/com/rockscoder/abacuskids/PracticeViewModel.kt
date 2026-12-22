package com.rockscoder.abacuskids

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rockscoder.abacuskids.domain.DrillSummaryData
import com.rockscoder.abacuskids.domain.ProfileRules
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class PracticeViewModel(private val container: AppContainer) : ViewModel() {
    fun recordTimeSpent(elapsedSeconds: Int) {
        viewModelScope.launch {
            val profile = container.observeActiveProfile().first() ?: return@launch
            container.profiles.save(ProfileRules.addTime(profile, LocalDate.now().toString(), elapsedSeconds))
        }
    }

    fun record(summary: DrillSummaryData, elapsedSeconds: Int) {
        viewModelScope.launch {
            val profile = container.observeActiveProfile().first() ?: return@launch
            val updated = ProfileRules.applyDrill(profile, profile.track, summary, LocalDate.now().toString())
            val timed = ProfileRules.addTime(updated, LocalDate.now().toString(), elapsedSeconds)
            container.profiles.save(timed)
        }
    }
}

class PracticeViewModelFactory(private val container: AppContainer) : androidx.lifecycle.ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(PracticeViewModel::class.java))
        return PracticeViewModel(container) as T
    }
}
