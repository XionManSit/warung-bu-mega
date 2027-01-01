package id.warungbmega

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.net.URI
import javax.net.ssl.HttpsURLConnection

private class CatalogConflict : Exception()
private class Unauthorized : Exception()

private fun publish(host: String, key: String, revision: String?, body: String): String {
    val connection = URI("https://$host/api/catalog").toURL().openConnection() as HttpsURLConnection
    try {
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 10000
        connection.readTimeout = 15000
        connection.requestMethod = "PUT"
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("Authorization", "Bearer $key")
        if (revision == null) connection.setRequestProperty("If-None-Match", "*")
        else connection.setRequestProperty("If-Match", revision)
        val bytes = body.toByteArray()
        connection.setFixedLengthStreamingMode(bytes.size)
        connection.outputStream.use { it.write(bytes) }
        return when (connection.responseCode) {
            200 -> requireNotNull(connection.getHeaderField("ETag"))
            401, 403 -> throw Unauthorized()
            412 -> throw CatalogConflict()
            else -> error("HTTP ${connection.responseCode}")
        }
    } finally {
        connection.disconnect()
    }
}

@Composable
fun CatalogSync(context: Context, menus: List<Menu>, loaded: Boolean, visible: Boolean) {
    val prefs = remember { context.getSharedPreferences("catalog", Context.MODE_PRIVATE) }
    val sending = remember { Mutex() }
    var host by remember { mutableStateOf(prefs.getString("host", "").orEmpty()) }
    var key by remember { mutableStateOf("") }
    var enabled by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Sinkronisasi belum aktif") }
    var retry by remember { mutableStateOf(0) }
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(enabled, menus, loaded, retry) {
        if (!enabled || !loaded) return@LaunchedEffect
        delay(500)
        val payload = try {
            withContext(Dispatchers.Default) { publicCatalog(menus) }
        } catch (e: IllegalArgumentException) {
            status = e.message ?: "Periksa data menu"
            return@LaunchedEffect
        }
        for (attempt in 0..3) {
            status = "Mengirim katalog…"
            try {
                val destination = host
                val credential = key
                withContext(Dispatchers.IO) {
                    sending.withLock {
                        val revision = prefs.getString("revision:$destination", null)
                        val next = publish(destination, credential, revision, payload)
                        prefs.edit().putString("host", destination)
                            .putString("revision:$destination", next).apply()
                    }
                }
                status = "Katalog tersinkron"
                return@LaunchedEffect
            } catch (error: CancellationException) {
                throw error
            } catch (_: CatalogConflict) {
                status = "Katalog server berbeda. Periksa versi pemilik sebelum melanjutkan."
                return@LaunchedEffect
            } catch (_: Unauthorized) {
                status = "Akses ditolak. Periksa kode pemilik."
                return@LaunchedEffect
            } catch (_: Exception) {
                status = "Belum tersinkron. Data tersimpan di HP."
                if (attempt < 3) delay(2000L shl attempt)
            }
        }
    }
    if (!visible) return
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Website pelanggan", style = MaterialTheme.typography.titleMedium)
            Text(status)
            if (enabled) {
                Row {
                    TextButton(onClick = { retry++ }) { Text("Kirim ulang") }
                    TextButton(onClick = { enabled = false; key = ""; status = "Sinkronisasi berhenti" }) {
                        Text("Putuskan")
                    }
                }
            } else if (!expanded) {
                TextButton(onClick = { expanded = true }) { Text("Hubungkan website") }
            } else {
                Text("Menu aktif dan foto akan dikirim ke situs ini selama sesi aplikasi.")
                OutlinedTextField(host, { host = it.trim().lowercase() }, singleLine = true,
                    label = { Text("Domain website tanpa https://") })
                OutlinedTextField(key, { key = it.trim() }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), label = { Text("Kode pemilik") })
                Button(onClick = { enabled = true; expanded = false },
                    enabled = host.matches(Regex("[a-z0-9][a-z0-9.-]*[.][a-z]{2,63}")) &&
                        key.matches(Regex("[a-f0-9]{64}")) && loaded) {
                    Text("Hubungkan dan kirim")
                }
            }
        }
    }
}
