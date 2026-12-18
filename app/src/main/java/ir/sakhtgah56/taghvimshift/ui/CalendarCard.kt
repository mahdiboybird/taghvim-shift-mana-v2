package ir.sakhtgah56.taghvimshift.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.sakhtgah56.taghvimshift.data.Backup
import ir.sakhtgah56.taghvimshift.data.Plan
import ir.sakhtgah56.taghvimshift.data.ShiftType
import ir.sakhtgah56.taghvimshift.domain.Jalali
import ir.sakhtgah56.taghvimshift.domain.ShiftEngine
import java.time.LocalDateTime

private data class CalendarCell(val jdn: Int, val day: Int, val code: String)

@Composable
fun MonthCard(engine: ShiftEngine, plan: Plan, backup: Backup, now: LocalDateTime) {
    val todayJdn = Jalali.jdnOf(now.toLocalDate())
    val todayDate = Jalali.jdate(todayJdn)

    var monthOffset by remember { mutableStateOf(0) }
    var selectedJdn by remember { mutableStateOf(todayJdn) }

    val shifted = Jalali.shiftMonth(todayDate.year, todayDate.month, monthOffset)
    val year = shifted.first
    val month = shifted.second

    val cells = remember(year, month, plan.key) {
        Jalali.monthGrid(year, month).map { day ->
            if (day == null) {
                null
            } else {
                val jdn = Jalali.jdnOf(year, month, day)
                CalendarCell(jdn = jdn, day = day, code = engine.shiftCode(plan, jdn))
            }
        }
    }

    fun goToMonth(delta: Int) {
        val nextOffset = monthOffset + delta
        monthOffset = nextOffset
        val target = Jalali.shiftMonth(todayDate.year, todayDate.month, nextOffset)
        selectedJdn = Jalali.jdnOf(target.first, target.second, 1)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MonthNavButton(Icons.Default.KeyboardArrowRight, "ماه قبل") { goToMonth(-1) }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "${Jalali.MONTH_NAMES[month - 1]} ${year.toFa()}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${Jalali.daysInMonth(year, month).toFa()} روز",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                MonthNavButton(Icons.Default.KeyboardArrowLeft, "ماه بعد") { goToMonth(1) }
            }

            if (monthOffset != 0) {
                TextButton(
                    onClick = {
                        monthOffset = 0
                        selectedJdn = todayJdn
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("برو به امروز", style = MaterialTheme.typography.labelSmall)
                }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp)) {
                Jalali.WEEKDAY_SHORT.forEachIndexed { index, label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (index == 6) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { cell ->
                        Box(Modifier.weight(1f)) {
                            if (cell != null) {
                                DayCell(
                                    cell = cell,
                                    type = backup.type(cell.code),
                                    isToday = cell.jdn == todayJdn,
                                    isSelected = cell.jdn == selectedJdn,
                                    isFriday = Jalali.weekday(cell.jdn) == 6,
                                    onClick = { selectedJdn = cell.jdn },
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf("D", "E", "N", "O").forEach { code ->
                    val type = backup.type(code)
                    if (type != null) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(shiftAccent(type).copy(alpha = if (type.working) 1f else 0.45f)),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = type.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            val selected = engine.dayShift(plan, selectedJdn)
            val selectedType = selected.type
            val accent = shiftAccent(selectedType)
            val position = engine.positionInCycle(plan, selectedJdn)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .width(4.dp)
                        .height(38.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent),
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = jdateLabel(selectedJdn),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = if (selectedType != null && selectedType.working) {
                            "${selectedType.title} · " +
                                shiftTimeRange(selectedType.startMinute, selectedType.endMinute) +
                                " · روز ${position.toFa()} از ${plan.cycleLength.toFa()}"
                        } else {
                            "استراحت · روز ${position.toFa()} از ${plan.cycleLength.toFa()}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthNavButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    ) {
        IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun DayCell(
    cell: CalendarCell,
    type: ShiftType?,
    isToday: Boolean,
    isSelected: Boolean,
    isFriday: Boolean,
    onClick: () -> Unit,
) {
    val accent = shiftAccent(type)
    val shape = RoundedCornerShape(12.dp)
    val background = when {
        isSelected -> accent.copy(alpha = 0.14f)
        isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.07f)
        else -> Color.Transparent
    }
    val border = when {
        isSelected -> BorderStroke(1.5.dp, accent.copy(alpha = 0.85f))
        isToday -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        else -> null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(2.dp)
            .clip(shape)
            .background(background)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = cell.day.toFa(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
            color = when {
                isToday -> MaterialTheme.colorScheme.primary
                isFriday -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurface
            },
        )
        Spacer(Modifier.height(4.dp))
        Box(Modifier.height(16.dp), contentAlignment = Alignment.Center) {
            if (type != null && type.working) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(accent.copy(alpha = 0.20f))
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = type.shortTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Medium,
                    )
                }
            } else {
                Box(
                    Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.45f)),
                )
            }
        }
    }
}