# Bridge Notif

Aplikasi Android (**Kotlin + Jetpack Compose + Material 3**) untuk meneruskan notifikasi secara *real-time* dari **HP A** ke **HP B** menggunakan layanan [ntfy](https://ntfy.sh) (mendukung server publik `https://ntfy.sh` maupun server *self-hosted* HTTPS dengan Bearer token opsional).

---

## Fitur Utama

- **Seleksi Whitelist Aplikasi**: Bawaan aman hanya mencakup aplikasi pesan dan email populer (`WhatsApp`, `WhatsApp Business`, `Instagram`, `Telegram`, `Gmail`). Aplikasi SMS, OTP, dan *m-banking* tidak dicentang secara bawaan.
- **Anti-Duplikasi Cerdas**: Mengabaikan notifikasi permanen (*ongoing*), ringkasan grup (`FLAG_GROUP_SUMMARY`), serta notifikasi kembar dalam jendela waktu 2,5 detik.
- **Keamanan Koneksi**: Mewajibkan HTTPS (`usesCleartextTraffic="false"`), mendukung *Bearer Access Token* opsional, dan tidak menyimpan kredensial apa pun di dalam kode sumber.
- **Ringan & Mudah Dipakai**: Antarmuka Bahasa Indonesia dengan pemantauan status izin Akses Notifikasi & Optimasi Baterai secara otomatis saat kembali dari Pengaturan Android.

---

## Cara Build APK di GitHub Actions

Proyek ini **tidak memerlukan Android Studio lokal** maupun file biner `gradle-wrapper.jar`.

1. *Push* atau buat *Pull Request* ke branch `main` / `master` (atau jalankan manual lewat tab **Actions** → **Build Android Debug APK** → **Run workflow**).
2. Tunggu proses *workflow* selesai di GitHub Actions (`ubuntu-latest`, JDK 17, Gradle 8.7).
3. Buka hasil *run* tersebut, lalu unduh artefak bernama **`BridgeNotif-debug-apk`** yang berisi file `app-debug.apk`.
4. Ekstrak file ZIP dan pasang `app-debug.apk` di **HP A**.

---

## Cara Konfigurasi

### 1. Di HP B (Penerima Notifikasi)

1. Pasang aplikasi **ntfy** dari Google Play Store atau F-Droid.
2. Buka **ntfy** → tekan tombol **+** (*Subscribe to topic*).
3. Masukkan nama **Topic** yang panjang, unik, dan sulit ditebak (contoh format: `jembatan-<kata-acak>-<angka>`).
   - Jika memakai server *self-hosted*, aktifkan **Use another server**, isi URL HTTPS server Anda, lalu tambahkan kredensial/token jika diperlukan.
4. Pastikan izin notifikasi untuk aplikasi **ntfy** aktif di HP B.

### 2. Di HP A (Pengirim Notifikasi)

1. Pasang dan buka **Bridge Notif**.
2. Pada kartu **Izin Sistem**:
   - Tekan **Izinkan** pada **Akses Notifikasi**, lalu aktifkan izin untuk **Bridge Notif**.
   - Tekan **Atur** pada **Optimasi Baterai**, lalu pilih **Tidak dibatasi** (*Unrestricted*) agar sistem tidak menghentikan layanan di latar belakang.
3. Pada kartu **Koneksi ntfy**:
   - **Server URL**: Biarkan `https://ntfy.sh` atau ubah ke URL HTTPS server *self-hosted* Anda.
   - **Nama Topic**: Isi dengan nama topic yang **sama persis** seperti di HP B.
   - **Access Token (opsional)**: Isi jika server ntfy Anda memerlukan autentikasi *Bearer token*.
   - Tekan **Simpan**, lalu tekan **Kirim Tes** untuk memastikan notifikasi uji coba muncul di HP B.
4. Pada bagian **Whitelist Aplikasi**, centang aplikasi yang ingin diteruskan notifikasinya.
5. Aktifkan sakelar utama pada **Kartu Status Utama**.

---

## Catatan Keamanan

- Jangan gunakan nama topic yang mudah ditebak pada server publik `https://ntfy.sh`, karena siapa pun yang mengetahui nama topic dapat membaca pesan yang dikirim ke sana.
- Biarkan aplikasi **SMS**, **autentikator/OTP**, dan **m-banking** tidak dicentang demi melindungi kode keamanan dan informasi sensitif Anda.
- Tidak ada token rahasia atau nama topic pribadi yang di-*hardcode* di dalam repositori ini.

---

## Teknologi

- Kotlin `1.9.24`
- Jetpack Compose (Material 3), Compose BOM `2024.06.00`, Compose Compiler `1.5.14`
- Android Gradle Plugin `8.5.2`, Gradle `8.7` (CI)
- `compileSdk 34`, `minSdk 26`, `targetSdk 34`, JVM target `17`