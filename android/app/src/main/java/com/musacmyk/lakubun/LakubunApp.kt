package com.musacmyk.lakubun

import android.app.Application
import android.content.Context
import com.musacmyk.lakubun.data.Buku
import com.musacmyk.lakubun.ingat.Pengingat
import com.musacmyk.lakubun.standar.Bagikan
import java.io.File
import kotlin.concurrent.thread

class LakubunApp : Application() {
    val buku by lazy { Buku(File(filesDir, "catatan.json")) }

    override fun onCreate() {
        super.onCreate()
        Pengingat.siapkan(this)
        thread { Bagikan.bersihkan(this) }
    }
}

val Context.buku: Buku get() = (applicationContext as LakubunApp).buku
