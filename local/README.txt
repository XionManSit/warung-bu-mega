WARUNG BU MEGA | PAKET LOKAL

1. Ekstrak seluruh ZIP pada komputer yang memiliki Node.js 22 atau lebih baru.
2. Untuk melihat menu dari HP, buka Menu > Ekspor katalog website di APK.
   Salin hasil ekspor ke komputer dengan nama menu.json di folder utama hasil ekstrak.
   Jalankan perintah ini dari folder utama
   node tools/import-menu.cjs menu.json
   Tanpa ekspor, halaman menampilkan daftar awal tanpa harga.
3. Windows: buka local/MULAI.bat. Linux atau macOS: jalankan sh local/mulai.sh
4. Buka http://127.0.0.1:3100 pada komputer yang sama. Klik Perbarui menu setelah impor berikutnya.
5. Hentikan server dengan Ctrl+C.

Peluncur ini hanya untuk pratinjau pada komputer sendiri. Aplikasi kasir tetap
menyimpan data di HP. Sinkronisasi langsung antarperangkat perlu alamat HTTPS
dan kode pemilik. Lihat docs/EDITOR-MENU.md saat server tersedia.
