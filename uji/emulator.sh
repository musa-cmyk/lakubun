#!/bin/bash
# Menjalankan uji di emulator dan menyimpan tangkapan layarnya, juga saat gagal.
./gradlew :app:connectedDebugAndroidTest
hasil=$?
mkdir -p ../hasil-uji
adb pull /sdcard/Download/uji ../hasil-uji || true
adb logcat -d -s AndroidRuntime:E TestRunner:* chromium:* > ../hasil-uji/log.txt || true
grep -E "failed|AssertionError|FATAL|Uncaught" ../hasil-uji/log.txt | head -60
exit $hasil
