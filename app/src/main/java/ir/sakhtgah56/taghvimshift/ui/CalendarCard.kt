package ir.sakhtgah56.taghvimshift.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.sakhtgah56.taghvimshift.data.Backup
import ir.sakhtgah56.taghvimshift.data.Plan
import ir.sakhtgah56.taghvimshift.data.ShiftType
import ir.sakhtgah56.taghvimshift.domain.Jalali
import ir.sakhtgah56.taghvimshift.domain.ShiftEngine
import java.time.LocalDateTime

private data class DayCellData(val jdn: Int, val day: Int, val code: String)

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
                DayCellData(jdn = jdn, day = day, code = engine.shiftCode(plan, jdn))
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
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { goToMonth(-1) }) {
                    Icon(Icons.Default.KeyboardArrowRight, contentDescription = "ماه قبل")
                }
                Text(
                    text = "${Jalali.MONTH_NAMES[month - 1]} ${year.toFa()}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
                IconButton(onClick = { goToMonth(1) }) {
                    Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "ماه بعد")
                }
            }

            Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                Jalali.WEEKDAY_SHORT.forEach { label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            val selected = engine.dayShift(plan, selectedJdn)
            val selectedType = selected.type
            val accent = shiftColor(selectedType?.color ?: 0xFF8F9993.toInt())

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = selectedType?.shortTitle ?: "؟",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = jdateLabel(selectedJdn),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = if (selectedType != null && selectedType.working) {
                            "${selectedType.title} · ${shiftTimeRange(selectedType.startMinute, selectedType.endMinute)}"
                        } else {
                            "استراحت"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "روز ${engine.positionInCycle(plan, selectedJdn).toFa()} از ${plan.cycleLength.toFa()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DayCell(
    cell: DayCellData,
    type: ShiftType?,
    isToday: Boolean,
    isSelected: Boolean,
    isFriday: Boolean,
    onClick: () -> Unit,
) {
    val accent = shiftColor(type?.color ?: 0xFF8F9993.toInt())
    val background = when {
        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        isToday -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        else -> Color.Transparent
    }
    val dayColor = when {
        isToday -> MaterialTheme.colorScheme.primary
        isFriday -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = cell.day.toFa(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
            color = dayColor,
        )
        Spacer(Modifier.height(5.dp))
        if (type != null) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
        } else {
            Spacer(Modifier.height(7.dp))
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = type?.shortTitle ?: "",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}