package com.example.androidapp.agent

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.androidapp.R
import com.example.androidapp.dashboard.DailyTotals
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.repository.SessionExpiredException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

// Author: Imran
internal data class AgentState(
    val busy: Boolean = false,
    val review: Review? = null,
    val history: List<Recommendation>? = null,
    val approved: Boolean? = null,
    val error: Int? = null
)

// Author: Imran. One review survives rotation, but never a new login.
internal class AgentViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = AgentRepository(TokenStorage(app))
    private val current = MutableLiveData<AgentState>()
    val state: LiveData<AgentState> = current

    fun load(goals: DailyTotals, history: Boolean) {
        if (current.value?.busy == true) return
        runRequest(AgentState()) {
            if (history) AgentState(history = repository.saved())
            else AgentState(review = repository.review(goals))
        }
    }

    fun decide(approved: Boolean) {
        val before = current.value ?: return
        val id = before.review?.proposalId ?: return
        if (before.busy || before.approved != null) return
        runRequest(before) {
            repository.decide(id, approved)
            before.copy(approved = approved)
        }
    }

    private fun runRequest(before: AgentState, action: suspend () -> AgentState) {
        current.value = before.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                current.value = action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val message = when {
                    e is SessionExpiredException -> R.string.jwt_expired
                    before.review != null -> R.string.agent_decision_error
                    e is IOException -> R.string.chat_offline
                    e is HttpException -> when (e.code()) {
                        424 -> R.string.agent_key_error
                        429 -> R.string.agent_rate_limit
                        503 -> R.string.records_unavailable
                        else -> R.string.agent_unavailable
                    }
                    else -> R.string.agent_unavailable
                }
                current.value = before.copy(error = message)
            }
        }
    }
}
