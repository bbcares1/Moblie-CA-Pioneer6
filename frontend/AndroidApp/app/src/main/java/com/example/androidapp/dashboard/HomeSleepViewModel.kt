package com.example.androidapp.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.model.UpdateRecordDto
import com.example.androidapp.repository.SessionExpiredException
import com.example.androidapp.repository.SleepRepository
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

// Author: Jia
internal class HomeSleepViewModel(app: Application) : AndroidViewModel(app) {
    enum class State { IDLE, SAVING, SAVED, EXPIRED, ERROR }

    private val repository = SleepRepository(TokenStorage(app))
    private val result = MutableLiveData(State.IDLE)
    val state: LiveData<State> = result

    fun save(hours: Double, notes: String) {
        if (result.value != State.IDLE && result.value != State.ERROR) return
        result.value = State.SAVING
        viewModelScope.launch {
            result.value = try {
                repository.create(UpdateRecordDto.Sleep(LocalDate.now().toString(), hours, notes.trim().ifEmpty { null }))
                State.SAVED
            } catch (e: CancellationException) {
                throw e
            } catch (_: SessionExpiredException) {
                State.EXPIRED
            } catch (_: Exception) {
                State.ERROR
            }
        }
    }
}
