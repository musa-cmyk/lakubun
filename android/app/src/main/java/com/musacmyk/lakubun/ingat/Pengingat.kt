package com.musacmyk.lakubun.ingat

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.musacmyk.lakubun.MainActivity
import com.musacmyk.lakubun.R
import com.musacmyk.lakubun.awan.Akun
import com.musacmyk.lakubun.buku
import com.musacmyk.lakubun.data.Hari
import com.musacmyk.lakubun.data.IsiBuku
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Bertanya "Hari ini dapat berapa?" saat tutup, lalu sekali lagi besok pagi jika masih kosong. */
object Pengingat {
    private const val SALURAN = "tutup"
    const val JAWABAN = "jawaban"
    const val HARI = "hari"
    const val LIBUR = "libur"
    val JAM_PAGI: LocalTime = LocalTime.of(8, 0)

    enum class Waktu(val kode: Int) { TUTUP(1), PAGI(2) }

    private fun simpanan(c: Context) = c.getSharedPreferences("ingat", Context.MODE_PRIVATE)

    fun aktif(c: Context) = simpanan(c).getBoolean("aktif", false)

    fun jam(c: Context): LocalTime = runCatching { LocalTime.parse(simpanan(c).getString("jam", null)!!) }.getOrDefault(LocalTime.of(20, 0))

    fun bolehTampil(c: Context) = NotificationManagerCompat.from(c).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    fun atur(c: Context, aktif: Boolean, jam: LocalTime) {
        simpanan(c).edit().putBoolean("aktif", aktif).putString("jam", jam.toString()).apply()
        jadwalkan(c)
    }

    fun siapkan(c: Context) {
        c.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(SALURAN, "Pengingat saat tutup", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Menanyakan hasil jualan hari ini"
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            })
        jadwalkan(c, paksa = false)
    }

    /** Tanpa [paksa], alarm yang masih terpasang dibiarkan supaya membuka aplikasi tidak menggeser alarm yang sedang tertunda. */
    fun jadwalkan(c: Context, daftar: List<Waktu> = Waktu.entries, paksa: Boolean = true) {
        val alarm = c.getSystemService(AlarmManager::class.java)
        for (w in daftar) {
            val i = Intent(c, PenerimaAlarm::class.java).setAction(w.name)
            if (!paksa && PendingIntent.getBroadcast(c, w.kode, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE) != null) continue
            val pi = PendingIntent.getBroadcast(c, w.kode, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            alarm.cancel(pi)
            if (!aktif(c)) {
                pi.cancel()
                continue
            }
            val kapan = Hari.berikutnya(LocalDateTime.now(), if (w == Waktu.TUTUP) jam(c) else JAM_PAGI)
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, kapan.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), pi)
        }
    }

    /** Hari yang perlu ditanyakan saat alarm berbunyi. */
    fun hariDitanya(w: Waktu, sekarang: LocalDateTime): LocalDate =
        Hari.jualan(sekarang).let { if (w == Waktu.PAGI) it.minusDays(1) else it }

    fun berbunyi(c: Context, w: Waktu) {
        if (!aktif(c)) return
        val hari = hariDitanya(w, LocalDateTime.now())
        if (runCatching { IsiBuku.ada(c.buku.muat().data, hari) }.getOrDefault(true)) return
        tanya(c, hari)
    }

    private fun nomor(hari: LocalDate) = hari.toEpochDay().toInt()

    private fun jawab(c: Context, hari: LocalDate, libur: Boolean): PendingIntent {
        val i = Intent(c, PenerimaJawaban::class.java).setData(Uri.parse("lakubun:$hari/${if (libur) "libur" else "isi"}")).putExtra(HARI, hari.toString()).putExtra(LIBUR, libur)
        // Android menempelkan ketikan pengguna ke intent, jadi yang satu ini harus boleh diubah.
        val ubah = if (libur || Build.VERSION.SDK_INT < 31) 0 else PendingIntent.FLAG_MUTABLE
        return PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT or if (libur) PendingIntent.FLAG_IMMUTABLE else ubah)
    }

    private fun buka(c: Context, hari: LocalDate): PendingIntent = PendingIntent.getActivity(
        c, 0, Intent(c, MainActivity::class.java).setData(Uri.parse("lakubun:$hari")).putExtra(HARI, hari.toString()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun dasar(c: Context, hari: LocalDate) = NotificationCompat.Builder(c, SALURAN)
        .setSmallIcon(R.drawable.ic_cup).setColor(0xFF0F4A38.toInt()).setContentIntent(buka(c, hari)).setAutoCancel(true)
        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)

    fun tanya(c: Context, hari: LocalDate, pesan: String? = null) {
        val sementara = runCatching { IsiBuku.sementara(c.buku.muat().data, hari) }.getOrNull()
        val isi = pesan ?: if (sementara == null) "Ketik angkanya saja, misalnya 195." else "Hitung uangnya, lalu ketik totalnya, misalnya 195."
        // Tanpa akun, catatan belum boleh diisi. Ketukan membuka layar masuk.
        if (!Akun.masuk(c)) return tampilkan(c, hari, dasar(c, hari).setContentTitle("Hari ini dapat berapa?")
            .setContentText("Ketuk untuk masuk dengan Google, lalu catat.").setPriority(NotificationCompat.PRIORITY_HIGH))
        val isian = RemoteInput.Builder(JAWABAN).setLabel("Contoh: 195").build()
        tampilkan(c, hari, dasar(c, hari)
            .setContentTitle("${Hari.sebut(hari, Hari.jualan(LocalDateTime.now()))} dapat berapa?").setContentText(isi)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(NotificationCompat.Action.Builder(R.drawable.ic_cup, "Isi di sini", jawab(c, hari, false)).addRemoteInput(isian).setAllowGeneratedReplies(false).build())
            .apply { if (sementara == null) addAction(NotificationCompat.Action.Builder(R.drawable.ic_cup, "Tidak jualan", jawab(c, hari, true)).build()) })
    }

    fun kabari(c: Context, hari: LocalDate, judul: String, isi: String) = tampilkan(c, hari, dasar(c, hari)
        .setContentTitle(judul).setContentText(isi).setOnlyAlertOnce(true).setTimeoutAfter(10 * 60_000L)
        .addAction(R.drawable.ic_cup, "Ubah", buka(c, hari)))

    fun tutup(c: Context, hari: LocalDate) = NotificationManagerCompat.from(c).cancel(nomor(hari))

    @SuppressLint("MissingPermission")
    private fun tampilkan(c: Context, hari: LocalDate, b: NotificationCompat.Builder) {
        if (bolehTampil(c)) NotificationManagerCompat.from(c).notify(nomor(hari), b.build())
    }
}
