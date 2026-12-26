package com.example.androidapp.dashboard

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.LayoutRes
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.example.androidapp.AccountActivity
import com.example.androidapp.R
import com.example.androidapp.UpdateActivity
import com.example.androidapp.databinding.SheetEditorBinding
import com.example.androidapp.databinding.SheetHistoryBinding
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.model.Meal
import com.example.androidapp.model.WellnessRecord
import com.example.androidapp.repository.SessionExpiredException
import com.example.androidapp.repository.WellnessRepository
import com.example.androidapp.returnToLogin
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import com.example.androidapp.repository.ExerciseRepository
import com.example.androidapp.model.ExerciseRecord

// Authors: bbcares1 and f11620196-cell
internal abstract class DashboardSheet(@LayoutRes layout: Int) :
    BottomSheetDialogFragment(layout) {

    protected val dashboard by navGraphViewModels<DashboardViewModel>(
        R.id.dashboard_graph
    )

    override fun onStart() {
        super.onStart()
        (requireDialog() as BottomSheetDialog).behavior.state =
            BottomSheetBehavior.STATE_EXPANDED
    }
}

// Authors: bbcares1 and f11620196-cell
internal class RecordsFragment : HistorySheet(meals = false)

// Authors: bbcares1 and f11620196-cell
internal class MealsFragment : HistorySheet(meals = true)

// Author: f11620196-cell

internal abstract class HistorySheet(
    private val meals: Boolean
) : DashboardSheet(R.layout.sheet_history) {

    private var reload: (() -> Unit)? = null

    private val editRecord =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) {
            if (it.resultCode == Activity.RESULT_OK) {
                reload?.invoke()
            }
        }

    override fun onDestroyView() {
        reload = null
        super.onDestroyView()
    }

    // Edit old Sleep / Exercise records
    // Edit Sleep records only
    private fun edit(record: WellnessRecord) {

        if (record.sleepHours == null) {
            return
        }

        editRecord.launch(
            Intent(requireContext(), UpdateActivity::class.java).apply {
                putExtra("recordId", record.id)
                putExtra("recordType", "sleep")
                putExtra("date", record.date)
                putExtra("sleepHours", record.sleepHours)
            }
        )
    }

    // Edit new Exercise records
    private fun edit(record: ExerciseRecord) {
        editRecord.launch(
            Intent(requireContext(), UpdateActivity::class.java).apply {
                putExtra("recordId", record.id)
                putExtra("recordType", "exercise")
                putExtra("date", record.date)
                putExtra("activity", record.activity)
                putExtra("exerciseMinutes", record.exerciseMinutes)
                putExtra("notes", record.notes)
            }
        )
    }

    // Edit Nutrition records
    private fun edit(meal: Meal) {
        editRecord.launch(
            Intent(requireContext(), UpdateActivity::class.java).apply {
                putExtra("recordId", meal.id)
                putExtra("recordType", "nutrition")
                putExtra("date", meal.date)
                putExtra("name", meal.name)
                putExtra("calories", meal.calories)
            }
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {

        val binding = SheetHistoryBinding.bind(view)

        val storage = TokenStorage(requireContext())
        val repository = WellnessRepository(storage)
        val exerciseRepository = ExerciseRepository(storage)

        val category = arguments?.getString("category")

        var loaded = false

        var allRecords: List<WellnessRecord> = emptyList()
        var allMeals: List<Meal> = emptyList()
        var allExercises: List<ExerciseRecord> = emptyList()

        var fromDate: LocalDate? = null
        var toDate: LocalDate? = null
        var newestFirst = true

        binding.title.setText(
            when {
                meals -> R.string.meals
                category == "sleep" -> R.string.sleep
                category == "exercise" -> R.string.exercise
                else -> R.string.records
            }
        )
        // Show Add Exercise button only in Exercise history
        binding.addExercise.visibility =
            if (!meals && category == "exercise") {
                View.VISIBLE
            } else {
                View.GONE
            }

        // Filter records
        fun applyFilters() {

            if (!loaded) return

            val start = fromDate
            val end = toDate

            if (start != null && end != null && start > end) {
                binding.rows.removeAllViews()
                binding.subtitle.setText(R.string.record_date_order)
                return
            }

            binding.subtitle.setText(R.string.record_tap_to_edit)

            val keyword = binding.searchInput.text
                .toString()
                .trim()

            if (meals) {

                val filteredMeals = allMeals.filter { meal ->

                    val date = runCatching {
                        LocalDate.parse(meal.date.take(10))
                    }.getOrNull()

                    val matchesDate = date != null &&
                            (start == null || date >= start) &&
                            (end == null || date <= end)

                    val matchesKeyword =
                        meal.name.contains(keyword, ignoreCase = true)

                    matchesDate && matchesKeyword
                }

                binding.bindMealHistory(
                    meals = filteredMeals,
                    dailyGoal = dashboard.current.profile.goals.calories,
                    newestFirst = newestFirst,
                    showDailyTotal = keyword.isBlank(),
                    onEdit = ::edit
                )

            } else if (category == "exercise") {

                val filteredExercises = allExercises.filter { record ->

                    val date = runCatching {
                        LocalDate.parse(record.date.take(10))
                    }.getOrNull()

                    val matchesDate = date != null &&
                            (start == null || date >= start) &&
                            (end == null || date <= end)

                    val searchableText = listOfNotNull(
                        record.activity,
                        record.notes,
                        getString(R.string.exercise_label)
                    ).joinToString(" ")

                    val matchesKeyword =
                        searchableText.contains(keyword, ignoreCase = true)

                    matchesDate && matchesKeyword
                }

                binding.bindExerciseHistory(
                    records = filteredExercises,
                    newestFirst = newestFirst,
                    onEdit = ::edit
                )

            } else {


                val filteredRecords = allRecords.filter { record ->

                    val date = runCatching {
                        LocalDate.parse(record.date.take(10))
                    }.getOrNull()

                    val matchesDate = date != null &&
                            (start == null || date >= start) &&
                            (end == null || date <= end)

                    val searchableText = listOfNotNull(
                        record.notes,
                        getString(R.string.sleep_keyword)
                    ).joinToString(" ")

                    val matchesKeyword =
                        searchableText.contains(keyword, ignoreCase = true)

                    record.sleepHours != null && matchesDate && matchesKeyword
                }

                // Filter Exercise records
                val filteredExercises = allExercises.filter { record ->

                    val date = runCatching {
                        LocalDate.parse(record.date.take(10))
                    }.getOrNull()

                    val matchesDate = date != null &&
                            (start == null || date >= start) &&
                            (end == null || date <= end)

                    val searchableText = listOfNotNull(
                        record.activity,
                        record.notes,
                        getString(R.string.exercise_label)
                    ).joinToString(" ")

                    val matchesKeyword =
                        searchableText.contains(keyword, ignoreCase = true)

                    matchesDate && matchesKeyword
                }

                binding.bindRecordHistory(
                    records = filteredRecords,
                    exercises = filteredExercises,
                    sleepGoal = dashboard.current.profile.goals.sleepHours,
                    exerciseGoal = dashboard.current.profile.goals.exerciseMinutes,
                    newestFirst = newestFirst,
                    onEditSleep = ::edit,
                    onEditExercise = ::edit
                )
            }
        }

        // Date picker
        fun showDatePicker(
            initialDate: LocalDate?,
            onSelected: (LocalDate) -> Unit
        ) {
            val date = initialDate ?: LocalDate.now()

            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    onSelected(LocalDate.of(year, month + 1, day))
                },
                date.year,
                date.monthValue - 1,
                date.dayOfMonth
            ).show()
        }

        binding.startDate.setOnClickListener {
            showDatePicker(fromDate) { selectedDate ->
                fromDate = selectedDate
                binding.startDate.text = selectedDate.toString()
                applyFilters()
            }
        }

        binding.endDate.setOnClickListener {
            showDatePicker(toDate) { selectedDate ->
                toDate = selectedDate
                binding.endDate.text = selectedDate.toString()
                applyFilters()
            }
        }

        // Sorting
        binding.sortOrder.text = getString(R.string.newest_first)

        binding.sortOrder.setOnClickListener {

            newestFirst = !newestFirst

            binding.sortOrder.text = getString(
                if (newestFirst) {
                    R.string.newest_first
                } else {
                    R.string.oldest_first
                }
            )

            applyFilters()
        }

        // Clear filters
        binding.clearFilters.setOnClickListener {

            fromDate = null
            toDate = null

            binding.startDate.setText(R.string.from_date)
            binding.endDate.setText(R.string.to_date)
            binding.searchInput.setText("")

            applyFilters()
        }

        binding.searchInput.doAfterTextChanged {
            applyFilters()
        }

        binding.editToday.setOnClickListener {
            findNavController().navigate(R.id.editTodayFromHistory)
        }
        binding.addExercise.setOnClickListener {
            editRecord.launch(
                Intent(requireContext(), UpdateActivity::class.java).apply {
                    putExtra("recordId", -1)
                    putExtra("recordType", "exercise")
                    putExtra("date", LocalDate.now().toString())
                }
            )
        }

        // Load history
        fun loadHistory() {

            loaded = false

            binding.rows.removeAllViews()
            binding.subtitle.setText(R.string.loading_records)

            viewLifecycleOwner.lifecycleScope.launch {

                try {

                    if (meals) {

                        allMeals = repository.getMeals()

                    } else {

                        when (category) {

                            "sleep" -> {
                                allRecords = repository.getSleepRecords()
                            }

                            "exercise" -> {
                                allExercises =
                                    exerciseRepository.getExercises()
                            }

                            else -> {
                                allRecords = repository.getSleepRecords()
                                allExercises = exerciseRepository.getExercises()
                            }
                        }
                    }

                    loaded = true
                    applyFilters()

                } catch (e: CancellationException) {

                    throw e

                } catch (_: SessionExpiredException) {

                    requireActivity().returnToLogin(R.string.jwt_expired)

                } catch (e: HttpException) {

                    binding.subtitle.setText(
                        if (e.code() == 503)
                            R.string.records_unavailable
                        else
                            R.string.records_failed
                    )

                } catch (_: Exception) {

                    binding.subtitle.setText(R.string.records_failed)
                }
            }
        }

        reload = ::loadHistory
        loadHistory()
    }
}
// Authors: bbcares1 and f11620196-cell
internal class ProfileFragment : EditorSheet(editProfile = true)

// Authors: bbcares1 and f11620196-cell
internal class LogRecordFragment : EditorSheet(editProfile = false)

// Authors: bbcares1 and f11620196-cell
internal abstract class EditorSheet(
    private val editProfile: Boolean
) : DashboardSheet(R.layout.sheet_editor) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val (profile, totals) = dashboard.current

        val binding = SheetEditorBinding.bind(view)

        if (editProfile) {
            binding.accountButton.visibility = View.VISIBLE
            binding.accountButton.setOnClickListener {
                startActivity(
                    Intent(requireContext(), AccountActivity::class.java)
                )
            }
        }

        binding.bindEditor(
            profile,
            totals,
            editProfile
        ) { updatedProfile, updatedTotals ->

            dashboard.save(
                updatedProfile,
                updatedTotals,
                preview = !editProfile
            )

            findNavController().popBackStack()
        }
    }
}
