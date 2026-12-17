# Rumah Kita — Godot Edition

Game simulasi membangun dan menyewakan perumahan 2D untuk Android, dibuat dengan **Godot 4.4.1** dan GDScript.

## Fitur prototipe
- Visual lingkungan memakai aset yang tersimpan di `app/src/main/assets/sprites/environment/`.
- Enam petak lahan yang dapat dipilih.
- Bangun rumah dengan biaya Rp3.500.
- Tambahkan atau keluarkan penyewa NPC.
- Pemasukan sewa dan pergantian hari.
- Penyimpanan progres otomatis di perangkat.
- Kontrol sentuh Android.

## Build APK
GitHub Actions mengekspor APK Godot saat ada push ke `main` atau melalui **Actions → Godot Android APK → Run workflow**.

Artifact: `rumah-godot-debug-apk`.

Project dibuka menggunakan Godot 4.4.1. Scene utama: `scenes/main.tscn`.
