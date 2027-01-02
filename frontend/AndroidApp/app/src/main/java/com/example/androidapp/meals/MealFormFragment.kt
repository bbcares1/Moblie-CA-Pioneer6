package com.example.androidapp.meals

import android.app.DatePickerDialog
import android.view.View
import android.widget.ArrayAdapter
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.example.androidapp.confirmAction
import com.example.androidapp.expandSheet
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.androidapp.R
import com.example.androidapp.databinding.DialogMealFormBinding
import com.example.androidapp.repository.UpdateResult
import com.example.androidapp.returnToLogin
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId


internal const val MEALS_CHANGED = "mealsChanged"
private const val MAX_CALORIES = 99999

// Authors: Junie and Imran

internal class MealFormFragment : BottomSheetDialogFragment(R.layout.dialog_meal_form) {
    private val form by viewModels<MealFormViewModel>()
    private lateinit var binding: DialogMealFormBinding

    private val gallery = registerForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) form.pickPhoto(uri)
    }
    private val camera = registerForActivityResult(TakePicture()) { taken ->
        val uri = form.cameraUri
        if (taken && uri != null) form.pickPhoto(uri)
    }

    override fun onStart() {
        super.onStart()
        expandSheet()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding = DialogMealFormBinding.bind(view)
        binding.mealTypes.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, types))
        binding.mealTypes.setOnClickListener { binding.mealTypes.showDropDown() }
        if (savedInstanceState == null) fillIn()
        binding.title.setText(if (form.meal == null) R.string.add_meal else R.string.edit_meal)
        binding.delete.isVisible = form.meal != null
        binding.delete.setOnClickListener { confirmDelete() }
        binding.save.setOnClickListener { validateAndSave() }
        binding.close.setOnClickListener { dismiss() }
        binding.cancel.setOnClickListener { dismiss() }
        binding.mealDate.setOnClickListener { pickDate() }
        binding.mealCalories.doAfterTextChanged { binding.status.isVisible = false }
        binding.gallery.setOnClickListener {
            gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
        }
        binding.camera.setOnClickListener {
            val uri = newCameraUri(requireContext())
            form.cameraUri = uri
            runCatching { camera.launch(uri) }.onFailure { showStatus(R.string.meal_no_camera) }
        }
        binding.removePhoto.setOnClickListener { form.removePhoto() }

        form.date.observe(viewLifecycleOwner) { binding.mealDate.setText(it.toReadableDate()) }
        form.photo.observe(viewLifecycleOwner) { photo ->
            val bitmap = photo?.toBitmap()
            binding.photo.setImageBitmap(bitmap)
            binding.photoRow.isVisible = bitmap != null
        }
        form.photoFailed.observe(viewLifecycleOwner) { failed -> if (failed) showStatus(R.string.meal_photo_failed) }
        form.result.observe(viewLifecycleOwner, ::showResult)

        form.saving.observe(viewLifecycleOwner) { saving ->
            isCancelable = !saving
            with(binding) {
                listOf(save, delete, cancel, close, camera, gallery, removePhoto, mealTypes,
                    mealDate, mealName, mealCalories, mealNotes).forEach { it.isEnabled = !saving }
                save.setText(when {
                    saving -> R.string.record_saving
                    form.meal == null -> R.string.save_meal
                    else -> R.string.record_save
                })
            }
        }
    }

    private val types = listOf("Breakfast", "Lunch", "Dinner", "Snack")

    private fun fillIn() {
        val meal = form.meal
        if (meal == null) {
            val index = when (LocalTime.now().hour) {
                in 4..10 -> 0
                in 11..15 -> 1
                in 17..21 -> 2
                else -> 3
            }
            binding.mealTypes.setText(types[index], false)
            return
        }
        binding.mealName.setText(meal.name)
        binding.mealCalories.setText(getString(R.string.number_value, meal.calories))
        binding.mealNotes.setText(meal.notes)
        binding.mealTypes.setText(meal.mealType, false)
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
        val validCalories = calories != null && calories in 1..MAX_CALORIES
        if (!validCalories) {
            binding.status.text = getString(R.string.meal_calorie_error, MAX_CALORIES)
            binding.status.isVisible = true
        }
        if (calories == null || !validCalories) return

        val type = binding.mealTypes.text.toString().ifBlank { null }
        form.save(name, calories, type, binding.mealNotes.text.toString().trim())
    }

    private fun confirmDelete() {
        val meal = form.meal ?: return
        requireContext().confirmAction(
            R.string.meal_delete_title,
            getString(R.string.meal_delete_message, meal.displayName(requireContext()), meal.date.toReadableDate()),
            R.string.meal_delete, destructive = true
        ) { form.delete() }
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
}
