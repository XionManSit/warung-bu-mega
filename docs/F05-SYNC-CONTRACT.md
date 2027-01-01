# F05 — Kontrak integrasi dan keputusan yang masih dibutuhkan

Kasir menyimpan penjualan, perubahan stok lokal dan outbox dalam satu transaksi. PWA saat ini membuat draf WhatsApp dan tidak membuat order backend. Harga publik di `web/menu.json` tetap kosong hingga pemilik menetapkannya. Nomor WhatsApp berasal dari MASTER-PROMPT.md.

## Kontrak yang perlu diterapkan dan dibuktikan sebelum aktivasi

- Pemilik mengelola menu dan penugasan peran. Kasir membuat penjualan dan melihat data operasional yang diizinkan. Dapur hanya melihat item serta status order yang relevan. Pelanggan hanya dapat membaca katalog aktif dan melihat order miliknya setelah identitas diverifikasi.
- Endpoint sinkronisasi menerima UUID outbox, perangkat terdaftar dan payload dengan skema yang tervalidasi. Replay UUID dengan payload yang sama mengembalikan receipt yang sama. UUID yang sama dengan payload berbeda ditolak. Event yang belum dikonfirmasi tetap ada di outbox.
- Tetapkan pemetaan ID menu lokal ke ID katalog sebelum menerima transaksi dari lebih dari satu perangkat. Harga historis berasal dari snapshot transaksi. Konflik stok harus ditinjau dan direkonsiliasi tanpa menghapus transaksi offline atau mengubah snapshot penjualan.
- Sinkronisasi setelah reconnect memakai backoff berbatas untuk gangguan sementara. Kesalahan otorisasi atau konflik bisnis memerlukan pemeriksaan operator.
- Uji matriks peran, isolasi data pelanggan, rollback transaksi, replay, konflik stok dan sinkronisasi kembali pada lingkungan uji terisolasi sebelum memakai data warung.

## Prasyarat lingkungan

Supabase masih berstatus usulan. Tentukan lingkungan uji terpisah, skema identitas dan kepemilikan order sebelum memasang Auth atau memberi akses tulis. Migrasi foundation tetap default-deny untuk penulisan dari klien. Kontrak ini belum menjadi implementasi F05.
