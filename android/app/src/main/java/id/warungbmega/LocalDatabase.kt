package id.warungbmega
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import org.json.JSONArray
@Entity(tableName="menu")
data class Menu(
 @PrimaryKey val id: String,
 val name: String,
 val priceRupiah: Long?,
 val active: Boolean = false,
 val stock: Int? = null,
 val photoJpeg: String? = null,
 val category: String? = null
)
@Entity(tableName="outbox")
data class Outbox(@PrimaryKey val id:String,val payload:String,val createdAt:Long)
@Entity(tableName="sales")
data class Sale(@PrimaryKey val id:String,val createdAt:Long,val total:Long,val method:String,val received:Long,val changeDue:Long,val itemsJson:String, val kitchenStatus:String?=null)
@Dao interface MenuDao {
 @Query("SELECT * FROM menu ORDER BY name") fun observe():Flow<List<Menu>>
 @Query("SELECT * FROM menu ORDER BY name") suspend fun all(): List<Menu>
 @Query("SELECT * FROM menu WHERE id=:id") suspend fun get(id:String):Menu?
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun save(menu:Menu)
 @Query("UPDATE menu SET stock = stock - :quantity WHERE id = :id AND stock >= :quantity")
 suspend fun deductStock(id: String, quantity: Int): Int
 @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun seed(menu:Menu)
}
@Dao interface OutboxDao {
 @Query("SELECT * FROM outbox ORDER BY createdAt") suspend fun pending():List<Outbox>
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun enqueue(event:Outbox)
}
@Dao interface SaleDao {
 @Query("SELECT * FROM sales ORDER BY createdAt DESC") fun observe():Flow<List<Sale>>
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun insert(sale:Sale)
 @Query("UPDATE sales SET kitchenStatus = :next WHERE id = :id AND kitchenStatus = :expected")
 suspend fun advanceKitchen(id: String, expected: String, next: String): Int
}
@Database(entities=[Menu::class,Outbox::class,Sale::class],version=5,exportSchema=false)
abstract class LocalDatabase:RoomDatabase() {
 abstract fun menu():MenuDao
 abstract fun outbox():OutboxDao
 abstract fun sales():SaleDao
 companion object {
 val MIGRATION_4_5 = object : Migration(4, 5) {
  override fun migrate(db: SupportSQLiteDatabase) {
   db.execSQL("ALTER TABLE menu ADD COLUMN category TEXT")
  }
 }
 val MIGRATION_3_4 = object : Migration(3, 4) {
  override fun migrate(db: SupportSQLiteDatabase) {
   db.execSQL("ALTER TABLE menu ADD COLUMN photoJpeg TEXT")
  }
 }
 val MIGRATION_2_3 = object : Migration(2, 3) {
  override fun migrate(db: SupportSQLiteDatabase) {
   db.execSQL("ALTER TABLE menu ADD COLUMN stock INTEGER")
   db.execSQL("ALTER TABLE sales ADD COLUMN kitchenStatus TEXT")
  }
 }
 val MIGRATION_1_2=object:Migration(1,2){override fun migrate(db:SupportSQLiteDatabase){
 db.execSQL("CREATE TABLE IF NOT EXISTS sales (id TEXT NOT NULL PRIMARY KEY, createdAt INTEGER NOT NULL, total INTEGER NOT NULL, method TEXT NOT NULL, received INTEGER NOT NULL, changeDue INTEGER NOT NULL, itemsJson TEXT NOT NULL)")
 }}
 }
}
suspend fun LocalDatabase.saveMenu(previous: Menu?, updated: Menu) = withTransaction {
 val current = menu().get(updated.id)
 require(current == previous) { "Menu atau stok berubah. Buka kembali editor." }
 menu().save(updated)
}
suspend fun LocalDatabase.checkout(id:String,cart:Map<String,Int>,expected:Map<String,Long>,method:String,received:Long):Sale = withTransaction {
 require(cart.isNotEmpty())
 val lines=cart.map { (key,qty) ->
 val m=requireNotNull(menu().get(key))
 val price=requireNotNull(m.priceRupiah)
 require(m.active && expected[key]==price) {"Menu atau harga berubah"}
 Line(key,m.name,price,qty)
 }
 val payment=calculate(lines,method,received)
 for (line in lines) {
  val menu = requireNotNull(menu().get(line.id))
  if (menu.stock != null) {
   require(menu().deductStock(line.id, line.qty) == 1) { "Stok tidak cukup untuk ${line.name}" }
  }
 }
 val json=JSONArray()
 lines.forEach { json.put(JSONObject().put("menuId",it.id).put("name",it.name).put("price",it.price).put("qty",it.qty)) }
 val sale=Sale(id,System.currentTimeMillis(),payment.total,method,payment.received,payment.change,json.toString(),"WAITING")
 sales().insert(sale)
 outbox().enqueue(Outbox(id,JSONObject().put("type","sale").put("id",id).put("createdAt",sale.createdAt).put("total",sale.total).put("method",method).put("received",sale.received).put("change",sale.changeDue).put("items",json).toString(),sale.createdAt))
 sale
}
