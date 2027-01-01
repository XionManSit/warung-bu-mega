package id.warungbmega

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

class ReceiptImageProvider : FileProvider()

private data class ReceiptImage(val file: File, val preview: Bitmap)

@Composable
internal fun ReceiptDialog(sale: Sale, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var shareFailed by remember(sale.id) { mutableStateOf(false) }
    val result by produceState<Result<ReceiptImage>?>(initialValue = null, sale.id) {
        value = try {
            Result.success(withContext(Dispatchers.IO) { renderReceipt(context, sale) })
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }
    }
    val receipt = result?.getOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Struk pembayaran") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 500.dp).verticalScroll(rememberScrollState())) {
                when {
                    receipt != null -> Image(receipt.preview.asImageBitmap(), "Gambar struk pembayaran",
                        modifier = Modifier.fillMaxWidth())
                    result == null -> Text("Menyiapkan gambar…")
                    else -> Text("Gambar struk belum bisa dibuat. Transaksi tetap tersimpan.")
                }
                if (shareFailed) Text("Tidak ada aplikasi untuk membuka gambar struk.")
            }
        },
        confirmButton = {
            TextButton(enabled = receipt != null, onClick = {
                val file = receipt?.file ?: return@TextButton
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.receipts", file)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData.newUri(context.contentResolver, "Struk Warung Bu Mega", uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                try {
                    context.startActivity(Intent.createChooser(intent, "Bagikan gambar struk"))
                } catch (_: android.content.ActivityNotFoundException) {
                    shareFailed = true
                }
            }) { Text("Bagikan gambar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}

private fun renderReceipt(context: Context, sale: Sale): ReceiptImage {
    val width = 640
    val margin = 42
    val full = width - 2 * margin
    val ink = Ink.toArgb()
    val brand = Maroon.toArgb()
    val muted = MutedInk.toArgb()
    val cream = Ivory.toArgb()
    val border = WarmBorder.toArgb()
    val draw = mutableListOf<(Canvas) -> Unit>()
    val brush = Paint(Paint.ANTI_ALIAS_FLAG)
    var y = 32

    fun text(value: String, size: Float, color: Int, bold: Boolean, space: Int,
             alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL, serif: Boolean = false): StaticLayout {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = when {
                serif -> Typeface.create(Typeface.SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
                bold -> Typeface.DEFAULT_BOLD
                else -> Typeface.DEFAULT
            }
        }
        return StaticLayout.Builder.obtain(value, 0, value.length, paint, space)
            .setAlignment(alignment).setIncludePad(false).build()
    }

    fun queue(layout: StaticLayout, left: Int, top: Int) {
        draw += { canvas ->
            canvas.save()
            canvas.translate(left.toFloat(), top.toFloat())
            layout.draw(canvas)
            canvas.restore()
        }
    }

    fun center(value: String, size: Float, color: Int, bold: Boolean = false, serif: Boolean = false) {
        val layout = text(value, size, color, bold, full, Layout.Alignment.ALIGN_CENTER, serif = serif)
        queue(layout, margin, y)
        y += layout.height + 9
    }

    fun row(label: String, value: String, total: Boolean = false) {
        val leftWidth = full / 2 - 8
        val left = text(label, if (total) 25f else 21f, if (total) ink else muted, total, leftWidth)
        val right = text(value, if (total) 34f else 22f, if (total) brand else ink, true,
            full - leftWidth - 16, Layout.Alignment.ALIGN_OPPOSITE)
        val height = maxOf(left.height, right.height)
        queue(left, margin, y + (height - left.height) / 2)
        queue(right, margin + leftWidth + 16, y + (height - right.height) / 2)
        y += height + if (total) 24 else 12
    }

    fun rule() {
        y += 9
        val top = y.toFloat()
        draw += { canvas ->
            brush.color = border
            brush.strokeWidth = 2f
            canvas.drawLine(margin.toFloat(), top, (width - margin).toFloat(), top, brush)
        }
        y += 22
    }

    val mark = requireNotNull(ContextCompat.getDrawable(context, R.drawable.warung_mark)).mutate()
    val logoSize = 68
    val logoStart = (width - logoSize) / 2
    val logoTop = y
    mark.setBounds(logoStart, logoTop, logoStart + logoSize, logoTop + logoSize)
    draw += { canvas ->
        brush.color = brand
        canvas.drawRoundRect(logoStart.toFloat(), logoTop.toFloat(), (logoStart + logoSize).toFloat(),
            (logoTop + logoSize).toFloat(), 18f, 18f, brush)
        mark.draw(canvas)
    }
    y += logoSize + 14
    center("Warung Bu Mega", 35f, ink, bold = true, serif = true)
    center("Jl. Kebalen Wetan No. 79A, Surabaya", 19f, muted)
    y += 12
    row("Struk #${sale.id.take(8).uppercase(Locale.ROOT)}",
        SimpleDateFormat("dd/MM/yy HH.mm", Locale("id", "ID")).format(Date(sale.createdAt)))
    rule()

    val items = JSONArray(sale.itemsJson)
    for (index in 0 until items.length()) {
        val item = items.getJSONObject(index)
        val quantity = item.getInt("qty")
        val price = item.getLong("price")
        val leftWidth = full * 3 / 5
        val name = text(item.getString("name"), 23f, ink, true, leftWidth)
        val subtotal = text(rp(Math.multiplyExact(price, quantity.toLong())), 23f, ink, true,
            full - leftWidth - 12, Layout.Alignment.ALIGN_OPPOSITE)
        queue(name, margin, y)
        queue(subtotal, margin + leftWidth + 12, y)
        y += maxOf(name.height, subtotal.height) + 4
        val detail = text("$quantity × ${rp(price)}", 19f, muted, false, full)
        queue(detail, margin, y)
        y += detail.height + 16
        require(y < 14_000)
    }

    rule()
    row("Total", rp(sale.total), total = true)
    row(sale.method, rp(sale.received))
    if (sale.method == "Tunai") row("Kembalian", rp(sale.changeDue))
    y += 12
    center("Terima kasih sudah mampir!", 21f, brand, bold = true)

    val bitmap = Bitmap.createBitmap(width, y + 26, Bitmap.Config.ARGB_8888)
    val directory = File(context.cacheDir, "receipts").apply { mkdirs() }
    directory.listFiles()?.filter { it.lastModified() < System.currentTimeMillis() - 86_400_000L }
        ?.forEach { it.delete() }
    val file = File.createTempFile("Struk-${sale.id.take(8)}-", ".png", directory)
    try {
        val canvas = Canvas(bitmap)
        canvas.drawColor(cream)
        draw.forEach { it(canvas) }
        file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        val preview = if (bitmap.height > 1800) {
            Bitmap.createScaledBitmap(bitmap, (width * 1800 / bitmap.height).coerceAtLeast(1), 1800, true)
                .also { bitmap.recycle() }
        } else bitmap
        return ReceiptImage(file, preview)
    } catch (failure: Exception) {
        bitmap.recycle()
        file.delete()
        throw failure
    }
}
