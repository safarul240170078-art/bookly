package com.akbar.bookly

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        Handler(Looper.getMainLooper()).postDelayed({
            // Sesi tersimpan: kalau sudah login, langsung ke beranda
            val tujuan = if (FirebaseAuth.getInstance().currentUser != null)
                MainActivity::class.java else LoginActivity::class.java
            startActivity(Intent(this, tujuan))
            finish()
        }, 1500)
    }
}