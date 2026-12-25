package com.github.mahendrafebrian.nusamartkasir.controller

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.github.mahendrafebrian.nusamartkasir.R
import com.github.mahendrafebrian.nusamartkasir.model.User
import com.github.mahendrafebrian.nusamartkasir.model.AuthRepository

class LoginActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SESSION_MESSAGE = "extra_session_message"
    }

    private lateinit var authRepository: AuthRepository
    private lateinit var tvSessionAlert: TextView
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var progressBar: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        setContentView(R.layout.activity_login)

        authRepository = AuthRepository(this)

        tvSessionAlert = findViewById(R.id.tvSessionAlert)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        progressBar = findViewById(R.id.progressBar)

        handleIncomingSessionMessage()

        btnLogin.setOnClickListener {
            attemptLogin()
        }
    }

    private fun handleIncomingSessionMessage() {
        val message = intent.getStringExtra(EXTRA_SESSION_MESSAGE)
        if (!message.isNullOrBlank()) {
            tvSessionAlert.text = message
            tvSessionAlert.visibility = View.VISIBLE
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        }
    }

    private fun attemptLogin() {
        etEmail.error = null
        etPassword.error = null

        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()

        if (email.isEmpty()) {
            etEmail.error = "Email is required"
            etEmail.requestFocus()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Invalid email format"
            etEmail.requestFocus()
            return
        }

        if (password.isEmpty()) {
            etPassword.error = "Password is required"
            etPassword.requestFocus()
            return
        }

        setLoading(true)

        authRepository.login(email, password, object : AuthRepository.LoginCallback {
            override fun onSuccess(user: User) {
                setLoading(false)
                navigateToHome()
            }

            override fun onError(message: String) {
                setLoading(false)
                Toast.makeText(this@LoginActivity, message, Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun setLoading(isLoading: Boolean) {
        progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        btnLogin.isEnabled = !isLoading
        etEmail.isEnabled = !isLoading
        etPassword.isEnabled = !isLoading
    }

    private fun navigateToHome() {
        val intent = Intent(this, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}