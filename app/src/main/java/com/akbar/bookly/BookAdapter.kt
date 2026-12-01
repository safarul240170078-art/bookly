package com.akbar.bookly

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.ImageView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.core.content.ContextCompat
import java.text.NumberFormat
import java.util.Locale

class BookAdapter(
    private val onClick: (Book) -> Unit
) : ListAdapter<Book, BookAdapter.VH>(Diff) {

    private val rupiah: NumberFormat = NumberFormat.getCurrencyInstance(
        Locale.Builder().setLanguage("id").setRegion("ID").build()
    ).apply {
        maximumFractionDigits = 0
    }

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        private val card = view
        private val ivFoto = view.findViewById<ImageView>(R.id.ivFoto)
        private val tvJudul = view.findViewById<TextView>(R.id.tvJudul)
        private val tvPenulis = view.findViewById<TextView>(R.id.tvPenulis)
        private val tvMeta = view.findViewById<TextView>(R.id.tvMeta)

        private val tvLokasi = view.findViewById<TextView>(R.id.tvLokasi)
        private val tvHarga = view.findViewById<TextView>(R.id.tvHarga)
        private val tvStatus = view.findViewById<TextView>(R.id.tvStatus)

        fun bind(book: Book) {
            val ctx = itemView.context

            // Menampilkan foto buku
            ivFoto.loadFoto(book.fotoUrl)

            tvJudul.text = book.judul
            tvPenulis.text = ctx.getString(
                R.string.book_author_format,
                book.penulis
            )
            tvMeta.text = ctx.getString(
                R.string.book_meta_format,
                book.kondisi,
                book.kategori
            )

            if (book.lokasi.isBlank()) {
                tvLokasi.visibility = View.GONE
            } else {
                tvLokasi.visibility = View.VISIBLE
                tvLokasi.text = ctx.getString(
                    R.string.detail_lokasi_format,
                    book.lokasi
                )
            }

            tvHarga.text = rupiah.format(book.harga)

            // Menampilkan status berdasarkan jumlah stok
            val stok = book.jumlahStok
            val habis = stok <= 0

            tvStatus.text = if (habis) {
                ctx.getString(R.string.stok_habis)
            } else {
                ctx.getString(R.string.stok_format, stok)
            }

            tvStatus.setTextColor(
                ContextCompat.getColor(
                    ctx,
                    if (habis) R.color.sold else R.color.success
                )
            )

            card.alpha = if (habis) 0.6f else 1f

            card.setOnClickListener {
                onClick(book)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_book, parent, false)

        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    private object Diff : DiffUtil.ItemCallback<Book>() {
        override fun areItemsTheSame(a: Book, b: Book) =
            a.id == b.id

        override fun areContentsTheSame(a: Book, b: Book) =
            a == b
    }
}
