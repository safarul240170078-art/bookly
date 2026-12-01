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
import androidx.activity.result.PickVisualMediaRequest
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
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.io.File

class EditProfileActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    // Status foto
    private var profilDimuat = false          // data profil sudah selesai dimuat dari server
    private var fotoUrlLama: String = ""      // foto yang sudah tersimpan
    private var hapusFoto = false             // pengguna menekan "Hapus foto"
    private var selectedFile: File? = null    // foto baru yang sudah dikecilkan
    private var cameraFile: File? = null      // berkas sementara untuk kamera

    private lateinit var tilNama: TextInputLayout
    private lateinit var tilWa: TextInputLayout
    private lateinit var tilLokasi: TextInputLayout
    private lateinit var etNama: TextInputEditText
    private lateinit var etWa: TextInputEditText
    private lateinit var etLokasi: MaterialAutoCompleteTextView
    private lateinit var ivAvatar: ImageView
    private lateinit var btnKamera: MaterialButton
    private lateinit var btnGaleri: MaterialButton
    private lateinit var btnHapusFoto: MaterialButton
    private lateinit var btnSimpan: MaterialButton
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
        if (diizinkan) luncurkanKamera()
        else Toast.makeText(this, R.string.error_izin_kamera, Toast.LENGTH_LONG).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)
        findViewById<View>(R.id.root).applySystemBarsPadding(findViewById(R.id.toolbar))
        findViewById<MaterialToolbar>(R.id.toolbar).setNavigationOnClickListener { finish() }

        tilNama = findViewById(R.id.tilNama)
        tilWa = findViewById(R.id.tilWa)
        tilLokasi = findViewById(R.id.tilLokasi)
        etNama = findViewById(R.id.etNama)
        etWa = findViewById(R.id.etWa)
        etLokasi = findViewById(R.id.etLokasi)
        ivAvatar = findViewById(R.id.ivAvatar)
        btnKamera = findViewById(R.id.btnKamera)
        btnGaleri = findViewById(R.id.btnGaleri)
        btnHapusFoto = findViewById(R.id.btnHapusFoto)
        btnSimpan = findViewById(R.id.btnSimpan)
        progress = findViewById(R.id.progress)

        LokasiUtils.loadSuggestions { saran ->
            if (isDestroyed) return@loadSuggestions
            etLokasi.setAdapter(
                ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, saran)
            )
        }

        // Pulihkan status jika Activity dibuat ulang oleh sistem (misalnya layar diputar)
        if (savedInstanceState != null) {
            profilDimuat = savedInstanceState.getBoolean(KEY_DIMUAT, false)
            fotoUrlLama = savedInstanceState.getString(KEY_URL_LAMA).orEmpty()
            hapusFoto = savedInstanceState.getBoolean(KEY_HAPUS, false)
            selectedFile = savedInstanceState.getString(KEY_SELECTED)
                ?.let { File(it) }?.takeIf { it.exists() }
            cameraFile = savedInstanceState.getString(KEY_CAMERA)?.let { File(it) }
        }

        // Muat profil kalau belum pernah berhasil dimuat
        if (!profilDimuat) muatProfil()

        btnKamera.setOnClickListener { bukaKamera() }
        btnGaleri.setOnClickListener {
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        btnHapusFoto.setOnClickListener {
            selectedFile?.delete()
            selectedFile = null
            hapusFoto = true
            tampilkanFoto()
        }
        btnSimpan.setOnClickListener { simpan() }

        tampilkanFoto()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_DIMUAT, profilDimuat)
        outState.putString(KEY_URL_LAMA, fotoUrlLama)
        outState.putBoolean(KEY_HAPUS, hapusFoto)
        outState.putString(KEY_SELECTED, selectedFile?.absolutePath)
        outState.putString(KEY_CAMERA, cameraFile?.absolutePath)
    }

    // ---------- Foto ----------

    private fun bukaKamera() {
        val izin = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
        if (izin == PackageManager.PERMISSION_GRANTED) luncurkanKamera()
        else requestCamera.launch(Manifest.permission.CAMERA)
    }

    private fun luncurkanKamera() {
        val dir = File(cacheDir, "camera").apply { mkdirs() }
        val berkas = File(dir, "profil_${System.currentTimeMillis()}.jpg")
        cameraFile = berkas
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", berkas)
        try {
            takePicture.launch(uri)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.error_kamera_tidak_ada, Toast.LENGTH_LONG).show()
        }
    }

    // Kecilkan foto (maksimal 512 px) di thread terpisah, lalu tampilkan sebagai pratinjau
    private fun siapkanFoto(uri: Uri, sumberSementara: File?) {
        setLoading(true)
        ImageUtils.prepareAsync(
            this, uri, maxSide = 512,
            onSuccess = { hasil ->
                sumberSementara?.delete()
                if (isDestroyed) return@prepareAsync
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
                Toast.makeText(this, getString(R.string.error_foto_proses, pesan), Toast.LENGTH_LONG).show()
            }
        )
    }

    private fun tampilkanFoto() {
        val baru = selectedFile
        val punyaLama = !hapusFoto && fotoUrlLama.isNotBlank()
        when {
            baru != null -> ivAvatar.loadAvatar(baru)
            punyaLama -> ivAvatar.loadAvatar(fotoUrlLama)
            else -> ivAvatar.loadAvatar(null)
        }
        btnHapusFoto.visibility = if (baru != null || punyaLama) View.VISIBLE else View.GONE
    }

    // ---------- Data ----------

    private fun muatProfil() {
        val uid = auth.currentUser?.uid ?: return
        setLoading(true)
        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                if (isDestroyed) return@addOnSuccessListener
                etNama.setText(doc.getString("nama").orEmpty())
                etWa.setText(doc.getString("noWhatsApp").orEmpty())
                etLokasi.setText(doc.getString("lokasi").orEmpty(), false)
                fotoUrlLama = doc.getString("fotoUrl").orEmpty()
                profilDimuat = true
                setLoading(false)
                tampilkanFoto()
            }
            .addOnFailureListener { e ->
                if (isDestroyed) return@addOnFailureListener
                setLoading(false)
                Toast.makeText(this, getString(R.string.error_ubah_profil, e.message), Toast.LENGTH_LONG).show()
                finish()
            }
    }

    private fun simpan() {
        // Jangan menyimpan sebelum profil selesai dimuat (supaya foto lama tidak terhapus tanpa sengaja)
        if (!profilDimuat) return

        listOf(tilNama, tilWa, tilLokasi).forEach { it.error = null }

        val nama = etNama.text.toString().trim()
        val wa = etWa.text.toString().trim()
        val lokasi = LokasiUtils.format(etLokasi.text.toString())

        if (nama.isEmpty()) { tilNama.error = getString(R.string.error_nama_kosong); return }
        if (wa.length < 9 || !wa.all { it.isDigit() }) {
            tilWa.error = getString(R.string.error_wa_tidak_valid); return
        }
        LokasiUtils.errorFor(lokasi)?.let { tilLokasi.error = getString(it); return }

        if (!NetworkUtils.isOnline(this)) {
            Toast.makeText(this, R.string.error_jaringan, Toast.LENGTH_LONG).show()
            return
        }

        val uid = auth.currentUser?.uid ?: return
        setLoading(true)

        val baru = selectedFile
        if (baru != null) {
            // Unggah foto dulu, baru simpan datanya
            CloudinaryUploader.upload(
                baru,
                onSuccess = { url ->
                    if (isDestroyed) return@upload
                    simpanProfil(uid, nama, wa, lokasi, url)
                },
                onError = { pesan ->
                    if (isDestroyed) return@upload
                    setLoading(false)
                    Toast.makeText(this, getString(R.string.error_upload_foto, pesan), Toast.LENGTH_LONG).show()
                }
            )
        } else {
            val url = if (hapusFoto) "" else fotoUrlLama
            simpanProfil(uid, nama, wa, lokasi, url)
        }
    }

    private fun simpanProfil(uid: String, nama: String, wa: String, lokasi: String, fotoUrl: String) {
        val data = mapOf<String, Any>(
            "nama" to nama,
            "noWhatsApp" to wa,
            "lokasi" to lokasi,
            "fotoUrl" to fotoUrl
        )
        db.collection("users").document(uid).set(data, SetOptions.merge())
            .addOnSuccessListener { perbaruiBukuPenjual(uid, nama, wa) }
            .addOnFailureListener { e ->
                if (isDestroyed) return@addOnFailureListener
                setLoading(false)
                Toast.makeText(this, getString(R.string.error_ubah_profil, e.message), Toast.LENGTH_LONG).show()
            }
    }

    // Nama dan nomor WA disalin ke tiap buku, jadi buku milik penjual ikut diperbarui
    private fun perbaruiBukuPenjual(uid: String, nama: String, wa: String) {
        db.collection("books").whereEqualTo("sellerId", uid).get()
            .addOnSuccessListener { snap ->
                if (snap.isEmpty) {
                    selesai()
                    return@addOnSuccessListener
                }
                val batch = db.batch()
                snap.documents.forEach { d ->
                    batch.update(
                        d.reference,
                        mapOf<String, Any>("sellerNama" to nama, "sellerWa" to wa)
                    )
                }
                batch.commit()
                    .addOnSuccessListener { selesai() }
                    .addOnFailureListener { sebagianGagal(it) }
            }
            .addOnFailureListener { sebagianGagal(it) }
    }

    private fun selesai() {
        selectedFile?.delete()
        Toast.makeText(this, R.string.msg_profil_diperbarui, Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun sebagianGagal(e: Exception) {
        if (isDestroyed) return
        setLoading(false)
        Toast.makeText(this, getString(R.string.error_update_buku_penjual, e.message), Toast.LENGTH_LONG).show()
    }

    private fun setLoading(loading: Boolean) {
        progress.visibility = if (loading) View.VISIBLE else View.GONE
        btnSimpan.isEnabled = !loading
        btnKamera.isEnabled = !loading
        btnGaleri.isEnabled = !loading
        btnHapusFoto.isEnabled = !loading
    }

    companion object {
        private const val KEY_DIMUAT = "profil_dimuat"
        private const val KEY_URL_LAMA = "foto_url_lama"
        private const val KEY_HAPUS = "hapus_foto"
        private const val KEY_SELECTED = "selected_file"
        private const val KEY_CAMERA = "camera_file"
    }
}