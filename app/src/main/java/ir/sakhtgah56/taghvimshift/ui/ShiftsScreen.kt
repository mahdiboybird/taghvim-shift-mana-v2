package ir.sakhtgah56.taghvimshift.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.sakhtgah56.taghvimshift.data.Backup
import ir.sakhtgah56.taghvimshift.data.Plan
import ir.sakhtgah56.taghvimshift.data.ShiftType
import ir.sakhtgah56.taghvimshift.domain.ShiftEngine

@Composable
fun ShiftsScreen(backup: Backup, plan: Plan, engine: ShiftEngine, todayJdn: Int) {
    val position = engine.positionInCycle(plan, todayJdn) - 1
    val ordered = listOf("D", "E", "N", "O").mapNotNull { backup.type(it) } +
        backup.shiftTypes.values.filter { it.code.uppercase() !in listOf("D", "E", "N", "O") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenTitle("شیفت‌ها", "الگو، چرخه و ساعت‌های کاریِ تو") }

        item {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "چرخهٔ ${plan.cycleLength.toFa()} روزه",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "امروز روز ${(position + 1).toFa()} از ${plan.cycleLength.toFa()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = patternSummary(plan, backup),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(12.dp))
                CycleStrip(plan = plan, backup = backup, currentIndex = position)
            }
        }

        item { SectionTitle("انواع شیفت") }

        items(items = ordered, key = { it.code }) { type ->
            ShiftTypeCard(type = type)
        }

        item {
            Text(
                text = "این چهار نوع، همان شیفت‌های فایل پشتیبان تو هستند؛ هیچ شرکتی جز «مانا» در برنامه نیست.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun CycleStrip(plan: Plan, backup: Backup, currentIndex: Int) {
    val pattern = plan.safePattern
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        pattern.chunked(6).forEachIndexed { rowIndex, row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                row.forEachIndexed { colIndex, code ->
                    val index = rowIndex * 6 + colIndex
                    val type = backup.type(code)
                    val accent = shiftAccent(type)
                    val shape = RoundedCornerShape(10.dp)
                    val isCurrent = index == currentIndex

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(shape)
                            .background(
                                if (isCurrent) accent.copy(alpha = 0.85f) else accent.copy(alpha = 0.16f),
                            )
                            .then(if (isCurrent) Modifier.border(1.5.dp, accent, shape) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = calendarShiftLabel(type),
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
                            fontWeight = FontWeight.Bold,
                            color = shiftInk(code),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShiftTypeCard(type: ShiftType) {
    val accent = shiftAccent(type)
    val ink = shiftInk(type.code)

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
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = type.shortTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = ink,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = type.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = if (type.working) "شیفت کاری" else "غیرکاری — استراحت",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = if (type.working) {
                    shiftTimeRange(type.startMinute, type.endMinute)
                } else {
                    "—"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}