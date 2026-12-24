# Lakubun

Catatan penjualan harian untuk pedagang kecil. Cukup jawab "Hari ini dapat berapa?" setiap tutup jualan, langsung dari notifikasi.

> Versi pertama ditujukan untuk pedagang es teh. Jenis usaha lain menyusul.

## Isi

- Catat hasil jualan, kondisi (hujan, buka setengah hari, stok habis, dan lainnya), belanja bahan, dan catatan bebas
- Pengingat saat tutup yang bisa diisi dari notifikasi, dan sekali lagi besok pagi jika masih kosong
- Laporan 7 hari dan per bulan, serta saran saat omset turun
- Untung per cup dari modal bahan
- Cadangan, rekap untuk WhatsApp, dan bagikan aplikasi

Semua catatan tersimpan di HP. Internet hanya dipakai untuk mengambil info dan memeriksa versi baru dari GitHub. Tanpa akun, iklan, dan pelacakan.

## Pasang

[Unduh Lakubun.apk](https://github.com/musa-cmyk/lakubun/releases/latest/download/Lakubun.apk), buka di HP Android 8 ke atas, lalu izinkan "Instal dari sumber ini". Versi baru dipasang di atas versi lama tanpa menghapus catatan.

## Untuk pengembang

- Tampilan dan hitungan: `android/app/src/main/assets/web/index.html`, satu halaman tanpa kerangka kerja.
- Android (Kotlin): `Buku` menyimpan catatan, `Pengingat` mengatur alarm dan notifikasi, `Standar` mengurus info dan update, `MainActivity.Jembatan` menghubungkan halaman.
- Uji halaman: `python3 uji/web_test.py` (perlu Playwright). Uji Android: `cd android && ./gradlew :app:testDebugUnitTest`.
- Setiap push ke `main` menerbitkan rilis `v1.0.N`. Perlu secret `LAKUBUN_KEYSTORE_B64` (PKCS12, alias `lakubun`, di-base64) dan `LAKUBUN_KEY_PASS`.
- Pengumuman di lonceng ditulis di `meta/info.json`. Tipe `penting` muncul sekali sebagai jendela.

## Dukung proyek ini

[Saweria](https://saweria.co/pixeldev). Semua fitur tetap gratis.

## Lisensi

GPL-3.0-or-later dengan ketentuan atribusi pasal 7(b), lihat [LICENSE](LICENSE) dan [NOTICE](NOTICE). Font Lilita One dan Nunito memakai SIL Open Font License 1.1, teksnya ada di folder yang sama dengan fontnya. AndroidX memakai Apache-2.0.

Dibuat oleh musa-cmyk · Ruang Digital
