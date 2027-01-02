package com.example.androidapp.meals

import android.app.Application
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.model.Meal
import com.example.androidapp.model.MealRequest
import com.example.androidapp.repository.MealRepository
import com.example.androidapp.repository.SessionExpiredException
import com.example.androidapp.repository.UpdateResult
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Author: Junie

internal class MealFormViewModel(app: Application, private val saved: SavedStateHandle) : AndroidViewModel(app) {
    private val repository = MealRepository(TokenStorage(app))

    // The meal to edit comes from the navigation arguments. Null means a new one.
    val meal: Meal? = saved["meal"]
    val date = saved.getLiveData("date", meal?.date?.take(10) ?: LocalDate.now().toString())
    var cameraUri: Uri?
        get() = saved["cameraUri"]
        set(value) { saved["cameraUri"] = value }

    private val _photo = MutableLiveData<ByteArray?>()
    val photo: LiveData<ByteArray?> = _photo
    private var photoChanged = false

    private val _photoFailed = MutableLiveData(false)
    val photoFailed: LiveData<Boolean> = _photoFailed

    private val _saving = MutableLiveData(false)
    val saving: LiveData<Boolean> = _saving
    private val _result = MutableLiveData<UpdateResult?>()
    val result: LiveData<UpdateResult?> = _result
    var deleting = false
        private set

    init {
        if (meal?.hasPhoto == true) viewModelScope.launch {
            try {
                val current = repository.getPhoto(meal.id)
                if (!photoChanged) _photo.value = current
            } catch (_: SessionExpiredException) {
                _result.value = UpdateResult.SIGN_IN
            }
        }
    }

    fun pickPhoto(uri: Uri) {
        viewModelScope.launch {
            val picked = readMealPhoto(getApplication(), uri)
            _photoFailed.value = picked == null
            if (picked != null) {
                photoChanged = true
                _photo.value = picked
            }
        }
    }

    fun removePhoto() {
        photoChanged = true
        _photoFailed.value = false
        _photo.value = null
    }

    fun save(name: String, calories: Int, mealType: String?, notes: String) {
        if (_saving.value == true) return
        deleting = false
        _saving.value = true
        _result.value = null
        viewModelScope.launch {
            val picture = _photo.value.takeIf { photoChanged }
            val request = MealRequest(
                date = checkNotNull(date.value),
                name = name.ifBlank { null },
                calories = calories,
                mealType = mealType,
                notes = notes.ifBlank { null },
                photo = picture?.let {
                    withContext(Dispatchers.Default) { Base64.encodeToString(it, Base64.NO_WRAP) }
                },
                removePhoto = true.takeIf { meal?.hasPhoto == true && photoChanged && picture == null }
            )
            _result.value = repository.save(meal?.id, request)
            _saving.value = false
        }
    }

    fun delete() {
        val id = meal?.id ?: return
        if (_saving.value == true) return
        deleting = true
        _saving.value = true
        _result.value = null
        viewModelScope.launch {
            _result.value = repository.delete(id)
            _saving.value = false
        }
    }
}