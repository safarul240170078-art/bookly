
package com.akbar.bookly

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File

class BookFormActivity : AppCompatActivity() {

    private data class FormData(
        val judul: String, val penulis: String, val kategori: String, val lokasi: String,
        val harga: Long, val stok: Long, val kondisi: String, val deskripsi: String
    )

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private var bookId: String? = null

    // Status foto
    private var fotoUrlLama: String = ""
    private var hapusFoto = false
    private var selectedFile: File? = null
    private var cameraFile: File? = null

    private lateinit var tilJudul: TextInputLayout
    private lateinit var tilPenulis: TextInputLayout
    private lateinit var tilKategori: TextInputLayout
    private lateinit var tilLokasi: TextInputLayout
    private lateinit var tilHarga: TextInputLayout
    private lateinit var tilStok: TextInputLayout
    private lateinit var tilKondisi: TextInputLayout

    private lateinit var etJudul: TextInputEditText
    private lateinit var etPenulis: TextInputEditText
    private lateinit var etKategori: MaterialAutoCompleteTextView
    private lateinit var etLokasi: MaterialAutoCompleteTextView
    private lateinit var etHarga: TextInputEditText
    private lateinit var etStok: TextInputEditText
    private lateinit var etKondisi: MaterialAutoCompleteTextView
    private lateinit var etDeskripsi: TextInputEditText

    private lateinit var btnSimpan: MaterialButton
    private lateinit var btnKamera: MaterialButton
    private lateinit var btnGaleri: MaterialButton
    private lateinit var btnHapusFoto: MaterialButton

    private lateinit var ivFoto: ImageView
    private lateinit var progress: ProgressBar

    private val pickImage = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) siapkanFoto(uri, null)
    }

    private val takePicture = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { berhasil ->
        val f = cameraFile

        if (berhasil && f != null && f.exists()) {
            siapkanFoto(Uri.fromFile(f), f)
        } else {
            f?.delete()
        }
    }

    private val requestCamera = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { diizinkan ->
        if (diizinkan) {
            luncurkanKamera()
        } else {
            Toast.makeText(
                this,
                R.string.error_izin_kamera,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_book_form)

        findViewById<View>(R.id.root)
            .applySystemBarsPadding(findViewById(R.id.toolbar))

        bookId = intent.getStringExtra(EXTRA_BOOK_ID)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)

        toolbar.setTitle(
            if (bookId == null)
                R.string.title_tambah_buku
            else
                R.string.title_edit_buku
        )

        toolbar.setNavigationOnClickListener {
            finish()
        }

        // Inisialisasi komponen
        tilJudul = findViewById(R.id.tilJudul)
        tilPenulis = findViewById(R.id.tilPenulis)
        tilKategori = findViewById(R.id.tilKategori)
        tilLokasi = findViewById(R.id.tilLokasi)
        tilHarga = findViewById(R.id.tilHarga)
        tilStok = findViewById(R.id.tilStok)
        tilKondisi = findViewById(R.id.tilKondisi)

        etJudul = findViewById(R.id.etJudul)
        etPenulis = findViewById(R.id.etPenulis)
        etKategori = findViewById(R.id.etKategori)
        etLokasi = findViewById(R.id.etLokasi)
        etHarga = findViewById(R.id.etHarga)
        etStok = findViewById(R.id.etStok)
        etKondisi = findViewById(R.id.etKondisi)
        etDeskripsi = findViewById(R.id.etDeskripsi)

        btnSimpan = findViewById(R.id.btnSimpan)
        btnKamera = findViewById(R.id.btnKamera)
        btnGaleri = findViewById(R.id.btnGaleri)
        btnHapusFoto = findViewById(R.id.btnHapusFoto)

        ivFoto = findViewById(R.id.ivFoto)
        progress = findViewById(R.id.progress)

        // Dropdown kategori
        etKategori.setAdapter(
            ArrayAdapter(
                this,
                android.R.layout.simple_dropdown_item_1line,
                resources.getStringArray(R.array.kategori_list)
            )
        )

        // Dropdown kondisi
        etKondisi.setAdapter(
            ArrayAdapter(
                this,
                android.R.layout.simple_dropdown_item_1line,
                resources.getStringArray(R.array.kondisi_list)
            )
        )

        // Memuat saran lokasi
        muatSaranLokasi()

        // Pulihkan status foto
        if (savedInstanceState != null) {
            fotoUrlLama = savedInstanceState
                .getString(KEY_URL_LAMA).orEmpty()

            hapusFoto = savedInstanceState
                .getBoolean(KEY_HAPUS, false)

            selectedFile = savedInstanceState
                .getString(KEY_SELECTED)
                ?.let { File(it) }
                ?.takeIf { it.exists() }

            cameraFile = savedInstanceState
                .getString(KEY_CAMERA)
                ?.let { File(it) }
        }

        // Mode edit atau tambah buku
        val id = bookId

        if (id != null && savedInstanceState == null) {
            muatBuku(id)
        }

        if (id == null && savedInstanceState == null) {
            isiLokasiDariProfil()
        }

        // Tombol kamera
        btnKamera.setOnClickListener {
            bukaKamera()
        }

        // Tombol galeri
        btnGaleri.setOnClickListener {
            pickImage.launch(
                androidx.activity.result.PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        }

        // Tombol hapus foto
        btnHapusFoto.setOnClickListener {
            selectedFile?.delete()
            selectedFile = null
            hapusFoto = true
            tampilkanFoto()
        }

        // Tombol simpan
        btnSimpan.setOnClickListener {
            simpan()
        }

        tampilkanFoto()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        outState.putString(KEY_URL_LAMA, fotoUrlLama)
        outState.putBoolean(KEY_HAPUS, hapusFoto)
        outState.putString(KEY_SELECTED, selectedFile?.absolutePath)
        outState.putString(KEY_CAMERA, cameraFile?.absolutePath)
    }

    // ==============================
    // FOTO
    // ==============================

    private fun bukaKamera() {
        val izin = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        )

        if (izin == PackageManager.PERMISSION_GRANTED) {
            luncurkanKamera()
        } else {
            requestCamera.launch(Manifest.permission.CAMERA)
        }
    }

    private fun luncurkanKamera() {
        val dir = File(cacheDir, "camera").apply {
            mkdirs()
        }

        val berkas = File(
            dir,
            "foto_${System.currentTimeMillis()}.jpg"
        )

        cameraFile = berkas

        val uri = FileProvider.getUriForFile(
            this,
            "$packageName.fileprovider",
            berkas
        )

        try {
            takePicture.launch(uri)
        } catch (e: ActivityNotFoundException) {
            berkas.delete()

            Toast.makeText(
                this,
                R.string.error_kamera_tidak_ada,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun siapkanFoto(uri: Uri, sumberSementara: File?) {
        setLoading(true)

        ImageUtils.prepareAsync(
            this,
            uri,
            onSuccess = { hasil ->
                sumberSementara?.delete()

                if (isDestroyed) {
                    hasil.delete()
                    return@prepareAsync
                }

                selectedFile?.delete()
                selectedFile = hasil
                hapusFoto = false

                setLoading(false)
                tampilkanFoto()
            },
            onError = { pesan ->
                sumberSementara?.delete()

                if (isDestroyed) return@prepareAsync

                setLoading(false)

                Toast.makeText(
                    this,
                    getString(R.string.error_foto_proses, pesan),
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }

    private fun tampilkanFoto() {
        val baru = selectedFile
        val punyaLama = !hapusFoto && fotoUrlLama.isNotBlank()

        when {
            baru != null -> ivFoto.loadFoto(baru)
            punyaLama -> ivFoto.loadFoto(fotoUrlLama)
            else -> ivFoto.loadFoto(null)
        }

        btnHapusFoto.visibility =
            if (baru != null || punyaLama)
                View.VISIBLE
            else
                View.GONE
    }

    // ==============================
    // LOKASI
    // ==============================

    // Memuat saran lokasi dari LokasiUtils
    private fun muatSaranLokasi() {
        LokasiUtils.loadSuggestions { saran ->
            if (isDestroyed) return@loadSuggestions

            etLokasi.setAdapter(
                ArrayAdapter(
                    this,
                    android.R.layout.simple_dropdown_item_1line,
                    saran
                )
            )
        }
    }

    // Mengisi lokasi otomatis dari profil pengguna
    private fun isiLokasiDariProfil() {
        val uid = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->

                if (isDestroyed) return@addOnSuccessListener

                val lokasi = doc.getString("lokasi").orEmpty()

                if (
                    lokasi.isNotBlank() &&
                    etLokasi.text.isNullOrBlank()
                ) {
                    etLokasi.setText(lokasi, false)
                }
            }
    }

    // ==============================
    // DATA
    // ==============================

    private fun muatBuku(id: String) {
        setLoading(true)

        db.collection("books")
            .document(id)
            .get()
            .addOnSuccessListener { doc ->

                setLoading(false)

                val b = doc.toObject(Book::class.java)

                if (
                    b == null ||
                    b.sellerId != auth.currentUser?.uid
                ) {
                    Toast.makeText(
                        this,
                        R.string.error_buku_tidak_ditemukan,
                        Toast.LENGTH_LONG
                    ).show()

                    finish()
                    return@addOnSuccessListener
                }

                etJudul.setText(b.judul)
                etPenulis.setText(b.penulis)
                etKategori.setText(b.kategori, false)
                etLokasi.setText(b.lokasi, false)
                etHarga.setText(b.harga.toString())
                etStok.setText(b.jumlahStok.toString())
                etKondisi.setText(b.kondisi, false)
                etDeskripsi.setText(b.deskripsi)

                fotoUrlLama = b.fotoUrl

                tampilkanFoto()
            }
            .addOnFailureListener { e ->
                setLoading(false)

                Toast.makeText(
                    this,
                    getString(R.string.error_simpan_buku, e.message),
                    Toast.LENGTH_LONG
                ).show()

                finish()
            }
    }

    // ==============================
    // SIMPAN BUKU
    // ==============================

    private fun simpan() {
        listOf(tilJudul, tilPenulis, tilKategori, tilLokasi, tilHarga, tilStok, tilKondisi)
            .forEach { it.error = null }

        val judul = etJudul.text.toString().trim()
        val penulis = etPenulis.text.toString().trim()
        val kategori = etKategori.text.toString().trim()
        val lokasi = LokasiUtils.format(etLokasi.text.toString())
        val harga = etHarga.text.toString().trim().toLongOrNull()
        val stok = etStok.text.toString().trim().toLongOrNull()
        val kondisi = etKondisi.text.toString().trim()
        val deskripsi = etDeskripsi.text.toString().trim()

        if (judul.isEmpty()) {
            tilJudul.error = getString(R.string.error_judul_kosong)
            return
        }

        if (penulis.isEmpty()) {
            tilPenulis.error = getString(R.string.error_penulis_kosong)
            return
        }

        if (kategori.isEmpty()) {
            tilKategori.error = getString(R.string.error_kategori_kosong)
            return
        }

        LokasiUtils.errorFor(lokasi)?.let {
            tilLokasi.error = getString(it)
            return
        }

        if (harga == null || harga <= 0) {
            tilHarga.error = getString(R.string.error_harga_tidak_valid)
            return
        }

        // Buku baru minimal stok 1; saat edit boleh 0 (stok habis)
        val minStok = if (bookId == null) 1L else 0L

        if (stok == null || stok < minStok || stok > 9999) {
            tilStok.error = getString(
                if (bookId == null)
                    R.string.error_stok_minimal
                else
                    R.string.error_stok_tidak_valid
            )
            return
        }

        if (kondisi.isEmpty()) {
            tilKondisi.error = getString(R.string.error_kondisi_kosong)
            return
        }

        if (!NetworkUtils.isOnline(this)) {
            Toast.makeText(
                this,
                R.string.error_jaringan,
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val uid = auth.currentUser?.uid ?: return
        val form = FormData(
            judul, penulis, kategori, lokasi, harga, stok, kondisi, deskripsi
        )

        setLoading(true)

        val baru = selectedFile

        if (baru != null) {
            // Unggah foto dulu, baru simpan datanya
            CloudinaryUploader.upload(
                baru,
                onSuccess = { url ->
                    if (isDestroyed) return@upload
                    lanjutSimpan(uid, form, url)
                },
                onError = { pesan ->
                    if (isDestroyed) return@upload
                    setLoading(false)
                    Toast.makeText(
                        this,
                        getString(R.string.error_upload_foto, pesan),
                        Toast.LENGTH_LONG
                    ).show()
                }
            )
        } else {
            val url = if (hapusFoto) "" else fotoUrlLama
            lanjutSimpan(uid, form, url)
        }
    }

    // ==============================
    // LANJUT SIMPAN
    // ==============================

    private fun lanjutSimpan(uid: String, form: FormData, fotoUrl: String) {
        val id = bookId

        if (id == null) {
            tambahBuku(uid, form, fotoUrl)
        } else {
            val data = mapOf<String, Any>(
                "judul" to form.judul,
                "penulis" to form.penulis,
                "kategori" to form.kategori,
                "lokasi" to form.lokasi,
                "harga" to form.harga,
                "stok" to form.stok,
                "kondisi" to form.kondisi,
                "deskripsi" to form.deskripsi,
                "fotoUrl" to fotoUrl
            )

            db.collection("books").document(id).update(data)
                .addOnSuccessListener {
                    selesai(R.string.msg_buku_diperbarui)
                }
                .addOnFailureListener {
                    gagal(it)
                }
        }
    }

    // ==============================
    // TAMBAH BUKU
    // ==============================

    private fun tambahBuku(uid: String, form: FormData, fotoUrl: String) {
        // Ambil nama dan nomor WA penjual dari profil
        db.collection("users").document(uid).get()
            .addOnSuccessListener { profil ->
                val nama = profil.getString("nama")
                val wa = profil.getString("noWhatsApp")

                if (nama == null || wa == null) {
                    setLoading(false)
                    Toast.makeText(
                        this,
                        R.string.error_profil_tidak_ada,
                        Toast.LENGTH_LONG
                    ).show()
                    return@addOnSuccessListener
                }

                val data = hashMapOf<String, Any>(
                    "judul" to form.judul,
                    "penulis" to form.penulis,
                    "kategori" to form.kategori,
                    "lokasi" to form.lokasi,
                    "harga" to form.harga,
                    "stok" to form.stok,
                    "kondisi" to form.kondisi,
                    "deskripsi" to form.deskripsi,
                    "fotoUrl" to fotoUrl,
                    "sellerId" to uid,
                    "sellerNama" to nama,
                    "sellerWa" to wa,
                    "createdAt" to FieldValue.serverTimestamp()
                )

                db.collection("books").add(data)
                    .addOnSuccessListener {
                        selesai(R.string.msg_buku_disimpan)
                    }
                    .addOnFailureListener {
                        gagal(it)
                    }
            }
            .addOnFailureListener {
                gagal(it)
            }
    }

    // ==============================
    // HASIL SIMPAN
    // ==============================

    private fun selesai(pesan: Int) {
        selectedFile?.delete()

        Toast.makeText(
            this,
            pesan,
            Toast.LENGTH_SHORT
        ).show()

        finish()
    }

    private fun gagal(e: Exception) {
        setLoading(false)

        Toast.makeText(
            this,
            getString(R.string.error_simpan_buku, e.message),
            Toast.LENGTH_LONG
        ).show()
    }

    // ==============================
    // LOADING
    // ==============================

    private fun setLoading(loading: Boolean) {
        progress.visibility =
            if (loading) View.VISIBLE else View.GONE

        btnSimpan.isEnabled = !loading
        btnKamera.isEnabled = !loading
        btnGaleri.isEnabled = !loading
        btnHapusFoto.isEnabled = !loading
    }

    companion object {
        const val EXTRA_BOOK_ID = "book_id"

        private const val KEY_URL_LAMA = "foto_url_lama"
        private const val KEY_HAPUS = "hapus_foto"
        private const val KEY_SELECTED = "selected_file"
        private const val KEY_CAMERA = "camera_file"
    }
}
