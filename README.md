# Finance — pencatatan uang pribadi (Android)

Aplikasi lokal single-user untuk mencatat pemasukan/pengeluaran. Input bisa manual atau
dari foto (slipgaji/struk) dengan OCR on-device; hasil OCR wajib diperiksa sebelum disimpan.
Saldo dihitung dari transaksi (tidak ada saldo terpisah).

## Karakter
- Kotlin + Views (tanpa Compose), Room/SQLite, ML Kit Text Recognition on-device.
- Foto disimpan di `filesDir/receipts` (JPEG maksimal ~1600px) dan dipakai untuk OCR.
- Transaksi: tanggal, tipe (pemasukan/pengeluaran), jumlah rupiah, kategori, catatan, foto.
- Export CSV semua transaksi lewat SAF (tanpa gambar; foto tetap di HP).
- Tanpa akun/server/sync/backup cloud. `allowBackup=false` karena data finansial pribadi.

## Fitur 1.1.0
- **Budget per kategori per bulan:** ATUR BUDGET -> pilih kategori -> masukkan limit;
  tampilkan penggunaan bulan ini, persentase, dan peringatan "melebihi". Budget disimpan
  per bulan (`budgets` di Room) dan hilang/rubah per kategori bila diubah ke 0.
- **Cari & filter transaksi:** kolom pencarian mencocokkan catatan, kategori, jumlah, dan
  tanggal; filter Semua/Pengeluaran/Pemasukan. Keduanya dipakai bersamaan.
- **Kategori custom:** tombol "Tambah" pada halaman transaksi menambah kategori pemasukan/
  pengeluaran; kategori tersimpan di SharedPreferences dan muncul di transaksi serta budget.
- **OCR lebih praktis:** bila OCR menemukan beberapa angka, dialog "Pilih jumlah dari OCR"
  menampilkan kandidat; catatan OCR yang seperti kode/barcode (mis. 516160626EXPOS29) tidak
  dipakai sebagai catatan.
- **Kunci aplikasi:** PIN 4-6 digit (PBKDF2, salt acak) di `LockActivity`; aplikasi terkunci
  otomatis saat ke background (dan saat dibuka ulang). Layar kunci memakai FLAG_SECURE.
  Setup PIN saat pertama kali; tanpa PIN, aplikasi meminta setup.

## Fitur 1.2.0
- **Backup/restore ZIP:** transaksi + foto + kategori disimpan dalam satu ZIP lewat SAF.
  Restore meminta konfirmasi lalu mengganti semua data; foto disalin ulang ke
  `filesDir/receipts`. Uji: backup 3 transaksi + 1 foto, tambah transaksi uji, restore -
  saldo dan data kembali seperti backup.
- **Jadwal transaksi berulang:** jadwal bulanan (tanggal 1-31, tipe, kategori, catatan).
  Bisa tambah/ubah/hapus di halaman Jadwal; transaksi dibuat otomatis saat jadwal jatuh
  tempo atau tombol "Buat Jadwal Bulan Ini". Uji: jadwal gaji Rp 500.000 hari 31
  menghasilkan transaksi dan menaikkan saldo.
- **Laporan:** pilih bulan, lihat pemasukan/pengeluaran/saldo, rincian pengeluaran per
  kategori dengan persen dan bar, plus tren enam bulan. Uji: 2026-12 menampilkan
  Rp 500.000 / Rp 223.000 / saldo Rp 277.000 dan kategori Belanja 100%.
- **Kunci lebih fleksibel:** PIN tetap 4-6 digit; tombol sidikji/face ditambahkan di layar
  kunci. Auto-lock diatur di Setelan: segera, 30 detik, 1 menit, 5 menit. Uji: background
  30 detik -> layar kunci; setelah unlock -> background lagi -> tetap terkunci.
- **Import CSV:** parser mendukung header, tanggal `YYYY-MM-DD`/`DD/MM/YYYY`/`DD-MM-YYYY`,
  jumlah `Rp`/titik/koma, catatan ber-koma yang diparse dengan kutip, dan baris invalid
  di-skip. Import menambah kategori dan menolak duplikat berdasarkan tanggal/tipe/jumlah/
  kategori/catatan; foto tidak diimpor. Parser 4 unit test lolos; UI impor belum sempat
  dijalankan di emulator karena DocumentsUI menampilkan baris file sebagai nonaktif.

## Rilis
- v1.2.2: https://github.com/wiz150/finance/releases/tag/v1.2.2 (31 Des 2026). Default
  kunci otomatis diubah dari 0 detik ke 5 menit; picker SAF backup/restore/import tidak
  lagi langsung mengunci. Uji: backup 1 transaksi, tambah +Rp 50.000, restore -> kembali
  1 transaksi -Rp 12.500. 17 unit lolos; build/lint lolos.
- v1.2.1: https://github.com/wiz150/finance/releases/tag/v1.2.1 (31 Des 2026). Hotfix
  crash upgrade 1.0.0/1.1.0: migration `budgets` dibuat tanpa indeks unique yang diharapkan
  Room; kini dibuat dengan `index_budgets_month_category`. Update di atas app yang ada,
  jangan uninstall. 17 unit lolos; build/lint lolos.
- v1.2.0: https://github.com/wiz150/finance/releases/tag/v1.2.0 (31 Des 2026). 17 unit
  test lolos; APK per ABI: arm64-v8a, armeabi-v7a, x86_64.
- v1.1.0: https://github.com/wiz150/finance/releases/tag/v1.1.0 (3 APK per ABI; kunci app PIN,
  budget, pencarian/filter, kategori custom, kandidat OCR). Release v1.0.1 masih ada.
- Install: `adb install Finance-v1.2.2-arm64-v8a.apk` (HP modern) atau armeabi-v7a (32-bit);
  x86_64 untuk emulator. `dist/` lokal berisi salinan (di-gitignore).

## Bangun
Prasyarat: JDK 17, Android SDK 34 (platform + build-tools 34.0.0), Gradle 8.x.
Di mesin ini sudah ada di `/home/dana/android-tools`.

```bash
cd /home/dana/Desktop/Finance
export ANDROID_HOME=/home/dana/android-tools/sdk
export JAVA_HOME=/home/dana/android-tools/jdk
export PATH=/home/dana/android-tools/gradle/gradle-8.7/bin:$PATH
./gradlew assembleDebug
# APK debug: app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease
# APK release per ABI (ML Kit native lib per arsitektur):
#   app/build/outputs/apk/release/app-arm64-v8a-release.apk   (~12 MB)
#   app/build/outputs/apk/release/app-armeabi-v7a-release.apk (~8 MB)
#   app/build/outputs/apk/release/app-x86_64-release.apk      (~13 MB, emulator)
# Salinan untuk dipasang ada di dist/ (di-gitignore).
```

Kalau `gradlew` belum ada, generate dulu: `gradle wrapper --gradle-version 8.7`.

## Uji
```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```
`OcrParserTest` menguji logika parsing (uang/tanggal/tipe). `OcrPipelineTest` membuat gambar
teks sintetis, memproses dengan ML Kit, dan memastikan hasilnya masuk ke parser. Uji Espresso
menambah transaksi manual dan mengecek saldo.

Hasil terakhir: 7 unit test lolos (`OcrParserTest`); 2 instrumented test lolos di emulator
(OCR pipeline + manual add/saldo). Uji manual 1.1.0 di emulator release x86_64:
- PIN setup/lock: buka aplikasi -> SETEL PIN 1234; background -> kembali -> layar kunci;
  masukkan PIN -> berakhir.
- Manual: belanja Rp 20.000 -> "Saldo Rp -20.000".
- Budget: Belanja Rp 50.000; setelah belanja Rp 20.000 tampil "Rp 20.000 dari Rp 50.000
  (40%)"; setelah OCR Rp 203.000 tampil "Rp 223.000 dari Rp 50.000 (melebihi Rp 173.000)".
- Pencarian "uji" memfilter ke transaksi uji; filter Pengeluaran/Pemasukan bekerja.
- Kategori custom "Kue" muncul di transaksi dan budget (debug).
- Foto struk asli di release: OCR -> dialog kandidat -> pilih Rp 203.000 -> simpan; riwayat
  menampilkan BCA / Pengeluaran / Belanja / 30 Des 2026 / -Rp 203.000; budget ikut update.
Catatan OCR bisa tetap menghasilkan kode/noise; periksa/betul sebelum simpan.

Hasil 1.2.0 (31 Des 2026): 17 unit test lolos (`OcrParserTest` 7, `CsvImportTest` 4,
`RecurringGeneratorTest` 4, `ReportCalculatorTest` 2). Manual di emulator release x86_64:
jadwal gaji Rp 500.000 hari 31 -> transaksi masuk, saldo Rp 277.000; laporan 2026-12
menampilkan Rp 500.000 / Rp 223.000 / saldo Rp 277.000 dan Belanja 100%; backup 3 transaksi
+ 1 foto, restore setelah menambah transaksi uji -> saldo kembali Rp 277.000; auto-lock
30 detik -> layar kunci, lalu unlock -> background lagi -> terkunci. Export CSV berhasil
disimpan. Belum dijalankan: UI import CSV (DocumentsUI menonaktifkan baris file di emulator)
dan biometric runtime (emulator tanpa sidikji/face).

## Status
- Build debug/release 1.2.0 lolos; lint vital release lolos; 17 unit lolos; 2 instrumented
  test lama lolos. APK release per ABI: arm64 12.747.742 B, armeabi-v7a 8.963.784 B,
  x86_64 13.739.723 B. Universal dibuang.
- Data: Room `finance.db` (transaksi, budgets, jadwal); migrasi 2→3 membuat tabel
  `recurring`; foto di `filesDir/receipts`. Backup/restore ZIP memuat transaksi, foto,
  dan kategori.
- Kunci app: PIN di SharedPreferences (PBKDF2), auto-lock 0/30 detik/1/5 menit; biometric
  ditambahkan bila perangkat mendukung, tapi belum diuji runtime. `FLAG_SECURE` di layar
  kunci. Setup PIN pertama kali; tanpa ganti PIN (lupa PIN -> uninstall/clear data,
  data hilang).
- Uji jadwal/laporan/backup-restore/auto-lock 30 detik lolos di emulator release x86_64.
  Export CSV berhasil disimpan. Belum diuji: UI import CSV dan biometric runtime.
- Keystore release ada di `keystore/` (di-gitignore); simpan/backup.

## Catatan OCR
- OCR bisa salah. Layar review menampilkan jumlah/tanggal/tipe/kategori/catatan; periksa sebelum Simpan.
- Slip gaji: cek apakah yang dipilih gaji bersih/net (bukan gaji bruto/pajak). Struk: cek total
  (bukan subtotal/pajak). Aplikasi tidak menebak terlalu agresif; kalau ragu, user memilih.
- OCR butuh ML Kit; model on-device. Jaringan tidak dipakai untuk OCR.
- Foto tidak diunggah. Data/foto tetap di HP.

## Build key / rilis
Release dibuild dengan keystore di `keystore/finance.jks` (di-.gitignore). File
`keystore/store.properties` berisi password build (di-.gitignore, 0600). Simpan keduanya di
aman; kalau hilang, update aplikasi tidak bisa memakai signature lama. Untuk kali pertama,
keystore dibuat otomatis oleh skrip berikut (jika belum ada):
```bash
mkdir -p keystore
STORE_PASS="$(openssl rand -base64 24)"
KEY_PASS="$STORE_PASS"
keytool -genkeypair -keystore keystore/finance.jks -alias finance   -keyalg RSA -keysize 2048 -validity 10000   -storepass "$STORE_PASS" -keypass "$KEY_PASS"   -dname "CN=Finance Personal, O=Personal, C=ID"
cat > keystore/store.properties <<EOF
storeFile=keystore/finance.jks
storePassword=$STORE_PASS
keyAlias=finance
keyPassword=$KEY_PASS
EOF
chmod 600 keystore/store.properties keystore/finance.jks
```
Jangan commit `keystore/` atau `store.properties`.

## Struktur
- `app/src/main/java/id/prtflio/finance/` — Activity, Room, OCR, UI.
- `app/src/test/.../OcrParserTest.kt` — parser unit.
- `app/src/androidTest/.../OcrPipelineTest.kt` — ML Kit + parser di perangkat/emulator.
- `app/src/androidTest/.../MainFlowTest.kt` — manual add + saldo (Espresso).
