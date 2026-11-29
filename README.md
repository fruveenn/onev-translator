# OneV Translator

Aplikasi penerjemah layar Android modern (Jetpack Compose + Kotlin) dengan floating bubble,
pemilih area, OCR on-device, dan penyedia terjemahan yang dapat diganti.

Package: `com.onev.translator`

## Download

- **APK debug terbaru:** [OneV-Translator-debug.apk](https://github.com/fruveenn/onev-translator/releases/download/v1.0.4/OneV-Translator-debug.apk)
- **Halaman rilis:** https://github.com/fruveenn/onev-translator/releases/latest
- **Repository:** https://github.com/fruveenn/onev-translator

## Fitur utama

- **Floating bubble** di atas aplikasi lain menggunakan `SYSTEM_ALERT_WINDOW`.
  - Bisa dipindahkan, disembunyikan/ditampilkan, dan diposisikan ulang.
  - Menu cepat: Pilih Area, Pilih Teks, Layar Penuh, Riwayat, Pengaturan, Sembunyikan.
- **Tiga mode terjemahan layar**
  - `Select Area`: kotak bisa dipindah dan di-resize, lalu OCR pada area tersebut.
  - `Select Text`: OCR dengan daftar potongan teks yang bisa dipilih satu per satu.
  - `Full Screen`: mendeteksi seluruh teks yang terlihat.
- **Drop-to-translate**: geser bubble ke atas teks lalu lepas. Saat digeser, ikon bubble berubah
  menjadi ikon pencarian. Teks terdekat otomatis dikenali dan terjemahannya langsung ditampilkan
  **di bawah teks asli, tetapi geser ke samping** (utamanya kanan) agar tidak menumpuk tepat di bawah
  dan memakan ruang vertikal. Overlay hasil bersifat non-interaktif (touches tetap diteruskan ke aplikasi)
  dan hilang otomatis setelah 9 detik.
- **Tema biru modern**: skema warna utama menggunakan aksen biru/langit dengan kontras tinggi dan
  tampilan overlay yang lebih bersih.
- **MediaProjection + ML Kit**
  - Screenshot diambil hanya setelah pengguna memberikan persetujuan Android.
  - Frame dikonversi langsung di memori; **tidak ada file screenshot sementara yang disimpan**.
  - Bubble/menu/kartu disembunyikan sementara saat frame diambil agar tidak ikut ter-OCR.
  - OCR berjalan di dispatcher background, bukan UI thread.
- **Deteksi bahasa otomatis** berdasarkan Unicode script + stop-word heuristic.
- **Daftar bahasa lengkap & searchable** dengan bendera, termasuk ID, EN, JA, KO, ZH-CN,
  ZH-TW, AR, RU, dan banyak bahasa regional lainnya.
- **Kartu hasil overlay** dengan:
  - Salin teks asli / salin hasil
  - Terjemahkan ulang
  - Tukar bahasa
  - Lihat teks penuh
  - Tandai favorit
  - Tutup
- **Riwayat & favorit** menggunakan Room, plus pengaturan onboarding, tema
  (system/terang/gelap/hitam/biru), auto-copy, dan fallback provider.
- **Arsitektur penyedia yang dapat diganti**
  - `TranslationProvider` interface.
  - Implementasi default: MyMemory (tanpa API key).
  - Implementasi opsional: LibreTranslate (base URL & API key diisi pengguna).
  - Fallback otomatis ke penyedia lain saat primary gagal.
  - Tidak ada API key yang ditanam di source code.

## Izin

Semua izin diminta secara eksplisit oleh pengguna:

| Izin | Kegunaan |
|---|---|
| `SYSTEM_ALERT_WINDOW` | Bubble dan overlay selector |
| `POST_NOTIFICATIONS` (Android 13+) | Notifikasi status foreground service |
| `MediaProjection` | Mengambil frame layar setelah persetujuan |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PROJECTION`, `FOREGROUND_SERVICE_SPECIAL_USE` | Menjaga layanan tetap aktif sesuai aturan Android 14+ |

Aplikasi **tidak** mengaktifkan overlay, merekam layar, atau mengambil gambar secara diam-diam.

## Build

```powershell
./gradlew clean assembleDebug
```

Atau buka folder ini di Android Studio (Giraffe ke atas), lalu Run pada perangkat
Android API 26+.

## Catatan OCR

ML Kit menyediakan model on-device untuk Latin, Chinese, Japanese, Korean, dan Devanagari.
Skrip lain (mis. Arab atau Cyrillic) tetap terdeteksi oleh `LanguageDetector`, tetapi hasil OCR
bergantung pada model yang tersedia. Untuk bahasa yang tidak didukung ML Kit, pengguna bisa
memakai kolom "Terjemahkan teks" di beranda.

## Struktur singkat

```
app/src/main/java/com/onev.translator/
  capture/     ScreenCaptureController (MediaProjection -> Bitmap in-memory)
  data/        LanguageCatalog, OCR, provider, settings, Room history
  overlay/     BubbleView, menu, selector, result card
  service/     Bubble + capture foreground services
  ui/          Compose screens & theme
```

## Pengaturan provider

Buka **Pengaturan → Penyedia terjemahan**:

- `MyMemory`: langsung digunakan, tanpa kunci.
- `LibreTranslate`: isi base URL (mis. instance self-hosted) dan API key bila diperlukan.
- Centang **Gunakan fallback penyedia lain saat gagal** untuk mencoba provider kedua
  secara otomatis.
