package com.musacmyk.lakubun.awan

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Tempat salinan catatan. Dipisah supaya aturan salin bisa diuji tanpa internet. */
interface Gudang {
    fun cari(): List<String>
    fun baca(id: String): String
    fun buat(isi: String): String
    fun tulis(id: String, isi: String)
    fun namai(id: String, nama: String)
}

class GalatDrive(val kode: Int, pesan: String) : IOException("Drive $kode: $pesan")

/** Google Drive milik pengguna. Dengan izin drive.file, pencarian hanya menemukan berkas buatan Lakubun. */
class DriveGudang(private val token: String) : Gudang {
    override fun cari(): List<String> {
        val q = URLEncoder.encode("name='$NAMA' and trashed=false", "UTF-8")
        val f = JSONObject(minta("GET", "$API/files?q=$q&orderBy=createdTime&pageSize=20&spaces=drive&fields=files(id)")).getJSONArray("files")
        return (0 until f.length()).map { f.getJSONObject(it).getString("id") }
    }

    override fun baca(id: String): String = minta("GET", "$API/files/$id?alt=media")

    override fun buat(isi: String): String {
        val batas = "lakubun-" + System.nanoTime()
        val meta = JSONObject().put("name", NAMA).put("mimeType", JENIS).put("description", "Salinan catatan jualan Lakubun. Jangan diubah atau dihapus.")
        val badan = "--$batas\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n--$batas\r\nContent-Type: $JENIS\r\n\r\n$isi\r\n--$batas--"
        return JSONObject(minta("POST", "$UNGGAH/files?uploadType=multipart&fields=id", badan, "multipart/related; boundary=$batas")).getString("id")
    }

    override fun tulis(id: String, isi: String) { minta("PATCH", "$UNGGAH/files/$id?uploadType=media&fields=id", isi, JENIS) }

    override fun namai(id: String, nama: String) { minta("PATCH", "$API/files/$id?fields=id", JSONObject().put("name", nama).toString(), "application/json; charset=UTF-8") }

    private fun minta(cara: String, alamat: String, badan: String? = null, jenis: String? = null): String {
        val s = URL(alamat).openConnection() as HttpURLConnection
        try {
            s.connectTimeout = 15_000
            s.readTimeout = 30_000
            s.setRequestProperty("Authorization", "Bearer $token")
            if (badan != null) {
                s.requestMethod = "POST"
                if (cara != "POST") s.setRequestProperty("X-HTTP-Method-Override", cara)
                s.setRequestProperty("Content-Type", jenis)
                s.doOutput = true
                val b = badan.toByteArray()
                s.setFixedLengthStreamingMode(b.size)
                s.outputStream.use { it.write(b) }
            }
            val kode = s.responseCode
            if (kode !in 200..299) throw GalatDrive(kode, s.errorStream?.use { String(it.readBytes()) }?.let(::alasan).orEmpty())
            return s.inputStream.use { String(it.readBytes(), Charsets.UTF_8) }
        } finally {
            s.disconnect()
        }
    }

    private fun alasan(t: String): String = runCatching { (JSONObject(t).getJSONObject("error").optJSONArray("errors") ?: JSONArray()).getJSONObject(0).getString("reason") }.getOrDefault("")

    companion object {
        const val NAMA = "Lakubun-catatan.json"
        private const val JENIS = "application/json"
        private const val API = "https://www.googleapis.com/drive/v3"
        private const val UNGGAH = "https://www.googleapis.com/upload/drive/v3"
    }
}
