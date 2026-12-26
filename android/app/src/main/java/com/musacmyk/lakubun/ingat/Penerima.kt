package com.musacmyk.lakubun.ingat

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.musacmyk.lakubun.awan.Akun
import com.musacmyk.lakubun.buku
import com.musacmyk.lakubun.data.Angka
import com.musacmyk.lakubun.data.IsiBuku
import java.time.LocalDate

class PenerimaAlarm : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val w = Pengingat.Waktu.entries.find { it.name == i.action } ?: return
        Pengingat.berbunyi(c, w)
        Pengingat.jadwalkan(c, listOf(w))
    }
}

class PenerimaMulai : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) = Pengingat.jadwalkan(c)
}

class PenerimaJawaban : BroadcastReceiver() {
    private fun beda(c: Context, hari: LocalDate): String = when (val n = runCatching { IsiBuku.selisih(c.buku.muat().data, hari) }.getOrNull()) {
        null -> ""
        0L -> "Pas dengan catatan. "
        else -> "${if (n < 0) "Kurang" else "Lebih"} ${Angka.rupiah(kotlin.math.abs(n))} dari catatan. "
    }

    override fun onReceive(c: Context, i: Intent) {
        val hari = runCatching { LocalDate.parse(i.getStringExtra(Pengingat.HARI)) }.getOrNull() ?: return
        if (!Akun.masuk(c)) return Pengingat.tanya(c, hari)
        val teks = RemoteInput.getResultsFromIntent(i)?.getCharSequence(Pengingat.JAWABAN)?.toString().orEmpty()
        val libur = i.getBooleanExtra(Pengingat.LIBUR, false) || Angka.libur(teks)
        val omset = if (libur) null else Angka.baca(teks)
        if (!libur && omset == null) return Pengingat.tanya(c, hari, "\"${teks.take(30)}\" belum terbaca. Ketik angkanya saja, misalnya 195.")
        val hasil = runCatching { c.buku.tambah(hari, omset) }
        if (hasil.getOrDefault(false)) Akun.jadwalkan(c)
        when {
            hasil.isFailure -> Pengingat.tanya(c, hari, "Gagal menyimpan. Cek sisa memori HP, lalu coba lagi.")
            hasil.getOrThrow() -> Pengingat.kabari(c, hari, if (omset == null) "Tercatat libur" else "Tersimpan ${Angka.rupiah(omset)}", if (omset == null) "Selamat istirahat." else beda(c, hari) + "Salah angka? Tekan Ubah.")
            omset == null && runCatching { IsiBuku.sementara(c.buku.muat().data, hari) }.getOrNull() != null ->
                Pengingat.tanya(c, hari, "Hari itu sudah ada uang masuk. Ketik total setelah dihitung.")
            else -> Pengingat.kabari(c, hari, "Hari itu sudah tercatat", "Catatan lama tidak diganti. Tekan Ubah untuk mengubahnya.")
        }
    }
}
