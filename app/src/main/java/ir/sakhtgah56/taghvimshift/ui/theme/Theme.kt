package ir.sakhtgah56.taghvimshift.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import ir.sakhtgah56.taghvimshift.R

private val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

/** پالت برگرفته از اپ مرجع: سرمه‌ای، فیروزه‌ای و کهربایی. */
object Palette {
    val Primary = Color(0xFF203A63)
    val PrimaryDark = Color(0xFF122541)
    val Secondary = Color(0xFF108B86)
    val Accent = Color(0xFFFFB457)
    val Surface = Color(0xFFF5F8FC)
    val SurfaceAlt = Color(0xFFEDF3FB)
    val TextPrimary = Color(0xFF182B45)
    val TextSecondary = Color(0xFF5F7188)
    val Holiday = Color(0xFFC84A64)
    val CardBorder = Color(0xFFDFE7F2)
    val HeroStart = Color(0xFF10243D)
    val HeroMid = Color(0xFF183B61)
    val HeroEnd = Color(0xFF175C73)
    val HeroLine = Color(0x66477E9B)
}

private val LightScheme = lightColorScheme(
    primary = Palette.Primary,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD8E3F5),
    onPrimaryContainer = Color(0xFF0B1B33),
    secondary = Palette.Secondary,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCDEDEB),
    onSecondaryContainer = Color(0xFF003733),
    tertiary = Color(0xFFB5791F),
    onTertiary = Color(0xFFFFFFFF),
    background = Palette.Surface,
    onBackground = Palette.TextPrimary,
    surface = Color(0xFFFFFFFF),
    onSurface = Palette.TextPrimary,
    surfaceVariant = Palette.SurfaceAlt,
    onSurfaceVariant = Palette.TextSecondary,
    outline = Color(0xFFB9C6D8),
    outlineVariant = Palette.CardBorder,
    error = Palette.Holiday,
    onError = Color(0xFFFFFFFF),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFA9C3EA),
    onPrimary = Color(0xFF0B1B33),
    primaryContainer = Color(0xFF23395C),
    onPrimaryContainer = Color(0xFFD8E3F5),
    secondary = Color(0xFF63C9C2),
    onSecondary = Color(0xFF00302D),
    secondaryContainer = Color(0xFF0A4A45),
    onSecondaryContainer = Color(0xFFCDEDEB),
    tertiary = Color(0xFFF0C07A),
    background = Color(0xFF0C1420),
    onBackground = Color(0xFFE3EAF4),
    surface = Color(0xFF121D2E),
    onSurface = Color(0xFFE3EAF4),
    surfaceVariant = Color(0xFF1B2A42),
    onSurfaceVariant = Color(0xFFA8B7CB),
    outline = Color(0xFF64758C),
    outlineVariant = Color(0xFF2A3A52),
    error = Color(0xFFF1A6B4),
    onError = Color(0xFF5C1020),
)

private fun Typography.withFontFamily(family: FontFamily): Typography = copy(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family),
)

@Composable
fun TaghvimShiftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = Typography().withFontFamily(Vazirmatn),
        content = content,
    )
}