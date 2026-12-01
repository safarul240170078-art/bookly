# Bookly

Aplikasi katalog dan penjualan buku bekas berbasis Android (Kotlin, XML, Material Design 3).

## Identitas
- Nama: Safarul Akbar
- NIM: 240170078
- Judul: Bookly: Aplikasi Katalog dan Penjualan Buku Bekas Berbasis Android

## Unduh
- **APK (unduh langsung):** https://github.com/safarul240170078-art/bookly/releases/download/v1.0/Bookly-v1.0.apk
- Halaman rilis: https://github.com/safarul240170078-art/bookly.git

## Fitur
- Registrasi, login, logout, dan atur ulang kata sandi lewat email (Firebase Authentication)
- Profil dengan foto profil opsional dan edit profil
- CRUD buku dengan foto (Cloud Firestore dan Cloudinary)
- Stok buku yang dikelola penjual
- Lokasi buku dan tombol "Lihat di Peta" (Google Maps)
- Pencarian dan filter (judul, penulis, kategori, lokasi, harga)
- Detail buku dan tombol hubungi penjual via WhatsApp
- Kamera dan galeri dengan izin runtime
- Penanganan kondisi tanpa koneksi, loading, dan data kosong

## Teknologi
Kotlin, MVVM sederhana (ViewModel, LiveData), Firebase Authentication,
Cloud Firestore, Glide, Cloudinary (unggah unsigned).

## Menjalankan dari kode
1. Buka proyek di Android Studio, lalu tunggu Gradle Sync.
2. Pastikan `app/google-services.json` ada.
3. Isi `CLOUD_NAME` dan `UPLOAD_PRESET` di `CloudinaryConfig.kt`.
4. Jalankan di emulator atau perangkat (Android 8.0 ke atas).

## Akun uji
Email: safarulakbar24@gmail.com
Kata sandi: test123

## Keterbatasan
- Foto yang sudah diunggah tidak ikut terhapus dari Cloudinary saat buku atau foto profil dihapus (batas jalur unggah unsigned).
- Lokasi berupa teks bebas, bukan GPS, sehingga salah ketik tidak dikoreksi otomatis.
- Belum ada chat atau pembayaran di dalam aplikasi.