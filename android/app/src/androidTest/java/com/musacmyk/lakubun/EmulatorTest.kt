package com.musacmyk.lakubun

import android.app.NotificationManager
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import com.musacmyk.lakubun.awan.Akun
import com.musacmyk.lakubun.awan.DriveGudang
import com.musacmyk.lakubun.awan.Gudang
import com.musacmyk.lakubun.awan.Salin
import com.musacmyk.lakubun.data.Buku
import com.musacmyk.lakubun.data.Hari
import com.musacmyk.lakubun.data.IsiBuku
import com.musacmyk.lakubun.ingat.Pengingat
import com.musacmyk.lakubun.standar.Bagikan
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDateTime
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
class EmulatorTest {
    @get:Rule val izin: GrantPermissionRule = if (Build.VERSION.SDK_INT >= 33) GrantPermissionRule.grant(android.Manifest.permission.POST_NOTIFICATIONS) else GrantPermissionRule.grant()
    private val c: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val hp = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private val nm = c.getSystemService(NotificationManager::class.java)
    private val hari get() = Hari.jualan(LocalDateTime.now())

    @Before fun kosongkan() {
        if (Akun.email(c) != AKUN_UJI) Akun.pakai(c, AKUN_UJI)
        nm.cancelAll()
        val isi = c.buku.muat()
        c.buku.simpan(IsiBuku.kosong(), isi.rev)
        hp.executeShellCommand("mkdir -p /sdcard/Download/uji")
    }

    private fun foto(nama: String) { Thread.sleep(900); hp.executeShellCommand("screencap -p /sdcard/Download/uji/$nama.png") }

    private fun tunggu(teks: String) = hp.cari(By.textContains(teks)).also { if (it == null) foto("gagal-${teks.take(12).replace(' ', '-')}") }

    private fun bukaAplikasi() = c.startActivity(Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))

    private fun sampai(syarat: () -> Boolean): Boolean { repeat(50) { if (syarat()) return true; Thread.sleep(200) }; return false }

    // Android bisa menambahkan notifikasi ringkasan kelompok milik aplikasi yang sama.
    private fun notif() = nm.activeNotifications.firstOrNull { it.packageName == c.packageName && it.notification.flags and android.app.Notification.FLAG_GROUP_SUMMARY == 0 }?.notification

    /** Isi WebView di emulator kadang tidak terbaca alat uji setelah pembuka, jadi dibuka ulang sebelum dianggap gagal. */
    private fun bukaSampai(teks: String): androidx.test.uiautomator.UiObject2? {
        repeat(3) {
            bukaAplikasi()
            Thread.sleep(4500) // pembuka
            hp.cari(By.textContains(teks), 12)?.let { return it }
        }
        return tunggu(teks)
    }

    @org.junit.After fun tutupPanel() { hp.executeShellCommand("cmd statusbar collapse") }

    private fun jawab(teks: String) {
        assertTrue("notifikasi: ${nm.activeNotifications.map { it.packageName + it.notification.actions?.size }}", sampai { notif()?.actions?.firstOrNull()?.remoteInputs != null })
        val aksi = notif()!!.actions[0]
        val i = Intent()
        RemoteInput.addResultsToIntent(aksi.remoteInputs, i, Bundle().apply { putCharSequence(aksi.remoteInputs[0].resultKey, teks) })
        aksi.actionIntent.send(c, 0, i)
    }

    @Test fun jawaban_notifikasi_tersimpan() {
        Pengingat.tanya(c, hari)
        hp.openNotification()
        foto("1-notifikasi")
        jawab("195")
        assertTrue(sampai { IsiBuku.ada(c.buku.muat().data, hari) })
        assertEquals(195_000L, c.buku.muat().data.getJSONObject("rec").getJSONObject(hari.toString()).getLong("tot"))
        assertTrue(sampai { notif()?.extras?.getString("android.title") == "Tersimpan Rp195.000" })
        foto("2-tersimpan")
        hp.pressBack()
    }

    @Test fun jawaban_aneh_ditanya_ulang() {
        Pengingat.tanya(c, hari)
        jawab("banyak")
        assertTrue(sampai { notif()?.extras?.getString("android.text")?.contains("belum terbaca") == true })
        assertFalse(IsiBuku.ada(c.buku.muat().data, hari))
    }

    @Test fun hari_berisi_tidak_ditanya_dan_tidak_ditimpa() {
        c.buku.tambah(hari, 100_000)
        Pengingat.atur(c, true, LocalTime.of(20, 0))
        Pengingat.berbunyi(c, Pengingat.Waktu.TUTUP)
        Thread.sleep(1000)
        assertEquals(null, notif())
        Pengingat.tanya(c, hari)
        jawab("50")
        assertTrue(sampai { notif()?.extras?.getString("android.title") == "Hari itu sudah tercatat" })
        assertEquals(100_000L, c.buku.muat().data.getJSONObject("rec").getJSONObject(hari.toString()).getLong("tot"))
    }

    @Test fun alarm_terpasang_dan_mati() {
        Pengingat.atur(c, true, LocalTime.of(20, 0))
        val alarm = hp.executeShellCommand("dumpsys alarm")
        for (w in Pengingat.Waktu.entries) assertTrue(w.name, alarm.contains("*walarm*:${w.name}"))
        Pengingat.berbunyi(c, Pengingat.Waktu.TUTUP)
        assertTrue(sampai { notif() != null })
        Pengingat.atur(c, false, LocalTime.of(20, 0))
    }

    @Test fun halaman_mencatat_dan_ikut_berubah() {
        assertNotNull(bukaSampai("Tambah uang masuk"))
        foto("3-beranda")
        // Jawaban dari notifikasi selagi halaman terbuka langsung terlihat.
        c.buku.tambah(hari, 195_000)
        assertNotNull(tunggu("Lihat rincian"))
        foto("4-terisi")
        assertNotNull(bukaSampai("Atur jam"))
        hp.cari(By.textContains("Atur jam"))!!.click()
        assertNotNull(tunggu("Nyalakan pengingat"))
        foto("5-pengingat")
        hp.pressBack()
        assertNotNull(tunggu("Lihat rincian"))
    }

    @Test fun tanpa_akun_diminta_masuk() {
        Akun.keluar(c)
        Pengingat.tanya(c, hari)
        assertTrue(sampai { notif() != null })
        assertTrue(notif()!!.actions.isNullOrEmpty())
        nm.cancelAll()
        assertNotNull(bukaSampai("Tambah uang masuk"))
        hp.cari(By.textContains("Tambah uang masuk"))!!.click()
        assertNotNull(tunggu("Masuk dengan Google"))
        foto("6-masuk")
    }

    @Test fun catatan_tiap_akun_terpisah() {
        c.buku.tambah(hari, 11_000)
        Akun.pakai(c, "lain@contoh.id")
        assertFalse(IsiBuku.ada(c.buku.muat().data, hari))
        Akun.keluar(c)
        Akun.pakai(c, AKUN_UJI)
        assertTrue(IsiBuku.ada(c.buku.muat().data, hari))
    }

    /** Drive tiruan dengan dua HP: tidak ada catatan yang hilang dan berkas kembar disatukan. */
    @Test fun dua_hp_lewat_drive_tiruan() {
        val berkas = linkedMapOf<String, String>(); val namaBerkas = mutableMapOf<String, String>()
        val drive = object : Gudang {
            override fun cari() = berkas.keys.filter { namaBerkas[it] == DriveGudang.NAMA }
            override fun baca(id: String) = berkas.getValue(id)
            override fun buat(isi: String): String { val i = isi; return simpanBaru(i) }
            private fun simpanBaru(i: String) = "f${berkas.size}".also { k -> berkas[k] = i; namaBerkas[k] = DriveGudang.NAMA }
            override fun tulis(id: String, isi: String) { berkas[id] = isi }
            override fun namai(id: String, nama: String) { namaBerkas[id] = nama }
        }
        val d = File(c.cacheDir, "dua").apply { deleteRecursively(); mkdirs() }
        val a = Buku(File(d, "a.json")); val b = Buku(File(d, "b.json"))
        val sa = Salin(a, drive, File(d, "ax")); val sb = Salin(b, drive, File(d, "bx"))
        a.tambah(hari, 1_000); sa.jalan()
        b.tambah(hari.minusDays(1), 2_000); sb.jalan(); sa.jalan()
        for (x in listOf(a, b)) assertEquals(2, x.muat().data.getJSONObject("rec").length())
        val kembar = drive.buat(IsiBuku.kosong().also { IsiBuku.tambah(it, hari.minusDays(2), 3_000) }.toString())
        sa.jalan(); sb.jalan()
        for (x in listOf(a, b)) assertEquals(3, x.muat().data.getJSONObject("rec").length())
        assertEquals(1, drive.cari().size); assertTrue(namaBerkas[kembar] != DriveGudang.NAMA)
        berkas[drive.cari()[0]] = "rusak"
        assertTrue(runCatching { sa.jalan() }.isFailure)
        assertEquals("rusak", berkas[drive.cari()[0]])
        assertEquals(3, a.muat().data.getJSONObject("rec").length())
    }

    companion object {
        private const val AKUN_UJI = "uji@contoh.id"

        /** Sesaat setelah dipasang, Android menghapus notifikasi aplikasi itu (alasan 5, paket berubah). Di emulator lambat datangnya terlambat. */
        @org.junit.BeforeClass @JvmStatic fun tungguPemasangan() = Thread.sleep(12_000)
    }

    @Test fun menutup_dari_notifikasi_membandingkan_catatan() {
        val masuk = org.json.JSONArray().put(org.json.JSONObject().put("i", "a").put("t", 1).put("r", 45_000)).put(org.json.JSONObject().put("i", "b").put("t", 2).put("r", 6_000))
        val d = IsiBuku.kosong(); d.getJSONObject("rec").put(hari.toString(), org.json.JSONObject().put("mode", "total").put("tot", 51_000).put("sem", 1).put("masuk", masuk))
        c.buku.simpan(d, c.buku.muat().rev)
        Pengingat.atur(c, true, LocalTime.of(20, 0))
        Pengingat.berbunyi(c, Pengingat.Waktu.TUTUP)
        assertTrue(sampai { notif()?.actions?.size == 1 })
        jawab("46")
        assertTrue(sampai { notif()?.extras?.getString("android.text")?.startsWith("Kurang Rp5.000 dari catatan.") == true })
        val r = c.buku.muat().data.getJSONObject("rec").getJSONObject(hari.toString())
        assertEquals(46_000L, r.getLong("tot")); assertFalse(r.has("sem")); assertEquals(2, r.getJSONArray("masuk").length())
        Pengingat.atur(c, false, LocalTime.of(20, 0))
    }

    @Test fun revisi_lama_ditolak() {
        val rev = c.buku.muat().rev
        c.buku.tambah(hari, 1_000)
        assertEquals(Buku.BENTROK, c.buku.simpan(IsiBuku.kosong(), rev))
        assertTrue(IsiBuku.ada(c.buku.muat().data, hari))
    }

    @Test fun apk_yang_dikirim_sama_persis() {
        assertArrayEquals(File(c.applicationInfo.sourceDir).readBytes(), Bagikan.salinApk(c, "uji").readBytes())
    }
}
