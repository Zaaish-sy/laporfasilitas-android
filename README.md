# LaporFasilitas (Android)

Aplikasi Android untuk melaporkan kerusakan fasilitas umum: warga memotret kerusakan, menandai lokasinya, lalu memantau penanganannya. Laporan diperiksa moderator sebelum tampil ke pengguna lain.

Aplikasi ini adalah klien dari backend [`laporfasilitas-api`](https://github.com/Zaaish-sy/laporfasilitas-api). Dokumen ini menjelaskan aplikasinya; cara menjalankan backend ada di README repo tersebut.

## Fitur yang sudah ada

- **Akun**: daftar dan masuk. Token masuk disimpan terenkripsi dengan Android Keystore dan dikeluarkan dari cadangan Android.
- **Navigasi**: bilah bawah dengan empat tab, yaitu Beranda, Peta, Laporan, dan Profil. Setiap tab mempertahankan isinya saat pengguna berpindah tab; bilah disembunyikan di layar detail dan formulir.
- **Beranda**: menampilkan laporan terbit dalam radius 3 km dari posisi pengguna. Bila tidak ada yang terdekat, posisi tidak dapat dibaca, atau izin lokasi belum diberikan, daftar menampilkan semua laporan terbit disertai penjelasan.
- **Buat laporan**: foto dari kamera atau galeri (pemilih foto sistem), kategori, deskripsi, dan lokasi dari GPS. Foto diperkecil sebelum diunggah. Tombol kirim tetap terlihat di bawah layar.
- **Laporan** (laporan saya) dan **detail laporan**: tiga status tampil terpisah dengan lencana berwarna, yaitu tinjauan, penayangan, dan penanganan, disertai riwayat status berbentuk linimasa dan catatan moderator bagi pelapor. Pengunjung lain hanya melihat status penanganan.
- **Revisi**: laporan yang diminta direvisi dapat diperbaiki dan diajukan ulang. Bila laporan sudah berubah di server, aplikasi memberi tahu dan memuat ulang.
- **Peta**: marker semua laporan terbit; ketuk marker untuk ringkasan, lalu buka detail. Ada filter kategori dan status, serta titik lokasi pengguna setelah izin diberikan. Posisi dan zoom peta dipertahankan saat berpindah tab atau layar diputar.
- **Profil**: nama, email, nomor telepon, versi aplikasi, dan tombol keluar.
- **Penanganan galat**: tampilan loading, kosong, dan galat jaringan, serta pesan khusus untuk 409, 413, 422, dan 429.

Moderasi dilakukan di dashboard web backend (`/admin`), bukan di aplikasi ini.

## Tampilan

Tangkapan layar diambil dari aplikasi yang berjalan di HP terhadap backend produksi, dengan akun dan data demo.

| Masuk | Daftar | Beranda |
| --- | --- | --- |
| <img src="docs/screenshots/01-login.jpg" width="240" alt="Layar masuk"> | <img src="docs/screenshots/02-daftar.jpg" width="240" alt="Layar daftar"> | <img src="docs/screenshots/03-beranda.jpg" width="240" alt="Beranda dengan daftar laporan terbit"> |

| Peta | Ringkasan marker | Detail laporan |
| --- | --- | --- |
| <img src="docs/screenshots/04-peta.jpg" width="240" alt="Peta dengan marker laporan"> | <img src="docs/screenshots/05-peta-ringkasan.jpg" width="240" alt="Peta dengan ringkasan marker terpilih"> | <img src="docs/screenshots/06-detail-laporan.jpg" width="240" alt="Detail laporan orang lain dengan riwayat status"> |

| Laporan saya | Detail laporan saya | Laporan perlu revisi |
| --- | --- | --- |
| <img src="docs/screenshots/07-laporan-saya.jpg" width="240" alt="Daftar laporan saya dengan lencana status"> | <img src="docs/screenshots/08-detail-laporan-saya.jpg" width="240" alt="Detail laporan sendiri dengan tiga status"> | <img src="docs/screenshots/11-detail-perlu-revisi.jpg" width="240" alt="Detail laporan yang diminta revisi, dengan tombol Revisi laporan"> |

| Buat laporan: foto dan informasi | Buat laporan: lokasi | Profil |
| --- | --- | --- |
| <img src="docs/screenshots/09-buat-laporan-foto.jpg" width="240" alt="Formulir buat laporan, bagian foto dan informasi"> | <img src="docs/screenshots/10-buat-laporan-lokasi.jpg" width="240" alt="Formulir buat laporan, bagian lokasi"> | <img src="docs/screenshots/12-profil.jpg" width="240" alt="Layar profil"> |

## Teknologi

| Bagian | Versi |
| --- | --- |
| Bahasa | Kotlin 2.2.10 |
| Android Gradle Plugin | 9.4.1 (Gradle 9.6.0 lewat wrapper) |
| SDK | minSdk 24, targetSdk 37, compileSdk 37 |
| Antarmuka | Jetpack Compose (BOM 2026.02.01), Material 3 (tema terang, palet teal), Navigation 3 |
| Jaringan | Retrofit 3.0.0, OkHttp 4.12.0, kotlinx.serialization |
| Peta | MapLibre Native Android 13.5.4, tile OpenFreeMap (gaya Liberty) |
| Lokasi | Google Play services Location 21.3.0 |
| Gambar | Coil 3.4.0 |
| Penyimpanan lokal | DataStore 1.2.1, Android Keystore |

## Menjalankan aplikasi

Prasyarat: Android Studio versi terbaru yang mendukung AGP 9.4.1, dan Android SDK 37 (dipasang lewat SDK Manager). JDK memakai yang dibawa Android Studio.

1. Buka folder repo ini di Android Studio dan tunggu Gradle sync selesai.
2. Pilih perangkat (HP dengan USB debugging atau emulator) lalu jalankan konfigurasi `app`.

Dari terminal (Windows):

```powershell
.\gradlew.bat assembleDebug
```

APK debug ada di `app\build\outputs\apk\debug\`.

### Alamat backend

Alamat API ada di satu konstanta, `ApiConfig.BASE_URL` (`app/src/main/java/com/saidtudio/laporfasilitas/data/api/ApiConfig.kt`), dan saat ini menunjuk ke backend produksi `https://laporfasilitas-api.vercel.app/api/v1/`. Mengganti ke server lain cukup dengan mengubah konstanta itu. Aplikasi belum diuji terhadap backend lokal.

### Izin

- `INTERNET`
- `ACCESS_COARSE_LOCATION` dan `ACCESS_FINE_LOCATION`: daftar terdekat, lokasi laporan, dan titik lokasi di peta. Aplikasi tetap bisa dipakai tanpa izin ini, dengan tampilan semua laporan terbit.

Kamera dan galeri dibuka lewat aplikasi kamera dan pemilih foto sistem, sehingga aplikasi tidak meminta izin kamera atau penyimpanan.

## Menjalankan tes

```powershell
.\gradlew.bat testDebugUnitTest
```

Per 13 Desember 2026 ada 136 tes unit dan semuanya lulus. Tes mencakup pemetaan galat API, logika daftar dan peta, penyaringan, pemilihan marker, perpindahan tab, profil, serta pemetaan warna status dan kontras teksnya. Tampilan layar (Compose) belum memiliki tes otomatis dan diperiksa manual di perangkat.

## Peta dan atribusi

Peta memakai data OpenStreetMap lewat layanan tile publik OpenFreeMap tanpa kunci API. Atribusi (© OpenStreetMap contributors, OpenMapTiles, OpenFreeMap) ditampilkan di layar peta dan wajib dipertahankan bila gaya peta diganti. OpenFreeMap adalah layanan publik tanpa jaminan ketersediaan; alamat gaya peta ada di `MapConfig.STYLE_URL` sehingga penyedia dapat diganti dengan satu perubahan.

## Struktur kode

```
app/src/main/java/com/saidtudio/laporfasilitas/
  data/        api (Retrofit, galat), image (kompresi foto), location, model, repository, token
  ui/          auth, common, map, navigation, profile, report, theme
```

## Status terhadap kriteria MVP

Per 13 Desember 2026, merujuk PRD bagian 13.1:

| # | Kriteria | Status |
| --- | --- | --- |
| 1 | Daftar dan masuk | Terpenuhi |
| 2 | Buat laporan (foto, kategori, deskripsi, lokasi) | Terpenuhi |
| 3 | Laporan tersimpan di backend | Terpenuhi |
| 4 | Hasil analisis AI terbaca | Sebagian: AI dinonaktifkan, aplikasi menampilkan status menunggu tinjauan |
| 5 | Laporan lolos pemeriksaan dilihat pengguna lain | Terpenuhi |
| 6 | Daftar dan peta | Terpenuhi |
| 7 | Riwayat laporan | Terpenuhi |
| 8 | Admin memeriksa dan memperbarui status | Terpenuhi untuk status moderasi dan publikasi lewat dashboard web; status penyelesaian bergantung pada #11 dan #12 |
| 9 | Hak akses volunteer | Sebagian: dibuktikan oleh tes backend, belum teramati dengan akun volunteer di produksi |
| 10 | Perubahan status tersimpan di riwayat | Terpenuhi |
| 11 | Bukti penyelesaian | Belum |
| 12 | Selesai hanya lewat konfirmasi | Belum |
| 13 | Tanpa kehilangan draft saat koneksi terganggu | Sebagian: belum ada draft lokal |
| 14 | Loading, kosong, galat (413, 422, 429, 409) | Sebagian: 422, 429, dan 409 teramati; 413 teruji unit tetapi tidak terjangkau dari UI; kondisi kosong di peta tidak dapat dipicu dengan data yang ada |
| 15 | Uji fungsional, keamanan dasar, usability | Sebagian: uji usability dengan pengguna belum dilakukan |

## Keterbatasan yang diketahui

- Belum ada draft lokal (Room), sehingga laporan yang belum terkirim hilang bila aplikasi ditutup.
- Belum ada konfirmasi komunitas dan bukti penyelesaian, sehingga status penyelesaian belum berubah dari "Menunggu tindakan".
- Peta memuat satu halaman dari daftar laporan terbit; untuk data yang jauh lebih besar diperlukan endpoint khusus peta.
- Posisi kamera peta dipertahankan saat berpindah tab atau layar diputar, tetapi kembali ke Samarinda setelah aplikasi ditutup dari daftar aplikasi terbaru.
- Tampilan hanya tema terang. Font Inter dan logo aplikasi belum dipasang: logo di layar masuk berupa tanda sementara, dan ikon peluncur masih bawaan template Android.
- Belum ada lupa kata sandi, ubah profil, dan notifikasi.
