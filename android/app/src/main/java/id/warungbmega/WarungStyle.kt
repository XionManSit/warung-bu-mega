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

internal val Turmeric = Color(0xFFFFC83D)
internal val SoftTurmeric = Color(0xFFFFF3CF)
internal val ScreenBackground = Color(0xFFF8F9FA)
internal val Paper = Color.White
internal val Ink = Color(0xFF16171A)
internal val MutedInk = Color(0xFF5D626B)
internal val LineColor = Color(0xFFE3E4E7)
internal val MutedSurface = Color(0xFFF4F5F7)

val WarungColors = lightColorScheme(
    primary = Ink, onPrimary = Paper,
    primaryContainer = SoftTurmeric, onPrimaryContainer = Ink,
    secondary = MutedInk, secondaryContainer = MutedSurface, onSecondaryContainer = Ink,
    tertiary = Color(0xFF705100), tertiaryContainer = SoftTurmeric, onTertiaryContainer = Ink,
    background = ScreenBackground, onBackground = Ink,
    surface = Paper, onSurface = Ink, onSurfaceVariant = MutedInk,
    surfaceContainerLowest = Paper, surfaceContainerLow = Paper,
    surfaceContainer = MutedSurface, surfaceContainerHigh = Color(0xFFEBEDF0),
    surfaceContainerHighest = LineColor,
    outline = Color(0xFF737984), outlineVariant = LineColor
)

@Composable
internal fun primaryActionColors() =
    ButtonDefaults.buttonColors(containerColor = Turmeric, contentColor = Ink)

@Composable
internal fun selectionChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = MutedSurface, labelColor = Ink,
    selectedContainerColor = Ink, selectedLabelColor = Paper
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
fun Bowl(modifier: Modifier, tint: Color = Ink) {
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
    Column(Modifier.fillMaxWidth().background(Paper).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Image(painterResource(R.drawable.warung_mark), null,
                Modifier.size(38.dp).background(Turmeric, RoundedCornerShape(11.dp)))
            Text("Warung Bu Mega", color = Ink, fontFamily = FontFamily.SansSerif,
                fontSize = 21.sp, fontWeight = FontWeight.Bold)
        }
        HorizontalDivider(color = LineColor)
    }
}

@Composable
internal fun CartBar(quantity: Int, total: Long, busy: Boolean, onPay: () -> Unit) {
    Surface(color = Paper, modifier = Modifier.fillMaxWidth()) {
        Column {
            Surface(color = Ink, contentColor = Paper, shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("$quantity item", style = MaterialTheme.typography.labelMedium, color = Color(0xFFD6D7DA))
                        Text(rp(total), style = MaterialTheme.typography.titleLarge)
                    }
                    Button(onClick = onPay, enabled = !busy, colors = primaryActionColors(),
                        shape = RoundedCornerShape(13.dp)) { Text("Bayar") }
                }
            }
            HorizontalDivider(color = LineColor)
        }
    }
}

@Composable
fun WarungNav(tab: String, busy: Boolean, onSelect: (String) -> Unit) {
    val destinations = listOf("Kasir" to Icons.Default.ShoppingCart, "Menu" to Icons.AutoMirrored.Filled.List,
        "Dapur" to Icons.Default.Notifications, "Riwayat" to Icons.Default.DateRange,
        "Laporan" to Icons.Default.Info)
    NavigationBar(containerColor = Paper, contentColor = Ink) {
        destinations.forEach { (name, image) ->
            NavigationBarItem(selected = tab == name, enabled = !busy,
                onClick = { onSelect(name) }, icon = { Icon(image, contentDescription = null) },
                label = { Text(name, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer, selectedIconColor = Ink,
                    selectedTextColor = Ink, unselectedIconColor = MutedInk,
                    unselectedTextColor = MutedInk
                ))
        }
    }
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(18.dp), color = Paper, modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, LineColor)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
internal fun StatusLabel(label: String, emphasized: Boolean = false) {
    Surface(
        color = if (emphasized) MaterialTheme.colorScheme.primaryContainer else MutedSurface,
        contentColor = if (emphasized) Ink else MutedInk,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(label, Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}
