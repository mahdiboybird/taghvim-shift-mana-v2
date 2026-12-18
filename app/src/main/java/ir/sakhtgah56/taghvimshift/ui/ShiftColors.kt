package ir.sakhtgah56.taghvimshift.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import ir.sakhtgah56.taghvimshift.data.ShiftType

/**
 * پالت رنگی دست‌چین‌شده برای شیفت‌ها؛ در تم روشن و تاریک هر دو خوانا است.
 * اگر کد شیفت ناشناخته باشد، رنگ خود فایل پشتیبان استفاده می‌شود.
 */
@Composable
fun shiftAccent(code: String?, fallback: Int): Color {
    val dark = isSystemInDarkTheme()
    return when (code?.uppercase()) {
        "D" -> if (dark) Color(0xFFF0BE63) else Color(0xFFB57A12)
        "E" -> if (dark) Color(0xFFEF9BB1) else Color(0xFFAE4361)
        "N" -> if (dark) Color(0xFFA6B4F0) else Color(0xFF43539F)
        "O" -> if (dark) Color(0xFFA9BBB4) else Color(0xFF5E7169)
        else -> shiftColor(fallback)
    }
}

@Composable
fun shiftAccent(type: ShiftType?): Color =
    shiftAccent(type?.code, type?.color ?: 0xFF8F9993.toInt())