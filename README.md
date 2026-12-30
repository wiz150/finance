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

Hasil terakhir: 6 unit test lolos; 2 instrumented test lolos di emulator (OCR pipeline +
manual add/saldo). APK release x86_64 1.0.1 dipasang; manual +50.000 dan
-10.000 -> "Saldo Rp 40.000", ringkasan Rp 50.000/Rp 10.000 dan riwayat dua baris benar.
Uji foto struk asli: OCR mengisi 203000, 30 Des 2026, Pengeluaran/Belanja; disimpan
-> "Saldo Rp -203.000". Catatan OCR bisa menghasilkan kode (mis. 516160626EXPOS29);
periksa/betul sebelum simpan.

## Status
- Build debug/release 1.0.1 lolos, lint vital release lolos.
- Data: Room `finance.db`; foto di `filesDir/receipts`.
- Uji foto galeri: diperbaiki `ImageStore` (copy URI ke file temp, decode bounds, baru simpan versi resized); release 1.0.1 lolos untuk struk 203.000.
- Export CSV belum diuji lewat SAF manual (kode sederhana, belum dijalankan).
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
