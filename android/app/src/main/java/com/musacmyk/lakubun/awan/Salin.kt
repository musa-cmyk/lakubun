package com.musacmyk.lakubun.awan

import com.musacmyk.lakubun.data.Buku
import com.musacmyk.lakubun.data.IsiBuku
import org.json.JSONObject
import java.io.File

/** Satu putaran salin: baca Drive, gabungkan, simpan di HP, lalu unggah kalau berbeda. */
class Salin(private val buku: Buku, private val gudang: Gudang, private val berkasAcuan: File) {
    /** Mengembalikan bentuk isi yang sudah sama di HP dan Drive. */
    fun jalan(): String {
        val daftar = gudang.cari()
        val utama = daftar.firstOrNull()
        if (utama == null) {
            val isi = buku.muat().data
            if (!kosong(isi)) simpanAcuan(gudang.buat(isi.toString()), isi)
            return Gabung.untukBanding(isi)
        }
        // Isi Drive yang tidak terbaca menghentikan proses. Berkas itu tidak pernah ditimpa begitu saja.
        val awan = JSONObject(gudang.baca(utama)).also { it.getJSONObject("rec") }
        val kembar = daftar.drop(1).map { it to JSONObject(gudang.baca(it)) }
        val acuan = acuan(utama)
        val hasil = buku.gabung { hp -> kembar.fold(Gabung.tiga(hp, awan, acuan)) { a, (_, k) -> Gabung.tiga(a, k, IsiBuku.kosong()) } }
        if (Gabung.untukBanding(hasil) != Gabung.untukBanding(awan)) gudang.tulis(utama, hasil.toString())
        simpanAcuan(utama, hasil)
        // Berkas kembar (dua HP masuk bersamaan) sudah tergabung, jadi namanya diganti supaya tidak dibaca lagi.
        for ((id, _) in kembar) gudang.namai(id, "Lakubun-catatan-sudah-digabung.json")
        return Gabung.untukBanding(hasil)
    }

    private fun kosong(o: JSONObject) = (o.optJSONObject("rec")?.length() ?: 0) == 0 && (o.optJSONObject("bon")?.length() ?: 0) == 0 && o.optString("usaha").isEmpty()

    private fun acuan(id: String): JSONObject = runCatching {
        JSONObject(berkasAcuan.readText()).takeIf { it.getString("id") == id }?.getJSONObject("data")
    }.getOrNull() ?: IsiBuku.kosong()

    private fun simpanAcuan(id: String, data: JSONObject) {
        val s = File(berkasAcuan.path + ".baru")
        s.writeText(JSONObject().put("id", id).put("data", data).toString())
        check(s.renameTo(berkasAcuan))
    }
}
