package com.akbar.bookly

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException

class LoginActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private lateinit var btnLogin: MaterialButton
    private lateinit var progress: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        findViewById<View>(R.id.root).applySystemBarsPadding()

        val tilEmail = findViewById<TextInputLayout>(R.id.tilEmail)
        val tilPassword = findViewById<TextInputLayout>(R.id.tilPassword)
        val etEmail = findViewById<TextInputEditText>(R.id.etEmail)
        val etPassword = findViewById<TextInputEditText>(R.id.etPassword)

        btnLogin = findViewById(R.id.btnLogin)
        progress = findViewById(R.id.progress)

        findViewById<TextView>(R.id.tvKeRegister).setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        // Fitur lupa kata sandi
        findViewById<TextView>(R.id.tvLupaSandi).setOnClickListener {
            tampilkanDialogLupaSandi(etEmail.text.toString().trim())
        }

        btnLogin.setOnClickListener {

            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()

            tilEmail.error = null
            tilPassword.error = null

            if (email.isEmpty()) {
                tilEmail.error = getString(R.string.error_email_kosong)
                return@setOnClickListener
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                tilEmail.error = getString(R.string.error_email_tidak_valid)
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                tilPassword.error = getString(R.string.error_password_kosong)
                return@setOnClickListener
            }

            setLoading(true)

            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener {
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                }
                .addOnFailureListener { e ->
                    setLoading(false)
                    Toast.makeText(
                        this,
                        pesanErrorAuth(this, e),
                        Toast.LENGTH_LONG
                    ).show()
                }
        }
    }

    // Dialog untuk memasukkan email reset password
    private fun tampilkanDialogLupaSandi(emailAwal: String) {

        val view = layoutInflater.inflate(
            R.layout.dialog_reset_password,
            null
        )

        val til = view.findViewById<TextInputLayout>(R.id.tilResetEmail)
        val et = view.findViewById<TextInputEditText>(R.id.etResetEmail)

        et.setText(emailAwal)

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.title_lupa_sandi)
            .setView(view)
            .setNegativeButton(R.string.btn_batal, null)
            .setPositiveButton(R.string.btn_kirim_tautan, null)
            .create()

        // Tombol dipasang setelah dialog tampil
        dialog.setOnShowListener {

            val btn = dialog.getButton(AlertDialog.BUTTON_POSITIVE)

            btn.setOnClickListener {

                til.error = null

                val email = et.text.toString().trim()

                if (email.isEmpty()) {
                    til.error = getString(R.string.error_email_kosong)
                    return@setOnClickListener
                }

                if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    til.error = getString(R.string.error_email_tidak_valid)
                    return@setOnClickListener
                }

                if (!NetworkUtils.isOnline(this)) {
                    til.error = getString(R.string.error_jaringan)
                    return@setOnClickListener
                }

                btn.isEnabled = false

                auth.sendPasswordResetEmail(email)
                    .addOnSuccessListener {

                        if (isDestroyed) return@addOnSuccessListener

                        dialog.dismiss()
                        tampilkanInfoTautanTerkirim()
                    }
                    .addOnFailureListener { e ->

                        if (isDestroyed) return@addOnFailureListener

                        btn.isEnabled = true

                        when (e) {

                            // Pesan sama untuk menjaga privasi email
                            is FirebaseAuthInvalidUserException -> {
                                dialog.dismiss()
                                tampilkanInfoTautanTerkirim()
                            }

                            is FirebaseTooManyRequestsException -> {
                                til.error = getString(
                                    R.string.error_terlalu_banyak
                                )
                            }

                            is FirebaseNetworkException -> {
                                til.error = getString(
                                    R.string.error_jaringan
                                )
                            }

                            else -> {
                                til.error = getString(
                                    R.string.error_umum
                                )
                            }
                        }
                    }
            }
        }

        dialog.show()
    }

    // Informasi setelah permintaan reset password
    private fun tampilkanInfoTautanTerkirim() {

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.title_cek_email)
            .setMessage(R.string.msg_tautan_terkirim)
            .setPositiveButton(R.string.btn_ok, null)
            .show()
    }

    private fun setLoading(loading: Boolean) {

        progress.visibility = if (loading) {
            View.VISIBLE
        } else {
            View.GONE
        }

        btnLogin.isEnabled = !loading
    }
}
