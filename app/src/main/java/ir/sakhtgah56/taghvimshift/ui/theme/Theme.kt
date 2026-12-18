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

private val LightScheme = lightColorScheme(
    primary = Color(0xFF0F5F52),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCFEDE4),
    onPrimaryContainer = Color(0xFF00201A),
    secondary = Color(0xFF7A5C2E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF3E3C6),
    onSecondaryContainer = Color(0xFF281A00),
    tertiary = Color(0xFF3F5F8A),
    background = Color(0xFFF7F5EF),
    onBackground = Color(0xFF1B1F1D),
    surface = Color(0xFFFFFDF8),
    onSurface = Color(0xFF1B1F1D),
    surfaceVariant = Color(0xFFE7EAE5),
    onSurfaceVariant = Color(0xFF454A47),
    outline = Color(0xFF8F9993),
    outlineVariant = Color(0xFFD3D8D3),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF94D9C8),
    onPrimary = Color(0xFF00382E),
    primaryContainer = Color(0xFF0B4A40),
    onPrimaryContainer = Color(0xFFCFEDE4),
    secondary = Color(0xFFE8C08A),
    onSecondary = Color(0xFF412D00),
    secondaryContainer = Color(0xFF5C4415),
    onSecondaryContainer = Color(0xFFF3E3C6),
    tertiary = Color(0xFFA9C4EE),
    background = Color(0xFF101413),
    onBackground = Color(0xFFE3E6E3),
    surface = Color(0xFF161B19),
    onSurface = Color(0xFFE3E6E3),
    surfaceVariant = Color(0xFF2A302D),
    onSurfaceVariant = Color(0xFFC1C8C4),
    outline = Color(0xFF6C7570),
    outlineVariant = Color(0xFF3C433F),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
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