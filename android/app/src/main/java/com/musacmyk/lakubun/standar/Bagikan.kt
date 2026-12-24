package com.musacmyk.lakubun.standar

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/** Mengirim teks, cadangan, atau APK yang sedang terpasang lewat menu berbagi Android. */
object Bagikan {
    private const val SEHARI = 24 * 60 * 60 * 1000L

    private fun folder(c: Context) = File(c.cacheDir, "bagikan").apply { mkdirs() }

    fun bersihkan(c: Context) {
        folder(c).listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > SEHARI }?.forEach { it.delete() }
    }

    fun teks(c: Context, isi: String) = kirim(c, Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, isi))

    fun link(c: Context) = teks(c, "Lakubun: catat penjualan harian dengan mudah, cukup satu angka sehari.\n\nUnduh: ${Standar.linkUnduh(c)}\n\nBuka berkasnya, lalu izinkan \"Instal dari sumber ini\".")

    fun ukuranApk(c: Context): Long = File(c.applicationInfo.sourceDir).length()

    /** Jalankan di luar utas utama: menyalin seluruh APK. */
    fun salinApk(c: Context, versi: String): File {
        val asal = File(c.applicationInfo.sourceDir)
        val tujuan = File(folder(c), "Lakubun-$versi.apk")
        if (tujuan.length() == asal.length()) return tujuan.apply { setLastModified(System.currentTimeMillis()) }
        val sementara = File(folder(c), tujuan.name + ".tmp")
        try {
            asal.copyTo(sementara, overwrite = true)
            check(sementara.renameTo(tujuan))
        } finally {
            sementara.delete()
        }
        return tujuan
    }

    fun salinCadangan(c: Context, isi: String, tanggal: String): File = File(folder(c), "Cadangan-Lakubun-$tanggal.json").apply { writeText(isi) }

    fun berkas(c: Context, f: File, jenis: String) {
        val uri = FileProvider.getUriForFile(c, c.packageName + ".berkas", f)
        kirim(c, Intent(Intent.ACTION_SEND).setType(jenis).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).apply { clipData = ClipData.newRawUri(f.name, uri) })
    }

    private fun kirim(c: Context, i: Intent) = c.startActivity(Intent.createChooser(i, null))
}
