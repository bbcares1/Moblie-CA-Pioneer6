package com.example.androidapp.dashboard

import androidx.lifecycle.LiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import java.io.Serializable
import com.example.androidapp.R

// Authors: bbcares1 and Ryan
internal data class DashboardState(
    val profile: Profile = Profile(),
    val totals: DailyTotals = DailyTotals(0.0, 0, 0),
    val status: Int = R.string.loading_records
) : Serializable

// Authors: bbcares1 and Ryan
internal class DashboardViewModel(savedState: SavedStateHandle) : ViewModel() {
    private val session = savedState.getLiveData("dashboard", DashboardState())
    val state: LiveData<DashboardState> = session
    val current: DashboardState get() = checkNotNull(session.value)

    fun save(profile: Profile, totals: DailyTotals, preview: Boolean) {
        val status = if (preview) R.string.preview_only else current.status
        session.value = DashboardState(profile, totals, status)
    }

    fun showAccount(username: String) {
        if (current.profile.name.isBlank()) {
            session.value = current.copy(profile = current.profile.copy(name = username))
        }
    }

    fun showToday(totals: DailyTotals?, status: Int) {
        session.value = current.copy(totals = totals ?: DailyTotals(0.0, 0, 0), status = status)
    }
}
