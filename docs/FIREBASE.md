# Katalog Firebase Bu Mega

Firebase bersifat opsional. Mode lokal dan ekspor berkas tetap tersedia. Konfigurasi Android diimpor lewat pemilih file HP. File konfigurasi tidak perlu dimasukkan ke GitHub.

## Persiapan sekali oleh pemilik

1. Di [Authentication proyek Bu Mega](https://console.firebase.google.com/project/bumega-230d6/authentication/providers), aktifkan Email/Password. Pada tab Users tambahkan akun pemilik, lalu salin UID pengguna tersebut.
2. Di [Realtime Database](https://console.firebase.google.com/project/bumega-230d6/database), tinjau aturan saat ini. Simpan salinannya. Untuk database baru khusus Bu Mega, periksa lalu pasang isi `backend/firebase.rules.json` pada tab Rules. Jika ada aplikasi lain yang menggunakan database yang sama, gabungkan aturan dengan hati-hati sebelum publikasi. Izin tulis umum pada parent dapat membatalkan pembatasan di child.
3. Melalui tab Data dengan hak admin Console, buat node `settings` di root dan child `ownerUid` bertipe string. Isikan UID dari langkah 1. Jangan memasukkan email, kata sandi atau token ke sana. Hanya data di `catalog` yang ditujukan untuk dibaca publik.
4. Di APK pilih Menu → Firebase Bu Mega → Impor google-services.json. Pilih file asli proyek bumega-230d6 untuk paket id.warungbmega. Masuk dengan akun pemilik. Pastikan menu dan harga sudah benar sebelum mengetuk Mulai sinkronisasi. Bila semua menu nonaktif, katalog akan kosong.
5. Saat sesi sinkronisasi aktif, aplikasi mengirim ulang katalog publik setelah menu atau stok berubah. Setelah aplikasi dimulai ulang, aktifkan lagi pengiriman. Status tombol login hanya menunjukkan autentikasi. Aturan database yang memberikan hak tulis. Jika ada konflik versi, hentikan pengiriman dan cocokkan katalog lama. Jangan menghapus data untuk melewati konflik.
6. Buka situs pelanggan dengan akhiran `/?katalog=firebase`. Untuk pratinjau lokal, jalankan peluncur di folder local lalu buka `http://127.0.0.1:3100/?katalog=firebase`. Tanpa parameter ini, katalog lokal tetap dipakai.

## Batas uji

Katalog mencakup foto, nama, harga dan ketersediaan dengan batas 100 menu dan 8 MB sebelum dikirim. Pengiriman memakai snapshot penuh dan mengonsumsi kuota jaringan. Pantau pemakaian Spark sebelum mengaktifkan pada banyak perangkat. Riwayat penjualan, nomor stok, catatan kasir dan kredensial tidak masuk ke katalog. Akun Firebase mengatur publikasi katalog saja. Uji pada HP dan verifikasi izin baca serta penolakan tulis akun lain masih diperlukan sebelum rilis.
