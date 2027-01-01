# Warung Bu Mega

Kasir Android offline dan katalog PWA untuk Warung Bu Mega.

- Android memerlukan JDK 17 dan SDK 35. Kandidat debug diuji lewat workflow Android beta. Lihat STATUS.md untuk bukti build dan pengujian.
- PWA dapat dipreview dari direktori `web/` dengan server HTTP lokal. Menu aktif dan harga berasal dari `web/menu.json`. Harga yang belum disetujui tetap kosong.
- Draf pesanan dibuka di WhatsApp atas tindakan pelanggan. Status pembayaran QRIS atau transfer dikonfirmasi kasir secara manual.
- Migrasi backend masih berupa persiapan. Lihat `docs/F05-SYNC-CONTRACT.md`.

Uji lokal PWA dengan `node --test tests/web-order.test.cjs` dan fixture migrasi stok dengan `python3 -m unittest discover -s tests -p test_stock_migration.py -v`.
