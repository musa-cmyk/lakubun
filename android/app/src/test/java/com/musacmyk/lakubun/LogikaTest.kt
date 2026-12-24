package com.musacmyk.lakubun

import com.musacmyk.lakubun.data.Angka
import com.musacmyk.lakubun.data.Hari
import com.musacmyk.lakubun.data.IsiBuku
import com.musacmyk.lakubun.ingat.Pengingat
import com.musacmyk.lakubun.standar.Semver
import com.musacmyk.lakubun.standar.Standar
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class LogikaTest {
    private val h = LocalDate.of(2026, 12, 25)

    @Test fun angka_yang_biasa_diketik() {
        val kasus = mapOf("195" to 195_000L, "195000" to 195_000L, "195.000" to 195_000L, "195,000" to 195_000L, " Rp 195.000 " to 195_000L, "Rp.195.000,-" to 195_000L,
            "195rb" to 195_000L, "195 ribu" to 195_000L, "195k" to 195_000L, "1.274.000" to 1_274_000L, "1,2 juta" to 1_200_000L, "1.5jt" to 1_500_000L, "2 juta" to 2_000_000L, "1500" to 1_500L)
        for ((teks, nilai) in kasus) assertEquals(teks, nilai, Angka.baca(teks))
    }

    @Test fun angka_meragukan_ditolak() {
        for (t in listOf("", "0", "abc", "-5", "195.5", "1.95.000", "seratus", "12 34a", "9999999999", "5000 juta")) assertNull(t, Angka.baca(t))
    }

    @Test fun libur_dikenali() {
        assertTrue(Angka.libur(" Libur "))
        assertTrue(Angka.libur("tidak jualan"))
        assertFalse(Angka.libur("195"))
    }

    @Test fun rupiah() = assertEquals("Rp1.274.000", Angka.rupiah(1_274_000))

    @Test fun jualan_lewat_tengah_malam_masuk_hari_sebelumnya() {
        assertEquals(h, Hari.jualan(LocalDateTime.of(2026, 12, 26, 3, 59)))
        assertEquals(h.plusDays(1), Hari.jualan(LocalDateTime.of(2026, 12, 26, 4, 0)))
    }

    @Test fun alarm_selalu_di_depan() {
        val jam = LocalTime.of(20, 0)
        assertEquals(h.atTime(20, 0), Hari.berikutnya(h.atTime(19, 59), jam))
        assertEquals(h.plusDays(1).atTime(20, 0), Hari.berikutnya(h.atTime(20, 0), jam))
    }

    @Test fun hari_yang_ditanyakan() {
        assertEquals(h, Pengingat.hariDitanya(Pengingat.Waktu.TUTUP, h.atTime(20, 0)))
        assertEquals(h, Pengingat.hariDitanya(Pengingat.Waktu.TUTUP, h.plusDays(1).atTime(1, 0)))
        assertEquals(h, Pengingat.hariDitanya(Pengingat.Waktu.PAGI, h.plusDays(1).atTime(8, 0)))
    }

    @Test fun menambah_tidak_menimpa() {
        val d = IsiBuku.kosong()
        assertTrue(IsiBuku.tambah(d, h, 195_000))
        assertFalse(IsiBuku.tambah(d, h, 1_000))
        assertEquals(195_000L, d.getJSONObject("rec").getJSONObject("2026-12-25").getLong("tot"))
    }

    @Test fun libur_sama_dengan_halaman() {
        val d = IsiBuku.kosong()
        IsiBuku.tambah(d, h, null)
        assertEquals("Tidak jualan", d.getJSONObject("rec").getJSONObject("2026-12-25").getJSONArray("kets").getString(0))
    }

    @Test fun versi() {
        assertTrue(Semver.baca("v0.10.12")!! > Semver.baca("0.9.99")!!)
        assertNull(Semver.baca("uji-3"))
    }

    @Test fun rilis_terbaru_yang_punya_apk() {
        fun rilis(tag: String, nama: String) = JSONObject().put("tag_name", tag).put("assets", JSONArray().put(JSONObject().put("name", nama).put("browser_download_url", "https://x/$tag")))
        val daftar = JSONArray().put(rilis("v0.10.9", "Lakubun.apk")).put(rilis("v0.10.12", "Lakubun.apk")).put(rilis("v0.11.0", "lain.zip")).put(rilis("v0.12.0", "Lakubun.apk").put("prerelease", true))
        assertEquals("0.10.12", Standar.terbaru(daftar)!!.getString("versi"))
        assertNull(Standar.terbaru(JSONArray()))
    }
}
