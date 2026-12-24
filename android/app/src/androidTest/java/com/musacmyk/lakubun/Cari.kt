package com.musacmyk.lakubun

import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2

/** Mencari sampai ketemu. Simpanan UiAutomator dikosongkan karena di Android 16 isi WebView yang berubah kadang tidak ikut terbaca. */
fun UiDevice.cari(apa: BySelector, detik: Int = 25): UiObject2? {
    repeat(detik * 2) {
        if (Build.VERSION.SDK_INT >= 34) InstrumentationRegistry.getInstrumentation().uiAutomation.clearCache()
        // Dialog "tidak merespons" milik launcher emulator ditutup. Kalau itu Lakubun sendiri, uji harus gagal.
        findObject(By.textContains("isn't responding"))?.let {
            check(!it.text.contains("Lakubun")) { it.text }
            findObject(By.text("Close app"))?.click()
        }
        findObject(apa)?.let { return it }
        Thread.sleep(500)
    }
    return null
}
