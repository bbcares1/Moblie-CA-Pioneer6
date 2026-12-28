package com.example.androidapp.records

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.androidapp.R
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.model.Meal
import com.example.androidapp.model.WellnessRecord
import com.example.androidapp.model.ExerciseRecord
import com.example.androidapp.repository.SessionExpiredException
import com.example.androidapp.repository.SleepRepository
import com.example.androidapp.repository.WellnessRepository
import com.example.androidapp.repository.ExerciseRepository
import java.io.IOException
import java.io.Serializable
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import retrofit2.HttpException

// Author: Junie
internal enum class Category { Sleep, Exercise, Nutrition }

// Author: Junie
internal data class RecordFilters(
    val category: Category = Category.Sleep,
    val from: LocalDate? = null,
    val to: LocalDate? = null,
    val newestFirst: Boolean = true,
    val keyword: String = ""
) : Serializable {
    fun includes(date: String): Boolean {
        val day = runCatching {
            LocalDate.parse(date.take(10))
        }.getOrNull() ?: return false

        return (from == null || day >= from) &&
                (to == null || day <= to)
    }
}

// Authors: Junie and f11620196-cell
internal sealed interface RecordsState {
    data object Loading : RecordsState
    data object SignedOut : RecordsState
    data class Failed(
        @get:StringRes val message: Int
    ) : RecordsState

    data class Loaded(
        val sleep: List<WellnessRecord>,
        val exercise: List<ExerciseRecord>,
        val meals: List<Meal>
    ) : RecordsState
}

// Authors: Junie and f11620196-cell
internal class RecordsViewModel(
    app: Application,
    private val saved: SavedStateHandle
) : AndroidViewModel(app) {

    private val storage = TokenStorage(app)

    private val repository = WellnessRepository(storage)

    private val sleepRepository = SleepRepository(storage)

    private val exerciseRepository = ExerciseRepository(storage)

    private var loading: Job? = null

    val filters: LiveData<RecordFilters> = saved.getLiveData(
        "filters",
        RecordFilters(
            Category.entries.firstOrNull {
                it.name == saved.get<String>("category")
            } ?: Category.Sleep
        )
    )

    private val _records =
        MutableLiveData<RecordsState>(RecordsState.Loading)

    val records: LiveData<RecordsState> = _records

    fun filter(change: RecordFilters.() -> RecordFilters) {
        val current = checkNotNull(filters.value)
        val updated = current.change()

        if (updated != current) {
            saved["filters"] = updated
        }
    }

    fun load() {
        loading?.cancel()

        if (_records.value !is RecordsState.Loaded) {
            _records.value = RecordsState.Loading
        }

        loading = viewModelScope.launch {
            _records.value = try {
                RecordsState.Loaded(
                    sleepRepository.list(),
                    exerciseRepository.getExercises(),
                    repository.getMeals()
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: SessionExpiredException) {
                RecordsState.SignedOut
            } catch (e: HttpException) {
                RecordsState.Failed(
                    if (e.code() == 503)
                        R.string.records_unavailable
                    else
                        R.string.records_failed
                )
            } catch (_: IOException) {
                RecordsState.Failed(R.string.records_failed)
            }
        }
    }
}
