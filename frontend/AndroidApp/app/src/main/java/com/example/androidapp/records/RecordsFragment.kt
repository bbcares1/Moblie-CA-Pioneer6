package com.example.androidapp.records

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.example.androidapp.R
import com.example.androidapp.UpdateActivity
import com.example.androidapp.dashboard.DashboardViewModel
import com.example.androidapp.dashboard.Metric
import com.example.androidapp.databinding.FragmentRecordsBinding
import com.example.androidapp.meals.MEALS_CHANGED
import com.example.androidapp.model.Meal
import com.example.androidapp.model.WellnessRecord
import com.example.androidapp.returnToLogin
import com.google.android.material.tabs.TabLayout

// Authors: Junie
class RecordsFragment : Fragment(R.layout.fragment_records) {
    private val model by viewModels<RecordsViewModel>()
    private val dashboard by navGraphViewModels<DashboardViewModel>(R.id.dashboard_graph)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentRecordsBinding.bind(view)
        val adapter = RecordsAdapter(::open)
        binding.list.adapter = adapter

        setUpTabs(binding)
        binding.retry.setOnClickListener { model.load() }
        binding.addMeal.setOnClickListener { findNavController().navigate(R.id.mealForm) }

        fun render() = render(binding, adapter)
        model.filters.observe(viewLifecycleOwner) { render() }
        model.records.observe(viewLifecycleOwner) { render() }
        parentFragmentManager.setFragmentResultListener(MEALS_CHANGED, viewLifecycleOwner) { _, _ -> model.load() }
    }

    override fun onStart() {
        super.onStart()
        model.load()
    }

    private fun setUpTabs(binding: FragmentRecordsBinding) {
        listOf(R.string.sleep, R.string.exercise, R.string.nutrition).forEach { title ->
            binding.tabs.addTab(binding.tabs.newTab().setText(title), false)
        }
        binding.tabs.getTabAt(checkNotNull(model.filters.value).category.ordinal)?.select()
        binding.tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) =
                model.filter { copy(category = Category.entries[tab.position]) }

            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
    }

    private fun render(binding: FragmentRecordsBinding, adapter: RecordsAdapter) {
        val filters = checkNotNull(model.filters.value)
        val state = checkNotNull(model.records.value)

        
        binding.addMeal.isVisible = filters.category == Category.Nutrition

        val items = if (state is RecordsState.Loaded) {
            buildRecordItems(requireContext(), state, filters, dashboard.current.profile.goals)
        } else {
            emptyList()
        }
        adapter.submitList(items)

        val message = when {
            state is RecordsState.SignedOut -> {
                requireActivity().returnToLogin(R.string.jwt_expired)
                null
            }
            state is RecordsState.Loading -> R.string.loading_records
            state is RecordsState.Failed -> state.message
            items.isEmpty() -> R.string.no_records_found
            else -> null
        }
        binding.message.text = message?.let(::getString)
        binding.message.isVisible = message != null
        binding.retry.isVisible = state is RecordsState.Failed
    }

    private fun open(entry: RecordItem.Entry) {
        when (val item = entry.open) {
            is Meal -> {
                
                val nav = findNavController()
                if (nav.currentDestination?.id == R.id.records) {
                    nav.navigate(R.id.mealDetails, Bundle().apply { putSerializable("meal", item) })
                }
            }
            is WellnessRecord -> edit(entry.metric, item)
        }
    }

    private fun edit(metric: Metric, record: WellnessRecord) {
        startActivity(Intent(requireContext(), UpdateActivity::class.java).apply {
            putExtra("recordId", record.id)
            putExtra("date", record.date)
            if (metric == Metric.Sleep) {
                putExtra("recordType", "sleep")
                putExtra("sleepHours", record.sleepHours)
            } else {
                putExtra("recordType", "exercise")
                putExtra("activity", record.activity)
                record.exerciseMinutes?.let { putExtra("exerciseMinutes", it) }
            }
        })
    }
}