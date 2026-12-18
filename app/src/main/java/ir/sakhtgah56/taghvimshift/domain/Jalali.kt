package ir.sakhtgah56.taghvimshift.domain

import java.time.LocalDate

/** تاریخ جلالی (شمسی). */
data class JDate(val year: Int, val month: Int, val day: Int) : Comparable<JDate> {
    override fun compareTo(other: JDate): Int =
        compareValuesBy(this, other, { it.year }, { it.month }, { it.day })
}

/**
 * تبدیل تاریخ جلالی ↔ میلادی ↔ شمارهٔ روز جولین (JDN).
 *
 * محاسبات روی JDN انجام می‌شود؛ همان عددی که فایل پشتیبان در anchorJdn ذخیره کرده است.
 * پیاده‌سازی بر پایهٔ الگوریتم استاندارد جلالی (جدول BREAKS) و تاریخ شروع هر سال (نوروز) است.
 */
object Jalali {

    const val EPOCH_JDN = 2440588 // 1970-01-01

    val MONTH_NAMES = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
    )

    /** ایندکس ۰ = شنبه … ۶ = جمعه */
    val WEEKDAY_NAMES = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")
    val WEEKDAY_SHORT = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

    private val BREAKS = intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
        1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178,
    )

    private fun div(a: Int, b: Int): Int = Math.floorDiv(a, b)

    private fun mod(a: Int, b: Int): Int = a - Math.floorDiv(a, b) * b

    private data class JalCal(val leap: Int, val march: Int)

    /** اطلاعات سال جلالی: کبیسه بودن و روز شروع (مارس). */
    private fun jalCal(jy: Int): JalCal {
        val gy = jy + 621
        var leapJ = -14
        var jp = BREAKS[0]
        var jump = 0
        var i = 1
        while (i < BREAKS.size) {
            val jm = BREAKS[i]
            jump = jm - jp
            if (jy < jm) break
            leapJ += div(jump, 33) * 8 + div(mod(jump, 33), 4)
            jp = jm
            i++
        }
        var n = jy - jp
        leapJ += div(n, 33) * 8 + div(mod(n, 33) + 3, 4)
        if (mod(jump, 33) == 4 && jump - n == 4) leapJ += 1

        val leapG = div(gy, 4) - div((div(gy, 100) + 1) * 3, 4) - 150
        val march = 20 + leapJ - leapG

        if (jump - n < 6) n = n - jump + div(jump + 4, 33) * 33
        var leap = mod(mod(n + 1, 33) - 1, 4)
        if (leap == -1) leap = 4
        return JalCal(leap = leap, march = march)
    }

    fun gregorianJdn(gy: Int, gm: Int, gd: Int): Int =
        (LocalDate.of(gy, gm, gd).toEpochDay() + EPOCH_JDN).toInt()

    /** JDN نخستین روز (نوروز) یک سال جلالی. */
    fun nayrouzJdn(jy: Int): Int {
        val info = jalCal(jy)
        return gregorianJdn(jy + 621, 3, info.march)
    }

    fun jdnOf(date: LocalDate): Int = (date.toEpochDay() + EPOCH_JDN).toInt()

    fun todayJdn(): Int = jdnOf(LocalDate.now())

    fun localDate(jdn: Int): LocalDate = LocalDate.ofEpochDay(jdn.toLong() - EPOCH_JDN)

    fun jdnOf(year: Int, month: Int, day: Int): Int =
        nayrouzJdn(year) + daysBeforeMonth(month) + day - 1

    fun jdate(jdn: Int): JDate {
        var jy = localDate(jdn).year - 621
        if (jdn < nayrouzJdn(jy)) jy -= 1
        val dayOfYear = jdn - nayrouzJdn(jy)
        return if (dayOfYear < 186) {
            JDate(jy, dayOfYear / 31 + 1, dayOfYear % 31 + 1)
        } else {
            val k = dayOfYear - 186
            JDate(jy, 7 + k / 30, k % 30 + 1)
        }
    }

    fun isLeapYear(year: Int): Boolean = jalCal(year).leap == 0

    fun daysInMonth(year: Int, month: Int): Int = when {
        month <= 6 -> 31
        month <= 11 -> 30
        isLeapYear(year) -> 30
        else -> 29
    }

    /** ۰ = شنبه … ۶ = جمعه */
    fun weekday(jdn: Int): Int = (mod(jdn, 7) + 2) % 7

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

    private fun daysBeforeMonth(month: Int): Int =
        if (month <= 7) (month - 1) * 31 else 186 + (month - 7) * 30

    /** جابه‌جایی ماه با امنیت نسبت به مرز سال. */
    fun shiftMonth(year: Int, month: Int, delta: Int): Pair<Int, Int> {
        val index = year * 12 + (month - 1) + delta
        return (index / 12) to (index % 12 + 1)
    }
}