package com.example.androidapp

import android.content.Intent
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.androidapp.databinding.ActivityLoginBinding
import com.example.androidapp.model.LoginRequest
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.Login.LoginRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

class LoginActivity : AppCompatActivity() {  // Authors: Owen, Ryan and Imran

    private lateinit var binding: ActivityLoginBinding
    private lateinit var storage: TokenStorage

    private val loginRepo = LoginRepository()
    private var isPasswordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        fitAppWindow(binding.root)
        binding.root.setBackgroundResource(R.color.lime)
        binding.root.clipToPadding = false


        storage = TokenStorage(this)

        initComponent()

        setLoading(true)

        lifecycleScope.launch {
            val token = withContext(Dispatchers.IO) {
                storage.readToken()
            }

            if (token.isNotBlank()) {
                openProfile()
            } else {
                setLoading(false)
            }
        }
    }

    private fun initComponent() {

        binding.btnSignup.setOnClickListener {
            SignupFragment().show(supportFragmentManager, "signup")
        }
        supportFragmentManager.setFragmentResultListener("registered", this) { _, result ->
            binding.editTextAccount.setText(result.getString("account"))
            binding.editTextPassword.text.clear()
            binding.textError.visibility = View.GONE
            Toast.makeText(this, R.string.signup_done, Toast.LENGTH_LONG).show()
        }

        binding.btnLogin.setOnClickListener {
            login()
        }

        binding.btnshow.setOnClickListener {
            show()
        }

        binding.editTextPassword.setOnEditorActionListener { _, action, _ ->

            if (action == EditorInfo.IME_ACTION_DONE) {
                binding.btnLogin.performClick()
                true
            } else {
                false
            }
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

        performLogin(
            LoginRequest(
                accountNumber = account,
                password = password
            )
        )
    }

    private fun performLogin(request: LoginRequest) {

        binding.textError.visibility = View.GONE
        setLoading(true)

        lifecycleScope.launch {

            try {

                val response = loginRepo.login(request)
                val token = response.body()?.token

                when {

                    response.code() == 401 -> {
                        showError(R.string.jwt_invalid_login)
                    }

                    !response.isSuccessful ||
                            response.body()?.success != true ||
                            token.isNullOrBlank() -> {

                        showError(R.string.jwt_login_error)
                    }

                    else -> {

                        withContext(Dispatchers.IO) {
                            storage.saveToken(token)
                        }

                        binding.editTextPassword.text.clear()

                        openProfile()
                    }
                }

            } catch (e: CancellationException) {

                throw e

            } catch (_: IOException) {

                showError(R.string.jwt_connection_error)

            } catch (_: Exception) {

                showError(R.string.jwt_login_error)

            } finally {

                setLoading(false)
            }
        }
    }

    private fun openProfile() {

        startActivity(
            Intent(this, MainActivity::class.java)
        )

        finish()
    }

    private fun showError(message: Int) {

        binding.textError.setText(message)
        binding.textError.visibility = View.VISIBLE
    }

    private fun show() {

        isPasswordVisible = !isPasswordVisible

        val password = binding.editTextPassword

        password.transformationMethod =
            if (isPasswordVisible) {
                HideReturnsTransformationMethod.getInstance()
            } else {
                PasswordTransformationMethod.getInstance()
            }

        binding.btnshow.setText(
            if (isPasswordVisible) {
                R.string.hide_password
            } else {
                R.string.show_password
            }
        )

        password.setSelection(password.text.length)
    }

    private fun setLoading(isLoading: Boolean) {

        binding.btnLogin.isEnabled = !isLoading
        binding.btnSignup.isEnabled = !isLoading
        binding.editTextAccount.isEnabled = !isLoading
        binding.editTextPassword.isEnabled = !isLoading
        binding.btnshow.isEnabled = !isLoading

        binding.progressBarLogin.visibility =
            if (isLoading) View.VISIBLE else View.GONE
    }
}
