package ir.sakhtgah56.taghvimshift.domain

import android.icu.util.Calendar as ICUCalendar
import android.icu.util.PersianCalendar
import android.icu.util.ULocale
import java.time.LocalDate
import java.util.TimeZone

/** تاریخ جلالی (شمسی). */
data class JDate(val year: Int, val month: Int, val day: Int) : Comparable<JDate> {
    override fun compareTo(other: JDate): Int =
        compareValuesBy(this, other, { it.year }, { it.month }, { it.day })
}

/**
 * تمام محاسبات تقویم روی «شمارهٔ روز جولین» (JDN) انجام می‌شود؛ همان عددی که در فایل پشتیبان
 * به‌عنوان anchorJdn ذخیره شده است.
 */
object Jalali {

    const val EPOCH_JDN = 2440588
    private const val DAY_MS = 86_400_000L

    val MONTH_NAMES = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
    )

    /** ایندکس ۰ = شنبه … ۶ = جمعه */
    val WEEKDAY_NAMES = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")
    val WEEKDAY_SHORT = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

    private val locale = ULocale("fa_IR@calendar=persian")
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun newCalendar(): PersianCalendar = PersianCalendar(utc, locale)

    fun jdnOf(date: LocalDate): Int = (date.toEpochDay() + EPOCH_JDN).toInt()

    fun todayJdn(): Int = jdnOf(LocalDate.now())

    fun localDate(jdn: Int): LocalDate = LocalDate.ofEpochDay(jdn.toLong() - EPOCH_JDN)

    fun jdnOf(year: Int, month: Int, day: Int): Int {
        val c = newCalendar()
        c.clear()
        c.set(year, month - 1, day, 12, 0, 0)
        val epochDay = Math.floorDiv(c.timeInMillis, DAY_MS)
        return (epochDay + EPOCH_JDN).toInt()
    }

    fun jdate(jdn: Int): JDate {
        val c = newCalendar()
        c.timeInMillis = (jdn.toLong() - EPOCH_JDN) * DAY_MS
        return JDate(
            year = c.get(ICUCalendar.YEAR),
            month = c.get(ICUCalendar.MONTH) + 1,
            day = c.get(ICUCalendar.DAY_OF_MONTH),
        )
    }

    /** ۰ = شنبه … ۶ = جمعه */
    fun weekday(jdn: Int): Int {
        val c = newCalendar()
        c.timeInMillis = (jdn.toLong() - EPOCH_JDN) * DAY_MS
        return c.get(ICUCalendar.DAY_OF_WEEK) % 7
    }

    fun daysInMonth(year: Int, month: Int): Int {
        val c = newCalendar()
        c.clear()
        c.set(year, month - 1, 1, 12, 0, 0)
        return c.getActualMaximum(ICUCalendar.DAY_OF_MONTH)
    }

    /** خانه‌های ماه برای جدول ۷ ستونه؛ خانه‌های خالی با null. */
    fun monthGrid(year: Int, month: Int): List<Int?> {
        val offset = weekday(jdnOf(year, month, 1))
        val days = daysInMonth(year, month)
        val cells = ArrayList<Int?>((offset + days + 6) / 7 * 7)
        repeat(offset) { cells.add(null) }
        for (d in 1..days) cells.add(d)
        while (cells.size % 7 != 0) cells.add(null)
        return cells
    }

    /** جابه‌جایی ماه با امنیت نسبت به مرز سال. */
    fun shiftMonth(year: Int, month: Int, delta: Int): Pair<Int, Int> {
        val index = year * 12 + (month - 1) + delta
        return (index / 12) to (index % 12 + 1)
    }
}