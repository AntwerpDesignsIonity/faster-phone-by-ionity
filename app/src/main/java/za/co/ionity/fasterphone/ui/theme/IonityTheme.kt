package za.co.ionity.fasterphone.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Exact visual design tokens extracted from https://www.ionity.co.za & https://index.ionity.co.za
 */
object IonityColors {
    val Bg = Color(0xFF07080D)
    val Bg2 = Color(0xFF0A0B12)
    val Surface = Color(0xFF0E1018)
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
    val SurfaceGradient = Brush.verticalGradient(listOf(Surface, Bg2))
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
    surface = IonityColors.Surface,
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
        letterSpacing = 1.2.sp,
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
        letterSpacing = 0.9.sp,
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

@Composable
fun IonityGlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = IonityColors.LineStrong,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(IonityColors.SurfaceGradient)
            .border(BorderStroke(1.dp, accentColor), shape)
            .padding(16.dp)
    ) {
        Column(content = content)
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
        verticalAlignment = Alignment.CenterVertically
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
        border = BorderStroke(1.dp, color.copy(alpha = 0.42f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = color
        )
    }
}
