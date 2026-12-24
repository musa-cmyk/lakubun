package com.musacmyk.lakubun.data

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

/** Membaca jawaban di notifikasi: "195", "195.000", "Rp 195rb", "1,2 juta". */
object Angka {
    private val POLA = Regex("""^(?:rp\.?)?([0-9][0-9.,]*)(ribu|rb|k|juta|jt)?$""")
    private val RIBUAN = Regex("""^[0-9]{1,3}([.,][0-9]{3})+$""")
    private val DESIMAL = Regex("""^[0-9]+[.,][0-9]{1,2}$""")
    private const val MAKS = 999_999_999L

    fun baca(teks: String): Long? {
        val m = POLA.find(teks.lowercase(Locale.ROOT).replace(Regex("\\s+"), "").removeSuffix(",-")) ?: return null
        val (isi, satuan) = m.destructured
        val kali = when (satuan) {
            "ribu", "rb", "k" -> 1_000L
            "juta", "jt" -> 1_000_000L
            else -> 1L
        }
        val nilai: Long = when {
            kali > 1 && DESIMAL.matches(isi) -> BigDecimal(isi.replace(',', '.')).multiply(BigDecimal(kali)).toLong()
            RIBUAN.matches(isi) && kali == 1L -> isi.filter(Char::isDigit).toLongOrNull() ?: return null
            isi.all(Char::isDigit) && isi.length <= 9 -> isi.toLong() * kali
            else -> return null
        }
        // Pedagang biasa menyebut ribuannya saja: 195 berarti Rp195.000.
        val hasil = if (kali == 1L && nilai in 1..999) nilai * 1_000 else nilai
        return hasil.takeIf { it in 1..MAKS }
    }

    fun libur(teks: String): Boolean =
        teks.trim().lowercase(Locale.ROOT) in setOf("libur", "tutup", "tidak jualan", "ga jualan", "gak jualan", "nggak jualan", "0")

    fun rupiah(n: Long): String = "Rp" + NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID")).format(n)
}
