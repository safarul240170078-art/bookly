package com.akbar.bookly

import android.view.View
import android.widget.ImageView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import com.bumptech.glide.Glide
import java.text.NumberFormat
import java.util.Locale

// Beri jarak agar konten tidak tertutup status bar, navigation bar, dan keyboard.
// Kalau topBar diberikan, area status bar diisi oleh bar itu supaya warnanya menyambung.
fun View.applySystemBarsPadding(topBar: View? = null) {
    val baseHeight = topBar?.layoutParams?.height ?: 0
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
        )
        if (topBar != null) {
            v.setPadding(bars.left, 0, bars.right, bars.bottom)
            topBar.updatePadding(top = bars.top)
            topBar.updateLayoutParams { height = baseHeight + bars.top }
        } else {
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
        }
        insets
    }
}

// Tampilkan foto dari URL (String) atau File; kalau kosong, tampilkan ikon gambar
fun ImageView.loadFoto(source: Any?) {
    val kosong = source == null || (source is String && source.isBlank())
    if (kosong) {
        Glide.with(this).clear(this)
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        setImageResource(R.drawable.ic_image)
    } else {
        scaleType = ImageView.ScaleType.CENTER_CROP
        Glide.with(this).load(source).into(this)
    }
}

// Foto bulat untuk profil; kalau kosong, tampilkan ikon orang
fun ImageView.loadAvatar(source: Any?) {
    val kosong = source == null || (source is String && source.isBlank())
    if (kosong) {
        Glide.with(this).clear(this)
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        setImageResource(R.drawable.ic_avatar_placeholder)
    } else {
        scaleType = ImageView.ScaleType.CENTER_CROP
        Glide.with(this).load(source).circleCrop().into(this)
    }
}
private val rupiahFormat: NumberFormat by lazy {
    NumberFormat.getCurrencyInstance(
        Locale.Builder().setLanguage("id").setRegion("ID").build()
    ).apply { maximumFractionDigits = 0 }
}

fun formatRupiah(value: Long): String = rupiahFormat.format(value)