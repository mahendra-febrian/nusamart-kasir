package com.github.mahendrafebrian.nusamartkasir.controller

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.github.mahendrafebrian.nusamartkasir.R
import com.github.mahendrafebrian.nusamartkasir.model.SessionManager
import com.github.mahendrafebrian.nusamartkasir.view.NusaMartLogoView

class SplashActivity : AppCompatActivity() {

    private lateinit var sessionManager: SessionManager
    private lateinit var logoView: NusaMartLogoView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        setContentView(R.layout.activity_splash)

        sessionManager = SessionManager(this)
        logoView = findViewById(R.id.logoView)

        logoView.startSplashAnimation {
            navigateNext()
        }
    }

    private fun navigateNext() {
        val destination = if (sessionManager.hasValidToken()) {
            HomeActivity::class.java
        } else {
            LoginActivity::class.java
        }

        val intent = Intent(this, destination).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}