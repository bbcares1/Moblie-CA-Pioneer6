package com.example.androidapp

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.androidapp.databinding.ActivityLoginBinding
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.util.Log
import androidx.lifecycle.lifecycleScope
import com.example.androidapp.Login.LoginRepository
import com.example.androidapp.model.LoginRequest
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    private var isPasswordVisible = false


    private lateinit var loginRepo : LoginRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityLoginBinding.inflate(layoutInflater)

        setContentView(binding.root)

        loginRepo = LoginRepository()

        initComponent()


//        setContentView(R.layout.activity_login)
//        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
//            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
//            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
//            insets
//        }
    }

    private fun initComponent(){
        binding.btnLogin.setOnClickListener {
                login()

        }

        binding.btnshow.setOnClickListener {
            show()
        }
    }

    private fun login(){
        val account = binding.editTextAccount.text.toString().trim()
        val password = binding.editTextPassword.text.toString()

        if(account.isBlank()||password.isBlank()){
            binding.textError.visibility = View.VISIBLE
            binding.textError.text = "Please enter account number and password"
        }else{
            binding.textError.visibility = View.GONE

            val request = LoginRequest(
                accountNumber = account,
                password = password
            )

            performLogin(request)

        }
    }

    private fun show(){
         isPasswordVisible = !isPasswordVisible

        if(isPasswordVisible){

            binding.editTextPassword.transformationMethod = HideReturnsTransformationMethod.getInstance()

            binding.btnshow.text = "Hide"
        }else{
            binding.editTextPassword.transformationMethod = PasswordTransformationMethod.getInstance()

            binding.btnshow.text = "Show"



        }

        binding.editTextPassword.setSelection(binding.editTextPassword.text.length)
    }

    private fun setLoading(isloading:Boolean){
        binding.btnLogin.isEnabled = !isloading

        binding.editTextAccount.isEnabled = !isloading

        binding.editTextPassword.isEnabled = !isloading

        binding.btnshow.isEnabled = !isloading

        binding.progressBarLogin.visibility = if(isloading) View.VISIBLE else View.GONE

    }

    private fun performLogin(request: LoginRequest){

        lifecycleScope.launch {

            setLoading(true)

            try {

                val response = loginRepo.login(request)

                if(response.isSuccessful){

                    val result = response.body()

                    if(result != null && result.success){

                        binding.textError.visibility = View.GONE

                        // Login successful
                        Log.d("LOGIN", "Login successful")
                        Log.d("LOGIN", "User ID: ${result.userId}")
                        Log.d("LOGIN", "Account: ${result.accountNumber}")

                    }else{

                        binding.textError.visibility = View.VISIBLE
                        binding.textError.text =
                            result?.message ?: "Login failed"
                    }

                }else{

                    binding.textError.visibility = View.VISIBLE
                    binding.textError.text =
                        "Invalid account number or password"
                }

            }catch(e: Exception){

                binding.textError.visibility = View.VISIBLE
                binding.textError.text =
                    "Unable to connect to server"

                Log.e("LOGIN", "Login error", e)

            }finally{

                setLoading(false)
            }
        }
    }

}