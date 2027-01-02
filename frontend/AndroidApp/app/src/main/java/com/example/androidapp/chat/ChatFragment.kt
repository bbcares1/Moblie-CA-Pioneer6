package com.example.androidapp.chat

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.navGraphViewModels
import androidx.navigation.fragment.findNavController
import com.example.androidapp.R
import com.example.androidapp.dashboard.DashboardViewModel
import com.example.androidapp.dashboard.display
import com.example.androidapp.databinding.FragmentChatBinding
import com.example.androidapp.returnToLogin

// Authors: bbcares1 (chat) and Imran (review and saved recommendations)
class ChatFragment : Fragment(R.layout.fragment_chat) {
    private val chat by activityViewModels<ChatViewModel>()
    private val dashboard by navGraphViewModels<DashboardViewModel>(R.id.dashboard_graph)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentChatBinding.bind(view)
        binding.analyse.setOnClickListener { findNavController().navigate(R.id.goalReview) }
        binding.saved.setOnClickListener { findNavController().navigate(R.id.savedRecommendations) }
        binding.savedRow.setOnClickListener { binding.saved.performClick() }
        binding.compactReview.setOnClickListener { binding.analyse.performClick() }
        dashboard.state.observe(viewLifecycleOwner) {
            val goals = it.profile.goals
            binding.sleepGoal.text = getString(R.string.goal_sleep, goals.sleepHours.display())
            binding.exerciseGoal.text = getString(R.string.goal_exercise, goals.exerciseMinutes)
            binding.goals.text = getString(R.string.compact_goals, goals.sleepHours.display(), goals.exerciseMinutes)
        }
        fun fitHeader() {
            val height = view.height / resources.displayMetrics.density
            val compact = !binding.welcome.isVisible || height < 470
            binding.header.isVisible = height >= 200
            binding.introHeader.isVisible = !compact
            binding.compactHeader.isVisible = compact
        }
        view.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> fitHeader() }
        binding.transcript.addOnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
            if (bottom - top < oldBottom - oldTop) binding.scrollToLatest()
        }

        fun updateSend() {
            binding.send.isEnabled = chat.draft.isNotBlank() && chat.state.value?.sending == false
            binding.send.alpha = if (binding.send.isEnabled) 1f else 0.85f
        }

        binding.question.setText(chat.draft)
        binding.question.setSelection(chat.draft.length)
        binding.question.doAfterTextChanged {
            chat.draft = it.toString()
            updateSend()
        }
        binding.send.setOnClickListener {
            chat.send(chat.draft, dashboard.current.profile.goals)
            binding.question.text.clear()
        }
        listOf(binding.askSleep, binding.askExercise, binding.askMeals).forEach { button ->
            button.setOnClickListener { chat.send(button.text.toString(), dashboard.current.profile.goals) }
        }
        binding.retry.setOnClickListener {
            chat.state.value?.pending?.let { chat.send(it, dashboard.current.profile.goals) }
        }

        chat.state.observe(viewLifecycleOwner) { state ->
            if (state.error == R.string.jwt_expired) {
                requireActivity().returnToLogin(R.string.jwt_expired)
                return@observe
            }
            binding.welcome.isVisible = state.turns.isEmpty() && state.pending == null
            fitHeader()
            binding.messages.removeAllViews()
            state.turns.forEach {
                binding.addBubble(it.question, true)
                binding.addBubble(it.reply, false)
            }
            state.pending?.let { binding.addBubble(it, true) }
            binding.statusRow.isVisible = state.pending != null
            binding.progress.isVisible = state.sending
            binding.retry.isVisible = state.error != null
            binding.status.setText(state.error ?: R.string.chat_wait)
            updateSend()
            if (!binding.welcome.isVisible) binding.scrollToLatest()
        }
    }

    private fun FragmentChatBinding.addBubble(content: String, outgoing: Boolean) {
        val bubble = layoutInflater.inflate(R.layout.chat_bubble, messages, false) as TextView
        bubble.text = content
        bubble.setBackgroundResource(if (outgoing) R.drawable.chat_question else R.drawable.chat_reply)
        bubble.setTextColor(requireContext().getColor(if (outgoing) R.color.on_primary else R.color.ink))
        bubble.updateLayoutParams<LinearLayout.LayoutParams> {
            gravity = if (outgoing) Gravity.END else Gravity.START
            val gap = resources.getDimensionPixelSize(R.dimen.page_margin) * 3
            if (outgoing) marginStart = gap else marginEnd = gap
        }
        messages.addView(bubble)
    }

    private fun FragmentChatBinding.scrollToLatest() {
        transcript.post { transcript.scrollTo(0, transcript.getChildAt(0).height) }
    }
}
