package com.example.androidapp.dashboard

import androidx.lifecycle.LiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import java.io.Serializable
import java.time.LocalDate
import com.example.androidapp.R
import com.example.androidapp.jwt.Profile as AccountProfile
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

    fun saveProfile(profile: Profile) {
        session.value = current.copy(profile = profile)
    }

    fun showAccount(account: AccountProfile) {
        val name = account.dashboardName(current.profile.name)
        if (current.profile.name != name) {
            session.value = current.copy(profile = current.profile.copy(name = name))
        }
    }

    fun showToday(totals: DailySummary?, status: Int) {
        session.value = current.copy(totals = totals, status = status)
    }

    // A failed refresh keeps the totals already loaded today instead of clearing the cards.
    fun showFailure(status: Int) {
        val today = LocalDate.now().toString()
        session.value = current.copy(totals = current.totals?.takeIf { it.date == today }, status = status)
    }
}