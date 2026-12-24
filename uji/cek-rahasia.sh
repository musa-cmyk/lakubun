#!/bin/bash
# Gagal jika folder memuat kunci atau token. Hanya nama berkas yang dicetak.
hasil=$(grep -rlaE --exclude-dir=.git 'AIza[0-9A-Za-z_-]{35}|gh[pousr]_[0-9A-Za-z]{36}|-----BEGIN [A-Z ]*PRIVATE KEY-----' "${1:-.}"; find "${1:-.}" \( -name '*.p12' -o -name '*.jks' -o -name '*KEYSTORE_B64*' \) -not -path '*/.git/*')
if [ -n "$hasil" ]; then echo "Rahasia ditemukan di:"; echo "$hasil"; exit 1; fi
echo "Tidak ada rahasia."
