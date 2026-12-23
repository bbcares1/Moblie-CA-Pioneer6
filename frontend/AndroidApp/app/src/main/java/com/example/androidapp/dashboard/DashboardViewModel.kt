package com.example.androidapp.dashboard

import androidx.lifecycle.LiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import java.io.Serializable

internal data class DashboardState(
    val profile: Profile = Profile(),
    val totals: DailyTotals = sampleWeek.last()
) : Serializable

internal class DashboardViewModel(savedState: SavedStateHandle) : ViewModel() {
    private val session = savedState.getLiveData("dashboard", DashboardState())
    val state: LiveData<DashboardState> = session
    val current: DashboardState get() = checkNotNull(session.value)

    fun save(profile: Profile, totals: DailyTotals) {
        session.value = DashboardState(profile, totals)
    }
}
