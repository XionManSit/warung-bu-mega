package id.warungbmega

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Forest = Color(0xFF124C3B)
val Gold = Color(0xFFF6CB74)
val Cream = Color(0xFFFAF7EF)
val WarungColors = lightColorScheme(
    primary = Forest, onPrimary = Color.White,
    primaryContainer = Color(0xFFDDEEE3), onPrimaryContainer = Forest,
    secondary = Color(0xFF785119), secondaryContainer = Color(0xFFFCE8B9),
    onSecondaryContainer = Color(0xFF52360D), background = Cream,
    surface = Cream, surfaceContainer = Color.White, surfaceContainerLow = Color.White,
    onSurface = Color(0xFF193E32), onSurfaceVariant = Color(0xFF506159),
    outlineVariant = Color(0xFFE2E1D6)
)

@Composable
fun Bowl(modifier: Modifier, tint: Color = Forest) {
    Canvas(modifier) {
        val d = size.minDimension
        val x = (size.width - d) / 2
        val y = (size.height - d) / 2
        drawArc(tint, 0f, 180f, true, Offset(x + d * .09f, y + d * .16f), Size(d * .82f, d * .66f))
        drawLine(tint, Offset(x + d * .34f, y + d * .86f), Offset(x + d * .66f, y + d * .86f),
            d * .055f, StrokeCap.Round)
        for (i in 0..2) {
            drawArc(tint, 115f, 130f, false, Offset(x + d * (.30f + .17f * i), y + d * .14f),
                Size(d * .11f, d * .26f), style = Stroke(d * .045f, cap = StrokeCap.Round))
        }
    }
}

@Composable
fun WarungHeader() {
    Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Forest, Color(0xFF24654C))))
        .statusBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Bowl(Modifier.size(44.dp).background(Gold, CircleShape).padding(6.dp))
        Column {
            Text("Warung Bu Mega", fontFamily = FontFamily.Serif, fontSize = 24.sp,
                fontWeight = FontWeight.Bold, color = Color.White)
            Text("KASIR  •  KARE SAPI & KAMBING", color = Gold, fontSize = 10.sp, letterSpacing = 1.sp)
        }
    }
}

@Composable
fun WarungNav(tab: String, busy: Boolean, onSelect: (String) -> Unit) {
    val destinations = listOf("Kasir" to Icons.Default.ShoppingCart, "Menu" to Icons.Default.List,
        "Dapur" to Icons.Default.Notifications, "Riwayat" to Icons.Default.DateRange,
        "Laporan" to Icons.Default.Info)
    NavigationBar(containerColor = Color.White) {
        destinations.forEach { (name, image) ->
            NavigationBarItem(selected = tab == name, enabled = !busy,
                onClick = { onSelect(name) }, icon = { Icon(image, contentDescription = null) },
                label = { Text(name, fontSize = 11.sp, maxLines = 1) })
        }
    }
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}
