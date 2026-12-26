package com.musacmyk.lakubun.data

import android.util.AtomicFile
import com.musacmyk.lakubun.awan.Gabung
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

/** Aturan isi catatan. Bentuknya sama dengan yang dipakai halaman dan berkas cadangan. */
object IsiBuku {
    const val TIDAK_JUALAN = "Tidak jualan"

    fun kosong(): JSONObject = JSONObject().put("v", 2).put("rec", JSONObject())

    private fun hari(data: JSONObject, hari: LocalDate): JSONObject? = data.optJSONObject("rec")?.optJSONObject(hari.toString())

    /** Hari sudah selesai dicatat. Catatan di sela jualan yang belum dihitung belum termasuk. */
    fun ada(data: JSONObject, hari: LocalDate): Boolean = data.optJSONObject("rec")?.has(hari.toString()) == true && sementara(data, hari) == null

    /** Jumlah catatan di sela jualan kalau hari itu belum ditutup, atau null. */
    fun sementara(data: JSONObject, hari: LocalDate): Long? = hari(data, hari)?.takeIf { it.optInt("sem") == 1 }?.optLong("tot")

    /** Hasil dihitung dikurangi catatan di sela jualan, atau null kalau tidak ada yang bisa dibandingkan. */
    fun selisih(data: JSONObject, hari: LocalDate): Long? {
        val r = hari(data, hari)?.takeIf { it.optInt("sem") != 1 } ?: return null
        val m = r.optJSONArray("masuk")?: return null
        // Bayaran bon saja belum bisa dibandingkan, karena uang jualannya tidak dicatat di sela jualan.
        if ((0 until m.length()).none { !m.getJSONObject(it).has("b") }) return null
        return r.optLong("tot") - (0 until m.length()).sumOf { m.getJSONObject(it).optLong("r") }
    }

    /** Menambah satu hari. Mengembalikan false tanpa mengubah apa pun jika hari itu sudah berisi. [omset] null berarti libur. */
    fun tambah(data: JSONObject, hari: LocalDate, omset: Long?): Boolean {
        val rec = data.optJSONObject("rec") ?: JSONObject().also { data.put("rec", it) }
        hari(data, hari)?.takeIf { sementara(data, hari) != null && omset != null }?.let {
            it.remove("sem")
            it.put("tot", omset).put("u", System.currentTimeMillis())
            return true
        }
        if (rec.has(hari.toString())) return false
        val libur = omset == null
        rec.put(hari.toString(), JSONObject()
            .put("mode", "total").put("tot", omset ?: "").put("belanja", "").put("lain", "")
            .put("kets", JSONArray().apply { if (libur) put(TIDAK_JUALAN) })
            .put("ket", if (libur) TIDAK_JUALAN else "Biasa").put("cat", "").put("u", System.currentTimeMillis()))
        return true
    }
}

/** Satu-satunya pintu ke berkas catatan. Nomor revisi mencegah halaman lama menimpa isian dari notifikasi. */
class Buku(private val berkas: File) {
    private val kunci = Any()
    var saatBerubah: (() -> Unit)? = null

    data class Isi(val rev: Int, val data: JSONObject)

    fun muat(): Isi = synchronized(kunci) {
        val atom = AtomicFile(berkas)
        if (!berkas.exists() && !File(berkas.path + ".bak").exists()) return Isi(0, IsiBuku.kosong())
        val o = JSONObject(String(atom.readFully(), Charsets.UTF_8))
        Isi(o.getInt("rev"), o.getJSONObject("data"))
    }

    /** Revisi baru, atau [BENTROK] jika isi di HP sudah lebih baru daripada [rev]. */
    fun simpan(data: JSONObject, rev: Int): Int = synchronized(kunci) {
        val kini = muat().rev
        if (kini != rev) return BENTROK
        tulis(data, kini + 1)
    }

    fun tambah(hari: LocalDate, omset: Long?): Boolean {
        val berhasil = synchronized(kunci) {
            val isi = muat()
            IsiBuku.tambah(isi.data, hari, omset).also { if (it) tulis(isi.data, isi.rev + 1) }
        }
        if (berhasil) saatBerubah?.invoke()
        return berhasil
    }

    /** Mengganti isi dengan hasil gabungan dari Drive. Tidak menulis apa pun kalau hasilnya sama. */
    fun gabung(cara: (JSONObject) -> JSONObject): JSONObject {
        var berubah = false
        val hasil = synchronized(kunci) {
            val isi = muat()
            val sebelum = Gabung.kanon(isi.data)
            cara(isi.data).also { if (Gabung.kanon(it) != sebelum) { tulis(it, isi.rev + 1); berubah = true } }
        }
        if (berubah) saatBerubah?.invoke()
        return hasil
    }

    /** Menyimpan buku yang sekarang ke [simpanKe] dan membuka [ambilDari], atau buku kosong. Revisi terus naik supaya halaman lama tidak menimpa. */
    fun tukar(simpanKe: File, ambilDari: File?) {
        synchronized(kunci) {
            val kini = muat()
            val baru = ambilDari?.takeIf { it.exists() }?.let { Buku(it).muat().data } ?: IsiBuku.kosong()
            Buku(simpanKe).tulis(kini.data, kini.rev)
            tulis(baru, kini.rev + 1)
        }
        saatBerubah?.invoke()
    }

    private fun tulis(data: JSONObject, rev: Int): Int {
        val atom = AtomicFile(berkas)
        val keluar = atom.startWrite()
        try {
            keluar.write(JSONObject().put("rev", rev).put("data", data).toString().toByteArray())
            atom.finishWrite(keluar)
        } catch (e: Exception) {
            atom.failWrite(keluar)
            throw e
        }
        return rev
    }

    companion object {
        const val BENTROK = -1
        const val GAGAL = -2
    }
}
