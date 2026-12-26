package com.example.androidapp.dashboard

import androidx.lifecycle.LiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import java.io.Serializable
import com.example.androidapp.R
import com.example.androidapp.model.DailySummary

// Authors: bbcares1 and Ryan
internal data class DashboardState(
    val profile: Profile = Profile(),
    val totals: DailySummary? = null,
    val status: Int = R.string.loading_records
) : Serializable

// Authors: bbcares1 and Ryan
internal class DashboardViewModel(savedState: SavedStateHandle) : ViewModel() {
    private val session = savedState.getLiveData("dashboard", DashboardState())
    val state: LiveData<DashboardState> = session
    val current: DashboardState get() = checkNotNull(session.value)

    fun save(profile: Profile, totals: DailyTotals, preview: Boolean) {
        session.value = if (preview) {
            val values = DailySummary(totals.sleepHours, totals.exerciseMinutes, totals.calories)
            DashboardState(profile, values, R.string.preview_only)
        } else {
            current.copy(profile = profile)
        }
    }

    fun showAccount(username: String) {
        if (current.profile.name.isBlank()) {
            session.value = current.copy(profile = current.profile.copy(name = username))
        }
    }

    fun showToday(totals: DailySummary?, status: Int) {
        session.value = current.copy(totals = totals, status = status)
    }
}
