package id.warungbmega
import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Alignment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.room.Room
import kotlinx.coroutines.launch
import java.util.UUID
class MainActivity : ComponentActivity() {
 private val db by lazy { Room.databaseBuilder(applicationContext,LocalDatabase::class.java,"warung.db").addMigrations(LocalDatabase.MIGRATION_1_2, LocalDatabase.MIGRATION_2_3, LocalDatabase.MIGRATION_3_4, LocalDatabase.MIGRATION_4_5).build() }
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  val transparent = android.graphics.Color.TRANSPARENT
  enableEdgeToEdge(
   statusBarStyle = SystemBarStyle.light(transparent, transparent),
   navigationBarStyle = SystemBarStyle.light(transparent, 0xFF16171A.toInt())
  )
  setContent { MaterialTheme(colorScheme = WarungColors, typography = WarungTypography) { Warung(db) } }
 }
}
private val initial=listOf("Nasi Kare Sapi","Lontong Kare Sapi","Nasi Kare Kambing","Lontong Kare Kambing","Es Teh","Teh Anget","Es Jeruk Peras","Jeruk Anget")
internal fun rp(n:Long)="Rp"+java.text.NumberFormat.getIntegerInstance(java.util.Locale("id","ID")).format(n)
@Composable fun Warung(db:LocalDatabase){
 val snapshot by remember(db) { db.menu().observe() }.collectAsState(initial = null)
 val menus = snapshot.orEmpty()
 var seeded by remember { mutableStateOf(false) }
 val sales by db.sales().observe().collectAsState(initial=emptyList())
 val scope=rememberCoroutineScope()
 val context = LocalContext.current
 val focus = LocalFocusManager.current
 var tab by remember { mutableStateOf("Kasir") }
 var cart by remember { mutableStateOf<Map<String,Int>>(emptyMap()) }
 var method by remember { mutableStateOf("Tunai") }
 var cash by remember { mutableStateOf("") }
 var msg by remember { mutableStateOf("") }
 var busy by remember { mutableStateOf(false) }
 var edit by remember { mutableStateOf<Menu?>(null) }
 var selectedReceipt by remember { mutableStateOf<Sale?>(null) }
 var paymentOpen by remember { mutableStateOf(false) }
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
 var connections by remember { mutableStateOf(false) }
 var search by remember { mutableStateOf("") }
 var categoryFilter by remember { mutableStateOf<MenuCategory?>(null) }
 val scroll = rememberScrollState()
 Scaffold(
  containerColor = MaterialTheme.colorScheme.background,
  topBar = { WarungHeader() },
  bottomBar = {
   Column {
    if (tab == "Kasir" && cart.isNotEmpty()) {
     CartBar(cart.values.sum(), total, busy) {
      focus.clearFocus()
      msg = ""
      paymentOpen = true
     }
    } else HorizontalDivider(color = LineColor)
    WarungNav(tab, busy) { next ->
     if (tab != next) {
      tab = next
      search = ""
      categoryFilter = null
      msg = ""
      scope.launch { scroll.scrollTo(0) }
     }
    }
   }
  }
 ) { insets ->
 Column(Modifier.fillMaxSize().padding(insets).imePadding().verticalScroll(scroll).padding(16.dp),
  verticalArrangement = Arrangement.spacedBy(12.dp)) {
 val title = when (tab) {
  "Kasir" -> "Pesanan baru"
  "Menu" -> "Kelola menu"
  "Dapur" -> "Antrean dapur"
  "Riwayat" -> "Riwayat transaksi"
  else -> "Laporan"
 }
 Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
 if (msg.isNotEmpty()) Text(msg, color = Ink)
 if (tab == "Menu") {
  Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
   Button(colors = primaryActionColors(), onClick = { edit = Menu(UUID.randomUUID().toString(), "", null, category = categoryFilter?.code) }) { Text("+ Tambah menu") }
   OutlinedButton(onClick = { connections = !connections }) { Text(if (connections) "Tutup" else "Sinkronisasi") }
  }
 }
 val showSync = tab == "Menu" && connections
 FirebaseMenu(context, db, menus, seeded && snapshot != null, showSync, showSummary = tab == "Menu")
 CatalogSync(context, menus, seeded && snapshot != null, showSync)
 if (showSync) OutlinedButton(onClick = { exportCatalog.launch("menu.json") }) { Text("Ekspor katalog website") }
 if ((tab == "Menu" || tab == "Kasir") && menus.isNotEmpty()) {
  TextField(search, { search = it }, placeholder = { Text("Cari menu") },
   leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
   singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
   colors = TextFieldDefaults.colors(
    focusedContainerColor = MutedSurface, unfocusedContainerColor = MutedSurface,
    focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
    unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent
   ))
 }
 if (tab == "Menu" || tab == "Kasir") {
  CategoryFilters(categoryFilter) { categoryFilter = it }
 }
 val matches = menus.filter { menu ->
  (categoryFilter == null || menu.displayCategory == categoryFilter) &&
   menu.name.contains(search.trim(), ignoreCase = true)
 }
 if (tab == "Menu") {
 if (matches.isEmpty()) Text("Tidak ada menu yang cocok.")
 matches.forEach { menu ->
  OutlinedCard(onClick = { edit = menu }, modifier = Modifier.fillMaxWidth(),
   colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
   Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    MenuPhoto(menu.photoJpeg, Modifier.size(58.dp))
    Column(Modifier.weight(1f)) {
     Text(menu.name, fontWeight = FontWeight.Bold)
     Text((menu.priceRupiah?.let { rp(it) } ?: "Atur harga") + " · " + menu.displayCategory.label,
      style = MaterialTheme.typography.bodySmall, color = MutedInk)
    }
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
     StatusLabel(if (menu.active) "Aktif" else "Nonaktif", emphasized = menu.active)
     Text("Edit", style = MaterialTheme.typography.labelMedium, color = Ink)
    }
   }
  }
 }
 } else if (tab == "Riwayat") {
  if (sales.isEmpty()) Text("Belum ada transaksi.", color = MutedInk)
  val time = remember { java.text.SimpleDateFormat("dd MMM yyyy · HH.mm", java.util.Locale("id", "ID")) }
  sales.forEach { sale ->
   Panel {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
     horizontalArrangement = Arrangement.spacedBy(12.dp)) {
     Column(Modifier.weight(1f)) {
      Text(rp(sale.total), style = MaterialTheme.typography.titleLarge)
      Text(time.format(java.util.Date(sale.createdAt)), style = MaterialTheme.typography.bodySmall, color = MutedInk)
     }
     StatusLabel(sale.method)
    }
    TextButton(onClick = { selectedReceipt = sale }) { Text("Lihat struk") }
   }
  }
 } else if (tab == "Dapur") {
  val pending = sales.filter { it.kitchenStatus == "WAITING" || it.kitchenStatus == "COOKING" }.asReversed()
  if (pending.isEmpty()) Text("Antrean dapur kosong.", color = MutedInk)
  pending.forEach { sale ->
   val cooking = sale.kitchenStatus == "COOKING"
   val status = if (cooking) "COOKING" else "WAITING"
   val next = if (cooking) "READY" else "COOKING"
   Panel {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
     horizontalArrangement = Arrangement.spacedBy(12.dp)) {
     Text("Pesanan #${sale.id.take(8).uppercase(java.util.Locale.ROOT)}",
      Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
     StatusLabel(if (cooking) "Dimasak" else "Menunggu", emphasized = cooking)
    }
    Text(receiptItems(sale))
    Button(colors = primaryActionColors(), onClick = {
     scope.launch {
      try { db.sales().advanceKitchen(sale.id, status, next) }
      catch (failure: CancellationException) { throw failure }
      catch (_: Exception) { msg = "Status dapur gagal disimpan." }
     }
    }) { Text(if (cooking) "Tandai siap" else "Mulai masak") }
   }
  }
 } else if (tab == "Laporan") {
  val day = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT)
  val today = sales.filter { day.format(java.util.Date(it.createdAt)) == day.format(java.util.Date()) }
  val amountFormat = java.text.NumberFormat.getIntegerInstance(java.util.Locale("id", "ID"))
  fun sum(rows: List<Sale>) = rows.fold(java.math.BigInteger.ZERO) { total, sale ->
   total.add(java.math.BigInteger.valueOf(sale.total))
  }
  Panel {
   Text("Omzet hari ini", style = MaterialTheme.typography.titleMedium, color = MutedInk)
   Text("Rp" + amountFormat.format(sum(today)), style = MaterialTheme.typography.headlineSmall, color = Ink)
   Text("${today.size} transaksi", style = MaterialTheme.typography.bodySmall, color = MutedInk)
  }
  if (today.isNotEmpty()) {
   Panel {
    Text("Metode pembayaran", style = MaterialTheme.typography.titleMedium)
    today.groupBy { it.method }.forEach { (method, rows) ->
     Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(method, Modifier.weight(1f))
      Text("Rp" + amountFormat.format(sum(rows)), fontWeight = FontWeight.SemiBold)
     }
    }
   }
  }
 } else {
 val available = matches.filter { it.active && (it.priceRupiah ?: 0) > 0 }
 BoxWithConstraints(Modifier.fillMaxWidth()) {
  val columns = (maxWidth.value / 150f).toInt().coerceIn(1, 4)
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
   available.chunked(columns).forEach { row ->
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
     row.forEach { item ->
      val count = cart[item.id] ?: 0
      val limit = minOf(999, item.stock ?: 999)
      CashierMenuCard(item, count, !busy && count < limit, Modifier.weight(1f)) {
       cart = cart + (item.id to (count + 1))
      }
     }
     repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
    }
   }
  }
 }
 if (menus.none { it.active } && seeded) {
  Panel {
   Bowl(Modifier.size(70.dp).align(Alignment.CenterHorizontally))
   Text("Siapkan menu pertama", style = MaterialTheme.typography.titleLarge)
   Text("Pilih menu, isi harga, lalu aktifkan agar bisa dipesan.")
   Button(colors = primaryActionColors(), onClick = { tab = "Menu"; search = ""; categoryFilter = null }, modifier = Modifier.fillMaxWidth()) { Text("Kelola menu") }
  }
 } else if (available.isEmpty() && seeded) Text("Tidak ada menu aktif yang cocok.")
 }
 }
 }
 if (paymentOpen) {
  PaymentDialog(
   lines = lines, total = total, method = method, cash = cash, busy = busy,
   hasUnavailableItems = lines.size != cart.size, message = msg,
   onMethod = { method = it }, onCash = { cash = it },
   onRemove = { line ->
    cart = if (line.qty == 1) cart - line.id else cart + (line.id to (line.qty - 1))
    if (cart.isEmpty()) paymentOpen = false
   },
   onRemoveUnavailable = {
    cart = cart.filterKeys { id -> lines.any { it.id == id } }
    if (cart.isEmpty()) paymentOpen = false
   },
   onClear = { cart = emptyMap(); cash = ""; paymentOpen = false },
   onDismiss = { paymentOpen = false; msg = "" },
   onConfirm = {
    if (!busy) {
     busy = true
     msg = ""
     val order = cart.toMap()
     val prices = lines.associate { it.id to it.price }
     val paymentMethod = method
     val received = cash.toLongOrNull() ?: 0
     scope.launch {
      try {
       val sale = db.checkout(UUID.randomUUID().toString(), order, prices, paymentMethod, received)
       cart = emptyMap()
       cash = ""
       paymentOpen = false
       msg = "Transaksi tersimpan · " + rp(sale.total)
       selectedReceipt = sale
      } catch (failure: CancellationException) { throw failure }
      catch (failure: Exception) { msg = "Gagal menyimpan: " + (failure.message ?: "Kesalahan database") }
      finally { busy = false }
     }
    }
   }
  )
 }
 selectedReceipt?.let { sale -> ReceiptDialog(sale) { selectedReceipt = null } }
 edit?.let { original ->
  MenuEditor(original, onDismiss = { edit = null }) { updated ->
   db.saveMenu(original.takeIf { it.name.isNotEmpty() }, updated)
   cart = cart - original.id
   edit = null
  }
 }
}

@Composable
private fun CashierMenuCard(menu: Menu, count: Int, canAdd: Boolean, modifier: Modifier, onAdd: () -> Unit) {
 OutlinedCard(
  modifier = modifier,
  shape = RoundedCornerShape(18.dp),
  border = BorderStroke(1.dp, LineColor),
  colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)
 ) {
  Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
   MenuPhoto(menu.photoJpeg, Modifier.fillMaxWidth().height(104.dp), placeholderColor =
       if (menu.displayCategory == MenuCategory.FOOD) SoftTurmeric else MutedSurface)
   Text(menu.name, style = MaterialTheme.typography.titleMedium, minLines = 2, maxLines = 2,
    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
   Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    Column(Modifier.weight(1f)) {
     Text(rp(requireNotNull(menu.priceRupiah)), color = Ink, fontWeight = FontWeight.Bold)
     menu.stock?.let { Text(if (it == 0) "Habis" else "Stok $it",
      style = MaterialTheme.typography.bodySmall, color = MutedInk) }
     if (count > 0) Text("$count di keranjang", style = MaterialTheme.typography.bodySmall, color = Ink)
    }
    FilledIconButton(onClick = onAdd, enabled = canAdd, shape = CircleShape,
     colors = IconButtonDefaults.filledIconButtonColors(containerColor = Turmeric, contentColor = Ink)) {
     Icon(Icons.Default.Add, contentDescription = "Tambah ${menu.name}")
    }
   }
  }
 }
}

@Composable
private fun MenuPhoto(encoded: String?, modifier: Modifier,
 placeholderColor: androidx.compose.ui.graphics.Color = MutedSurface) {
 val bitmap by produceState<android.graphics.Bitmap?>(null, encoded) {
  value = null
  value = withContext(Dispatchers.IO) { decodeMenuPhoto(encoded) }
 }
 bitmap?.let {
  Image(it.asImageBitmap(), contentDescription = null, modifier = modifier.clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
 } ?: Box(modifier.background(placeholderColor, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Bowl(Modifier.size(36.dp)) }
}

@Composable
private fun CategoryFilters(selected: MenuCategory?, onSelect: (MenuCategory?) -> Unit) {
 Row(
  Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
  horizontalArrangement = Arrangement.spacedBy(6.dp)
 ) {
  val colors = selectionChipColors()
  FilterChip(selected = selected == null, onClick = { onSelect(null) }, label = { Text("Semua") }, colors = colors)
  MenuCategory.entries.forEach { category ->
   FilterChip(selected = selected == category, onClick = { onSelect(category) },
    label = { Text(category.label) }, colors = colors)
  }
 }
}

@Composable
private fun MenuEditor(menu: Menu, onDismiss: () -> Unit, onSave: suspend (Menu) -> Unit) {
 val context = LocalContext.current
 val scope = rememberCoroutineScope()
 var name by remember(menu.id) { mutableStateOf(menu.name) }
 var price by remember(menu.id) { mutableStateOf(menu.priceRupiah?.toString().orEmpty()) }
 var stock by remember(menu.id) { mutableStateOf(menu.stock?.toString().orEmpty()) }
 var active by remember(menu.id) { mutableStateOf(menu.active) }
 var category by remember(menu.id) { mutableStateOf(menu.displayCategory) }
 var categoryPickerOpen by remember(menu.id) { mutableStateOf(false) }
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
  containerColor = MaterialTheme.colorScheme.surface,
  title = { Text(if (menu.name.isEmpty()) "Tambah menu" else "Edit menu", fontWeight = FontWeight.Bold) },
  text = {
   Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
     Checkbox(active, { active = it }, enabled = !busy)
     Text("Menu aktif", fontWeight = FontWeight.SemiBold)
    }
    OutlinedTextField(name, { name = it.take(100) }, label = { Text("Nama") },
     enabled = !busy, singleLine = true, modifier = Modifier.fillMaxWidth())
    Box(Modifier.fillMaxWidth()) {
     OutlinedButton(
      onClick = { categoryPickerOpen = true },
      enabled = !busy,
      modifier = Modifier.fillMaxWidth()
     ) { Text("Kategori · ${category.label}") }
     DropdownMenu(expanded = categoryPickerOpen, onDismissRequest = { categoryPickerOpen = false }) {
      MenuCategory.entries.forEach { option ->
       DropdownMenuItem(text = { Text(option.label) }, onClick = {
        category = option
        categoryPickerOpen = false
       })
      }
     }
    }
    OutlinedTextField(price, { price = it.filter { c -> c in '0'..'9' }.take(10) },
     label = { Text("Harga") }, prefix = { Text("Rp ") }, enabled = !busy, singleLine = true,
     keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
     visualTransformation = RupiahInput, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(stock, { stock = it.filter { c -> c in '0'..'9' }.take(8) },
     label = { Text("Stok (opsional)") }, enabled = !busy, singleLine = true,
     keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
    MenuPhoto(photo, Modifier.fillMaxWidth().height(92.dp))
    Row {
     TextButton(onClick = { picker.launch("image/*") }, enabled = !busy) {
      Text(if (photo == null) "Pilih foto" else "Ganti foto")
     }
     if (photo != null) TextButton(onClick = { photo = null }, enabled = !busy) { Text("Hapus foto") }
    }
    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
   }
  },
  confirmButton = {
   TextButton(enabled = valid && !busy, onClick = {
    busy = true
    val updated = menu.copy(name = name.trim(), priceRupiah = amount, active = active,
     stock = stock.toIntOrNull(), photoJpeg = photo, category = category.code)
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
