package com.musacmyk.lakubun

import com.musacmyk.lakubun.awan.Gabung
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GabungTest {
    private fun o(s: String) = JSONObject(s)
    private fun rec(vararg r: Pair<String, String>) = o("{\"v\":2,\"rec\":{" + r.joinToString(",") { "\"${it.first}\":${it.second}" } + "}}")
    private fun hari(tot: Int, u: Int = 0) = "{\"tot\":$tot,\"u\":$u}"
    private fun JSONObject.tot(d: String) = getJSONObject("rec").getJSONObject(d).getInt("tot")

    @Test fun urutan_kunci_dan_jenis_angka_tidak_berpengaruh() {
        assertEquals(Gabung.kanon(o("{\"a\":1,\"b\":[2.0,null]}")), Gabung.kanon(o("{\"b\":[2,null],\"a\":1.0}")))
    }

    @Test fun hp_baru_mengambil_semua_dari_drive() {
        val awan = rec("2026-12-01" to hari(100), "2026-12-02" to hari(200)).put("usaha", "Es Teh")
        val h = Gabung.tiga(rec(), awan, rec())
        assertEquals(Gabung.untukBanding(awan), Gabung.untukBanding(h))
    }

    @Test fun hari_berbeda_dari_dua_hp_tergabung() {
        val b = rec("1" to hari(1))
        val h = Gabung.tiga(rec("1" to hari(1), "2" to hari(2)), rec("1" to hari(1), "3" to hari(3)), b)
        assertEquals(3, h.getJSONObject("rec").length())
        assertFalse(h.has("bentrok"))
    }

    @Test fun hapus_dan_ubah_di_satu_tempat_diikuti() {
        val b = rec("1" to hari(1), "2" to hari(2), "3" to hari(3))
        val h = Gabung.tiga(rec("1" to hari(10), "2" to hari(2), "3" to hari(3)), rec("1" to hari(1), "3" to hari(30)), b)
        assertEquals(10, h.tot("1")); assertEquals(30, h.tot("3")); assertFalse(h.getJSONObject("rec").has("2"))
    }

    @Test fun hari_sama_diubah_di_dua_hp_menyimpan_keduanya() {
        val h = Gabung.tiga(rec("1" to hari(10, 5)), rec("1" to hari(20, 9)), rec("1" to hari(1)))
        assertEquals(20, h.tot("1"))
        assertEquals(10, h.getJSONObject("bentrok").getJSONObject("1").getInt("tot"))
        // Setelah dipilih di satu HP, HP lain ikut dan tidak bertanya lagi.
        val pilih = o(h.toString()).apply { remove("bentrok") }
        assertFalse(Gabung.tiga(h, pilih, h).has("bentrok"))
        assertFalse(Gabung.tiga(pilih, h, h).has("bentrok"))
    }

    @Test fun dihapus_di_satu_diubah_di_lain_tetap_ada() {
        assertEquals(20, Gabung.tiga(rec(), rec("1" to hari(20)), rec("1" to hari(1))).tot("1"))
    }

    @Test fun isi_sama_jam_beda_bukan_bentrok() {
        assertFalse(Gabung.tiga(rec("1" to hari(5, 1)), rec("1" to hari(5, 9)), rec()).has("bentrok"))
    }

    @Test fun pengaturan_mengikuti_yang_berubah_dan_std_tetap_milik_hp() {
        val b = rec().put("usaha", "A").put("jenis", 1)
        val h = Gabung.tiga(rec().put("usaha", "A").put("jenis", 2).put("std", o("{\"tawar\":1}")), rec().put("usaha", "B").put("jenis", 1).put("std", o("{}")), b)
        assertEquals("B", h.getString("usaha")); assertEquals(2, h.getInt("jenis")); assertTrue(h.getJSONObject("std").has("tawar"))
    }

    private fun buka(vararg m: Pair<String, Int>, sem: Boolean = true, tot: Int = m.sumOf { it.second }, u: Int = 0) =
        "{\"tot\":$tot,\"u\":$u,${if (sem) "\"sem\":1," else ""}\"masuk\":[" + m.joinToString(",") { x -> "{\"i\":\"${x.first}\",\"t\":${x.first[0].code},\"r\":${x.second}}" } + "]}"

    @Test fun uang_masuk_dari_dua_hp_disatukan() {
        val h = Gabung.tiga(rec("1" to buka("a" to 5, "b" to 7)), rec("1" to buka("a" to 5, "c" to 9)), rec("1" to buka("a" to 5)))
        assertEquals(21, h.tot("1")); assertFalse(h.has("bentrok"))
        val hapus = Gabung.tiga(rec("1" to buka("b" to 7)), rec("1" to buka("a" to 5, "c" to 9)), rec("1" to buka("a" to 5)))
        assertEquals(16, hapus.tot("1"))
    }

    @Test fun hasil_hitungan_menang_atas_jumlah_sementara() {
        val h = Gabung.tiga(rec("1" to buka("a" to 5, "b" to 7, u = 9)), rec("1" to buka("a" to 5, sem = false, tot = 100)), rec("1" to buka("a" to 5)))
        val r = h.getJSONObject("rec").getJSONObject("1")
        assertEquals(100, r.getInt("tot")); assertFalse(r.has("sem")); assertEquals(2, r.getJSONArray("masuk").length())
    }

    @Test fun semua_uang_masuk_dihapus_hari_kosong_lagi() {
        assertFalse(Gabung.tiga(rec("1" to buka("b" to 7)), rec("1" to buka("a" to 5)), rec("1" to buka("a" to 5, "b" to 7))).getJSONObject("rec").has("1"))
    }

    private fun bon(vararg b: Pair<String, Int>) = rec().put("bon", JSONObject().apply { b.forEach { put(it.first, JSONObject().put("n", "Bu Sri").put("r", it.second).put("t", 1).put("h", "2026-12-24")) } })
    private fun JSONObject.isiBon() = getJSONObject("bon").let { b -> b.keys().asSequence().associateWith { b.getJSONObject(it).getInt("r") } }

    @Test fun bon_dan_bayaran_dari_dua_hp_disatukan() {
        val h = Gabung.tiga(bon("a" to 20000, "b" to 5000), bon("a" to 20000, "c" to -8000), bon("a" to 20000))
        assertEquals(mapOf("a" to 20000, "b" to 5000, "c" to -8000), h.isiBon())
    }

    @Test fun bon_yang_dihapus_di_satu_hp_ikut_hilang() {
        assertEquals(mapOf("b" to 5000), Gabung.tiga(bon("b" to 5000), bon("a" to 20000, "b" to 5000), bon("a" to 20000, "b" to 5000)).isiBon())
        assertEquals(0, Gabung.tiga(bon(), bon("a" to 1000), bon("a" to 1000)).isiBon().size)
    }

    @Test fun hp_dengan_versi_lama_tidak_menghapus_bon() {
        assertEquals(mapOf("a" to 20000), Gabung.tiga(bon("a" to 20000), rec(), rec()).isiBon())
    }
}
