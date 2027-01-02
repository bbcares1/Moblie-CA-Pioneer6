package com.example.androidapp.records

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

// Author: Imran
// Each editor owns one pending request, even when Android recreates the dialog.
internal class RecordSaveViewModel : ViewModel() {
    val saving = MutableLiveData(false)
    val saved = MutableLiveData<Int>()
    val failure = MutableLiveData<Exception?>()

    fun submit(message: Int, write: suspend () -> Unit) {
        if (saving.value == true) return
        saving.value = true
        viewModelScope.launch {
            try {
                write()
                saved.value = message
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                saving.value = false
                failure.value = e
            }
        }
    }
}
