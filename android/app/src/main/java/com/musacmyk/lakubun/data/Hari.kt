package com.musacmyk.lakubun.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Jualan yang tutup lewat tengah malam masih masuk hari sebelumnya sampai jam 4 pagi, sama dengan halaman. */
object Hari {
    const val JAM_GANTI = 4L
    private val NAMA = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

    fun jualan(waktu: LocalDateTime): LocalDate = waktu.minusHours(JAM_GANTI).toLocalDate()

    fun nama(hari: LocalDate): String = NAMA[hari.dayOfWeek.value - 1]

    fun sebut(hari: LocalDate, hariIni: LocalDate): String = when (hari) {
        hariIni -> "Hari ini"
        hariIni.minusDays(1) -> "Kemarin"
        else -> nama(hari)
    }

    /** Waktu berikutnya jam itu datang, selalu setelah [sekarang]. */
    fun berikutnya(sekarang: LocalDateTime, jam: LocalTime): LocalDateTime {
        val hariIni = sekarang.toLocalDate().atTime(jam)
        return if (hariIni.isAfter(sekarang)) hariIni else hariIni.plusDays(1)
    }
}
