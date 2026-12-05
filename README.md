# KENZ IP CHECKER V2

Aplikasi Android native (Kotlin + Jetpack Compose) — bukan WebView.

## Fitur
- Splash neon, dashboard dark glassmorphism
- IP Lookup IPv4 + IPv6, Detect My IP, validasi, Copy / Share / Export TXT / Check Again
- ASN Detector (tab khusus)
- API nyata dengan fallback: **ip-api.com → ipwho.is → ipapi.co**, diperkaya **RIPEstat** (prefix/CIDR/ASN). Tanpa API key.
- Musik latar lokal `app/src/main/res/raw/kenz_music.mp3` (offline, file asli tidak diubah)
  - Auto-play 2 menit setelah dashboard terbuka, timer mulai ulang saat app dibuka kembali
  - Berhenti saat app keluar/background; ON/OFF (disimpan), Play, Pause, Replay, Volume, indikator status

## Build via GitHub Actions
1. Push ke branch `main` (atau jalankan manual di tab **Actions → Run workflow**).
2. Unduh APK dari **Artifacts → KENZ-IP-CHECKER-debug-apk**.

## Build lokal / Termux
```
gradle assembleDebug        # perlu Gradle 8.7, JDK 17, Android SDK 34
```
(Opsional) buat wrapper: `gradle wrapper --gradle-version 8.7`.

## Catatan
- ip-api.com versi gratis hanya HTTP; cleartext hanya diizinkan untuk domain itu (`network_security_config.xml`).
- Flag VPN tidak dipisah oleh API gratis; digabung dengan proxy/Tor.
- IP privat/reserved/dokumentasi (mis. 203.0.113.10, 2001:db8::1) valid secara format tetapi tidak punya data publik, sehingga API mengembalikan error — itu perilaku yang benar.
- Tidak ada API key rahasia di repo.
