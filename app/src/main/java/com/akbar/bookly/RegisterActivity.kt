package com.akbar.bookly

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private lateinit var btnRegister: MaterialButton
    private lateinit var progress: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)
        findViewById<View>(R.id.root).applySystemBarsPadding()


        val tilNama = findViewById<TextInputLayout>(R.id.tilNama)
        val tilWa = findViewById<TextInputLayout>(R.id.tilWa)
        val tilEmail = findViewById<TextInputLayout>(R.id.tilEmail)
        val tilPassword = findViewById<TextInputLayout>(R.id.tilPassword)
        val tilKonfirmasi = findViewById<TextInputLayout>(R.id.tilKonfirmasi)
        val etNama = findViewById<TextInputEditText>(R.id.etNama)
        val etWa = findViewById<TextInputEditText>(R.id.etWa)
        val etEmail = findViewById<TextInputEditText>(R.id.etEmail)
        val etPassword = findViewById<TextInputEditText>(R.id.etPassword)
        val etKonfirmasi = findViewById<TextInputEditText>(R.id.etKonfirmasi)
        btnRegister = findViewById(R.id.btnRegister)
        progress = findViewById(R.id.progress)

        findViewById<TextView>(R.id.tvKeLogin).setOnClickListener { finish() }

        btnRegister.setOnClickListener {
            val nama = etNama.text.toString().trim()
            val wa = etWa.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()
            val konfirmasi = etKonfirmasi.text.toString()

            listOf(tilNama, tilWa, tilEmail, tilPassword, tilKonfirmasi).forEach { it.error = null }

            if (nama.isEmpty()) {
                tilNama.error = getString(R.string.error_nama_kosong); return@setOnClickListener
            }
            if (wa.length < 9 || !wa.all { it.isDigit() }) {
                tilWa.error = getString(R.string.error_wa_tidak_valid); return@setOnClickListener
            }
            if (email.isEmpty()) {
                tilEmail.error = getString(R.string.error_email_kosong); return@setOnClickListener
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                tilEmail.error =
                    getString(R.string.error_email_tidak_valid); return@setOnClickListener
            }
            if (password.length < 6) {
                tilPassword.error =
                    getString(R.string.error_password_pendek); return@setOnClickListener
            }
            if (password != konfirmasi) {
                tilKonfirmasi.error =
                    getString(R.string.error_konfirmasi_beda); return@setOnClickListener
            }

            setLoading(true)
            auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener { hasil ->
                    val uid = hasil.user?.uid ?: return@addOnSuccessListener
                    val profil = hashMapOf(
                        "nama" to nama,
                        "email" to email,
                        "noWhatsApp" to wa
                    )
                    db.collection("users").document(uid).set(profil)
                        .addOnSuccessListener { keBeranda() }
                        .addOnFailureListener {
                            setLoading(false)
                            Toast.makeText(this, R.string.error_simpan_profil, Toast.LENGTH_LONG)
                                .show()
                        }
                }
                .addOnFailureListener { e ->
                    setLoading(false)
                    Toast.makeText(this, pesanErrorAuth(this, e), Toast.LENGTH_LONG).show()
                }
        }
    }

    private fun keBeranda() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
    }

    private fun setLoading(loading: Boolean) {
        progress.visibility = if (loading) View.VISIBLE else View.GONE
        btnRegister.isEnabled = !loading
    }
}