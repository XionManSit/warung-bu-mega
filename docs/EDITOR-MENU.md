# Editor menu dan foto

Di APK buka **Menu**, lalu tekan **Tambah menu** atau **Edit** pada menu yang ingin diubah. Pilih **Pilih foto** atau **Ganti foto** untuk membuka pemilih gambar Android. Tekan **Simpan**. Menu lama yang dihentikan bisa dinonaktifkan. Transaksi lama tetap memakai nama dan harga saat transaksi.

Untuk katalog pelanggan, pilih **Ekspor katalog website** di tab Menu. Android menghasilkan menu.json berisi menu aktif, harga, ketersediaan dan foto JPEG yang diperkecil. Jumlah stok, transaksi dan data akun tidak ikut diekspor. Menu dengan stok nol bisa terlihat sebagai tidak bisa dipesan. Di checkout repositori, jalankan `node tools/import-menu.cjs /lokasi/menu.json` untuk memperbarui katalog lokal yang dilihat PWA. Pemeriksaan format dilakukan sebelum berkas lama diganti.

Ini adalah alur publikasi berbasis ekspor. PWA terbitan perlu memakai file hasil ekspor setelah persetujuan deploy. Pembaruan langsung dari APK membutuhkan backend, autentikasi pemilik dan izin publikasi.
