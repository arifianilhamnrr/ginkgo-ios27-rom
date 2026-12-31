# Glass27 Custom ROM — Redmi Note 8 (`ginkgo`)

Custom ROM ringan berbasis **LineageOS 24.0 (Android 17)** dengan tampilan **pure iOS 27 Liquid Glass**, **tanpa Magisk / KernelSU / LSPosed** (sekali flash via recovery langsung jalan), serta **OTA Update otomatis lewat GitHub Releases**.

## Fitur Utama

1. **Base Resmi Android 17:** Menggunakan tree resmi `LineageOS/android_device_xiaomi_ginkgo` (`lineage-24.0`, Kernel 4.14) + vendor blobs `TheMuppets` (`lineage-24.0`).
2. **Liquid Glass Engine (Ramah Snapdragon 665 / Adreno 610):**
   - **Real-Time Gaussian Blur (ON / OFF):** Bisa dimatikan kapan saja untuk performa ultra-ringan 60fps.
   - **Slider Intensitas Transparansi Kaca (0% – 100%):** Mengatur transparansi kaca dan kilau tepi (*specular rim*) di seluruh sistem & aplikasi bawaan.
   - **Daemon Thermal Native Rust (`glass_thermal_daemon`):** Dikompilasi via Soong (`rust_binary`), otomatis menurunkan beban GPU blur bila suhu Snapdragon 665 melebihi 40°C / 45°C.
3. **Pure iOS 27 UI & Aplikasi Bawaan:**
   - **Home Screen tanpa App Drawer** (`GlassLauncher`) + kapsul **Cari (Spotlight)** ringkas + Liquid Glass Dock.
   - **Static RRO Status Bar iOS 27** (`StatusBarIOS27Overlay`): Ikon Wi-Fi 2 lengkungan + titik bawah & Sinyal 4-bar solid pill.
   - **Control Center iOS 27 Baru:** Multi-halaman (*Favorit / Media / Konektivitas*), kartu Musik lebih panjang, tanpa tombol Close `X` & tanpa tombol Blur.
   - **Floating Tab Bar Ringkas (`CompactFloatingTabBar`):** Tab bar kaca mengambang di setiap app bawaan memakai lebar kapsul ringkas (*wrap-content*).
   - **Perekam Suara Bawaan (`GlassRecorder`):** Perekam audio AAC 44.1 kHz + waveform live bergaya iOS 27 Voice Memos.
4. **OTA Update lewat GitHub Releases:**
   - Diatur melalui `lineage.updater.uri` di `vendor/glass27/config/common.mk`.
   - Workflow `.github/workflows/release-ota.yml` otomatis memperbarui `ota/ginkgo.json` setiap kali file `.zip` ROM baru di-publish di GitHub Releases.

## Struktur Project

- `manifests/local_manifest_ginkgo.xml` — Manifest resmi LineageOS 24.0 + TheMuppets untuk `ginkgo`.
- `vendor/glass27/config/` — `common.mk`, `liquid_glass.prop`, dan `ginkgo_perf.rc`.
- `vendor/glass27/overlays/` — Static RRO overlays (`StatusBarIOS27Overlay`, `FrameworkLiquidGlassOverlay`).
- `vendor/glass27/patches/systemui/` — `LiquidGlassController.kt` untuk SystemUI Android 17.
- `vendor/glass27/native/glass_thermal_daemon/` — Native Rust thermal governor (`Android.bp` + `Cargo.toml`).
- `apps/` — Modul Android Jetpack Compose (`liquid-glass-ui`, `launcher`, `voice-recorder`).
- `ota/` — Manifest `ginkgo.json` & script `update_ota_json.sh`.
- `scripts/cloud_build_ginkgo.sh` — Script build otomatis untuk VPS/cloud server (Ubuntu 24.04).

## Cara Build ROM `.zip` (Cloud Server)

Di server Linux (disarankan 16+ vCPU, 32 GB RAM, 350–400 GB SSD):

```bash
git clone https://github.com/<username>/<repo>.git
cd <repo>
chmod +x scripts/cloud_build_ginkgo.sh
./scripts/cloud_build_ginkgo.sh
```

## Cara Rilis Update OTA via GitHub Releases

1. Buat **Release** baru di GitHub (misal tag `v1.1`).
2. Upload file `.zip` hasil build (dan opsional `.sha256sum`) ke aset Release (batas gratis GitHub: 2 GB per file).
3. GitHub Actions (`release-ota.yml`) otomatis memperbarui `ota/ginkgo.json`.
4. Di Redmi Note 8, buka **Setelan → Pembaruan Perangkat Lunak** → **Unduh & Instal** (data aman, tidak terhapus).
