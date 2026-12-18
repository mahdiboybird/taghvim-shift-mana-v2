package ir.sakhtgah56.taghvimshift.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import ir.sakhtgah56.taghvimshift.data.ShiftType

/**
 * رنگ شیفت‌ها، هم‌رنگ اپ مرجع:
 * روزکار کهربایی، عصرکار بنفش، شب‌کار آبی، استراحت فیروزه‌ای.
 */
@Composable
fun shiftAccent(code: String?, fallback: Int): Color {
    val dark = isSystemInDarkTheme()
    return when (code?.uppercase()) {
        "D" -> if (dark) Color(0xFFFFC978) else Color(0xFFFFB457)
        "E" -> if (dark) Color(0xFFC39CE6) else Color(0xFFA36BD2)
        "N" -> if (dark) Color(0xFF93A6EA) else Color(0xFF6378D9)
        "O" -> if (dark) Color(0xFF4FC0B8) else Color(0xFF108B86)
        else -> shiftColor(fallback)
    }
}

@Composable
fun shiftAccent(type: ShiftType?): Color =
    shiftAccent(type?.code, type?.color ?: 0xFF8F9993.toInt())

/** رنگ متن روی چیپ روشن شیفت. */
@Composable
fun shiftInk(code: String?): Color = when (code?.uppercase()) {
    "D" -> Color(0xFF7A4E00)
    "E" -> Color(0xFF5E3483)
    "N" -> Color(0xFF2C3C86)
    "O" -> Color(0xFF00635F)
    else -> Color(0xFF163D42)
}