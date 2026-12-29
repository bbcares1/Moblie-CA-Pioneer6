package com.example.androidapp.meals

import android.app.Dialog
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.os.BundleCompat
import androidx.core.view.isVisible
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.androidapp.R
import com.example.androidapp.databinding.DialogMealDetailsBinding
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.model.Meal
import com.example.androidapp.repository.MealRepository
import com.example.androidapp.repository.UpdateResult
import com.example.androidapp.returnToLogin
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

// Author: Junie

internal class MealDetailsFragment : DialogFragment() {
    private lateinit var binding: DialogMealDetailsBinding
    private val meal: Meal by lazy {
        checkNotNull(BundleCompat.getSerializable(requireArguments(), "meal", Meal::class.java))
    }
    private val repository by lazy { MealRepository(TokenStorage(requireContext())) }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        binding = DialogMealDetailsBinding.inflate(layoutInflater)
        binding.calories.text = getString(R.string.kcal_unit, meal.calories)
        binding.dateAndType.text = listOfNotNull(
            meal.date.toReadableDate(),
            meal.typeLabel?.let(::getString)
        ).joinToString(" · ")
        binding.notes.text = meal.notes
        binding.notes.isVisible = !meal.notes.isNullOrBlank()
        if (meal.hasPhoto) loadPhoto()

        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(meal.displayName(requireContext()))
            .setView(binding.root)
            .setNeutralButton(R.string.meal_delete, null)
            .setNegativeButton(R.string.meal_close, null)
            .setPositiveButton(R.string.meal_edit, null)
            .create()
    }

    override fun onStart() {
        super.onStart()
        val dialog = requireDialog() as AlertDialog
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            findNavController().navigate(R.id.editMeal, requireArguments())
        }
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).apply {
            setTextColor(requireContext().getColor(R.color.error))
            setOnClickListener { confirmDelete() }
        }
    }

    private fun loadPhoto() {
        binding.photo.isVisible = true
        lifecycleScope.launch {
            val bitmap = repository.getPhoto(meal.id)?.toBitmap()
            binding.photo.setImageBitmap(bitmap)
            binding.photo.isVisible = bitmap != null
            binding.photoMissing.isVisible = bitmap == null
        }
    }

    private fun confirmDelete() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.meal_delete_title)
            .setMessage(
                getString(
                    R.string.meal_delete_message,
                    meal.displayName(requireContext()),
                    meal.date.toReadableDate()
                )
            )
            .setNegativeButton(R.string.record_cancel, null)
            .setPositiveButton(R.string.meal_delete) { _, _ -> delete() }
            .show()
    }

    private fun delete() {
        setBusy(true)
        binding.status.isVisible = false
        lifecycleScope.launch {
            when (val result = repository.delete(meal.id)) {
                UpdateResult.SAVED -> {
                    Toast.makeText(requireContext(), R.string.meal_deleted, Toast.LENGTH_SHORT).show()
                    parentFragmentManager.setFragmentResult(MEALS_CHANGED, Bundle.EMPTY)
                    findNavController().popBackStack(R.id.mealDetails, true)
                }
                UpdateResult.SIGN_IN -> requireActivity().returnToLogin(R.string.jwt_expired)
                else -> {
                    setBusy(false)
                    binding.status.setText(result.message())
                    binding.status.isVisible = true
                }
            }
        }
    }

    private fun setBusy(busy: Boolean) {
        isCancelable = !busy
        val dialog = requireDialog() as AlertDialog
        listOf(AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL)
            .forEach { dialog.getButton(it).isEnabled = !busy }
    }
}