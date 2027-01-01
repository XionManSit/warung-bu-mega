package id.warungbmega
import androidx.room.*
@Entity(tableName="menu")
data class Menu(@PrimaryKey val id:String,val name:String,val priceRupiah:Long?,val active:Boolean=false)
@Entity(tableName="outbox")
data class Outbox(@PrimaryKey val id:String,val payload:String,val createdAt:Long)
@Dao interface MenuDao {
 @Query("SELECT * FROM menu ORDER BY name") suspend fun list():List<Menu>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun save(menu:Menu)
}
@Dao interface OutboxDao {
 @Query("SELECT * FROM outbox ORDER BY createdAt") suspend fun pending():List<Outbox>
 @Insert(onConflict=OnConflictStrategy.ABORT) suspend fun enqueue(event:Outbox)
}
@Database(entities=[Menu::class,Outbox::class],version=1,exportSchema=false)
abstract class LocalDatabase:RoomDatabase() { abstract fun menu():MenuDao; abstract fun outbox():OutboxDao }
