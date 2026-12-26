#!/bin/bash
# Menjalankan uji di emulator dan menyimpan tangkapan layarnya, juga saat gagal.
# Dialog "aplikasi tidak merespons" dari launcher emulator bisa menutupi Lakubun.
adb shell settings put global hide_error_dialogs 1
./gradlew :app:connectedDebugAndroidTest
hasil=$?
mkdir -p ../hasil-uji
adb pull /sdcard/Download/uji ../hasil-uji || true
adb logcat -d -s AndroidRuntime:E TestRunner:* chromium:* > ../hasil-uji/log.txt || true
# Alasan sistem menghapus notifikasi, untuk memeriksa pengingat yang hilang sendiri.
adb logcat -b events -d | grep -E "notification_(enqueue|cancel|cancel_all|canceled).*lakubun|am_(kill|proc_start|proc_died).*lakubun" | tail -60 | sed "s/^/PERISTIWA /"
grep -E "failed|AssertionError|FATAL|Uncaught|EmulatorTest.kt" ../hasil-uji/log.txt | head -60
# Tangkapan layar kecil ikut ditulis ke log supaya bisa dilihat tanpa mengunduh artefak.
pip install -q pillow 2>/dev/null; python3 ../uji/foto_ke_log.py ../hasil-uji/uji || true
exit $hasil
