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

// Author: Tai Yu Ko
internal data class ProfileEditorDraft(
    val name: String,
    val heightCm: String,
    val weightKg: String,
    val sleepGoalHours: String,
    val exerciseGoalMinutes: String,
    val nutritionGoalCalories: String
) : Serializable {
    companion object {
        fun from(profile: Profile) = ProfileEditorDraft(
            name = profile.name,
            heightCm = profile.heightCm.takeIf { it > 0 }?.display().orEmpty(),
            weightKg = profile.weightKg.takeIf { it > 0 }?.display().orEmpty(),
            sleepGoalHours = profile.goals.sleepHours.display(),
            exerciseGoalMinutes = profile.goals.exerciseMinutes.toString(),
            nutritionGoalCalories = profile.goals.calories.toString()
        )
    }
}

// Authors: bbcares1 and Ryan
internal class DashboardViewModel(savedState: SavedStateHandle) : ViewModel() {
    private val session = savedState.getLiveData("dashboard", DashboardState())
    private val editorDraft = savedState.getLiveData<ProfileEditorDraft?>("profile_editor_draft", null)
    val state: LiveData<DashboardState> = session
    val current: DashboardState get() = checkNotNull(session.value)
    val currentProfileDraft: ProfileEditorDraft? get() = editorDraft.value

    fun saveProfile(profile: Profile) {
        session.value = current.copy(profile = profile)
    }

    fun saveProfileDraft(draft: ProfileEditorDraft) {
        editorDraft.value = draft
    }

    fun clearProfileDraft() {
        editorDraft.value = null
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
