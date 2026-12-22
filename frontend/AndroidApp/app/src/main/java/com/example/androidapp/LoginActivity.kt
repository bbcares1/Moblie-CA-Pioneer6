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

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    private var isPasswordVisible = false

    private var status: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityLoginBinding.inflate(layoutInflater)

        setContentView(binding.root)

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
            setLoading(status)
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

}