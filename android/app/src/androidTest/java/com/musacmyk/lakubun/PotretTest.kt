package com.musacmyk.lakubun

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import com.musacmyk.lakubun.awan.Akun
import com.musacmyk.lakubun.data.Hari
import com.musacmyk.lakubun.data.IsiBuku
import com.musacmyk.lakubun.ingat.Pengingat
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDateTime

/** Memotret layar asli berisi data contoh untuk README, sekaligus menguji setiap menu bisa dibuka. */
@RunWith(AndroidJUnit4::class)
class PotretTest {
    private val c: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val hp = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    private fun foto(nama: String) { Thread.sleep(1200); hp.executeShellCommand("screencap -p /sdcard/Download/uji/potret-$nama.png") }

    private fun ketuk(teks: String) {
        val o = hp.cari(By.text(teks))
        assertNotNull(teks, o)
        o!!.click()
    }

    private fun dataContoh(denganHariIni: Boolean): JSONObject {
        val hari = Hari.jualan(LocalDateTime.now())
        val dasar = listOf(280, 300, 290, 310, 340, 460, 430)
        val rec = JSONObject()
        for (i in 27 downTo if (denganHariIni) 0 else 1) {
            val h = hari.minusDays(i.toLong())
            val hujan = i in listOf(1, 4, 5)
            val omset = ((dasar[h.dayOfWeek.value - 1] + (i * 7 % 5 - 2) * 8) * (if (hujan) 0.5 else 1.0)).toInt() * 1000
            rec.put(h.toString(), JSONObject().put("mode", "total").put("tot", omset).put("belanja", omset * 45 / 100_000 * 1000).put("cat", "")
                .put("kets", JSONArray().apply { if (hujan) put("Hujan"); if (i == 4) put("Buka setengah hari") }))
        }
        fun bahan(h: Int, n: Int) = JSONObject().put("h", h).put("c", n)
        val bon = JSONObject()
        for ((i, y) in listOf(Triple("Bu Sri", 25000, 9L), Triple("Pak Joko", 18000, 4L), Triple("Mas Agus", 10000, 1L), Triple("Mbak Rin", 7000, 0L)).withIndex())
            bon.put("b$i", JSONObject().put("n", y.first).put("r", y.second).put("t", i + 1).put("h", hari.minusDays(y.third).toString()))
        return IsiBuku.kosong().put("rec", rec).put("bon", bon).put("usaha", "Es Teh Contoh").put("std", JSONObject().put("tawar", 1).put("ajak", "jangan"))
            .put("modal", JSONObject().put("h", 3000).put("b", JSONArray().put(bahan(10000, 50)).put(bahan(18000, 45)).put(bahan(10000, 40)).put(bahan(30000, 50))))
    }

    private fun isi(d: JSONObject) { c.buku.simpan(d, c.buku.muat().rev) }

    @Test fun potret() {
        hp.executeShellCommand("mkdir -p /sdcard/Download/uji")
        hp.executeShellCommand("cmd statusbar collapse")
        if (Build.VERSION.SDK_INT >= 33) InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(c.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.cancelAll()
        Akun.pakai(c, "uji@contoh.id")
        isi(dataContoh(false))
        for (i in 1..3) {
            c.startActivity(Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            Thread.sleep(5000) // pembuka
            if (hp.cari(By.text("Isi total hari ini"), 12) != null) break
        }
        ketuk("Isi total hari ini")
        hp.cari(By.clazz("android.widget.EditText"))!!.click()
        hp.executeShellCommand("input text 195000")
        if (hp.cari(By.text("Hujan"), 3) == null) hp.pressBack() // tertutup papan ketik
        ketuk("Hujan")
        foto("catat")
        hp.pressBack()
        isi(dataContoh(false).apply {
            val m = JSONArray(); var jml = 0
            for ((i, y) in listOf(15 to 45000, 2 to 6000, 0 to 12000, 20 to 60000).withIndex()) { jml += y.second; m.put(JSONObject().put("i", "p$i").put("t", Hari.jualan(LocalDateTime.now()).atTime(8, 12).plusMinutes(i * 57L).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()).put("r", y.second).apply { if (y.first > 0) put("n", y.first) }) }
            getJSONObject("rec").put(Hari.jualan(LocalDateTime.now()).toString(), JSONObject().put("mode", "total").put("tot", jml).put("sem", 1).put("masuk", m).put("kets", JSONArray()).put("cat", ""))
        })
        c.startActivity(Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        Thread.sleep(5000)
        foto("berkala")
        isi(dataContoh(false))
        Pengingat.tanya(c, Hari.jualan(LocalDateTime.now()))
        hp.openNotification()
        foto("notifikasi")
        hp.pressBack()
        nm.cancelAll()
        isi(dataContoh(true))
        c.startActivity(Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        assertNotNull(hp.cari(By.text("Lihat rincian")))
        Thread.sleep(5000)
        foto("beranda")
        ketuk("Lihat semua")
        foto("bon")
        hp.pressBack()
        ketuk("Laporan")
        foto("laporan")
        ketuk("Untung")
        foto("untung")
        hp.executeShellCommand("cmd uimode night yes")
        c.startActivity(Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        assertNotNull(hp.cari(By.text("Lihat rincian")))
        Thread.sleep(5000)
        foto("gelap")
        hp.executeShellCommand("cmd uimode night no")
        isi(IsiBuku.kosong())
    }
}
