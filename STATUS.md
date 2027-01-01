# Warung Bu Mega — status kandidat

- F01 fondasi Android, web, dan draf SQL tersedia. Migrasi Supabase belum diterapkan.
- F02 baseline f86a1fb, build debug dan tes unit lulus pada [run 53081100579](https://github.com/XionManSit/warung-bu-mega/actions/runs/53081100579). Hasil lama dipakai sebagai baseline.
- F03 Android bc11fac, build debug dan tes unit lulus pada [run 53082181049](https://github.com/XionManSit/warung-bu-mega/actions/runs/53082181049). Dua fixture SQLite baru lulus. Room runtime dan HP fisik belum diuji.
- F04 katalog PWA, cache offline, dan draf WhatsApp tersedia. Tes logika pesanan dan Chromium mobile offline/reconnect lulus dengan data sintetis. Harga dan logo resmi belum tersedia. Order backend masih tertunda.
- F05 Auth, RLS operasional, dan sinkronisasi live belum diimplementasikan. Kontrak integrasi ada di docs/F05-SYNC-CONTRACT.md. Supabase masih usulan dan belum diprovisikan.
- F06 backup source dengan SHA-256 dan APK debug kandidat tersedia. Uji upgrade dan perangkat nyata masih terbuka. Tidak ada merge, deploy, atau rilis.

## Editor menu dan foto
- Android: tambah/edit/nonaktifkan menu, pilih/ganti/hapus foto galeri, dan ekspor katalog. Perubahan skema menambah kolom foto nullable. Struk lama tetap bersumber dari snapshot.
- PWA: foto JPEG dari ekspor, termasuk saat offline setelah katalog tersimpan. Impor lokal memeriksa skema dan mempertahankan katalog lama bila berkas ditolak.
- PASS: tes foto/validasi katalog, impor ekspor, fixture SQLite untuk kolom foto, dan Chromium mobile dengan decode foto, reload offline serta reconnect. Android workflow [53083595779](https://github.com/XionManSit/warung-bu-mega/actions/runs/53083595779) lulus build APK debug dan tes unit.
- NOT RUN: galeri, pemasangan dan upgrade pada HP fisik. Sinkronisasi otomatis dan deploy belum tersedia. Alur ekspor terdokumentasi di docs/EDITOR-MENU.md.

## Katalog lokal dan kandidat sinkronisasi
Android 721d90b berhasil menjalankan unit test dan build debug pada Actions 53084317953. Foto dan batas stok tampil di kasir. Endpoint katalog lokal lulus uji akses, konflik versi, pengulangan dan restart. Uji Chromium sintetis lulus untuk harga berubah saat offline serta pemulihan keranjang yang terdampak. ZIP lokal lulus ekstraksi dan pemeriksaan peluncur Linux untuk delapan item awal. Windows dan HP fisik belum diuji. Server HTTPS belum dipasang sesuai pilihan pemilik. Pakai ekspor lokal selama belum ada server. Lihat local/README.txt.

## Firebase opsional
Build APK dan unit test lulus pada run 53085565435, commit 886a936 setelah koreksi pembacaan konfigurasi. Dua tes format katalog dan uji Chromium untuk respons simulasi dan cache offline lulus. Login pemilik, aturan akses dan pengiriman aktual belum diuji pada HP. Konfigurasi Firebase diimpor di HP, lihat docs/FIREBASE.md. Tidak ada perubahan pada database live.
