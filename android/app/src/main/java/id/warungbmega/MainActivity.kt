package id.warungbmega
import android.os.Bundle
import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.room.Room
import kotlinx.coroutines.launch
import java.util.UUID
class MainActivity : ComponentActivity() {
 private val db by lazy { Room.databaseBuilder(applicationContext,LocalDatabase::class.java,"warung.db").addMigrations(LocalDatabase.MIGRATION_1_2, LocalDatabase.MIGRATION_2_3).build() }
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent {
 MaterialTheme(colorScheme=lightColorScheme(primary=Color(0xFF214C39))) { Warung(db) }
 }}
}
private val initial=listOf("Nasi Kare Sapi","Lontong Kare Sapi","Nasi Kare Kambing","Lontong Kare Kambing","Es Teh","Teh Anget","Es Jeruk Peras","Jeruk Anget")
private fun rp(n:Long)="Rp"+java.text.NumberFormat.getIntegerInstance(java.util.Locale("id","ID")).format(n)
@Composable fun Warung(db:LocalDatabase){
 val menus by db.menu().observe().collectAsState(initial=emptyList())
 val sales by db.sales().observe().collectAsState(initial=emptyList())
 val scope=rememberCoroutineScope()
 val context = LocalContext.current
 var tab by remember { mutableStateOf("Kasir") }
 var cart by remember { mutableStateOf<Map<String,Int>>(emptyMap()) }
 var method by remember { mutableStateOf("Tunai") }
 var cash by remember { mutableStateOf("") }
 var msg by remember { mutableStateOf("") }
 var busy by remember { mutableStateOf(false) }
 var edit by remember { mutableStateOf<Menu?>(null) }
 LaunchedEffect(db){ initial.forEachIndexed{i,n->db.menu().seed(Menu("seed-"+i,n,null,false))} }
 val lines=menus.filter{it.id in cart && it.active && it.priceRupiah!=null}.map{Line(it.id,it.name,it.priceRupiah!!,cart.getValue(it.id))}
 val total=lines.sumOf{it.price*it.qty}
 Surface(Modifier.fillMaxSize()){Column(Modifier.fillMaxSize().padding(16.dp)){
 Text("Warung Bu Mega",style=MaterialTheme.typography.headlineSmall)
 Text("Kasir offline")
 Column {
  listOf(listOf("Kasir", "Menu", "Riwayat"), listOf("Dapur", "Laporan")).forEach { tabs ->
   Row { tabs.forEach { t -> TextButton(onClick = { tab = t }, enabled = !busy) { Text(t) } } }
  }
 }
 Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
 if(tab=="Menu"){
 Button(onClick={edit=Menu(UUID.randomUUID().toString(),"",null,false)}){Text("Tambah menu")}
 menus.forEach{m->OutlinedButton(onClick={edit=m}){Text(m.name+" • "+(m.priceRupiah?.let{rp(it)}?:"Atur harga")+" • "+if(m.active)"Aktif" else "Nonaktif")}}
 } else if(tab=="Riwayat"){
  sales.forEach { sale ->
  Text(rp(sale.total) + " • " + sale.method + " • " + java.util.Date(sale.createdAt))
  Text(receipt(sale))
  TextButton(onClick = {
   context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_TEXT, receipt(sale))
   }, "Bagikan struk"))
  }) { Text("Bagikan struk") }
 }
 } else if (tab == "Dapur") {
  val pending = sales.filter { it.kitchenStatus == "WAITING" || it.kitchenStatus == "COOKING" }.asReversed()
  if (pending.isEmpty()) Text("Antrean dapur kosong.")
  pending.forEach { sale ->
   val status = requireNotNull(sale.kitchenStatus)
   val next = if (status == "WAITING") "COOKING" else "READY"
   Text("Pesanan " + sale.id.take(8) + if (status == "WAITING") " • Menunggu" else " • Dimasak")
   Text(receiptItems(sale))
   OutlinedButton(onClick = {
    scope.launch {
     try { db.sales().advanceKitchen(sale.id, status, next) }
     catch (_: Exception) { msg = "Status dapur gagal disimpan." }
    }
   }) { Text(if (status == "WAITING") "Mulai masak" else "Tandai siap") }
  }
 } else if (tab == "Laporan") {
  val day = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT)
  val today = sales.filter { day.format(java.util.Date(it.createdAt)) == day.format(java.util.Date()) }
  Text("Penjualan hari ini", style = MaterialTheme.typography.titleLarge)
  Text("${today.size} transaksi")
  today.groupBy { it.method }.forEach { (method, rows) ->
   val amount = rows.fold(java.math.BigInteger.ZERO) { total, sale ->
    total.add(java.math.BigInteger.valueOf(sale.total))
   }
   Text("$method • Rp" + java.text.NumberFormat.getIntegerInstance(java.util.Locale("id", "ID")).format(amount))
  }
 } else {
 menus.filter{it.active && (it.priceRupiah?:0)>0}.forEach{m->OutlinedButton(enabled=!busy,onClick={cart=cart+(m.id to ((cart[m.id]?:0)+1).coerceAtMost(999))}){Text(m.name+" "+rp(m.priceRupiah!!))}}
 if(lines.isEmpty())Text("Aktifkan menu dan harga melalui tab Menu.")
 lines.forEach{l->Row{Text(l.name+" × "+l.qty,Modifier.weight(1f));TextButton(enabled=!busy,onClick={cart=if(l.qty==1)cart-l.id else cart+(l.id to l.qty-1)}){Text("−")}}}
 Text("Total "+rp(total),style=MaterialTheme.typography.headlineSmall)
 Row{listOf("Tunai","QRIS","Transfer").forEach{m->FilterChip(selected=method==m,onClick={method=m},label={Text(m)},enabled=!busy)}}
 if(method=="Tunai"){OutlinedTextField(cash,{cash=it.filter(Char::isDigit).take(15)},label={Text("Uang diterima")},enabled=!busy);Text("Kembalian "+rp(((cash.toLongOrNull()?:0)-total).coerceAtLeast(0)))}
 else Text("Pastikan pembayaran sudah diterima sebelum menyimpan.")
 Button(enabled=!busy&&lines.isNotEmpty()&&lines.size==cart.size&&(method!="Tunai"||(cash.toLongOrNull()?:0)>=total),onClick={
 busy=true
 val snapshot=cart.toMap();val prices=lines.associate{it.id to it.price};val paymentMethod=method;val paid=cash.toLongOrNull()?:0
 scope.launch{try{val sale=db.checkout(UUID.randomUUID().toString(),snapshot,prices,paymentMethod,paid);cart=emptyMap();cash="";msg="Transaksi tersimpan: "+rp(sale.total)}catch(e:Exception){msg="Gagal menyimpan: "+(e.message?:"Kesalahan database")}finally{busy=false}}
 }){Text("Konfirmasi pembayaran")}
 TextButton(enabled=!busy,onClick={cart=emptyMap();cash=""}){Text("Kosongkan pesanan")}
 }
 Text(msg)
 }
 }}
 edit?.let{m->var name by remember(m.id){mutableStateOf(m.name)};var price by remember(m.id){mutableStateOf(m.priceRupiah?.toString()?:"")};var active by remember(m.id){mutableStateOf(m.active)};var stock by remember(m.id){mutableStateOf(m.stock?.toString().orEmpty())}
 AlertDialog(onDismissRequest={edit=null},title={Text("Edit menu")},text={Column{OutlinedTextField(name,{name=it},label={Text("Nama")});OutlinedTextField(price,{price=it.filter(Char::isDigit).take(10)},label={Text("Harga Rp")});OutlinedTextField(stock,{stock=it.filter { c -> c in '0'..'9' }.take(8)},label={Text("Stok (kosong jika tidak dilacak)")});Row{Checkbox(active,{active=it});Text("Tersedia")}}},confirmButton={TextButton(enabled=name.isNotBlank()&&(price.isEmpty()&&!active||(price.toLongOrNull()?:0L) in 1L..1000000000L),onClick={scope.launch{try{db.saveMenu(menus.firstOrNull { it.id == m.id }?.let { m },m.copy(name=name.trim(),priceRupiah=price.toLongOrNull(),active=active,stock=stock.toIntOrNull()));cart=cart-m.id;edit=null}catch(e:Exception){msg=e.message ?: "Gagal menyimpan menu"}}}){Text("Simpan")}},dismissButton={TextButton(onClick={edit=null}){Text("Batal")}})
 }
}

private fun receiptItems(sale: Sale): String {
 val items = org.json.JSONArray(sale.itemsJson)
 return (0 until items.length()).joinToString("\n") { index ->
  val item = items.getJSONObject(index)
  "${item.getString("name")} × ${item.getInt("qty")} • ${rp(item.getLong("price"))}/porsi"
 }
}

private fun receipt(sale: Sale): String = listOf(
 "Warung Bu Mega",
 "Struk ${sale.id}",
 java.text.DateFormat.getDateTimeInstance().format(java.util.Date(sale.createdAt)),
 receiptItems(sale),
 "Total ${rp(sale.total)} • ${sale.method}",
 "Diterima ${rp(sale.received)}",
 "Kembalian ${rp(sale.changeDue)}",
).joinToString("\n")
