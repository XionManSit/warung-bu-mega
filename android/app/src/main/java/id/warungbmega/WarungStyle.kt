package id.warungbmega

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Forest = Color(0xFF103F32)
val Gold = Color(0xFFF1CE82)
val Cream = Color(0xFFF6F4EE)
val WarungColors = lightColorScheme(
    primary = Forest, onPrimary = Color.White,
    primaryContainer = Color(0xFFE0EFE7), onPrimaryContainer = Color(0xFF0C3328),
    secondary = Color(0xFF684A16), secondaryContainer = Color(0xFFF6E3B5),
    onSecondaryContainer = Color(0xFF422E0D), background = Cream,
    onBackground = Color(0xFF18241F),
    surface = Color.White, surfaceContainer = Color(0xFFEEEBE2),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White,
    surfaceContainerHigh = Color(0xFFF7F5EF), surfaceContainerHighest = Color(0xFFECE8DD),
    onSurface = Color(0xFF18241F), onSurfaceVariant = Color(0xFF46554D),
    outline = Color(0xFF657269), outlineVariant = Color(0xFFD7DBD2)
)

private val baseTypography = Typography()
val WarungTypography = Typography(
    headlineSmall = baseTypography.headlineSmall.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold),
    titleLarge = baseTypography.titleLarge.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold),
    titleMedium = baseTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = baseTypography.bodyLarge.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium),
    bodyMedium = baseTypography.bodyMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium),
    bodySmall = baseTypography.bodySmall.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium),
    labelLarge = baseTypography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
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
    Column(Modifier.fillMaxWidth().background(Color(0xFF0C3228)).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Image(painterResource(R.drawable.warung_mark), null, Modifier.size(42.dp))
            Text("Warung Bu Mega", color = Color.White, fontFamily = FontFamily.Serif,
                fontSize = 23.sp, fontWeight = FontWeight.Bold)
        }
        HorizontalDivider(color = Gold.copy(alpha = 0.45f))
    }
}

@Composable
fun CashierBanner(itemCount: Int, total: String) {
    Surface(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, Color(0xFFAD884C))) {
        Row(
            Modifier.background(Brush.horizontalGradient(listOf(Color(0xFF0B3026), Color(0xFF205645))))
                .padding(start = 19.dp, end = 9.dp, top = 15.dp, bottom = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Pesanan baru", color = Color.White, fontFamily = FontFamily.Serif,
                    fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(if (itemCount == 0) "Kare sapi & kambing" else "$itemCount porsi · $total",
                    color = Gold, style = MaterialTheme.typography.bodyMedium)
            }
            Image(painterResource(R.drawable.warung_mark), null, Modifier.size(74.dp))
        }
    }
}

@Composable
fun WarungNav(tab: String, busy: Boolean, onSelect: (String) -> Unit) {
    val destinations = listOf("Kasir" to Icons.Default.ShoppingCart, "Menu" to Icons.Default.List,
        "Dapur" to Icons.Default.Notifications, "Riwayat" to Icons.Default.DateRange,
        "Laporan" to Icons.Default.Info)
    NavigationBar(containerColor = Color(0xFF0C3228), contentColor = Color.White) {
        destinations.forEach { (name, image) ->
            NavigationBarItem(selected = tab == name, enabled = !busy,
                onClick = { onSelect(name) }, icon = { Icon(image, contentDescription = null) },
                label = { Text(name, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = Gold, selectedIconColor = Color(0xFF173B2F),
                    selectedTextColor = Gold, unselectedIconColor = Color(0xFFC6D8CF),
                    unselectedTextColor = Color(0xFFE2EEE7)
                ))
        }
    }
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}
