package com.akbar.bookly

import android.content.Context
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

fun pesanErrorAuth(context: Context, e: Exception): String = when (e) {
    is FirebaseAuthInvalidCredentialsException -> context.getString(R.string.error_login_salah)
    is FirebaseAuthInvalidUserException -> context.getString(R.string.error_user_tidak_ada)
    is FirebaseAuthUserCollisionException -> context.getString(R.string.error_email_terpakai)
    is FirebaseAuthWeakPasswordException -> context.getString(R.string.error_password_lemah)
    is FirebaseNetworkException -> context.getString(R.string.error_jaringan)
    else -> context.getString(R.string.error_umum)
}