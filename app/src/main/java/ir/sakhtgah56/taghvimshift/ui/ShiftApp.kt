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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.sakhtgah56.taghvimshift.R
import ir.sakhtgah56.taghvimshift.ShiftViewModel
import ir.sakhtgah56.taghvimshift.data.Backup
import ir.sakhtgah56.taghvimshift.domain.DayShift
import ir.sakhtgah56.taghvimshift.domain.Jalali
import ir.sakhtgah56.taghvimshift.domain.ShiftEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime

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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "تقویم شیفت مانا",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        if (plan != null) {
                            Text(
                                text = plan.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showSheet = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "تنظیمات")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        if (backup == null || plan == null || engine == null) {
            Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                MissingData(onImport = { importLauncher.launch(arrayOf("*/*")) })
            }
        } else {
            val todayJdn = Jalali.todayJdn()
            val upcoming = (0..13).map { engine.dayShift(plan, todayJdn + it) }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { TodayCard(engine = engine, plan = plan, now = now) }
                item { MonthCard(engine = engine, plan = plan, backup = backup, now = now) }
                item { SectionTitle("روزهای پیش رو") }
                items(items = upcoming, key = { it.jdn }) { day -> UpcomingRow(day = day) }
                item { CreditsFooter() }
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
private fun TodayCard(engine: ShiftEngine, plan: ir.sakhtgah56.taghvimshift.data.Plan, now: LocalDateTime) {
    val status = engine.status(plan, now)
    val todayType = status.today.type
    val accent = shiftColor(todayType?.color ?: 0xFF8F9993.toInt())
    val todayWorking = todayType != null && todayType.working

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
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
                            jdateLabel(status.today.jdn)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (todayType != null && !todayWorking) {
                    Text(
                        text = "استراحت",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            val active = status.active
            val activeType = active?.type
            if (active != null && activeType != null) {
                Text(
                    text = "${hoursMinutes(status.minutesLeft)} تا پایان ${activeType.title}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { status.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
            } else {
                val untilStart = engine.minutesUntilTodayStart(plan, now)
                val text = when {
                    todayWorking && untilStart != null ->
                        "${hoursMinutes(untilStart)} تا شروع ${todayType?.title ?: "شیفت"}"
                    todayWorking -> "شیفت امروز تمام شده است"
                    else -> "امروز استراحت است؛ فردا دوباره برمی‌گردی."
                }
                Text(
                    text = text,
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
                    text = "شیفت بعدی",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(10.dp))
                if (next != null && nextType != null && nextStart != null) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(shiftColor(nextType.color)),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${nextType.title} · ${jdateShort(next.jdn)} · ${minuteLabel(engine.minuteOfDay(nextStart.toLocalTime()))}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    Text(text = "—", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun UpcomingRow(day: DayShift) {
    val type = day.type
    val accent = shiftColor(type?.color ?: 0xFF8F9993.toInt())
    val timeText = if (type != null && type.working) {
        shiftTimeRange(type.startMinute, type.endMinute)
    } else {
        "استراحت"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(78.dp)) {
            Text(
                text = weekdayName(day.jdn),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = jdateShort(day.jdn),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
            )
        }
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text = type?.title ?: "—", style = MaterialTheme.typography.bodyLarge)
            Text(
                text = timeText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = type?.shortTitle ?: "",
            style = MaterialTheme.typography.titleMedium,
            color = accent,
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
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