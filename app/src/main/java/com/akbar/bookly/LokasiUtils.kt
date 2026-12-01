package com.akbar.bookly

import com.google.firebase.firestore.FirebaseFirestore

object LokasiUtils {

    // Awalan wilayah yang diabaikan saat mencocokkan: "Kota Langsa" sama dengan "Langsa"
    private val awalan = setOf("kota", "kabupaten", "kab", "kec", "kecamatan")

    // Rapikan untuk disimpan: buang spasi berlebih dan huruf kecil di awal kata jadi kapital
    fun format(raw: String): String =
        raw.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .joinToString(" ") { kata ->
                if (kata == kata.lowercase()) kata.replaceFirstChar { it.uppercase() } else kata
            }

    // Bentuk pembanding untuk filter: huruf kecil, tanpa tanda baca dan awalan wilayah
    fun key(s: String): String =
        s.lowercase()
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() && it !in awalan }
            .joinToString(" ")

    // Mengembalikan id string pesan error, atau null kalau lokasi valid
    fun errorFor(formatted: String): Int? = when {
        formatted.isEmpty() -> R.string.error_lokasi_kosong
        formatted.length < 3 -> R.string.error_lokasi_pendek
        formatted.length > 60 -> R.string.error_lokasi_panjang
        formatted.none { it.isLetter() } -> R.string.error_lokasi_angka
        else -> null
    }

    // Daftar lokasi unik dari buku yang ada, yang paling sering dipakai di urutan atas
    fun fromBooks(books: List<Book>): List<String> =
        books.map { it.lokasi.trim() }
            .filter { it.isNotEmpty() }
            .groupBy { key(it) }
            .values
            .sortedByDescending { it.size }
            .map { grup ->
                // Pakai ejaan yang paling sering muncul di grup
                grup.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: grup.first()
            }

    // Ambil saran dari Firestore. Kalau gagal, pengguna tetap bisa mengetik bebas.
    fun loadSuggestions(onResult: (List<String>) -> Unit) {
        FirebaseFirestore.getInstance().collection("books").get()
            .addOnSuccessListener { snap ->
                onResult(fromBooks(snap.toObjects(Book::class.java)))
            }
    }
}