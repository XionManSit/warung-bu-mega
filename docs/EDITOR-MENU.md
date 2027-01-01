# Editor menu dan foto

Di APK buka **Menu**, lalu tekan **Tambah menu** atau **Edit** pada menu yang ingin diubah. Pilih **Pilih foto** atau **Ganti foto** untuk membuka pemilih gambar Android. Tekan **Simpan**. Menu lama yang dihentikan bisa dinonaktifkan. Transaksi lama tetap memakai nama dan harga saat transaksi.

Untuk katalog pelanggan, pilih **Ekspor katalog website** di tab Menu. Android menghasilkan menu.json berisi menu aktif, harga, ketersediaan dan foto JPEG yang diperkecil. Jumlah stok, transaksi dan data akun tidak ikut diekspor. Menu dengan stok nol bisa terlihat sebagai tidak bisa dipesan. Di checkout repositori, jalankan `node tools/import-menu.cjs /lokasi/menu.json` untuk memperbarui katalog lokal yang dilihat PWA. Pemeriksaan format dilakukan sebelum berkas lama diganti.

Ini adalah alur publikasi berbasis ekspor. PWA terbitan perlu memakai file hasil ekspor setelah persetujuan deploy. Pembaruan langsung dari APK membutuhkan backend, autentikasi pemilik dan izin publikasi.

## Sinkronisasi langsung untuk satu HP pemilik

Server katalog lokal tersedia di `backend/catalog.cjs`. Server memakai Node.js 22 atau lebih baru dan modul bawaan. Satu proses mengelola satu direktori data persisten. Pemilik server membuat kode acak 32 byte dalam format 64 karakter heksadesimal kecil, lalu menyimpannya sebagai secret `CATALOG_OWNER_KEY`. Gunakan `CATALOG_DIR` untuk memilih folder data di luar folder web. Jalankan `node backend/catalog.cjs` di lingkungan uji. Server mendengar di 127.0.0.1 port 3100. Untuk pemakaian HP, operator perlu menyediakan domain dengan HTTPS, proxy ke port tersebut, batas unggahan 25 MB dan perlindungan akses. Jangan simpan kode di Git, log atau chat.

Di aplikasi tekan **Menu → Hubungkan website**, masukkan domain tepercaya milik warung dan kode pemilik. Tekan **Hubungkan dan kirim**. Saat sesi aktif, perubahan menu dan ketersediaan dikirim secara otomatis. Jika gagal, gunakan **Kirim ulang** setelah jaringan pulih. Tombol **Putuskan** menghapus kode sesi dari editor. Masukkan kembali kode setelah aplikasi dimulai ulang.

Hanya katalog publik yang disinkronkan. Saat katalog server sudah berbeda dengan versi yang diketahui HP, server menolak penimpaan. Cocokkan kembali isi menu HP dengan katalog server sebelum mengirim ulang. Penjualan, akun kasir dan outbox transaksi tetap lokal. Situs pelanggan mengambil data saat dibuka, saat kembali online, saat kembali ke tab, atau saat pelanggan menekan **Perbarui menu**. Ekspor berkas tetap tersedia.
