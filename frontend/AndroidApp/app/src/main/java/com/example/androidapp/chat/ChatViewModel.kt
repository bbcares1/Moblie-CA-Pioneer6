package com.example.androidapp.chat

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.androidapp.BuildConfig
import com.example.androidapp.R
import com.example.androidapp.dashboard.DailyTotals
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.repository.SessionExpiredException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

// Author: bbcares1
internal data class ChatState(
    val turns: List<ChatTurn> = emptyList(),
    val pending: String? = null,
    val error: Int? = null
) {
    val sending get() = pending != null && error == null
}

// Lives with MainActivity. Logout clears the task. No transcript is written to saved state.
// Author: bbcares1
internal class ChatViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = ChatRepository(TokenStorage(app))
    private val current = MutableLiveData(ChatState())
    val state: LiveData<ChatState> = current
    var draft = ""

    fun send(text: String, goals: DailyTotals) {
        val before = checkNotNull(current.value)
        val question = text.trim()
        if (before.sending || question.isEmpty()) return
        val waiting = ChatState(before.turns, question)
        current.value = waiting
        viewModelScope.launch {
            try {
                val result = repository.ask(question, goals, before.turns)
                if (BuildConfig.DEBUG) Log.d("WellnessChat", "Request ID: ${result.requestId}")
                current.value = ChatState(before.turns + ChatTurn(question, requireNotNull(result.reply)))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val error = when (e) {
                    is SessionExpiredException -> R.string.jwt_expired
                    is SocketTimeoutException -> R.string.chat_timeout
                    is HttpException -> when (e.code()) {
                        502 -> R.string.chat_unavailable
                        503 -> R.string.records_unavailable
                        504 -> R.string.chat_timeout
                        else -> R.string.chat_failed
                    }
                    is IOException -> R.string.chat_offline
                    else -> R.string.chat_failed
                }
                current.value = waiting.copy(error = error)
            }
        }
    }
}
