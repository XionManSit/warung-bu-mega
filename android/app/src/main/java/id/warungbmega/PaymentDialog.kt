package id.warungbmega

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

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

    Dialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = true
                isAppearanceLightNavigationBars = true
            }
            if (android.os.Build.VERSION.SDK_INT < 26) window.navigationBarColor = Ink.toArgb()
        }
        Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
            Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().fillMaxHeight()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(enabled = !busy, onClick = onDismiss) { Text("Kembali") }
                        Text("Pembayaran", style = MaterialTheme.typography.titleMedium)
                    }
                    HorizontalDivider(color = LineColor)
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Ringkasan pesanan", style = MaterialTheme.typography.headlineSmall)
                        lines.forEach { line ->
                            PaymentItem(line, busy, onRemove)
                        }
                        if (hasUnavailableItems) {
                            Text("Ada menu yang tidak tersedia.", color = MaterialTheme.colorScheme.error)
                            TextButton(enabled = !busy, onClick = onRemoveUnavailable) { Text("Hapus menu tersebut") }
                        }
                        HorizontalDivider(color = LineColor)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Total", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                            Text(rp(total), style = MaterialTheme.typography.titleLarge)
                        }
                        Row(Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val colors = selectionChipColors()
                            listOf("Tunai", "QRIS", "Transfer").forEach { option ->
                                FilterChip(selected = method == option, enabled = !busy, colors = colors,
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
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Kembalian", Modifier.weight(1f), color = MutedInk)
                                Text(rp((received - total).coerceAtLeast(0)), fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text("Pastikan pembayaran sudah diterima sebelum menyimpan.", color = MutedInk)
                        }
                        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.error)
                        TextButton(enabled = !busy, onClick = onClear) { Text("Kosongkan pesanan") }
                    }
                    HorizontalDivider(color = LineColor)
                    Button(
                        enabled = canConfirm, onClick = onConfirm, colors = primaryActionColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)
                            .heightIn(min = 52.dp)
                    ) {
                        Text(if (busy) "Menyimpan…" else "Konfirmasi bayar")
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentItem(line: Line, busy: Boolean, onRemove: (Line) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(line.name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            Text(rp(line.price * line.qty), fontWeight = FontWeight.SemiBold)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("${line.qty} × ${rp(line.price)}", Modifier.weight(1f), color = MutedInk)
            TextButton(enabled = !busy, onClick = { onRemove(line) }) { Text("Kurangi") }
        }
    }
}
