# commit-bertahap.ps1 -- jalankan dari folder utama proyek

if (-not (Test-Path ".\gradlew.bat") -or -not (Test-Path ".\app")) {
    Write-Host "Jalankan dari folder utama proyek (berisi gradlew.bat dan folder app)." -ForegroundColor Red
    exit 1
}

# Pengaman 1: .gitignore harus mengabaikan berkas sensitif
$gi = ""
if (Test-Path ".gitignore") { $gi = Get-Content ".gitignore" -Raw }
foreach ($wajib in @("*.jks", "*.keystore", "local.properties", "/app/release/")) {
    if ($gi -notmatch [regex]::Escape($wajib)) {
        Write-Host "Tambahkan baris '$wajib' ke .gitignore dulu, lalu jalankan lagi." -ForegroundColor Red
        exit 1
    }
}

# Siapkan repository
if (-not (Test-Path ".git")) { git init | Out-Null }
$adaCommit = git rev-list -n 1 --all 2>$null
if (-not $adaCommit) { git symbolic-ref HEAD refs/heads/main }

if (-not (git config user.name) -or -not (git config user.email)) {
    Write-Host "Atur identitas Git dulu:" -ForegroundColor Red
    Write-Host '  git config --global user.name "Nama Kamu"'
    Write-Host '  git config --global user.email "emailgithub@contoh.com"'
    exit 1
}

function Simpan-Grup([string]$pesan, [string[]]$paths) {
    foreach ($p in $paths) {
        if (Test-Path $p) {
            git add -- $p 2>$null
        } else {
            Write-Host "  (dilewati, tidak ada: $p)" -ForegroundColor DarkYellow
        }
    }

    # Pengaman 2: berhenti kalau ada berkas sensitif ikut ter-stage
    $staged = git diff --cached --name-only
    if ($staged -match '\.(jks|keystore|apk)$|local\.properties') {
        Write-Host "BERHENTI: ada berkas sensitif ter-stage:" -ForegroundColor Red
        $staged | Where-Object { $_ -match '\.(jks|keystore|apk)$|local\.properties' }
        git reset -q
        exit 1
    }

    if (-not $staged) {
        Write-Host "Dilewati (tidak ada perubahan): $pesan" -ForegroundColor Yellow
        return
    }
    git commit -q -m $pesan
    Write-Host ("OK  " + $pesan + "  (" + @($staged).Count + " berkas)") -ForegroundColor Green
}

$kt  = "app/src/main/java/com/akbar/bookly"
$res = "app/src/main/res"

Simpan-Grup "chore: setup proyek Android dan konfigurasi Firebase" @(
    ".gitignore", "build.gradle.kts", "settings.gradle.kts", "gradle.properties",
    "gradle", "gradlew", "gradlew.bat",
    "app/build.gradle.kts", "app/proguard-rules.pro", "app/.gitignore",
    "app/google-services.json", "app/src/test", "app/src/androidTest"
)

Simpan-Grup "style: tema, warna, teks, dan ikon aplikasi" @(
    "app/src/main/AndroidManifest.xml",
    "$res/values", "$res/values-night",
    "$res/xml/data_extraction_rules.xml", "$res/xml/backup_rules.xml",
    "$res/mipmap*", "$res/drawable/ic_launcher*", "$res/drawable-v24/ic_launcher*"
)

Simpan-Grup "feat: autentikasi (splash, login, registrasi, lupa sandi)" @(
    "$kt/SplashActivity.kt", "$kt/LoginActivity.kt", "$kt/RegisterActivity.kt",
    "$kt/AuthErrorHelper.kt",
    "$res/layout/activity_splash.xml", "$res/layout/activity_login.xml",
    "$res/layout/activity_register.xml", "$res/layout/dialog_reset_password.xml"
)

Simpan-Grup "feat: katalog buku dan navigasi bawah" @(
    "$kt/Book.kt", "$kt/BooksViewModel.kt", "$kt/BookAdapter.kt",
    "$kt/BookListFragment.kt", "$kt/MainActivity.kt", "$kt/ViewExt.kt",
    "$kt/NetworkUtils.kt",
    "$res/layout/activity_main.xml", "$res/layout/fragment_book_list.xml",
    "$res/layout/item_book.xml", "$res/menu",
    "$res/drawable/ic_home.xml", "$res/drawable/ic_book.xml",
    "$res/drawable/ic_person.xml", "$res/drawable/ic_menu.xml",
    "$res/drawable/ic_add.xml", "$res/drawable/ic_arrow_back.xml"
)

Simpan-Grup "feat: CRUD buku, detail, dan stok" @(
    "$kt/BookFormActivity.kt", "$kt/BookDetailActivity.kt",
    "$res/layout/activity_book_form.xml", "$res/layout/activity_book_detail.xml"
)

Simpan-Grup "feat: pencarian, filter, dan lokasi bebas ketik" @(
    "$kt/FilterViewModel.kt", "$kt/LokasiUtils.kt",
    "$res/layout/dialog_filter.xml", "$res/drawable/ic_search.xml"
)

Simpan-Grup "feat: foto buku via kamera/galeri dan Cloudinary" @(
    "$kt/ImageUtils.kt", "$kt/CloudinaryUploader.kt", "$kt/CloudinaryConfig.kt",
    "$res/xml/file_paths.xml",
    "$res/drawable/bg_photo.xml", "$res/drawable/ic_image.xml"
)

Simpan-Grup "feat: profil, edit profil, dan foto profil" @(
    "$kt/ProfileFragment.kt", "$kt/EditProfileActivity.kt",
    "$res/layout/fragment_profile.xml", "$res/layout/activity_edit_profile.xml",
    "$res/drawable/bg_avatar.xml", "$res/drawable/ic_avatar_placeholder.xml"
)

Simpan-Grup "docs: README" @("README.md")

Write-Host ""
Write-Host "Selesai. Berkas yang belum masuk commit manapun:" -ForegroundColor Cyan
git status --short