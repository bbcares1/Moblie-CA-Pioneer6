package com.example.androidapp.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.annotation.LayoutRes
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.example.androidapp.AccountActivity
import com.example.androidapp.R
import com.example.androidapp.databinding.SheetEditorBinding
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import androidx.lifecycle.lifecycleScope
import com.example.androidapp.api.ExerciseRequest
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.repository.ExerciseRepository
import com.example.androidapp.repository.SessionExpiredException
import com.example.androidapp.returnToLogin
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.launch
import retrofit2.HttpException
import androidx.core.view.isVisible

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
internal class ProfileFragment : EditorSheet(editProfile = true)

// Authors: bbcares1 and f11620196-cell
internal class LogRecordFragment : EditorSheet(editProfile = false)

// Authors: bbcares1 and f11620196-cell
internal abstract class EditorSheet(
    private val editProfile: Boolean
) : DashboardSheet(R.layout.sheet_editor) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val (profile, summary) = dashboard.current
        val totals = DailyTotals(summary?.sleepHours ?: 0.0, summary?.exerciseMinutes ?: 0, summary?.calories ?: 0)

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

            if (editProfile) {
                dashboard.save(updatedProfile, updatedTotals, preview = false)
                findNavController().popBackStack()

            } else {
                viewLifecycleOwner.lifecycleScope.launch {
                    binding.save.isEnabled = false

                    try {
                        if (updatedTotals.exerciseMinutes > 0) {
                            val storage = TokenStorage(requireContext())
                            val repository = ExerciseRepository(storage)

                            val request = ExerciseRequest(
                                date = LocalDate.now().toString(),
                                activity = null,
                                exerciseMinutes = updatedTotals.exerciseMinutes,
                                notes = "Daily log"
                            )

                            repository.createExercise(request)
                        }

                        findNavController().popBackStack()

                    } catch (_: SessionExpiredException) {
                        requireActivity().returnToLogin(R.string.jwt_expired)

                    } catch (e: HttpException) {
                        binding.hint.setText(
                            when (e.code()) {
                                400 -> R.string.exercise_daily_limit_error
                                503 -> R.string.exercise_service_unavailable
                                else -> R.string.exercise_save_error
                            }
                        )
                        binding.hint.isVisible = true

                    } catch (_: IOException) {
                        binding.hint.setText(R.string.exercise_network_error)
                        binding.hint.isVisible = true

                    } finally {
                        if (isAdded) {
                            binding.save.isEnabled = true
                        }
                    }
                }
            }
        }

        // Set Exercise input to zero when opening Log record.
        if (!editProfile) {
            binding.exerciseMinutes.setText("0")
        }
    }
}