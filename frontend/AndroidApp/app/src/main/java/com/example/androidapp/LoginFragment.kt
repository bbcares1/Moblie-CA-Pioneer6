package com.example.androidapp

import android.content.Intent
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.lifecycle.lifecycleScope
import com.example.androidapp.databinding.FragmentAuthBinding
import com.example.androidapp.model.LoginRequest
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.Login.LoginRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

class LoginFragment : Fragment(R.layout.fragment_auth) {  // Authors: Owen and Ryan
    private val binding get() = FragmentAuthBinding.bind(requireView())
    private lateinit var storage: TokenStorage
    private val loginRepo = LoginRepository()
    private var isPasswordVisible = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        storage = TokenStorage(requireContext())
        isPasswordVisible = false
        initComponent()
        binding.switchAuth.setOnClickListener {
            findNavController().navigate(R.id.toSignup)
        }
        val state = findNavController().currentBackStackEntry!!.savedStateHandle
        state.getLiveData<String>("registered").observe(viewLifecycleOwner) { account ->
            state.remove<String>("registered")
            binding.editTextAccount.setText(account)
            binding.editTextPassword.text.clear()
            binding.textError.visibility = View.GONE
            Toast.makeText(requireContext(), R.string.signup_done, Toast.LENGTH_LONG).show()
        }

        setLoading(true)
        viewLifecycleOwner.lifecycleScope.launch {
            val token = withContext(Dispatchers.IO) { storage.readToken() }
            if (token.isNotBlank()) openDashboard() else setLoading(false)
        }
    }

    private fun initComponent() {
        binding.btnLogin.setOnClickListener { login() }
        binding.btnshow.setOnClickListener { show() }
        binding.editTextPassword.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_DONE) binding.btnLogin.performClick() else false
        }
    }

    private fun login() {
        if (!binding.btnLogin.isEnabled) return
        val account = binding.editTextAccount.text.toString().trim()
        val password = binding.editTextPassword.text.toString()
        if (account.isBlank() || password.isBlank()) {
            showError(R.string.jwt_missing_login)
            return
        }

        performLogin(LoginRequest(accountNumber = account, password = password))
    }

    private fun performLogin(request: LoginRequest) {
        binding.textError.visibility = View.GONE
        setLoading(true)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = loginRepo.login(request)
                val token = response.body()?.token
                when {
                    response.code() == 401 -> showError(R.string.jwt_invalid_login)
                    !response.isSuccessful || response.body()?.success != true || token.isNullOrBlank() -> showError(R.string.jwt_login_error)
                    else -> {
                        withContext(Dispatchers.IO) { storage.saveToken(token) }
                        binding.editTextPassword.text.clear()
                        openDashboard()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                showError(R.string.jwt_connection_error)
            } catch (_: Exception) {
                showError(R.string.jwt_login_error)
            } finally {
                if (view != null) setLoading(false)
            }
        }
    }

    private fun openDashboard() {
        startActivity(Intent(requireContext(), MainActivity::class.java))
        requireActivity().finish()
    }

    private fun showError(message: Int) {
        binding.textError.setText(message)
        binding.textError.visibility = View.VISIBLE
    }

    private fun show() {
        isPasswordVisible = !isPasswordVisible
        val password = binding.editTextPassword
        password.transformationMethod = if (isPasswordVisible)
            HideReturnsTransformationMethod.getInstance() else PasswordTransformationMethod.getInstance()
        binding.btnshow.setText(if (isPasswordVisible) R.string.hide_password else R.string.show_password)
        password.setSelection(password.text.length)
    }

    private fun setLoading(isLoading: Boolean) {
        binding.switchAuth.isEnabled = !isLoading
        binding.btnLogin.isEnabled = !isLoading
        binding.editTextAccount.isEnabled = !isLoading
        binding.editTextPassword.isEnabled = !isLoading
        binding.btnshow.isEnabled = !isLoading
        binding.progressBarLogin.visibility = if (isLoading) View.VISIBLE else View.GONE
    }
}
