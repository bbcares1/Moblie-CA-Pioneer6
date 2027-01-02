package com.example.androidapp.dashboard

import androidx.lifecycle.LiveData
import androidx.lifecycle.SavedStateHandle
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.jwt.authorizedCall
import com.example.androidapp.jwt.createApiService
import com.example.androidapp.repository.ProfileRepository
import com.example.androidapp.repository.SessionExpiredException
import com.example.androidapp.repository.WellnessRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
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

// Authors: bbcares1, Ryan, Tai Yu Ko and Imran
internal class DashboardViewModel(app: Application, savedState: SavedStateHandle) : AndroidViewModel(app) {
    private val storage = TokenStorage(app)
    private val records = WellnessRepository(storage)
    private val profiles = ProfileRepository(storage)
    private var refreshJob: Job? = null
    private val session = savedState.getLiveData("dashboard", DashboardState())
    private val editorDraft = savedState.getLiveData<ProfileEditorDraft?>("profile_editor_draft", null)
    val state: LiveData<DashboardState> = session
    val current: DashboardState get() = checkNotNull(session.value)
    val currentProfileDraft: ProfileEditorDraft? get() = editorDraft.value

    init { refresh() }

    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            try {
                val response = authorizedCall(storage, createApiService()::getProfile)
                    ?: throw SessionExpiredException()
                val account = response.body() ?: throw IOException("Profile unavailable")
                showAccount(account)
                val profile = profiles.getProfile()?.toProfile(current.profile) ?: current.profile
                val summary = records.getToday()
                session.value = current.copy(profile = profile, totals = summary, status = R.string.today_saved)
            } catch (_: SessionExpiredException) {
                showFailure(R.string.jwt_expired)
            } catch (e: HttpException) {
                showFailure(if (e.code() == 503) R.string.no_store else R.string.today_failed)
            } catch (_: IOException) {
                showFailure(R.string.today_failed)
            }
        }
    }

    fun saveProfile(profile: Profile) {
        refreshJob?.cancel()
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

    // A failed refresh keeps the totals already loaded today instead of clearing the cards.
    fun showFailure(status: Int) {
        val today = LocalDate.now().toString()
        session.value = current.copy(totals = current.totals?.takeIf { it.date == today }, status = status)
    }
}
