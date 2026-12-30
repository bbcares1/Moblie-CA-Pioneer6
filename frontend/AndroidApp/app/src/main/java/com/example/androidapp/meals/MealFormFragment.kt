package com.example.androidapp.meals

import android.app.DatePickerDialog
import android.app.Dialog
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.androidapp.R
import com.example.androidapp.databinding.DialogMealFormBinding
import com.example.androidapp.repository.UpdateResult
import com.example.androidapp.returnToLogin
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId


internal const val MEALS_CHANGED = "mealsChanged"
private const val MAX_CALORIES = 99999

// Author: Junie

internal class MealFormFragment : DialogFragment() {
    private val form by viewModels<MealFormViewModel>()
    private lateinit var binding: DialogMealFormBinding

    private val gallery = registerForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) form.pickPhoto(uri)
    }
    private val camera = registerForActivityResult(TakePicture()) { taken ->
        val uri = form.cameraUri
        if (taken && uri != null) form.pickPhoto(uri)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        binding = DialogMealFormBinding.inflate(layoutInflater)
        if (savedInstanceState == null) fillIn()

        binding.mealDate.setOnClickListener { pickDate() }
        binding.mealCalories.doAfterTextChanged { binding.caloriesLayout.error = null }
        binding.gallery.setOnClickListener {
            gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
        }
        binding.camera.setOnClickListener {
            val uri = newCameraUri(requireContext())
            form.cameraUri = uri
            runCatching { camera.launch(uri) }.onFailure { showStatus(R.string.meal_no_camera) }
        }
        binding.removePhoto.setOnClickListener { form.removePhoto() }

        form.date.observe(this) { binding.mealDate.setText(it.toReadableDate()) }
        form.photo.observe(this) { photo ->
            val bitmap = photo?.toBitmap()
            binding.photo.setImageBitmap(bitmap)
            binding.photo.isVisible = bitmap != null
            binding.removePhoto.isVisible = bitmap != null
        }
        form.photoFailed.observe(this) { failed -> if (failed) showStatus(R.string.meal_photo_failed) }
        form.result.observe(this, ::showResult)

        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (form.meal == null) R.string.add_meal else R.string.edit_meal)
            .setView(binding.root)
            .setNegativeButton(R.string.record_cancel, null)
            .setPositiveButton(R.string.meal_save, null)
            .apply { if (form.meal != null) setNeutralButton(R.string.meal_delete, null) }
            .create()
            .apply { setCanceledOnTouchOutside(false) }
    }

    override fun onStart() {
        super.onStart()
        
        val dialog = requireDialog() as AlertDialog
        val save = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        save.setOnClickListener { validateAndSave() }
        val delete = dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
        delete.setTextColor(requireContext().getColor(R.color.error))
        delete.setOnClickListener { confirmDelete() }
        form.saving.observe(this) { saving ->
            isCancelable = !saving
            save.isEnabled = !saving
            save.setText(if (saving && !form.deleting) R.string.record_saving else R.string.meal_save)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).isEnabled = !saving
            delete.isEnabled = !saving
        }
    }

    private fun fillIn() {
        val meal = form.meal
        if (meal == null) {
            binding.mealTypes.check(
                when (LocalTime.now().hour) {
                    in 4..10 -> R.id.breakfast
                    in 11..15 -> R.id.lunch
                    in 17..21 -> R.id.dinner
                    else -> R.id.snack
                }
            )
            return
        }
        binding.mealName.setText(meal.name)
        binding.mealCalories.setText(meal.calories.toString())
        binding.mealNotes.setText(meal.notes)
        typeChips.firstOrNull { it.second == meal.mealType }?.let { binding.mealTypes.check(it.first) }
    }

    private fun pickDate() {
        val current = LocalDate.parse(form.date.value)
        DatePickerDialog(
            requireContext(),
            { _, year, month, day -> form.date.value = LocalDate.of(year, month + 1, day).toString() },
            current.year, current.monthValue - 1, current.dayOfMonth
        ).apply {
            val tomorrow = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault())
            datePicker.maxDate = tomorrow.toInstant().toEpochMilli() - 1
        }.show()
    }

    private fun validateAndSave() {
        binding.status.isVisible = false
        val name = binding.mealName.text.toString().trim()
        val calories = binding.mealCalories.text.toString().toIntOrNull()
        val validCalories = calories != null && calories in 0..MAX_CALORIES
        if (!validCalories) binding.caloriesLayout.error = getString(R.string.meal_calorie_error, MAX_CALORIES)
        if (calories == null || !validCalories) return

        val type = typeChips.firstOrNull { it.first == binding.mealTypes.checkedChipId }?.second
        form.save(name, calories, type, binding.mealNotes.text.toString().trim())
    }

    private fun confirmDelete() {
        val meal = form.meal ?: return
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
            .setPositiveButton(R.string.meal_delete) { _, _ ->
                binding.status.isVisible = false
                form.delete()
            }
            .show()
    }

    private fun showResult(result: UpdateResult?) {
        when (result) {
            null -> Unit
            UpdateResult.SAVED -> {
                val message = if (form.deleting) R.string.meal_deleted else R.string.meal_saved
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                parentFragmentManager.setFragmentResult(MEALS_CHANGED, Bundle.EMPTY)
                findNavController().popBackStack(R.id.mealForm, true)
            }
            UpdateResult.SIGN_IN -> requireActivity().returnToLogin(R.string.jwt_expired)
            else -> showStatus(result.message())
        }
    }

    private fun showStatus(message: Int) {
        binding.status.setText(message)
        binding.status.isVisible = true
    }

    companion object {
        
        private val typeChips = listOf(
            R.id.breakfast to "Breakfast",
            R.id.lunch to "Lunch",
            R.id.dinner to "Dinner",
            R.id.snack to "Snack"
        )
    }
}