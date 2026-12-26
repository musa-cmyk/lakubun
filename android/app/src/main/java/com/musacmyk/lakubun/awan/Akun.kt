package com.musacmyk.lakubun.awan

import android.accounts.Account
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Tasks
import com.musacmyk.lakubun.buku
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** Akun Google yang dipakai mencatat, dan keadaan salinannya di Drive. */
object Akun {
    enum class Keadaan { BELUM, JALAN, OK, TUNDA, IZIN, PENUH }

    const val IZIN_DRIVE = "https://www.googleapis.com/auth/drive.file"
    private const val TUGAS = 41
    private val giliran = Any()
    @Volatile var saatBerubah: (() -> Unit)? = null

    private fun p(c: Context) = c.getSharedPreferences("akun", Context.MODE_PRIVATE)

    fun email(c: Context): String? = p(c).getString("email", null)

    fun masuk(c: Context) = email(c) != null

    fun ringkas(c: Context): JSONObject = p(c).let {
        JSONObject().put("masuk", masuk(c)).put("email", email(c) ?: "").put("keadaan", it.getString("keadaan", Keadaan.BELUM.name))
            .put("terakhir", it.getLong("terakhir", 0)).put("tertunda", it.getBoolean("tertunda", false))
    }

    private fun tandai(c: Context, k: Keadaan) {
        p(c).edit().putString("keadaan", k.name).apply { if (k == Keadaan.OK) putLong("terakhir", System.currentTimeMillis()) }.apply()
        saatBerubah?.invoke()
    }

    private fun sidik(email: String) = MessageDigest.getInstance("SHA-256").digest(email.lowercase().toByteArray()).take(8).joinToString("") { "%02x".format(it) }

    private fun arsip(c: Context, email: String) = File(c.filesDir, "catatan-${sidik(email)}.json")

    private fun acuan(c: Context, email: String) = File(c.filesDir, "acuan-${sidik(email)}.json")

    /** Catatan yang dibuat sebelum ada akun menjadi milik akun pertama yang masuk. Akun lain mendapat bukunya sendiri. */
    fun pakai(c: Context, email: String) = synchronized(giliran) {
        val pemilik = p(c).getString("pemilik", null)
        val lama = arsip(c, email)
        if (pemilik != null && pemilik != email) c.buku.tukar(arsip(c, pemilik), lama)
        else if (pemilik == null && lama.exists()) c.buku.tukar(File(c.filesDir, "catatan-tanpa-akun.json"), lama)
        p(c).edit().putString("email", email).putString("pemilik", email).putString("keadaan", Keadaan.BELUM.name).putLong("terakhir", 0).putBoolean("tertunda", true).commit()
        saatBerubah?.invoke()
    }

    fun keluar(c: Context) = synchronized(giliran) {
        val e = email(c) ?: return@synchronized
        c.getSystemService(JobScheduler::class.java).cancel(TUGAS)
        c.buku.tukar(arsip(c, e), null)
        p(c).edit().remove("email").remove("pemilik").putBoolean("tertunda", false).putString("keadaan", Keadaan.BELUM.name).commit()
        saatBerubah?.invoke()
    }

    fun permintaan(email: String): AuthorizationRequest = AuthorizationRequest.builder()
        .setRequestedScopes(listOf(Scope(IZIN_DRIVE))).setAccount(Account(email, "com.google")).build()

    /** Dipanggil setiap catatan berubah. Berjalan sendiri begitu ada internet, juga setelah aplikasi ditutup. */
    fun jadwalkan(c: Context) {
        if (!masuk(c)) return
        p(c).edit().putBoolean("tertunda", true).apply()
        c.getSystemService(JobScheduler::class.java).schedule(JobInfo.Builder(TUGAS, ComponentName(c, TugasSalin::class.java))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setMinimumLatency(2_000).setBackoffCriteria(60_000, JobInfo.BACKOFF_POLICY_EXPONENTIAL).setPersisted(true).build())
    }

    fun salinSekarang(c: Context) { if (masuk(c)) thread { salin(c.applicationContext) } }

    /** Mengembalikan true kalau perlu dicoba lagi nanti. */
    fun salin(c: Context): Boolean = synchronized(giliran) {
        val e = email(c) ?: return@synchronized false
        tandai(c, Keadaan.JALAN)
        try {
            val token = ambilToken(c, e) ?: return@synchronized false.also { tandai(c, Keadaan.IZIN) }
            val putar = { t: String -> Salin(c.buku, DriveGudang(t), acuan(c, e)).jalan() }
            val hasil = try { putar(token) } catch (g: GalatDrive) {
                if (g.kode != 401) throw g
                Tasks.await(Identity.getAuthorizationClient(c).clearToken(ClearTokenRequest.builder().setToken(token).build()), 20, TimeUnit.SECONDS)
                putar(ambilToken(c, e) ?: return@synchronized false.also { tandai(c, Keadaan.IZIN) })
            }
            // Catatan yang masuk selagi menyalin sudah punya jadwalnya sendiri.
            if (Gabung.untukBanding(c.buku.muat().data) == hasil) p(c).edit().putBoolean("tertunda", false).apply()
            tandai(c, Keadaan.OK)
            false
        } catch (x: Exception) {
            android.util.Log.w("Lakubun", "Salin tertunda: ${x.javaClass.simpleName}")
            tandai(c, if (x is GalatDrive && x.message.orEmpty().contains("storageQuotaExceeded")) Keadaan.PENUH else Keadaan.TUNDA)
            true
        }
    }

    private fun ambilToken(c: Context, email: String): String? =
        Tasks.await(Identity.getAuthorizationClient(c).authorize(permintaan(email)), 30, TimeUnit.SECONDS).let { if (it.hasResolution()) null else it.accessToken }
}

class TugasSalin : JobService() {
    override fun onStartJob(j: JobParameters): Boolean {
        thread { val lagi = Akun.salin(applicationContext); jobFinished(j, lagi) }
        return true
    }

    override fun onStopJob(j: JobParameters) = true
}
