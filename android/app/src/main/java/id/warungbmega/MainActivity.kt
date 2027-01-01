package id.warungbmega
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Alignment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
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
 private val db by lazy { Room.databaseBuilder(applicationContext,LocalDatabase::class.java,"warung.db").addMigrations(LocalDatabase.MIGRATION_1_2, LocalDatabase.MIGRATION_2_3, LocalDatabase.MIGRATION_3_4).build() }
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent {
 MaterialTheme(colorScheme=lightColorScheme(primary=Color(0xFF214C39))) { Warung(db) }
 }}
}
private val initial=listOf("Nasi Kare Sapi","Lontong Kare Sapi","Nasi Kare Kambing","Lontong Kare Kambing","Es Teh","Teh Anget","Es Jeruk Peras","Jeruk Anget")
private fun rp(n:Long)="Rp"+java.text.NumberFormat.getIntegerInstance(java.util.Locale("id","ID")).format(n)
@Composable fun Warung(db:LocalDatabase){
 val snapshot by remember(db) { db.menu().observe() }.collectAsState(initial = null)
 val menus = snapshot.orEmpty()
 var seeded by remember { mutableStateOf(false) }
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
 val exportCatalog = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
  if (uri != null) scope.launch {
   try {
    val data = publicCatalog(db.menu().all())
    withContext(Dispatchers.IO) {
     requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use {
      it.write(data.toByteArray(Charsets.UTF_8))
     }
    }
    msg = "Katalog tersimpan."
   } catch (error: CancellationException) { throw error }
   catch (error: Exception) { msg = error.message ?: "Gagal menyimpan katalog" }
  }
 }
 LaunchedEffect(db){ initial.forEachIndexed{i,n->db.menu().seed(Menu("seed-"+i,n,null,false))}; seeded = true }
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
 FirebaseMenu(context, menus, seeded && snapshot != null, tab == "Menu")
 CatalogSync(context, menus, seeded && snapshot != null, tab == "Menu")
 if(tab=="Menu"){
 Button(onClick={edit=Menu(UUID.randomUUID().toString(),"",null,false)}){Text("Tambah menu")}
 OutlinedButton(onClick = { exportCatalog.launch("menu.json") }) { Text("Ekspor katalog website") }
 menus.forEach { menu ->
  OutlinedButton(onClick = { edit = menu }, modifier = Modifier.fillMaxWidth()) {
   Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    MenuPhoto(menu.photoJpeg, Modifier.size(58.dp))
    Column(Modifier.weight(1f)) {
     Text(menu.name)
     Text((menu.priceRupiah?.let { rp(it) } ?: "Atur harga") + if (menu.active) " • Aktif" else " • Nonaktif")
    }
    Text("Edit")
   }
  }
 }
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
 menus.filter { it.active && (it.priceRupiah ?: 0) > 0 }.forEach { m ->
  val limit = minOf(999, m.stock ?: 999)
  val count = cart[m.id] ?: 0
  ElevatedCard(onClick = { cart = cart + (m.id to (count + 1)) },
   enabled = !busy && count < limit, modifier = Modifier.fillMaxWidth()) {
   Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    MenuPhoto(m.photoJpeg, Modifier.size(72.dp))
    Column(Modifier.weight(1f)) {
     Text(m.name, style = MaterialTheme.typography.titleMedium)
     Text(rp(requireNotNull(m.priceRupiah)))
     m.stock?.let { Text(if (it == 0) "Habis" else "Stok $it") }
    }
    Text(if (count == 0) "+ Tambah" else "× $count")
   }
  }
 }
 if(menus.none { it.active }) Text("Aktifkan menu dan harga melalui tab Menu.")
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
 edit?.let { original ->
  MenuEditor(original, onDismiss = { edit = null }) { updated ->
   db.saveMenu(original.takeIf { it.name.isNotEmpty() }, updated)
   cart = cart - original.id
   edit = null
  }
 }
}

@Composable
private fun MenuPhoto(encoded: String?, modifier: Modifier) {
 val bitmap by produceState<android.graphics.Bitmap?>(null, encoded) {
  value = null
  value = withContext(Dispatchers.IO) { decodeMenuPhoto(encoded) }
 }
 bitmap?.let {
  Image(it.asImageBitmap(), contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
 } ?: Box(modifier, contentAlignment = Alignment.Center) { Text("Tanpa foto", style = MaterialTheme.typography.labelSmall) }
}

@Composable
private fun MenuEditor(menu: Menu, onDismiss: () -> Unit, onSave: suspend (Menu) -> Unit) {
 val context = LocalContext.current
 val scope = rememberCoroutineScope()
 var name by remember(menu.id) { mutableStateOf(menu.name) }
 var price by remember(menu.id) { mutableStateOf(menu.priceRupiah?.toString().orEmpty()) }
 var stock by remember(menu.id) { mutableStateOf(menu.stock?.toString().orEmpty()) }
 var active by remember(menu.id) { mutableStateOf(menu.active) }
 var photo by remember(menu.id) { mutableStateOf(menu.photoJpeg) }
 var busy by remember(menu.id) { mutableStateOf(false) }
 var error by remember(menu.id) { mutableStateOf("") }
 val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
  if (uri != null) {
   busy = true
   scope.launch {
    try { photo = withContext(Dispatchers.IO) { readMenuPhoto(context.contentResolver, uri) }; error = "" }
    catch (failure: CancellationException) { throw failure }
    catch (_: Exception) { error = "Foto tidak dapat dibaca. Pilih gambar lain." }
    finally { busy = false }
   }
  }
 }
 val amount = price.toLongOrNull()
 val valid = name.isNotBlank() && ((price.isEmpty() && !active) || (amount != null && amount in 1L..1_000_000_000L))
 AlertDialog(
  onDismissRequest = { if (!busy) onDismiss() },
  title = { Text(if (menu.name.isEmpty()) "Tambah menu" else "Edit menu") },
  text = {
   Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(8.dp)) {
    MenuPhoto(photo, Modifier.fillMaxWidth().height(130.dp))
    Row {
     TextButton(onClick = { picker.launch("image/*") }, enabled = !busy) {
      Text(if (photo == null) "Pilih foto" else "Ganti foto")
     }
     if (photo != null) TextButton(onClick = { photo = null }, enabled = !busy) { Text("Hapus foto") }
    }
    OutlinedTextField(name, { name = it.take(100) }, label = { Text("Nama") }, enabled = !busy)
    OutlinedTextField(price, { price = it.filter { c -> c in '0'..'9' }.take(10) }, label = { Text("Harga Rp") }, enabled = !busy)
    OutlinedTextField(stock, { stock = it.filter { c -> c in '0'..'9' }.take(8) },
     label = { Text("Stok (opsional)") }, enabled = !busy)
    Row(verticalAlignment = Alignment.CenterVertically) {
     Checkbox(active, { active = it }, enabled = !busy)
     Text("Menu aktif")
    }
    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
   }
  },
  confirmButton = {
   TextButton(enabled = valid && !busy, onClick = {
    busy = true
    val updated = menu.copy(name = name.trim(), priceRupiah = amount, active = active,
     stock = stock.toIntOrNull(), photoJpeg = photo)
    scope.launch {
     try { onSave(updated) }
     catch (failure: CancellationException) { throw failure }
     catch (failure: Exception) { error = failure.message ?: "Gagal menyimpan menu" }
     finally { busy = false }
    }
   }) { Text("Simpan") }
  },
  dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Batal") } }
 )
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
