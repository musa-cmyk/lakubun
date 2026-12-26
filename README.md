<p align="center"><img src="docs/gambar/banner.webp" alt="Lakubun, catatan penjualan harian untuk pedagang kecil, dengan tampilan Beranda dan Laporan" width="900"></p>

<p align="center"><a href="https://github.com/musa-cmyk/lakubun/releases/latest/download/Lakubun.apk"><img src="docs/gambar/unduh.webp" alt="Unduh Lakubun untuk Android" width="300"></a></p>

Lakubun membantu pedagang kecil mencatat hasil jualan tanpa ribet. Setiap tutup jualan ia bertanya "Hari ini dapat berapa?", dan jawabannya bisa diketik langsung di notifikasi. Versi pertama ditujukan untuk pedagang es teh; jenis usaha lain menyusul.

Dibuat oleh musa-cmyk · Ruang Digital

## Cara pakai

| 1. Jawab pengingat | 2. Atau catat di aplikasi | 3. Lihat hasilnya | 4. Baca laporannya |
|:---:|:---:|:---:|:---:|
| <img src="docs/gambar/notifikasi.webp" alt="Notifikasi Hari ini dapat berapa dengan tombol Isi di sini dan Tidak jualan" width="200"> | <img src="docs/gambar/catat.webp" alt="Layar catat dengan angka 195.000 dan kondisi Hujan" width="200"> | <img src="docs/gambar/beranda.webp" alt="Beranda dengan penjualan hari ini dan grafik 7 hari" width="200"> | <img src="docs/gambar/laporan.webp" alt="Laporan 7 hari dan saran saat omset turun" width="200"> |
| Ketik angkanya saja, misalnya 195 | Tambahkan hujan, buka setengah hari, atau belanja | Dibandingkan dengan hari yang sama biasanya | Omset turun dijelaskan penyebabnya |

Isi layar pada gambar adalah data contoh.

## Tampilan lain

| Catat di sela jualan | Bon pembeli | Untung per cup | Tema gelap |
|:---:|:---:|:---:|:---:|
| <img src="docs/gambar/berkala.webp" alt="Beranda dengan jumlah sementara dan daftar uang masuk beserta jamnya" width="200"> | <img src="docs/gambar/bon.webp" alt="Daftar bon pembeli dengan nama, jumlah, dan sejak kapan" width="200"> | <img src="docs/gambar/untung.webp" alt="Penghitung untung per cup dari modal bahan" width="200"> | <img src="docs/gambar/gelap.webp" alt="Beranda dalam tema gelap" width="200"> |

## Fitur

- Uang masuk bisa dicatat setiap ada pembeli, dengan mengetik uangnya atau jumlah cup. Saat tutup, hitung uangnya, lalu Lakubun memberi tahu pas, kurang, atau lebih
- Yang tidak sempat mencatat di sela jualan cukup mengisi totalnya sekali
- Bon pembeli: siapa yang bon, berapa, dan sejak kapan. Bisa dibayar lunas atau sebagian, bon lama bisa dimasukkan, dan rekapnya bisa dikirim
- Pengingat saat tutup, dan sekali lagi besok pagi jika masih kosong
- Kondisi jualan, belanja bahan, dan catatan bebas untuk tiap hari
- Laporan 7 hari dan per bulan, serta saran saat omset turun
- Perkiraan untung per cup dari modal bahan
- Masuk dengan akun Google sendiri, dan catatan tersalin otomatis ke Google Drive milik pengguna
- Ganti HP cukup masuk lagi. Kalau dua HP mencatat hari yang sama, keduanya disimpan dan pengguna memilih yang benar
- Daftar yang dijual, misalnya es teh, kopi saset, dan snack, tetapi mencatatnya tetap satu angka
- Cadangan, rekap untuk WhatsApp, dan kirim aplikasi ke teman
- Tema terang, gelap, atau mengikuti HP
- Tanpa iklan dan pelacakan. Pembuat aplikasi tidak bisa melihat catatan siapa pun, lihat [kebijakan privasi](https://musa-cmyk.github.io/lakubun/privasi.html)

## Cara memasang

1. [Unduh Lakubun.apk](https://github.com/musa-cmyk/lakubun/releases/latest/download/Lakubun.apk) di HP Android 8 ke atas.
2. Buka berkasnya, lalu izinkan "Instal dari sumber ini".
3. Ketuk **Tambah uang masuk**, lalu masuk dengan akun Google. Cukup sekali; setelah itu mencatat bisa tanpa internet.
4. Buka **Lainnya**, atur jam tutup jualan, lalu nyalakan pengingat.

Versi baru dipasang di atas versi lama tanpa menghapus catatan. Kalau pengingat tidak muncul, izinkan Lakubun berjalan di latar belakang di pengaturan baterai HP.

## Dukung proyek ini

Lakubun gratis dan semua fiturnya terbuka. Kalau terbantu, dukung pengembangannya lewat [Saweria](https://saweria.co/pixeldev).

<details>
<summary>Untuk pengembang</summary>

- Tampilan dan hitungan: `android/app/src/main/assets/web/index.html`, satu halaman tanpa kerangka kerja.
- Android (Kotlin): `Buku` menyimpan catatan, `Pengingat` mengatur alarm dan notifikasi, `awan/` mengurus akun Google, penggabungan, dan salinan ke Drive (izin `drive.file`), `Standar` mengurus info dan update, `MainActivity.Jembatan` menghubungkan halaman.
- Uji halaman: `python3 uji/web_test.py` (perlu Playwright). Uji logika: `cd android && ./gradlew :app:testDebugUnitTest`.
- Masuk Google hanya berfungsi pada APK dengan tanda tangan yang terdaftar. Salinan proyek ini perlu proyek Google Cloud dan klien OAuth Android sendiri.
- Setiap push ke `main` yang mengubah aplikasi menerbitkan rilis `v1.0.N`. Perlu secret `LAKUBUN_KEYSTORE_B64` (PKCS12, alias `lakubun`, di-base64) dan `LAKUBUN_KEY_PASS`.
- Pengumuman di lonceng ditulis di `meta/info.json`. Tipe `penting` muncul sekali sebagai jendela.
- Gambar README berasal dari `PotretTest` di emulator, lalu dirangkai dengan `docs/gambar/susun.py`.

</details>

## Lisensi

GPL-3.0-or-later dengan ketentuan atribusi pasal 7(b), lihat [LICENSE](LICENSE) dan [NOTICE](NOTICE). Font Plus Jakarta Sans memakai SIL Open Font License 1.1, teksnya ada di folder yang sama dengan fontnya. AndroidX memakai Apache-2.0. Pustaka Google Play services memakai ketentuan Google.
