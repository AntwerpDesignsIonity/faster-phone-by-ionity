package za.co.ionity.fasterphone.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Authentic design tokens extracted from https://www.ionity.co.za & https://index.ionity.co.za
 * (Ionity Obsidian Glass visual language — Policy 986 AED)
 */
object IonityColors {
    val Bg = Color(0xFF07080D)
    val Bg2 = Color(0xFF0A0B12)
    val Surface = Color(0xD90E1018) // translucent obsidian glass over ambient grid
    val SurfaceSolid = Color(0xFF0E1018)
    val Surface2 = Color(0xFF12141F)
    val Blue = Color(0xFF0079E3)
    val BlueDeep = Color(0xFF0A51AB)
    val Cyan = Color(0xFF00D2FF)
    val Ice = Color(0xFF9FD8FF)
    val Orange = Color(0xFFFF9500)
    val Amber = Color(0xFFFFB23E)
    val Violet = Color(0xFF7A5CFF)
    val Good = Color(0xFF2BE5A0)
    val Warn = Color(0xFFFF9500)
    val Bad = Color(0xFFFF2828)
    val Text = Color(0xFFEEF2FB)
    val Muted = Color(0xFF9AA8C4)
    val Faint = Color(0xFF63708A)
    val Line = Color(0x16FFFFFF)
    val LineStrong = Color(0x4778AAFF)

    val PrimaryGradient = Brush.linearGradient(listOf(Blue, Cyan))
    val BiAccentGradient = Brush.linearGradient(listOf(Blue, Cyan, Orange))
    val WarmGradient = Brush.linearGradient(listOf(Orange, Amber))
    val SurfaceGradient = Brush.verticalGradient(
        listOf(
            Color(0xE610131E),
            Color(0xE00A0B12)
        )
    )
}

private val IonityDarkColorScheme = darkColorScheme(
    primary = IonityColors.Cyan,
    onPrimary = IonityColors.Bg,
    secondary = IonityColors.Blue,
    onSecondary = IonityColors.Text,
    tertiary = IonityColors.Orange,
    onTertiary = IonityColors.Bg,
    background = IonityColors.Bg,
    onBackground = IonityColors.Text,
    surface = IonityColors.SurfaceSolid,
    onSurface = IonityColors.Text,
    surfaceVariant = IonityColors.Surface2,
    onSurfaceVariant = IonityColors.Muted,
    outline = IonityColors.LineStrong,
    error = IonityColors.Bad,
    onError = IonityColors.Text
)

private val IonityTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        letterSpacing = 1.4.sp,
        color = IonityColors.Text
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        letterSpacing = 0.4.sp,
        color = IonityColors.Text
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        color = IonityColors.Muted
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        letterSpacing = 1.0.sp,
        color = IonityColors.Cyan
    )
)

@Composable
fun IonityTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = IonityDarkColorScheme,
        typography = IonityTypography,
        content = content
    )
}

enum class IonitySegment(
    val primaryGlow: Color,
    val secondaryGlow: Color,
    val gridTint: Color,
    val orbitTint: Color
) {
    BOOST(
        primaryGlow = Color(0x300079E3),
        secondaryGlow = Color(0x2600D2FF),
        gridTint = Color(0x0E78AAFF),
        orbitTint = Color(0x1800D2FF)
    ),
    CLEAN(
        primaryGlow = Color(0x2A0079E3),
        secondaryGlow = Color(0x222BE5A0),
        gridTint = Color(0x0C2BE5A0),
        orbitTint = Color(0x162BE5A0)
    ),
    SHIELD(
        primaryGlow = Color(0x2C7A5CFF),
        secondaryGlow = Color(0x2400D2FF),
        gridTint = Color(0x0E7A5CFF),
        orbitTint = Color(0x1800D2FF)
    ),
    VPN(
        primaryGlow = Color(0x300A51AB),
        secondaryGlow = Color(0x24FF9500),
        gridTint = Color(0x0E00D2FF),
        orbitTint = Color(0x1AFF9500)
    ),
    DOCTOR(
        primaryGlow = Color(0x2A00D2FF),
        secondaryGlow = Color(0x20FF9500),
        gridTint = Color(0x0D78AAFF),
        orbitTint = Color(0x169FD8FF)
    )
}

/**
 * Signature www.ionity.co.za uniform segment backdrop:
 * - #07080D obsidian void with subtle CRT-glass inner frame lip
 * - Segment-tuned radial blue/cyan/violet/emerald/amber glows
 * - Crisp 44dp blueprint coordinate grid (matching .bg-grid)
 * - Concentric orbital rings (matching .orbit-field)
 */
@Composable
fun IonityBackdrop(
    segment: IonitySegment = IonitySegment.BOOST,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(IonityColors.Bg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(segment.primaryGlow, Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.12f),
                    radius = size.maxDimension * 0.48f
                ),
                center = Offset(size.width * 0.14f, size.height * 0.12f),
                radius = size.maxDimension * 0.48f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(segment.secondaryGlow, Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.24f),
                    radius = size.maxDimension * 0.42f
                ),
                center = Offset(size.width * 0.88f, size.height * 0.24f),
                radius = size.maxDimension * 0.42f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(segment.primaryGlow.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.50f, size.height * 0.90f),
                    radius = size.maxDimension * 0.46f
                ),
                center = Offset(size.width * 0.50f, size.height * 0.90f),
                radius = size.maxDimension * 0.46f
            )

            // Uniform 44dp blueprint coordinate grid (.bg-grid)
            val step = 44.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(segment.gridTint, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(segment.gridTint, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }

            // Concentric orbital field arcs (.orbit-field)
            val orbitCenter = Offset(size.width * 0.5f, size.height * 0.20f)
            listOf(0.30f, 0.50f, 0.72f).forEachIndexed { i, factor ->
                drawCircle(
                    color = segment.orbitTint,
                    radius = size.width * factor,
                    center = orbitCenter,
                    style = Stroke(width = if (i == 0) 1.3f else 0.8f)
                )
            }
        }
        content()
    }
}

@Composable
fun IonityGlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = IonityColors.LineStrong,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val borderBrush = Brush.verticalGradient(
        listOf(
            accentColor.copy(alpha = 0.75f),
            IonityColors.Line
        )
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(IonityColors.SurfaceGradient)
            .border(BorderStroke(1.dp, borderBrush), shape)
            .padding(16.dp)
    ) {
        Column(content = content)
    }
}

@Composable
fun IonityGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    brush: Brush = IonityColors.PrimaryGradient
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (enabled) brush else Brush.linearGradient(listOf(IonityColors.Surface2, IonityColors.Surface2)))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            letterSpacing = 0.6.sp,
            color = if (enabled) IonityColors.Bg else IonityColors.Faint
        )
    }
}

@Composable
fun IonitySectionHeader(
    kicker: String,
    title: String,
    badge: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = kicker.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = IonityColors.Cyan
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold),
                color = IonityColors.Text
            )
        }
        if (badge != null) {
            Spacer(modifier = Modifier.width(8.dp))
            IonityPill(text = badge)
        }
    }
}

@Composable
fun IonityPill(
    text: String,
    color: Color = IonityColors.Cyan
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = color
        )
    }
}
