package ir.sakhtgah56.taghvimshift.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.sakhtgah56.taghvimshift.data.Backup
import ir.sakhtgah56.taghvimshift.data.Plan
import ir.sakhtgah56.taghvimshift.domain.DayShift
import ir.sakhtgah56.taghvimshift.domain.Jalali
import ir.sakhtgah56.taghvimshift.domain.NowStatus
import ir.sakhtgah56.taghvimshift.domain.ShiftEngine
import ir.sakhtgah56.taghvimshift.ui.theme.Palette
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

@Composable
fun CalendarScreen(
    todayJdn: Int,
    status: NowStatus,
    engine: ShiftEngine,
    plan: Plan,
    backup: Backup,
    now: LocalDateTime,
    onSettings: () -> Unit,
) {
    val upcoming = (0..13).map { engine.dayShift(plan, todayJdn + it) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { HeroHeader(status, todayJdn, plan, engine, now, onSettings) }
        item { MonthCard(engine = engine, plan = plan, backup = backup, now = now) }
        item { SectionTitle("روزهای پیش رو") }
        items(items = upcoming, key = { it.jdn }) { day ->
            UpcomingRow(day = day, todayJdn = todayJdn)
        }
        item { CreditsFooter() }
    }
}

@Composable
private fun HeroHeader(
    status: NowStatus,
    todayJdn: Int,
    plan: Plan,
    engine: ShiftEngine,
    now: LocalDateTime,
    onSettings: () -> Unit,
) {
    val type = status.today.type
    val accent = shiftAccent(type)
    val ink = shiftInk(type?.code)
    val jd = Jalali.jdate(todayJdn)
    val weekday = Jalali.WEEKDAY_NAMES[Jalali.weekday(todayJdn)]
    val shape = RoundedCornerShape(24.dp)

    val active = status.active
    val activeType = active?.type
    val next = status.next
    val nextType = next?.type
    val nextStart = status.nextStart
    val working = type != null && type.working

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Palette.HeroStart, Palette.HeroMid, Palette.HeroEnd),
                ),
            )
            .border(1.dp, Palette.HeroLine, shape)
            .padding(18.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "تقویم شیفت مانا",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xCCFFFFFF),
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${jd.day.toFa()} ${Jalali.MONTH_NAMES[jd.month - 1]} ${jd.year.toFa()}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = weekday,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFBFE5E5),
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    Text(
                        text = plan.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF9FC4CC),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x1FFFFFFF))
                        .border(1.dp, Color(0x45FFFFFF), RoundedCornerShape(12.dp))
                        .clickable(onClick = onSettings),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "تنظیمات",
                        tint = Color(0xFFDDF7F5),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF3F8FF)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (working && type != null) type.title else "استراحت",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = ink,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (working && type != null) {
                    shiftTimeRange(type.startMinute, type.endMinute)
                } else {
                    "امروز شیفتی ثبت نشده"
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFCBE7E7),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(14.dp))

            if (active != null && activeType != null) {
                LinearProgressIndicator(
                    progress = { status.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = accent,
                    trackColor = Color(0x33FFFFFF),
                )
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        text = "${hoursMinutes(status.minutesLeft)} مانده",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFDDF7F5),
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${(status.progress * 100).toInt().toFa()}٪",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFAFCFD1),
                    )
                }
            } else {
                val untilStart = if (working) engine.minutesUntilTodayStart(plan, now) else null
                Text(
                    text = when {
                        working && untilStart != null ->
                            "${hoursMinutes(untilStart)} تا شروع ${type?.title ?: "شیفت"}"
                        working -> "شیفت امروز تمام شد"
                        else -> "استراحت؛ انرژی جمع کن"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFCBE7E7),
                )
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = Color(0x22FFFFFF))
            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "بعدی",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFAFCFD1),
                )
                Spacer(Modifier.width(8.dp))
                if (next != null && nextType != null && nextStart != null) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(shiftAccent(nextType)),
                    )
                    Spacer(Modifier.width(6.dp))
                    val days = ChronoUnit.DAYS.between(now.toLocalDate(), nextStart.toLocalDate())
                    val whenText = when (days.toInt()) {
                        0 -> "امروز"
                        1 -> "فردا"
                        else -> "${weekdayName(next.jdn)} ${jdateShort(next.jdn)}"
                    }
                    Text(
                        text = "${nextType.title} · $whenText · ${minuteLabel(nextStart.hour * 60 + nextStart.minute)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFDDF7F5),
                        maxLines = 1,
                    )
                } else {
                    Text(
                        text = "—",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFAFCFD1),
                    )
                }
            }
        }
    }
}

@Composable
private fun UpcomingRow(day: DayShift, todayJdn: Int) {
    val type = day.type
    val accent = shiftAccent(type)
    val jd = Jalali.jdate(day.jdn)
    val relative = when (day.jdn - todayJdn) {
        0 -> "امروز"
        1 -> "فردا"
        2 -> "پس‌فردا"
        else -> null
    }
    val working = type != null && type.working

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.width(44.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = jd.day.toFa(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = Jalali.MONTH_NAMES[jd.month - 1],
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .width(4.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = type?.title ?: "—",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = if (working && type != null) {
                        shiftTimeRange(type.startMinute, type.endMinute)
                    } else {
                        "استراحت"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = relative ?: weekdayName(day.jdn),
                style = MaterialTheme.typography.labelMedium,
                color = if (relative != null) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (relative != null) FontWeight.Bold else FontWeight.Normal,
            )
        }
    }
}