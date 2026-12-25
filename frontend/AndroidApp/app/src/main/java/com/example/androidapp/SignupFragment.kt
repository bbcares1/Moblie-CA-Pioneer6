package com.example.androidapp

import android.os.Bundle
import android.text.method.PasswordTransformationMethod
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.androidapp.Login.LoginRepository
import com.example.androidapp.databinding.FragmentAuthBinding
import com.example.androidapp.model.RegisterRequest
import kotlinx.coroutines.launch
import java.io.IOException

class SignupFragment : Fragment(R.layout.fragment_auth) {
    private val repository = LoginRepository()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val ui = FragmentAuthBinding.bind(view)
        val nav = findNavController()
        with(ui) {
            textWelcome.setText(R.string.signup_title)
            textSubtitle.setText(R.string.signup_hint)
            btnLogin.setText(R.string.signup_title)
            switchAuth.setText(R.string.signin_link)
            switchAuth.setOnClickListener { nav.popBackStack() }
            confirmPassword.visibility = View.VISIBLE
            nameFields.visibility = View.VISIBLE
            editTextPassword.imeOptions = EditorInfo.IME_ACTION_NEXT
            editTextAccount.setAutofillHints("newUsername")
            editTextPassword.setAutofillHints("newPassword")
            btnshow.setOnClickListener {
                val show = editTextPassword.transformationMethod is PasswordTransformationMethod
                for (field in listOf(editTextPassword, confirmPassword)) {
                    field.transformationMethod = if (show) null else PasswordTransformationMethod.getInstance()
                    field.setSelection(field.length())
                }
                btnshow.setText(if (show) R.string.hide_password else R.string.show_password)
            }
            confirmPassword.setOnEditorActionListener { _, action, _ ->
                action == EditorInfo.IME_ACTION_DONE && btnLogin.isEnabled && btnLogin.performClick()
            }
            btnLogin.setOnClickListener { register(ui) }
        }
    }

    private fun register(ui: FragmentAuthBinding) = with(ui) {
        val account = editTextAccount.text.toString().trim()
        val given = givenName.text.toString().trim()
        val family = familyName.text.toString().trim()
        val password = editTextPassword.text.toString()
        fun error(message: Int) {
            textError.setText(message)
            textError.visibility = View.VISIBLE
        }
        if (given.isBlank() || family.isBlank() || given.length > 50 || family.length > 50)
            return@with error(R.string.signup_names_required)
        if (account.length !in 1..20 || password.isBlank() || password.length !in 8..128)
            return@with error(R.string.signup_hint)
        if (password != confirmPassword.text.toString())
            return@with error(R.string.signup_mismatch)

        fun loading(active: Boolean) {
            listOf(btnLogin, switchAuth, givenName, familyName, editTextAccount, editTextPassword, confirmPassword, btnshow)
                .forEach { it.isEnabled = !active }
            progressBarLogin.visibility = if (active) View.VISIBLE else View.GONE
        }
        textError.visibility = View.GONE
        loading(true)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = repository.register(RegisterRequest(account, password, given, family))
                when (response.code()) {
                    201 -> {
                        val nav = findNavController()
                        nav.previousBackStackEntry?.savedStateHandle?.set("registered", account)
                        nav.popBackStack()
                    }
                    400 -> error(R.string.signup_hint)
                    409 -> error(R.string.signup_taken)
                    503 -> error(R.string.signup_unavailable)
                    else -> error(R.string.jwt_request_error)
                }
            } catch (_: IOException) {
                error(R.string.jwt_connection_error)
            } finally {
                loading(false)
            }
        }
        Unit
    }
}
