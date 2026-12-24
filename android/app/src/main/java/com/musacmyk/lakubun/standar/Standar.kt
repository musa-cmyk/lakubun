package com.musacmyk.lakubun.standar

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

object StandarConfig {
    const val REPO = "musa-cmyk/lakubun"
    const val INFO = "https://raw.githubusercontent.com/$REPO/main/meta/info.json"
    const val RILIS = "https://api.github.com/repos/$REPO/releases?per_page=10"
    const val HALAMAN_RILIS = "https://github.com/$REPO/releases"
    const val APK = "Lakubun.apk"
}

/** Info dan versi baru dari GitHub. Gagal mengambil berarti diam dan memakai simpanan terakhir. */
object Standar {
    private const val JEDA = 6 * 60 * 60 * 1000L

    private fun simpanan(c: Context) = c.getSharedPreferences("standar", Context.MODE_PRIVATE)

    fun isi(c: Context): String {
        val s = simpanan(c)
        fun baca(k: String): Any = s.getString(k, null)?.let { runCatching { JSONObject(it) }.getOrNull() } ?: JSONObject.NULL
        return JSONObject().put("info", baca("info")).put("rilis", baca("rilis")).toString()
    }

    fun periksa(c: Context, paksa: Boolean, selesai: () -> Unit) {
        val s = simpanan(c)
        val kini = System.currentTimeMillis()
        if (!paksa && kini - s.getLong("waktu", 0) in 0 until JEDA) return
        thread {
            val info = runCatching { JSONObject(ambil(StandarConfig.INFO)).also { it.getJSONArray("announcements") } }.getOrNull()
            val rilis = runCatching { terbaru(JSONArray(ambil(StandarConfig.RILIS))) }.getOrNull()
            s.edit().apply {
                info?.let { putString("info", it.toString()) }
                rilis?.let { putString("rilis", it.toString()) }
                if (info != null || rilis != null) putLong("waktu", kini)
            }.apply()
            selesai()
        }
    }

    /** Rilis dengan versi tertinggi yang punya APK. Pra-rilis ikut dihitung selama masa uji. */
    fun terbaru(daftar: JSONArray): JSONObject? = (0 until daftar.length()).map { daftar.getJSONObject(it) }
        .filter { !it.optBoolean("draft") }
        .mapNotNull { r ->
            val versi = Semver.baca(r.optString("tag_name")) ?: return@mapNotNull null
            val aset = r.optJSONArray("assets") ?: return@mapNotNull null
            val url = (0 until aset.length()).map { aset.getJSONObject(it) }.find { it.optString("name") == StandarConfig.APK }?.optString("browser_download_url")
            if (url.isNullOrEmpty()) null else versi to JSONObject().put("versi", versi.toString()).put("url", url).put("tanggal", r.optString("published_at").take(10)).put("catatan", r.optString("body").take(1500))
        }.maxByOrNull { it.first }?.second

    fun linkUnduh(c: Context): String =
        simpanan(c).getString("rilis", null)?.let { runCatching { JSONObject(it).getString("url") }.getOrNull() } ?: StandarConfig.HALAMAN_RILIS

    private fun ambil(alamat: String): String {
        val h = URL(alamat).openConnection() as HttpURLConnection
        try {
            h.connectTimeout = 8000
            h.readTimeout = 8000
            h.setRequestProperty("User-Agent", "Lakubun")
            check(h.responseCode == 200)
            return h.inputStream.bufferedReader().use { it.readText() }
        } finally {
            h.disconnect()
        }
    }
}

data class Semver(val a: Int, val b: Int, val c: Int) : Comparable<Semver> {
    override fun compareTo(other: Semver) = compareValuesBy(this, other, Semver::a, Semver::b, Semver::c)
    override fun toString() = "$a.$b.$c"

    companion object {
        fun baca(teks: String): Semver? = Regex("""^v?(\d{1,6})\.(\d{1,6})\.(\d{1,9})$""").find(teks.trim())?.destructured?.let { (a, b, c) -> Semver(a.toInt(), b.toInt(), c.toInt()) }
    }
}
