# Rumah Kita

Game simulasi membangun perumahan 2D pixel-art untuk Android, dibuat dengan Kotlin Native dan Canvas.

## Fitur versi awal
- Peta lingkungan 2D pixel-art.
- Enam petak lahan untuk dibangun.
- Membangun rumah dengan biaya Rp3.500.
- NPC penyewa dengan nama, pekerjaan, dan batas kemampuan sewa.
- NPC bergerak di lingkungan setelah menempati rumah.
- Atur harga sewa per rumah.
- Terima pemasukan sewa ketika berganti hari.
- Keluarkan penyewa dan cari penghuni baru.
- Simpan progres otomatis di perangkat.

## Build APK
Workflow GitHub Actions berjalan saat ada push ke `main` atau dapat dijalankan manual melalui tab **Actions**. APK debug akan tersedia sebagai artifact bernama `rumah-debug-apk`.

Build lokal membutuhkan JDK 17, Android SDK 35, dan Gradle 8.9:
```bash
gradle assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`
