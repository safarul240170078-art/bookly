package com.akbar.bookly

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class BookDetailActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private lateinit var bookId: String
    private var book: Book? = null

    private lateinit var ivFoto: ImageView
    private lateinit var tvJudul: TextView
    private lateinit var tvPenulis: TextView
    private lateinit var tvHarga: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvKategori: TextView
    private lateinit var tvKondisi: TextView
    private lateinit var tvPenjual: TextView
    private lateinit var tvDeskripsi: TextView

    private lateinit var tvLokasi: TextView
    private lateinit var btnPeta: MaterialButton

    private lateinit var btnWa: MaterialButton
    private lateinit var btnToggle: MaterialButton
    private lateinit var ownerPanel: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val id = intent.getStringExtra(EXTRA_BOOK_ID)
        if (id == null) {
            finish()
            return
        }
        bookId = id

        setContentView(R.layout.activity_book_detail)

        findViewById<View>(R.id.root)
            .applySystemBarsPadding(findViewById(R.id.toolbar))

        findViewById<MaterialToolbar>(R.id.toolbar)
            .setNavigationOnClickListener {
                finish()
            }

        ivFoto = findViewById(R.id.ivFoto)
        tvJudul = findViewById(R.id.tvJudul)
        tvPenulis = findViewById(R.id.tvPenulis)
        tvHarga = findViewById(R.id.tvHarga)
        tvStatus = findViewById(R.id.tvStatus)
        tvKategori = findViewById(R.id.tvKategori)
        tvKondisi = findViewById(R.id.tvKondisi)
        tvPenjual = findViewById(R.id.tvPenjual)
        tvLokasi = findViewById(R.id.tvLokasi)

        btnPeta = findViewById(R.id.btnPeta)
        btnPeta.setOnClickListener {
            book?.let {
                bukaPeta(it.lokasi)
            }
        }

        tvDeskripsi = findViewById(R.id.tvDeskripsi)

        btnWa = findViewById(R.id.btnWa)
        btnToggle = findViewById(R.id.btnToggle)
        ownerPanel = findViewById(R.id.ownerPanel)

        btnWa.setOnClickListener {
            book?.let {
                bukaWhatsApp(it)
            }
        }

        findViewById<MaterialButton>(R.id.btnEdit)
            .setOnClickListener {
                val intent = Intent(
                    this,
                    BookFormActivity::class.java
                )
                intent.putExtra(
                    BookFormActivity.EXTRA_BOOK_ID,
                    bookId
                )
                startActivity(intent)
            }

        // Tombol untuk mengurangi stok
        btnToggle.setOnClickListener {
            kurangiStok()
        }

        findViewById<MaterialButton>(R.id.btnHapus)
            .setOnClickListener {
                konfirmasiHapus()
            }

        // Pantau perubahan data buku dari Firebase Firestore
        db.collection("books")
            .document(bookId)
            .addSnapshotListener(this) { snap, e ->

                if (e != null) {
                    Toast.makeText(
                        this,
                        e.message,
                        Toast.LENGTH_LONG
                    ).show()
                    return@addSnapshotListener
                }

                if (snap == null || !snap.exists()) {
                    finish()
                    return@addSnapshotListener
                }

                val b = snap.toObject(Book::class.java)
                    ?: return@addSnapshotListener

                book = b
                tampilkan(b)
            }
    }

    private fun tampilkan(b: Book) {

        val isOwner =
            b.sellerId == FirebaseAuth.getInstance().currentUser?.uid

        tvJudul.text = b.judul

        // Menampilkan foto buku dari URL
        if (b.fotoUrl.isBlank()) {
            ivFoto.visibility = View.GONE
        } else {
            ivFoto.visibility = View.VISIBLE
            ivFoto.loadFoto(b.fotoUrl)
        }

        tvPenulis.text = getString(
            R.string.book_author_format,
            b.penulis
        )

        tvHarga.text = formatRupiah(b.harga)

        // Menampilkan status berdasarkan jumlah stok
        val stok = b.jumlahStok
        val habis = stok <= 0

        tvStatus.text = if (habis) {
            getString(R.string.stok_habis)
        } else {
            getString(R.string.stok_format, stok)
        }

        tvStatus.setTextColor(
            ContextCompat.getColor(
                this,
                if (habis) R.color.sold else R.color.success
            )
        )

        tvKategori.text = getString(
            R.string.detail_kategori_format,
            b.kategori
        )

        tvKondisi.text = getString(
            R.string.detail_kondisi_format,
            b.kondisi
        )

        tvPenjual.text = getString(
            R.string.detail_penjual_format,
            b.sellerNama
        )

        val lokasiTeks = b.lokasi.ifBlank {
            getString(R.string.lokasi_belum_diisi)
        }

        tvLokasi.text = getString(
            R.string.detail_lokasi_format,
            lokasiTeks
        )

        // Tombol peta hanya untuk lokasi yang bisa dicari di peta
        btnPeta.visibility = if (b.lokasi.isBlank()) {
            View.GONE
        } else {
            View.VISIBLE
        }

        tvDeskripsi.text = b.deskripsi.ifBlank {
            getString(R.string.deskripsi_kosong)
        }

        btnWa.visibility = if (isOwner) {
            View.GONE
        } else {
            View.VISIBLE
        }

        // WhatsApp tidak aktif jika stok habis
        btnWa.isEnabled = !habis

        ownerPanel.visibility = if (isOwner) {
            View.VISIBLE
        } else {
            View.GONE
        }

        // Tombol kurangi stok
        btnToggle.setText(R.string.btn_kurangi_stok)
        btnToggle.isEnabled = !habis
    }

    private fun bukaPeta(lokasi: String) {
        val q = Uri.encode("$lokasi, Indonesia")
        val geo = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("geo:0,0?q=$q")
        )

        try {
            startActivity(geo)
        } catch (e: ActivityNotFoundException) {
            // Tidak ada aplikasi peta: buka lewat browser
            val web = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/maps/search/?api=1&query=$q")
            )

            try {
                startActivity(web)
            } catch (e2: ActivityNotFoundException) {
                Toast.makeText(
                    this,
                    R.string.error_peta_tidak_bisa,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // Mengurangi jumlah stok buku
    private fun kurangiStok() {

        if (!NetworkUtils.isOnline(this)) {
            Toast.makeText(
                this,
                R.string.error_jaringan,
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val b = book ?: return
        val sekarang = b.jumlahStok

        if (sekarang <= 0) return

        db.collection("books")
            .document(bookId)
            .update("stok", sekarang - 1)
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    getString(
                        R.string.error_ubah_stok,
                        it.message
                    ),
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun konfirmasiHapus() {

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_hapus_title)
            .setMessage(R.string.dialog_hapus_message)
            .setNegativeButton(R.string.btn_batal, null)
            .setPositiveButton(R.string.btn_hapus) { _, _ ->

                // Periksa koneksi internet
                if (!NetworkUtils.isOnline(this)) {
                    Toast.makeText(
                        this,
                        R.string.error_jaringan,
                        Toast.LENGTH_LONG
                    ).show()
                    return@setPositiveButton
                }

                db.collection("books")
                    .document(bookId)
                    .delete()
                    .addOnSuccessListener {
                        Toast.makeText(
                            this,
                            R.string.msg_buku_dihapus,
                            Toast.LENGTH_SHORT
                        ).show()

                        finish()
                    }
                    .addOnFailureListener {
                        Toast.makeText(
                            this,
                            getString(
                                R.string.error_hapus_buku,
                                it.message
                            ),
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }
            .show()
    }

    private fun bukaWhatsApp(b: Book) {

        // Ubah 08xxx menjadi 628xxx
        // dan buang karakter selain angka
        var nomor = b.sellerWa.filter {
            it.isDigit()
        }

        if (nomor.startsWith("0")) {
            nomor = "62" + nomor.substring(1)
        }

        val pesan = Uri.encode(
            getString(
                R.string.wa_message_format,
                b.judul
            )
        )

        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://wa.me/$nomor?text=$pesan")
        )

        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(
                this,
                R.string.error_wa_tidak_terpasang,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    companion object {
        const val EXTRA_BOOK_ID = "book_id"
    }
}
