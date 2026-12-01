package com.akbar.bookly

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties

// Semua properti punya nilai default supaya bisa dibaca Firestore
@IgnoreExtraProperties
data class Book(
    @DocumentId val id: String = "",
    val judul: String = "",
    val penulis: String = "",
    val kategori: String = "",
    val lokasi: String = "",
    val harga: Long = 0,
    val kondisi: String = "",
    val deskripsi: String = "",
    val fotoUrl: String = "",
    val stok: Long? = null,
    val status: String = "",          // field lama, hanya dibaca untuk buku lama
    val sellerId: String = "",
    val sellerNama: String = "",
    val sellerWa: String = "",
    val createdAt: Timestamp? = null
) {
    // Buku lama belum punya stok: "Tersedia" dihitung 1, "Terjual" dihitung 0
    @get:Exclude
    val jumlahStok: Long
        get() = stok ?: if (status == "Terjual") 0L else 1L
}