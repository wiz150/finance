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

## Rilis
- v1.1.0: https://github.com/wiz150/finance/releases/tag/v1.1.0 (3 APK per ABI; kunci app PIN,
  budget, pencarian/filter, kategori custom, kandidat OCR). Release v1.0.1 masih ada.
- Install: `adb install Finance-v1.1.0-arm64-v8a.apk` (HP modern) atau armeabi-v7a (32-bit);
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

## Status
- Build debug/release 1.1.0 lolos; lint vital release lolos; 7 unit + 2 instrumented lolos.
- Data: Room `finance.db` (transaksi + budgets per bulan); foto di `filesDir/receipts`.
- Kunci app: PIN di SharedPreferences (PBKDF2), terkunci saat background; `FLAG_SECURE` di
  layar kunci. Setup PIN di pertama kali; tidak ada ganti PIN (kalau lupa, uninstall/clear
  data akan menghapus transaksi/foto).
- Uji foto galeri/struk: `ImageStore` copy URI -> temp -> resize; release 1.1.0 lolos untuk
  struk 203.000 dan kandidat OCR. Kategori custom diuji debug.
- Export CSV belum diuji lewat SAF manual (kode sederhana, belum dijalankan).
- Kamera fisik/hardware emulator belum diuji end-to-end; galeri/struk tervalidasi.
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
