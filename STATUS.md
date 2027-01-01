# Warung Bu Mega — status kandidat

- F01 fondasi Android, web, dan draf SQL tersedia. Migrasi Supabase belum diterapkan.
- F02 baseline f86a1fb, build debug dan tes unit lulus pada [run 53081100579](https://github.com/XionManSit/warung-bu-mega/actions/runs/53081100579). Hasil lama dipakai sebagai baseline.
- F03 Android bc11fac, build debug dan tes unit lulus pada [run 53082181049](https://github.com/XionManSit/warung-bu-mega/actions/runs/53082181049). Dua fixture SQLite baru lulus. Room runtime dan HP fisik belum diuji.
- F04 katalog PWA, cache offline, dan draf WhatsApp tersedia. Tes logika pesanan dan Chromium mobile offline/reconnect lulus dengan data sintetis. Harga dan logo resmi belum tersedia. Order backend masih tertunda.
- F05 Auth, RLS operasional, dan sinkronisasi live belum diimplementasikan. Kontrak integrasi ada di docs/F05-SYNC-CONTRACT.md. Supabase masih usulan dan belum diprovisikan.
- F06 backup source dengan SHA-256 dan APK debug kandidat tersedia. Uji upgrade dan perangkat nyata masih terbuka. Tidak ada merge, deploy, atau rilis.
