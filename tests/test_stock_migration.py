from pathlib import Path
import re
import sqlite3
import unittest

SOURCE = (Path(__file__).resolve().parents[1] /
          'android/app/src/main/java/id/warungbmega/LocalDatabase.kt').read_text()


class InventoryMigrationTest(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(':memory:')
        self.addCleanup(self.db.close)
        self.db.executescript("""
            CREATE TABLE menu(id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL,
                priceRupiah INTEGER, active INTEGER NOT NULL);
            CREATE TABLE sales(id TEXT NOT NULL PRIMARY KEY, createdAt INTEGER NOT NULL,
                total INTEGER NOT NULL, method TEXT NOT NULL, received INTEGER NOT NULL,
                changeDue INTEGER NOT NULL, itemsJson TEXT NOT NULL);
            INSERT INTO menu VALUES ('m', 'Kare', 15000, 1);
            INSERT INTO sales VALUES ('old', 1, 15000, 'Tunai', 15000, 0, '[]');
        """)
        for statement in re.findall(r'db\.execSQL\("(ALTER TABLE [^"]+)"\)', SOURCE):
            self.db.execute(statement)
        self.db.commit()

    def test_legacy_rows_keep_price_and_are_not_queued(self):
        self.assertEqual(self.db.execute('SELECT priceRupiah, stock FROM menu').fetchone(),
                         (15000, None))
        self.assertEqual(self.db.execute('SELECT total, kitchenStatus FROM sales').fetchone(),
                         (15000, None))

    def test_photo_migration_keeps_menu_and_sales_snapshot(self):
        self.assertIsNone(self.db.execute('SELECT photoJpeg FROM menu').fetchone()[0])
        self.db.execute("UPDATE menu SET photoJpeg = ?, name = ? WHERE id = 'm'", ('fixture', 'Kare Baru'))
        self.assertEqual(self.db.execute('SELECT photoJpeg, priceRupiah FROM menu').fetchone(),
                         ('fixture', 15000))
        self.assertEqual(self.db.execute('SELECT itemsJson FROM sales').fetchone()[0], '[]')

    def test_category_is_optional_for_existing_menu_and_preserves_other_fields(self):
        self.db.execute("UPDATE menu SET category = ?, stock = ?, photoJpeg = ? WHERE id = 'm'",
                        ('extra', 5, 'fixture'))
        self.assertEqual(self.db.execute(
            'SELECT category, name, priceRupiah, active, stock, photoJpeg FROM menu').fetchone(),
            ('extra', 'Kare', 15000, 1, 5, 'fixture'))
        self.db.execute("INSERT INTO menu(id, name, active) VALUES ('legacy', 'Teh Anget', 1)")
        self.assertIsNone(self.db.execute("SELECT category FROM menu WHERE id = 'legacy'").fetchone()[0])

    def test_deduction_guard_and_rollback(self):
        sql = re.search(r'@Query\("(UPDATE menu SET stock[^"]+)"\)', SOURCE)[1]
        with self.db:
            self.db.execute('UPDATE menu SET stock = 2')
        with self.assertRaises(ValueError):
            with self.db:
                self.assertEqual(self.db.execute(sql, {'quantity': 1, 'id': 'm'}).rowcount, 1)
                self.assertEqual(self.db.execute(sql, {'quantity': 2, 'id': 'm'}).rowcount, 0)
                raise ValueError('checkout rejected')
        self.assertEqual(self.db.execute('SELECT stock FROM menu').fetchone()[0], 2)


if __name__ == '__main__':
    unittest.main()
