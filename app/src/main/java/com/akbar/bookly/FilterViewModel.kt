package com.akbar.bookly

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

data class BookFilter(
    val query: String = "",
    val kategori: String? = null,
    val lokasi: String? = null,
    val minHarga: Long? = null,
    val maxHarga: Long? = null
) {
    // Jumlah filter aktif, ditampilkan di tombol: Filter (2)
    val activeCount: Int
        get() = (if (kategori != null) 1 else 0) +
                (if (lokasi != null) 1 else 0) +
                (if (minHarga != null || maxHarga != null) 1 else 0)

    fun matches(book: Book): Boolean {
        val q = query.trim()
        if (q.isNotEmpty() &&
            !book.judul.contains(q, ignoreCase = true) &&
            !book.penulis.contains(q, ignoreCase = true)
        ) return false
        if (kategori != null && book.kategori != kategori) return false
        if (lokasi != null && !LokasiUtils.key(book.lokasi).contains(LokasiUtils.key(lokasi))) return false
        if (minHarga != null && book.harga < minHarga) return false
        if (maxHarga != null && book.harga > maxHarga) return false
        return true
    }
}

class FilterViewModel : ViewModel() {

    private val _filter = MutableLiveData(BookFilter())
    val filter: LiveData<BookFilter> = _filter

    fun setQuery(q: String) {
        val cur = _filter.value ?: BookFilter()
        if (cur.query != q) _filter.value = cur.copy(query = q)
    }

    fun setFilter(kategori: String?, lokasi: String?, minHarga: Long?, maxHarga: Long?) {
        val cur = _filter.value ?: BookFilter()
        _filter.value = cur.copy(
            kategori = kategori,
            lokasi = lokasi?.takeIf { LokasiUtils.key(it).isNotEmpty() },
            minHarga = minHarga,
            maxHarga = maxHarga
        )
    }
}