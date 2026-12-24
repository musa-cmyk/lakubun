package com.musacmyk.lakubun

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewCompat
import com.musacmyk.lakubun.data.Buku
import com.musacmyk.lakubun.data.Hari
import com.musacmyk.lakubun.ingat.Pengingat
import com.musacmyk.lakubun.standar.Bagikan
import com.musacmyk.lakubun.standar.Standar
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var web: WebView
    private var siap = false
    @Volatile private var tujuan = ""

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        tujuan = if (s == null) hariDari(intent) else ""
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val gelap = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = !gelap; isAppearanceLightNavigationBars = !gelap }
        val mesin = WebViewCompat.getCurrentWebViewPackage(this)
        if ((mesin?.versionName?.substringBefore('.')?.toIntOrNull() ?: 0) < WEBVIEW_MIN) return mintaPerbaruiWebView(mesin?.packageName ?: "com.google.android.webview")
        val pemuat = WebViewAssetLoader.Builder().addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this)).build()
        web = WebView(this).apply {
            setBackgroundColor(getColor(R.color.latar))
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true // hanya untuk penanda pembuka; catatan ada di Buku
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            addJavascriptInterface(Jembatan(), "LakubunAndroid")
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest): WebResourceResponse? = pemuat.shouldInterceptRequest(r.url)
                override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                    if (r.url.host == WebViewAssetLoader.DEFAULT_DOMAIN) return false
                    bukaLuar(r.url)
                    return true
                }
                override fun onPageFinished(v: WebView, url: String) { siap = true }
            }
        }
        val dasar = FrameLayout(this).apply { setBackgroundColor(getColor(R.color.latar)); addView(web) }
        setContentView(dasar)
        ViewCompat.setOnApplyWindowInsetsListener(dasar) { v, i ->
            val b = i.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
            v.setPadding(b.left, b.top, b.right, b.bottom)
            WindowInsetsCompat.CONSUMED
        }
        buku.saatBerubah = { panggil("muatUlang()") }
        web.loadUrl("https://${WebViewAssetLoader.DEFAULT_DOMAIN}/assets/web/index.html")
    }

    private fun mintaPerbaruiWebView(paket: String) = setContentView(LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        val tepi = (24 * resources.displayMetrics.density).toInt()
        setPadding(tepi, tepi, tepi, tepi)
        addView(TextView(context).apply { textSize = 18f; gravity = Gravity.CENTER; text = "Lakubun perlu Android System WebView yang lebih baru. Perbarui dulu lewat Play Store, lalu buka Lakubun lagi. Catatanmu aman." })
        addView(Button(context).apply { text = "Buka Play Store"; setOnClickListener { bukaLuar(Uri.parse("https://play.google.com/store/apps/details?id=$paket")) } })
    })

    override fun onNewIntent(i: Intent) {
        super.onNewIntent(i)
        val h = hariDari(i)
        if (h.isNotEmpty()) if (siap) panggil("buka('$h')") else tujuan = h
    }

    override fun onResume() {
        super.onResume()
        panggil("muatUlang()")
        panggil("ingat()")
    }

    override fun onDestroy() {
        buku.saatBerubah = null
        if (::web.isInitialized) web.destroy()
        super.onDestroy()
    }

    @Deprecated("Dipakai karena halaman yang menentukan arti tombol kembali")
    override fun onBackPressed() {
        if (!::web.isInitialized) return finish()
        web.evaluateJavascript("window.Lakubun?Lakubun.kembali():false") { if (it != "true") finish() }
    }

    override fun onRequestPermissionsResult(kode: Int, izin: Array<out String>, hasil: IntArray) {
        super.onRequestPermissionsResult(kode, izin, hasil)
        panggil("ingat()")
    }

    @Deprecated("Cukup untuk satu pemilih berkas")
    override fun onActivityResult(kode: Int, hasil: Int, data: Intent?) {
        super.onActivityResult(kode, hasil, data)
        val uri = data?.data
        if (kode != PILIH || hasil != RESULT_OK || uri == null) return
        thread {
            val teks = runCatching { contentResolver.openInputStream(uri)!!.use { m -> m.readNBytesAman(MAKS_CADANGAN) } }.getOrNull()
            if (teks == null) pesan("Berkas tidak bisa dibaca.") else panggil("pulihkan(${JSONObject.quote(teks)})")
        }
    }

    /** Hanya tanggal yang sah boleh masuk ke halaman. */
    private fun hariDari(i: Intent?): String = runCatching { LocalDate.parse(i?.getStringExtra(Pengingat.HARI)).toString() }.getOrDefault("")

    private fun panggil(js: String) = runOnUiThread { if (siap && !isDestroyed) web.evaluateJavascript("window.Lakubun&&Lakubun.$js", null) }

    private fun pesan(t: String) = runOnUiThread { Toast.makeText(this, t, Toast.LENGTH_LONG).show() }

    private fun bukaLuar(u: Uri) {
        if (u.scheme == "https") runCatching { startActivity(Intent(Intent.ACTION_VIEW, u)) }.onFailure { pesan("Tidak ada aplikasi untuk membuka tautan ini.") }
    }

    /** Dipanggil halaman di utas lain, jadi semua yang menyentuh layar pindah ke utas utama. */
    inner class Jembatan {
        private val versi: String get() = packageManager.getPackageInfo(packageName, 0).versionName ?: "0.0.0"

        @JavascriptInterface fun muat(): String = buku.muat().let { JSONObject().put("rev", it.rev).put("data", it.data).toString() }

        @JavascriptInterface fun simpan(json: String, rev: Int): Int = runCatching { buku.simpan(JSONObject(json), rev) }.getOrDefault(Buku.GAGAL).also {
            if (it > 0) runCatching { val h = Hari.jualan(LocalDateTime.now()); val rec = JSONObject(json).getJSONObject("rec"); for (d in listOf(h, h.minusDays(1))) if (rec.has(d.toString())) Pengingat.tutup(this@MainActivity, d) }
        }

        @JavascriptInterface fun tujuan(): String = this@MainActivity.tujuan

        @JavascriptInterface fun aplikasi(): String = JSONObject().put("versi", versi)
            .put("ukuran", String.format(Locale.forLanguageTag("id-ID"), "%.1f MB", Bagikan.ukuranApk(this@MainActivity) / 1_000_000.0)).toString()

        @JavascriptInterface fun info(): String = Standar.isi(this@MainActivity)

        @JavascriptInterface fun periksa(paksa: Boolean) = Standar.periksa(applicationContext, paksa) { panggil("terima()") }

        @JavascriptInterface fun ingat(): String = JSONObject().put("aktif", Pengingat.aktif(this@MainActivity))
            .put("jam", Pengingat.jam(this@MainActivity).toString()).put("izin", Pengingat.bolehTampil(this@MainActivity)).toString()

        @JavascriptInterface fun aturIngat(aktif: Boolean, jam: String) {
            val j = runCatching { LocalTime.parse(jam) }.getOrNull() ?: return
            Pengingat.atur(this@MainActivity, aktif, j)
            if (aktif && Build.VERSION.SDK_INT >= 33 && !Pengingat.bolehTampil(this@MainActivity)) runOnUiThread { requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1) }
        }

        @JavascriptInterface fun pengaturanHp() = runOnUiThread { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) }

        @JavascriptInterface fun buka(url: String) = runOnUiThread { bukaLuar(Uri.parse(url)) }

        @JavascriptInterface fun bagikanTeks(isi: String) = runOnUiThread { Bagikan.teks(this@MainActivity, isi) }

        @JavascriptInterface fun bagikanLink() = runOnUiThread { Bagikan.link(this@MainActivity) }

        @JavascriptInterface fun bagikanApk() { berkas("application/vnd.android.package-archive") { Bagikan.salinApk(this@MainActivity, versi) } }

        @JavascriptInterface fun cadangkan(isi: String) { berkas("application/json") { Bagikan.salinCadangan(this@MainActivity, isi, LocalDate.now().toString()) } }

        @JavascriptInterface fun pilihCadangan() = runOnUiThread {
            @Suppress("DEPRECATION")
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), PILIH)
        }

        private fun berkas(jenis: String, siapkan: () -> java.io.File) {
            thread {
                runCatching(siapkan).onSuccess { f -> runOnUiThread { if (!isDestroyed) Bagikan.berkas(this@MainActivity, f, jenis) } }
                    .onFailure { pesan("Gagal menyiapkan berkas. Cek sisa memori HP.") }
            }
        }
    }

    private companion object {
        const val PILIH = 7
        const val WEBVIEW_MIN = 80 // sintaks halaman
        const val MAKS_CADANGAN = 5_000_000
    }
}

private fun java.io.InputStream.readNBytesAman(maks: Int): String {
    val o = java.io.ByteArrayOutputStream()
    val b = ByteArray(8192)
    while (true) {
        val n = read(b)
        if (n < 0) break
        o.write(b, 0, n)
        check(o.size() <= maks)
    }
    return o.toString("UTF-8")
}
