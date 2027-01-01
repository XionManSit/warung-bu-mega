package id.warungbmega

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
internal fun PaymentDialog(
    lines: List<Line>,
    total: Long,
    method: String,
    cash: String,
    busy: Boolean,
    hasUnavailableItems: Boolean,
    message: String,
    onMethod: (String) -> Unit,
    onCash: (String) -> Unit,
    onRemove: (Line) -> Unit,
    onRemoveUnavailable: () -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val received = cash.toLongOrNull() ?: 0L
    val canConfirm = !busy && lines.isNotEmpty() && !hasUnavailableItems &&
        (method != "Tunai" || received >= total)

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = Ivory,
        title = { Text("Pembayaran") },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                lines.forEach { line ->
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(line.name, style = MaterialTheme.typography.titleSmall)
                            Text("${line.qty} × ${rp(line.price)}", color = MutedInk)
                        }
                        TextButton(enabled = !busy, onClick = { onRemove(line) },
                            contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text("Kurangi")
                        }
                    }
                }
                if (hasUnavailableItems) {
                    Text("Ada menu yang tidak tersedia.", color = MaterialTheme.colorScheme.error)
                    TextButton(enabled = !busy, onClick = onRemoveUnavailable) { Text("Hapus menu tersebut") }
                }
                HorizontalDivider(color = WarmBorder)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Total", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    Text(rp(total), style = MaterialTheme.typography.titleLarge, color = Maroon)
                }
                Row(Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Tunai", "QRIS", "Transfer").forEach { option ->
                        FilterChip(selected = method == option, enabled = !busy,
                            onClick = { onMethod(option) }, label = { Text(option) })
                    }
                }
                if (method == "Tunai") {
                    OutlinedTextField(
                        value = cash,
                        onValueChange = { value -> onCash(value.filter { it in '0'..'9' }.take(15)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = RupiahInput,
                        label = { Text("Uang diterima") },
                        prefix = { Text("Rp ") },
                        enabled = !busy,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Kembalian ${rp((received - total).coerceAtLeast(0))}", color = MutedInk)
                } else {
                    Text("Pastikan pembayaran sudah diterima sebelum menyimpan.", color = MutedInk)
                }
                if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.error)
                TextButton(enabled = !busy, onClick = onClear) { Text("Kosongkan pesanan") }
            }
        },
        confirmButton = {
            Button(enabled = canConfirm, onClick = onConfirm) {
                Text(if (busy) "Menyimpan…" else "Konfirmasi bayar")
            }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Kembali") } }
    )
}
