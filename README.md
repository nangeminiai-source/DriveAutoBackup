# DriveAutoBackup 1.1.3

Aplikasi Android untuk mencadangkan folder pilihan ke Google Drive. Arah backup dari HP ke Drive. Jika file dihapus dari HP, aplikasi tidak menghapus salinannya di Drive. Aplikasi tidak melakukan sinkronisasi dua arah.

## Pemakaian

1. Masuk dengan akun Google dan beri akses drive.file. Pilih sumber di Folders. Untuk menghindari salinan ganda, pilih induk atau anaknya saja.
2. Bawaan mencakup gambar, video, dan dokumen. Aktifkan Audio untuk MP3 dan Lainnya untuk format seperti OPUS atau ZIP. File dan subfolder bertitik di awal nama dilewati. Ukuran filter dalam MB desimal dan kedua batas inklusif.
3. Backup Sekarang memakai aturan koneksi dan charger yang sama dengan jadwal otomatis. Jadwal bawaan enam jam. Android menentukan waktu eksekusi aktual. Tidak ada jaminan jadwal tepat saat HP dibatasi atau aplikasi dipaksa berhenti.
4. Jeda menangguhkan backup termasuk jadwal berikutnya. Lanjutkan menjalankan pemindaian kembali. Hentikan sesi ini mengakhiri proses yang berjalan dan mengizinkan jadwal otomatis berikutnya. Bagian yang sudah dikirim mungkin selesai sebelum pembatalan berlaku. Checkpoint yang valid dapat dilanjutkan.
5. Riwayat menampilkan hingga 50 aktivitas per halaman. Filter berlaku sebelum pembagian halaman. Batas penyimpanan aktivitas 90 hari dan maksimal 2.000 baris, dipangkas setiap penambahan aktivitas. Satu bukti per file dan sesi aktif disimpan terpisah. Statistik terverifikasi menunjukkan keadaan terakhir yang diperiksa, bukan inventaris real-time Drive.
6. Gunakan ikon unduh pada entri terverifikasi terkini untuk menyimpan salinan melalui pemilih dokumen. Tunggu pemeriksaan ulang isi salinan yang sudah disimpan. Lokasi tujuan harus dapat dibaca kembali. Jika proses gagal, periksa dan bersihkan salinan tujuan yang belum lengkap. Untuk berkas yang sudah keluar dari riwayat, gunakan Google Drive langsung.
7. Jika izin dicabut, pilih ulang folder yang sama. Jika nama bentrok dan versi lama tidak dapat dipastikan, bandingkan isi lalu ubah nama lokal untuk menyimpan kedua versi. Jangan menghapus salinan satu-satunya. Retry memeriksa kembali sumber atau file yang gagal tanpa menjalankan hapus otomatis.
8. Logout menghapus konfigurasi backup, cache, sesi, riwayat dan bukti lokal. File sumber dan salinan Drive tetap ada.

## Keamanan data

- Folder utama dikenali lewat ID dan penanda aplikasi. Folder sumber memiliki tag stabil dari URI. Jika ada beberapa tujuan ambigu, aplikasi menahan operasi. Kondisi dua perangkat berbeda yang membuat folder untuk pertama kali secara bersamaan masih perlu diuji.
- Jika suatu file sempat terdeteksi hilang dalam pemindaian lengkap, dihapus otomatis, atau sumber dihapus dan ditambahkan ulang, isi yang berbeda dengan nama sama memicu konflik. File kosong juga tidak boleh menimpa salinan berisi data. Penggantian di jalur sama di antara dua pemindaian bisa terlihat seperti pengeditan biasa. Simpan cadangan kedua bila perlu mempertahankan versi lama.
- ID Drive dicadangkan sebelum pembuatan. Upload dan update menggunakan sesi yang terikat ke akun, sumber, tujuan dan versi isi. PUT bertahap 2 MiB mengikuti Range server. Blok diverifikasi sebelum dikirim. Setelah transfer, metadata ID tujuan, ukuran, SHA-256 dan MD5 harus cocok.
- Hapus otomatis nonaktif secara default dan direset saat migrasi dari versi 1.0. Aktivitas lama yang belum terverifikasi tidak menjadi izin hapus. Aturan khusus folder memiliki waktu aktivasi dan persetujuan tersendiri. Gunakan tombol di Settings untuk mematikan penghapusan di semua folder. Hanya penyimpanan lokal dari provider Android yang didukung untuk penghapusan.
- Penghapusan lokal hanya dipertimbangkan dalam pemindaian berikutnya. Simpan cadangan kedua untuk data penting. Perubahan pada perangkat dan Drive tidak dapat dikunci secara atomik.
- Pemeriksaan byte menambah I/O dan pemakaian baterai. Untuk pustaka besar, pilih interval lebih panjang, Wi-Fi dan pengisian daya. Pada API 29 ke atas, kondisi termal SEVERE atau lebih tinggi menunda pekerjaan. Tidak ada jaminan suhu tertentu.

## Build dan pengujian

Gunakan JDK 17, SDK Android 36, dan Gradle Wrapper repositori ini. Minimum API 21. Login dan penggunaan Drive memerlukan layanan Google yang berfungsi serta konfigurasi OAuth untuk paket com.nan.driveautobackup dan sertifikat penandatanganan yang sesuai.

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug assembleRelease bundleRelease
.\gradlew.bat connectedDebugAndroidTest
```

Workflow menguji keputusan backup, transport dengan MockWebServer, peluncuran aplikasi dan migrasi Room. APK debug hanya untuk pengujian. Kunci debug dalam repositori bersifat publik dan tidak boleh dipakai sebagai kunci produksi. AAB release dari CI belum ditandatangani dan tidak dipublikasikan otomatis.

## Pemeriksaan sebelum distribusi

- Gunakan akun uji dan salinan data yang boleh dibuang. Daftarkan SHA-1 sertifikat debug dan sertifikat Play App Signing untuk varian yang diuji. Verifikasi login ulang, pembatalan akses, izin folder hanya baca dan penolakan notifikasi.
- Kirim foto, file kosong, video besar dan ribuan file. Jalankan ulang, ubah isi, pindahkan root, tambahkan folder senama, dan cocokkan ID, ukuran serta hash unduhan. Uji juga kuota habis, 403, 429, putus di tengah blok, restart aplikasi, reboot dan pembatasan baterai.
- Uji Hapus Otomatis hanya dengan data tiruan setelah berhasil memulihkan salinan ke lokasi terpisah. Periksa setelan global dan khusus, umur 1–365 hari, pencabutan izin dan perubahan file setelah verifikasi.
- Ukur suhu, konsumsi daya, penggunaan jaringan seluler, dan memori pada perangkat fisik. Jalankan pemeriksaan rilis dengan akun dan sertifikat produksi sebelum distribusi.
