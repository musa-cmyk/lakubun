package com.musacmyk.lakubun.awan

import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

/** Menggabungkan isi HP dan isi Drive dengan acuan isi terakhir yang pernah sama. Murni, tanpa Android. */
object Gabung {
    /** Bentuk teks yang sama untuk isi yang sama, apa pun urutan kuncinya. */
    fun kanon(x: Any?): String = when (x) {
        null, JSONObject.NULL -> "null"
        is JSONObject -> x.keys().asSequence().toList().sorted().joinToString(",", "{", "}") { JSONObject.quote(it) + ":" + kanon(x.get(it)) }
        is JSONArray -> (0 until x.length()).joinToString(",", "[", "]") { kanon(x.get(it)) }
        is Number -> BigDecimal(x.toString()).let { if (it.signum() == 0) "0" else it.stripTrailingZeros().toPlainString() }
        else -> JSONObject.quote(x.toString())
    }

    private fun salin(o: JSONObject) = JSONObject(o.toString())

    /** Jam ubah tidak dihitung sebagai perbedaan isi. */
    private fun isi(x: Any?): String = if (x is JSONObject) kanon(salin(x).apply { remove("u") }) else kanon(x)

    /** Isi tanpa penanda milik satu HP, untuk menentukan perlu tidaknya mengunggah. */
    fun untukBanding(o: JSONObject): String = kanon(salin(o).apply { remove("std") })

    private fun kunci(vararg o: JSONObject) = o.flatMap { it.keys().asSequence().toList() }.toSortedSet()

    private fun bagian(o: JSONObject, nama: String) = o.optJSONObject(nama) ?: JSONObject()

    private fun terbuka(x: Any?) = (x as? JSONObject)?.optInt("sem") == 1

    /** Uang masuk yang dicatat di dua HP selama jualan bukan bentrok, tinggal disatukan. */
    private fun berkala(h: Any?, a: Any?) = h is JSONObject && a is JSONObject && (terbuka(h) || terbuka(a))

    private fun masuk(o: JSONObject?): Map<String, JSONObject> = o?.optJSONArray("masuk")?.let { m -> (0 until m.length()).map { m.getJSONObject(it) }.associateBy { it.getString("i") } }.orEmpty()

    private fun gabungBerkala(h: JSONObject, a: JSONObject, b: JSONObject?): JSONObject? {
        val mh = masuk(h); val ma = masuk(a); val mb = masuk(b)
        val semua = (mh.keys + ma.keys).mapNotNull { i ->
            val x = mh[i]; val y = ma[i]; val z = mb[i]
            if (isi(x) == isi(z)) y else if (isi(y) == isi(z)) x else x ?: y
        }.sortedBy { it.optLong("t") }
        // Hasil hitungan saat tutup lebih kuat daripada jumlah sementara.
        val dasar = if (terbuka(h) && !terbuka(a)) a else if (terbuka(a) && !terbuka(h)) h else if (h.optLong("u") >= a.optLong("u")) h else a
        if (terbuka(dasar) && semua.isEmpty()) return null
        return salin(dasar).apply {
            put("masuk", JSONArray(semua))
            if (terbuka(this)) put("tot", semua.sumOf { it.optLong("r") })
        }
    }

    /**
     * Hari yang hanya berubah di satu tempat mengikuti yang berubah. Hari yang diubah di dua tempat memakai yang terbaru,
     * dan versi satunya disimpan di "bentrok" supaya pemilik yang memilih.
     */
    fun tiga(hp: JSONObject, awan: JSONObject, acuan: JSONObject): JSONObject {
        val hasil = JSONObject().put("v", 2)
        val rec = JSONObject()
        val baru = JSONObject()
        val rh = bagian(hp, "rec"); val ra = bagian(awan, "rec"); val rb = bagian(acuan, "rec")
        for (d in kunci(rh, ra)) {
            val h = rh.opt(d); val a = ra.opt(d); val b = rb.opt(d)
            when {
                isi(h) == isi(a) || isi(a) == isi(b) -> h
                isi(h) == isi(b) -> a
                h == null -> a // dihapus di satu tempat, diubah di tempat lain: yang berisi dipertahankan
                a == null -> h
                berkala(h, a) -> gabungBerkala(h as JSONObject, a as JSONObject, b as? JSONObject)
                else -> {
                    val hpMenang = (h as? JSONObject)?.optLong("u") ?: 0L >= ((a as? JSONObject)?.optLong("u") ?: 0L)
                    baru.put(d, if (hpMenang) a else h)
                    if (hpMenang) h else a
                }
            }?.let { rec.put(d, it) }
        }
        hasil.put("rec", rec)
        val bh = bagian(hp, "bentrok"); val ba = bagian(awan, "bentrok"); val bb = bagian(acuan, "bentrok")
        val bentrok = JSONObject()
        for (d in kunci(bh, ba, baru)) {
            val x = baru.opt(d) ?: if (isi(bh.opt(d)) == isi(bb.opt(d))) ba.opt(d) else bh.opt(d)
            if (x != null && rec.has(d) && isi(x) != isi(rec.get(d))) bentrok.put(d, x)
        }
        if (bentrok.length() > 0) hasil.put("bentrok", bentrok)
        // Bon pembeli digabung per catatan, jadi bon dan bayaran dari dua HP tidak saling menimpa.
        val oh = bagian(hp, "bon"); val oa = bagian(awan, "bon"); val ob = bagian(acuan, "bon")
        val bon = JSONObject()
        for (i in kunci(oh, oa)) {
            val h = oh.opt(i); val a = oa.opt(i); val b = ob.opt(i)
            (if (isi(h) == isi(b)) a else if (isi(a) == isi(b)) h else h ?: a)?.let { bon.put(i, it) }
        }
        if (bon.length() > 0 || hp.has("bon") || awan.has("bon")) hasil.put("bon", bon)
        for (k in kunci(hp, awan) - setOf("v", "rec", "bentrok", "std", "bon")) {
            (if (isi(hp.opt(k)) == isi(acuan.opt(k))) awan.opt(k) ?: hp.opt(k) else hp.opt(k) ?: awan.opt(k))?.let { hasil.put(k, it) }
        }
        (hp.opt("std") ?: awan.opt("std"))?.let { hasil.put("std", it) }
        return hasil
    }
}
