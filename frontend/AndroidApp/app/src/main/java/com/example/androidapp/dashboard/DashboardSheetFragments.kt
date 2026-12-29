package com.example.androidapp.dashboard

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.LayoutRes
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.viewModels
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
import com.example.androidapp.repository.SleepRepository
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
    private val editRecord = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) reload?.invoke()
    }

    override fun onDestroyView() {
        reload = null
        super.onDestroyView()
    }

    private fun edit(record: WellnessRecord) {
        if (record.sleepHours != null) {
            SleepEditor.open(childFragmentManager, record)
            return
        }
        editRecord.launch(Intent(requireContext(), UpdateActivity::class.java).apply {
            putExtra("recordId", record.id)
            putExtra("date", record.date)
            putExtra("recordType", "exercise")
            putExtra("activity", record.activity)
            record.exerciseMinutes?.let { putExtra("exerciseMinutes", it) }
        })
    }

    private fun edit(meal: Meal) {
        editRecord.launch(Intent(requireContext(), UpdateActivity::class.java).apply {
            putExtra("recordId", meal.id)
            putExtra("recordType", "nutrition")
            putExtra("date", meal.date)
            putExtra("name", meal.name)
            putExtra("calories", meal.calories)
        })
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = SheetHistoryBinding.bind(view)
        val repository = WellnessRepository(TokenStorage(requireContext()))
        val sleep = SleepRepository(TokenStorage(requireContext()))
        val category = arguments?.getString("category")
        var loaded = false

        var allRecords: List<WellnessRecord> = emptyList()
        var allMeals: List<Meal> = emptyList()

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

            } else {
                val filteredRecords = allRecords.filter { record ->

                    val date = runCatching {
                        LocalDate.parse(record.date.take(10))
                    }.getOrNull()

                    val matchesDate = date != null &&
                            (start == null || date >= start) &&
                            (end == null || date <= end)

                    val searchableText = listOfNotNull(
                        record.activity,
                        record.notes,
                        getString(if (record.sleepHours != null) R.string.sleep_keyword else R.string.exercise_label)
                    ).joinToString(" ")

                    val matchesKeyword =
                        searchableText.contains(keyword, ignoreCase = true)

                    matchesDate && matchesKeyword
                }

                binding.bindRecordHistory(
                    records = filteredRecords,
                    sleepGoal = dashboard.current.profile.goals.sleepHours,
                    exerciseGoal = dashboard.current.profile.goals.exerciseMinutes,
                    newestFirst = newestFirst,
                    onEdit = ::edit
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

        var loading: kotlinx.coroutines.Job? = null
        fun loadHistory() {
            loading?.cancel()
            loaded = false
            binding.rows.removeAllViews()
            binding.subtitle.setText(R.string.loading_records)
            loading = viewLifecycleOwner.lifecycleScope.launch {
                try {
                    if (meals) {
                        allMeals = repository.getMeals()
                    } else {
                        allRecords = when (category) {
                            "sleep" -> sleep.list()
                            "exercise" -> repository.getExerciseRecords()
                            else -> sleep.list() + repository.getExerciseRecords()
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
                        if (e.code() == 503) R.string.records_unavailable else R.string.records_failed
                    )
                } catch (_: Exception) {
                    binding.subtitle.setText(R.string.records_failed)
                }
            }
        }
        if (!meals && category != "exercise") {
            binding.addSleep.visibility = View.VISIBLE
            binding.addSleep.setOnClickListener { SleepEditor.open(childFragmentManager) }
            if (category == "sleep") binding.editToday.visibility = View.GONE
            childFragmentManager.setFragmentResultListener("sleepSaved", viewLifecycleOwner) { _, _ ->
                parentFragmentManager.setFragmentResult("sleepChanged", Bundle())
                loadHistory()
            }
        }
        reload = ::loadHistory
        loadHistory()
    }
}

// Authors: bbcares1 and f11620196-cell
internal class ProfileFragment : EditorSheet(editProfile = true)

// Authors: bbcares1 and f11620196-cell
internal class LogRecordFragment : EditorSheet(editProfile = false) {
    private val sleep by viewModels<HomeSleepViewModel>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = SheetEditorBinding.bind(view)
        binding.saveSleep.visibility = View.VISIBLE
        binding.saveSleep.setOnClickListener {
            val hours = binding.sleepHours.readNumber(0.1, 24.0, decimal = true)
                ?: return@setOnClickListener
            sleep.save(hours)
        }
        sleep.state.observe(viewLifecycleOwner) { state ->
            val busy = state == HomeSleepViewModel.State.SAVING
            isCancelable = !busy
            binding.saveSleep.isEnabled = !busy
            binding.saveSleep.setText(if (busy) R.string.saving_sleep else R.string.save_sleep)
            binding.sleepHours.isEnabled = !busy
            binding.exerciseMinutes.isEnabled = !busy
            binding.calories.isEnabled = !busy
            binding.save.visibility = if (busy) View.GONE else View.VISIBLE
            when (state) {
                HomeSleepViewModel.State.SAVED -> {
                    parentFragmentManager.setFragmentResult("sleepChanged", Bundle())
                    findNavController().popBackStack()
                }
                HomeSleepViewModel.State.EXPIRED -> requireActivity().returnToLogin(R.string.jwt_expired)
                HomeSleepViewModel.State.ERROR -> binding.hint.setText(R.string.sleep_error)
                else -> binding.hint.setText(R.string.record_hint)
            }
        }
    }
}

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
                startActivity(Intent(requireContext(), AccountActivity::class.java))
            }
        }
        binding.bindEditor(
            profile,
            totals,
            editProfile
        ) { updatedProfile, updatedTotals ->

            dashboard.save(updatedProfile, updatedTotals, preview = !editProfile)

            findNavController().popBackStack()
        }
    }
}
