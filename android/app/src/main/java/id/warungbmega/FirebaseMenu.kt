package id.warungbmega

import android.content.Context
import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

private const val PROJECT = "bumega-230d6"
private const val DATABASE = "https://bumega-230d6-default-rtdb.asia-southeast1.firebasedatabase.app"

private fun optionsFrom(raw: String): FirebaseOptions {
    val config = JSONObject(raw)
    val project = config.getJSONObject("project_info")
    require(project.getString("project_id") == PROJECT)
    require(project.getString("firebase_url").trimEnd('/') == DATABASE)
    val clients = config.getJSONArray("client")
    val client = (0 until clients.length()).map { clients.getJSONObject(it) }.first {
        it.getJSONObject("client_info").getJSONObject("android_client_info")
            .getString("package_name") == "id.warungbmega"
    }
    return FirebaseOptions.Builder()
        .setApplicationId(client.getJSONObject("client_info").getString("mobilesdk_app_id"))
        .setApiKey(client.getJSONArray("api_key").getJSONObject(0).getString("current_key"))
        .setDatabaseUrl(DATABASE).setProjectId(PROJECT).build()
}

private fun ownerAuth(context: Context, options: FirebaseOptions): FirebaseAuth {
    val app = FirebaseApp.getApps(context).firstOrNull { it.name == PROJECT }
        ?: FirebaseApp.initializeApp(context, options, PROJECT)
    return FirebaseAuth.getInstance(app)
}

private class RevisionConflict : Exception()
private class AccessDenied : Exception()
private class CatalogRejected : Exception()

private fun sendCatalog(context: Context, token: String, body: ByteArray, digest: String) {
    val prefs = context.getSharedPreferences("firebase-menu", Context.MODE_PRIVATE)
    val revision = prefs.getString("etag", null)
    val connection = URL("$DATABASE/catalog.json?auth=$token").openConnection() as HttpsURLConnection
    try {
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 10000
        connection.readTimeout = 20000
        connection.requestMethod = "PUT"
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("X-Firebase-ETag", "true")
        connection.setRequestProperty("if-match", revision ?: "null_etag")
        connection.setFixedLengthStreamingMode(body.size)
        connection.outputStream.use { it.write(body) }
        when (connection.responseCode) {
            200, 204 -> {
                val tag = requireNotNull(connection.getHeaderField("ETag"))
                prefs.edit().putString("etag", tag).putString("catalogDigest", digest).apply()
            }
            400, 413 -> throw CatalogRejected()
            401, 403 -> throw AccessDenied()
            412 -> throw RevisionConflict()
            else -> error("Pengiriman gagal")
        }
    } finally {
        connection.disconnect()
    }
}

@Composable
fun FirebaseMenu(context: Context, menus: List<Menu>, loaded: Boolean, visible: Boolean, showSummary: Boolean) {
    val prefs = remember { context.getSharedPreferences("firebase-menu", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    val lock = remember { Mutex() }
    var auth by remember {
        mutableStateOf(prefs.getString("config", null)?.let { ownerAuth(context, optionsFrom(it)) })
    }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var signedIn by remember { mutableStateOf(auth?.currentUser != null) }
    var syncing by remember {
        mutableStateOf(prefs.getBoolean("autoCatalogSync", prefs.contains("etag")))
    }
    fun setAutoSync(enabled: Boolean) {
        syncing = enabled
        prefs.edit().putBoolean("autoCatalogSync", enabled).apply()
    }
    var showAccount by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var retry by remember { mutableStateOf(0) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                val raw = withContext(Dispatchers.IO) {
                    requireNotNull(context.contentResolver.openInputStream(uri)).bufferedReader().use {
                        val buffer = CharArray(65537)
                        var count = 0
                        while (count < buffer.size) {
                            val read = it.read(buffer, count, buffer.size - count)
                            if (read <= 0) break
                            count += read
                        }
                        require(count in 1..65536)
                        String(buffer, 0, count)
                    }
                }
                auth = ownerAuth(context, optionsFrom(raw))
                prefs.edit().putString("config", raw).apply()
                message = "Konfigurasi Bu Mega siap."
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { message = "Pilih google-services.json milik Bu Mega." }
        }
    }
    LaunchedEffect(syncing, signedIn, loaded, menus, retry) {
        if (!syncing || !signedIn || !loaded) return@LaunchedEffect
        delay(750)
        val body = withContext(Dispatchers.Default) {
            runCatching {
                val items = JSONArray(publicCatalog(menus))
                JSONObject().put("count", items.length()).put("items", items).toString().toByteArray()
            }.getOrNull()
        }
        if (body == null || body.size > 8_000_000) {
            message = "Periksa nama, jumlah menu, atau ukuran foto (maksimal 8 MB per katalog)."
            return@LaunchedEffect
        }
        val digest = withContext(Dispatchers.Default) {
            android.util.Base64.encodeToString(
                MessageDigest.getInstance("SHA-256").digest(body), android.util.Base64.NO_WRAP
            )
        }
        for (attempt in 0..3) {
            message = "Mengirim katalog…"
            try {
                val user = requireNotNull(auth?.currentUser)
                val token = requireNotNull(user.getIdToken(false).await().token)
                withContext(Dispatchers.IO) {
                    lock.withLock {
                        if (prefs.getString("catalogDigest", null) != digest) {
                            // Finish recording the ETag before a newer snapshot can send.
                            withContext(NonCancellable) { sendCatalog(context, token, body, digest) }
                        }
                    }
                }
                message = "Katalog tersinkron ke Firebase."
                return@LaunchedEffect
            } catch (e: CancellationException) { throw e }
            catch (_: RevisionConflict) {
                message = "Versi katalog berbeda. Sinkronisasi dijeda agar data tidak tertimpa."
                setAutoSync(false)
                return@LaunchedEffect
            } catch (_: AccessDenied) {
                message = "Akses tulis ditolak. Periksa UID pemilik dan Rules Firebase."
                setAutoSync(false)
                return@LaunchedEffect
            } catch (_: CatalogRejected) {
                message = "Firebase menolak data katalog. Periksa harga, nama, dan foto menu."
                return@LaunchedEffect
            } catch (_: Exception) {
                message = "Belum terkirim. Data tetap tersimpan di HP."
                if (attempt < 3) delay(2000L shl attempt)
            }
        }
    }
    if (!visible) {
        if (showSummary && signedIn) {
            Text(
                message.ifBlank { if (syncing) "Sinkron otomatis aktif" else "Sinkron otomatis dijeda" },
                style = MaterialTheme.typography.bodySmall
            )
        }
        return
    }
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Katalog Firebase", style = MaterialTheme.typography.titleMedium)
            when {
                auth == null -> Button(onClick = { picker.launch(arrayOf("*/*")) }) {
                    Text("Impor google-services.json")
                }
                !signedIn -> {
                    OutlinedTextField(email, { email = it.trim() }, singleLine = true, label = { Text("Email pemilik") })
                    OutlinedTextField(password, { password = it }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(), label = { Text("Kata sandi") })
                    Button(enabled = !busy && email.isNotBlank() && password.isNotEmpty(), onClick = {
                        busy = true
                        scope.launch {
                            try {
                                requireNotNull(auth).signInWithEmailAndPassword(email, password).await()
                                signedIn = true
                                message = ""
                            } catch (e: CancellationException) { throw e }
                            catch (_: Exception) { message = "Login gagal. Periksa akun, koneksi dan Email/Password." }
                            finally { password = ""; busy = false }
                        }
                    }) { Text("Masuk") }
                }
                else -> {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("Sinkron otomatis", style = MaterialTheme.typography.titleSmall)
                            Text("Perubahan menu dikirim saat aplikasi berjalan.",
                                style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = syncing, onCheckedChange = { enabled ->
                            setAutoSync(enabled)
                            message = if (enabled) "" else "Sinkron otomatis dijeda."
                        })
                    }
                    if (syncing && message.startsWith("Belum terkirim")) {
                        TextButton(enabled = loaded, onClick = { retry++ }) { Text("Coba lagi") }
                    }
                    TextButton(onClick = { showAccount = !showAccount }) {
                        Text(if (showAccount) "Tutup akun" else "Kelola akun")
                    }
                    if (showAccount) {
                        auth?.currentUser?.let { account ->
                            Text(account.email.orEmpty(), style = MaterialTheme.typography.titleSmall)
                            Text(account.uid, style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("UID Bu Mega", account.uid))
                                android.widget.Toast.makeText(context, "UID disalin", android.widget.Toast.LENGTH_SHORT).show()
                            }) { Text("Salin UID") }
                        }
                        TextButton(onClick = {
                            setAutoSync(false)
                            auth?.signOut()
                            signedIn = false
                            showAccount = false
                            message = ""
                        }) { Text("Keluar") }
                    }
                }
            }
            if (message.isNotBlank()) Text(message)
        }
    }
}
