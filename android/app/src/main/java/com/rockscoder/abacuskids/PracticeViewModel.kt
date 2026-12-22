package com.rockscoder.abacuskids

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rockscoder.abacuskids.domain.DrillSummaryData
import com.rockscoder.abacuskids.domain.ProfileRules
import kotlinx.coroutines.launch
import java.time.LocalDate

class PracticeViewModel(private val container: AppContainer) : ViewModel() {
    fun record(summary: DrillSummaryData, elapsedSeconds: Int) {
        viewModelScope.launch {
            val active = container.observeActiveProfile()
            val profile = active.firstOrNull() ?: return@launch
            val updated = ProfileRules.applyDrill(profile, profile.track, summary, LocalDate.now().toString())
            val timed = ProfileRules.addTime(updated, LocalDate.now().toString(), elapsedSeconds)
            container.profiles.save(timed)
        }
    }
}
