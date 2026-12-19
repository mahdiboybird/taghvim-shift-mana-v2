package ir.sakhtgah56.taghvimshift.ui

import androidx.compose.ui.graphics.Color
import ir.sakhtgah56.taghvimshift.data.Backup
import ir.sakhtgah56.taghvimshift.data.Plan
import ir.sakhtgah56.taghvimshift.domain.Jalali
import java.util.Locale

/** تبدیل رقم‌های لاتین به فارسی. */
fun String.toFaDigits(): String = buildString(length) {
    for (ch in this@toFaDigits) {
        append(if (ch in '0'..'9') ('۰'.code + (ch - '0')).toChar() else ch)
    }
}

fun Int.toFa(): String = toString().toFaDigits()

/** ۳۶۰ → «۰۶:۰۰» */
fun minuteLabel(minute: Int): String {
    val m = ((minute % 1440) + 1440) % 1440
    val text = String.format(Locale.US, "%02d:%02d", m / 60, m % 60)
    return text.toFaDigits()
}

fun hoursMinutes(minutes: Long): String {
    val total = minutes.coerceAtLeast(0)
    val h = total / 60
    val m = total % 60
    return when {
        h > 0 && m > 0 -> "${h.toInt().toFa()} ساعت و ${m.toInt().toFa()} دقیقه"
        h > 0 -> "${h.toInt().toFa()} ساعت"
        else -> "${m.toInt().toFa()} دقیقه"
    }
}

fun jdateLabel(jdn: Int): String {
    val d = Jalali.jdate(jdn)
    return "${Jalali.WEEKDAY_NAMES[Jalali.weekday(jdn)]} ${d.day.toFa()} ${Jalali.MONTH_NAMES[d.month - 1]} ${d.year.toFa()}"
}

fun jdateShort(jdn: Int): String {
    val d = Jalali.jdate(jdn)
    return "${d.day.toFa()} ${Jalali.MONTH_NAMES[d.month - 1]}"
}

fun weekdayName(jdn: Int): String = Jalali.WEEKDAY_NAMES[Jalali.weekday(jdn)]

/** رنگ‌های فایل پشتیبان گاهی آلفا ندارند؛ اینجا آلفا کامل می‌شود. */
fun shiftColor(value: Int): Color {
    val argb = if ((value ushr 24) == 0) (value or (0xFF shl 24)) else value
    return Color(argb)
}

/** «۳ر · ۳ع · ۳ش · ۳ا» */
fun patternSummary(plan: Plan, backup: Backup): String {
    val pattern = plan.safePattern
    val parts = mutableListOf<String>()
    var i = 0
    while (i < pattern.size) {
        val code = pattern[i]
        var count = 1
        while (i + count < pattern.size && pattern[i + count] == code) count++
        val short = backup.type(code)?.shortTitle ?: code
        parts.add("${count.toFa()}$short")
        i += count
    }
    return parts.joinToString(" · ")
}

fun shiftTimeRange(startMinute: Int, endMinute: Int): String =
    "${minuteLabel(startMinute)} تا ${minuteLabel(endMinute)}"

/** برچسب کوتاهِ کامل برای خانه‌های تقویم: روز / عصر / شب / استراحت */
fun calendarShiftLabel(type: ir.sakhtgah56.taghvimshift.data.ShiftType?): String =
    when (type?.code?.uppercase()) {
        "D" -> "روز"
        "E" -> "عصر"
        "N" -> "شب"
        "O" -> "استراحت"
        else -> type?.shortTitle ?: ""
    }