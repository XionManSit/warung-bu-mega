package id.warungbmega

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val Maroon = Color(0xFF703744)
internal val Gold = Color(0xFFC49A5B)
internal val WarmBackground = Color(0xFFF8F4EE)
internal val Ivory = Color(0xFFFFFDFA)
internal val Ink = Color(0xFF2B211C)
internal val MutedInk = Color(0xFF66534A)
internal val WarmBorder = Color(0xFFE8DCD1)
internal val WarmTile = Color(0xFFF2E7DC)

val WarungColors = lightColorScheme(
    primary = Maroon, onPrimary = Color.White,
    primaryContainer = Color(0xFFF3E0E3), onPrimaryContainer = Maroon,
    secondary = MutedInk, secondaryContainer = Color(0xFFF0E1CF), onSecondaryContainer = Ink,
    tertiary = Color(0xFF74511D), tertiaryContainer = Color(0xFFF5E8D4), onTertiaryContainer = Color(0xFF553B19),
    background = WarmBackground, onBackground = Ink,
    surface = Ivory, onSurface = Ink, onSurfaceVariant = MutedInk,
    surfaceContainerLowest = Ivory, surfaceContainerLow = Ivory,
    surfaceContainer = Color(0xFFF5EDE5), surfaceContainerHigh = WarmTile,
    surfaceContainerHighest = WarmBorder,
    outline = Color(0xFF856E62), outlineVariant = WarmBorder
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
fun Bowl(modifier: Modifier, tint: Color = Maroon) {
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
    Column(Modifier.fillMaxWidth().background(Ivory).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Image(painterResource(R.drawable.warung_mark), null, Modifier.size(42.dp))
            Text("Warung Bu Mega", color = Ink, fontFamily = FontFamily.Serif,
                fontSize = 23.sp, fontWeight = FontWeight.Bold)
        }
        HorizontalDivider(color = WarmBorder)
    }
}

@Composable
internal fun CartBar(quantity: Int, total: Long, busy: Boolean, onPay: () -> Unit) {
    Surface(color = Ivory, modifier = Modifier.fillMaxWidth()) {
        Column {
            HorizontalDivider(color = WarmBorder)
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("$quantity item", style = MaterialTheme.typography.labelMedium, color = MutedInk)
                    Text(rp(total), style = MaterialTheme.typography.titleLarge, color = Ink)
                }
                Button(onClick = onPay, enabled = !busy) { Text("Bayar") }
            }
        }
    }
}

@Composable
fun WarungNav(tab: String, busy: Boolean, onSelect: (String) -> Unit) {
    val destinations = listOf("Kasir" to Icons.Default.ShoppingCart, "Menu" to Icons.AutoMirrored.Filled.List,
        "Dapur" to Icons.Default.Notifications, "Riwayat" to Icons.Default.DateRange,
        "Laporan" to Icons.Default.Info)
    NavigationBar(containerColor = Ivory, contentColor = Ink) {
        destinations.forEach { (name, image) ->
            NavigationBarItem(selected = tab == name, enabled = !busy,
                onClick = { onSelect(name) }, icon = { Icon(image, contentDescription = null) },
                label = { Text(name, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer, selectedIconColor = Maroon,
                    selectedTextColor = Maroon, unselectedIconColor = MutedInk,
                    unselectedTextColor = MutedInk
                ))
        }
    }
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(18.dp), color = Ivory, modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, WarmBorder)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
internal fun StatusLabel(label: String, emphasized: Boolean = false) {
    Surface(
        color = if (emphasized) MaterialTheme.colorScheme.primaryContainer else WarmTile,
        contentColor = if (emphasized) Maroon else MutedInk,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(label, Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}
