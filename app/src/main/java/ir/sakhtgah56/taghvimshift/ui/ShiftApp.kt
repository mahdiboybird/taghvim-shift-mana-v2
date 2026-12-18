package ir.sakhtgah56.taghvimshift.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.sakhtgah56.taghvimshift.ShiftViewModel
import ir.sakhtgah56.taghvimshift.data.Plan
import ir.sakhtgah56.taghvimshift.domain.DayShift
import ir.sakhtgah56.taghvimshift.domain.Jalali
import ir.sakhtgah56.taghvimshift.domain.NowStatus
import ir.sakhtgah56.taghvimshift.domain.ShiftEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShiftApp(vm: ShiftViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val backup = vm.backup
    val plan = vm.plan
    val engine = vm.engine

    var showSheet by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(30_000L)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val json = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            val ok = if (json.isNullOrBlank()) false else vm.importBackup(json)
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (ok) "فایل پشتیبان با موفقیت بارگذاری شد" else "این فایل، پشتیبان معتبری نیست",
                )
            }
        }
    }

    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.background,
        ),
        startY = 0f,
        endY = 700f,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush),
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { innerPadding ->
            if (backup == null || plan == null || engine == null) {
                Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                    MissingData(onImport = { importLauncher.launch(arrayOf("*/*")) })
                }
            } else {
                val todayJdn = Jalali.todayJdn()
                val status = engine.status(plan, now)
                val upcoming = (0..13).map { engine.dayShift(plan, todayJdn + it) }

                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        HeaderBlock(
                            planLabel = plan.label,
                            onSettings = { showSheet = true },
                        )
                    }
                    item { TodayLine(status = status, todayJdn = todayJdn) }
                    item {
                        StatusCard(
                            status = status,
                            plan = plan,
                            engine = engine,
                            now = now,
                        )
                    }
                    item { MonthCard(engine = engine, plan = plan, backup = backup, now = now) }
                    item { SectionTitle("روزهای پیش رو") }
                    items(items = upcoming, key = { it.jdn }) { day ->
                        UpcomingRow(day = day, todayJdn = todayJdn)
                    }
                    item { CreditsFooter() }
                }
            }
        }
    }

    if (showSheet) {
        PlanSheet(
            backup = backup,
            current = plan,
            hasImported = vm.importedBackupExists,
            onSelect = { selected ->
                vm.selectPlan(selected)
                showSheet = false
            },
            onImport = {
                showSheet = false
                importLauncher.launch(arrayOf("*/*"))
            },
            onReset = { vm.resetToBuiltIn() },
            onDismiss = { showSheet = false },
        )
    }
}

@Composable
private fun HeaderBlock(planLabel: String?, onSettings: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "تقویم شیفت مانا",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            if (planLabel != null) {
                Text(
                    text = planLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp,
        ) {
            IconButton(onClick = onSettings) {
                Icon(Icons.Default.Settings, contentDescription = "تنظیمات")
            }
        }
    }
}

/** تاریخ امروز + نوع شیفت، همان چیزی که بالای صفحه می‌خواستی. */
@Composable
private fun TodayLine(status: NowStatus, todayJdn: Int) {
    val type = status.today.type
    val accent = shiftAccent(type)
    val working = type != null && type.working

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = jdateLabel(todayJdn),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (working && type != null) {
                "${type.title} · ${shiftTimeRange(type.startMinute, type.endMinute)}"
            } else {
                "استراحت"
            },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = accent,
            maxLines = 1,
        )
    }
}

@Composable
private fun StatusCard(status: NowStatus, plan: Plan, engine: ShiftEngine, now: LocalDateTime) {
    val todayType = status.today.type
    val accent = shiftAccent(todayType)
    val active = status.active
    val activeType = active?.type
    val activeEnd = status.activeEnd
    val todayWorking = todayType != null && todayType.working

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Box(
            modifier = Modifier.background(
                Brush.linearGradient(
                    colors = listOf(accent.copy(alpha = 0.16f), Color.Transparent),
                ),
            ),
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = todayType?.shortTitle ?: "؟",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = todayType?.title ?: "نامشخص",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (todayWorking && todayType != null) {
                                shiftTimeRange(todayType.startMinute, todayType.endMinute)
                            } else {
                                "امروز استراحت"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (active != null && activeType != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = "در حال انجام",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                if (active != null && activeType != null && activeEnd != null) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = hoursMinutes(status.minutesLeft),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "مانده",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { status.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = accent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            text = "${(status.progress * 100).toInt().toFa()}٪",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "پایان حدود ساعت ${minuteLabel(activeEnd.hour * 60 + activeEnd.minute)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    val untilStart = if (todayWorking) engine.minutesUntilTodayStart(plan, now) else null
                    Text(
                        text = when {
                            todayWorking && untilStart != null ->
                                "${hoursMinutes(untilStart)} تا شروع ${todayType?.title ?: "شیفت"}"
                            todayWorking -> "شیفت امروز تمام شد"
                            else -> "امروز استراحت است؛ استراحت هم بخشی از چرخه است."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )

                val next = status.next
                val nextType = next?.type
                val nextStart = status.nextStart
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "بعدی",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(8.dp))
                    if (next != null && nextType != null && nextStart != null) {
                        val nextAccent = shiftAccent(nextType)
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(nextAccent),
                        )
                        Spacer(Modifier.width(8.dp))
                        val days = ChronoUnit.DAYS.between(now.toLocalDate(), nextStart.toLocalDate())
                        val whenText = when (days.toInt()) {
                            0 -> "امروز"
                            1 -> "فردا"
                            else -> "${weekdayName(next.jdn)} ${jdateShort(next.jdn)}"
                        }
                        Text(
                            text = "${nextType.title} · $whenText · ${minuteLabel(nextStart.hour * 60 + nextStart.minute)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                        )
                    } else {
                        Text(text = "—", style = MaterialTheme.typography.bodySmall)
                    }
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
    val ago = day.jdn - todayJdn
    val relative = when (ago) {
        0 -> "امروز"
        1 -> "فردا"
        2 -> "پس‌فردا"
        else -> null
    }
    val timeText = if (type != null && type.working) {
        shiftTimeRange(type.startMinute, type.endMinute)
    } else {
        "استراحت"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.width(42.dp),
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
                text = timeText,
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

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp, bottom = 0.dp),
    )
}

@Composable
private fun MissingData(onImport: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "فایل پشتیبان پیدا نشد",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "فایل پشتیبان تقویم شیفت (JSON) را انتخاب کن تا برنامه‌ها بارگذاری شوند.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onImport) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("بارگذاری فایل پشتیبان")
            }
        }
    }
}

@Composable
private fun CreditsFooter() {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = Credits.APP_NAME,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = Credits.CREATOR,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = { openUrl(context, Credits.TELEGRAM_URL) }) {
            Text(text = Credits.TELEGRAM, style = MaterialTheme.typography.labelMedium)
        }
    }
}