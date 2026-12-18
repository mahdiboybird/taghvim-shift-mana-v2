package ir.sakhtgah56.taghvimshift.domain

import ir.sakhtgah56.taghvimshift.data.Backup
import ir.sakhtgah56.taghvimshift.data.Plan
import ir.sakhtgah56.taghvimshift.data.ShiftType
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

/** شیفت یک روز مشخص. */
data class DayShift(
    val jdn: Int,
    val code: String,
    val type: ShiftType?,
)

/** وضعیت لحظه‌ای نسبت به برنامه. */
data class NowStatus(
    val today: DayShift,
    val active: DayShift?,
    val activeStart: LocalDateTime?,
    val activeEnd: LocalDateTime?,
    val progress: Float,
    val minutesLeft: Long,
    val next: DayShift?,
    val nextStart: LocalDateTime?,
)

/**
 * موتور محاسبهٔ شیفت‌ها: چرخه از anchorJdn شروع می‌شود و هر روز یک خانه جلو می‌رود.
 * شیفت‌های شبانه از نیمه‌شب عبور می‌کنند، پس «شیفت فعال» می‌تواند مال دیروز باشد.
 */
class ShiftEngine(private val backup: Backup) {

    fun shiftCode(plan: Plan, jdn: Int): String {
        val pattern = plan.safePattern
        return pattern[Math.floorMod(jdn - plan.anchorJdn, pattern.size)]
    }

    fun dayShift(plan: Plan, jdn: Int): DayShift {
        val code = shiftCode(plan, jdn)
        return DayShift(jdn = jdn, code = code, type = backup.type(code))
    }

    fun positionInCycle(plan: Plan, jdn: Int): Int {
        val pattern = plan.safePattern
        return Math.floorMod(jdn - plan.anchorJdn, pattern.size) + 1
    }

    /** بازهٔ زمانی شیفت (شروع و پایان). برای روزهای استراحت null. */
    fun slotOf(day: DayShift): Pair<LocalDateTime, LocalDateTime>? {
        val type = day.type ?: return null
        if (!type.working || type.startMinute < 0 || type.endMinute < 0) return null
        val midnight = Jalali.localDate(day.jdn).atStartOfDay()
        val start = midnight.plusMinutes(type.startMinute.toLong())
        var end = midnight.plusMinutes(type.endMinute.toLong())
        if (!end.isAfter(start)) end = end.plusDays(1)
        return start to end
    }

    fun status(plan: Plan, now: LocalDateTime): NowStatus {
        val todayJdn = Jalali.jdnOf(now.toLocalDate())
        val today = dayShift(plan, todayJdn)

        var active: DayShift? = null
        var activeSlot: Pair<LocalDateTime, LocalDateTime>? = null
        for (offset in intArrayOf(-1, 0)) {
            val candidate = dayShift(plan, todayJdn + offset)
            val slot = slotOf(candidate) ?: continue
            if (!now.isBefore(slot.first) && now.isBefore(slot.second)) {
                active = candidate
                activeSlot = slot
            }
        }

        var progress = 0f
        var minutesLeft = 0L
        val slot = activeSlot
        if (slot != null) {
            val total = Duration.between(slot.first, slot.second).toMinutes().coerceAtLeast(1)
            val done = Duration.between(slot.first, now).toMinutes()
            progress = (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            minutesLeft = Duration.between(now, slot.second).toMinutes().coerceAtLeast(0)
        }

        var next: DayShift? = null
        var nextStart: LocalDateTime? = null
        for (offset in 0 until 120) {
            val candidate = dayShift(plan, todayJdn + offset)
            val candidateSlot = slotOf(candidate) ?: continue
            if (candidateSlot.first.isAfter(now)) {
                next = candidate
                nextStart = candidateSlot.first
                break
            }
        }

        return NowStatus(
            today = today,
            active = active,
            activeStart = activeSlot?.first,
            activeEnd = activeSlot?.second,
            progress = progress,
            minutesLeft = minutesLeft,
            next = next,
            nextStart = nextStart,
        )
    }

    /** دقیقه‌های باقی‌مانده تا شروع شیفت امروز (اگر هنوز شروع نشده باشد). */
    fun minutesUntilTodayStart(plan: Plan, now: LocalDateTime): Long? {
        val today = dayShift(plan, Jalali.jdnOf(now.toLocalDate()))
        val slot = slotOf(today) ?: return null
        if (!slot.first.isAfter(now)) return null
        return Duration.between(now, slot.first).toMinutes()
    }

    fun minuteOfDay(time: LocalTime): Int = time.hour * 60 + time.minute
}