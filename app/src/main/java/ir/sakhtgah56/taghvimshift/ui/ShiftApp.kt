package ir.sakhtgah56.taghvimshift.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.sakhtgah56.taghvimshift.ShiftViewModel
import ir.sakhtgah56.taghvimshift.data.TrackerClient
import ir.sakhtgah56.taghvimshift.domain.Jalali
import ir.sakhtgah56.taghvimshift.ui.theme.Palette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime

@Composable
fun ShiftApp(vm: ShiftViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val tracker = remember { TrackerClient(context) }

    val backup = vm.backup
    val plan = vm.plan
    val engine = vm.engine

    var tab by rememberSaveable { mutableStateOf(0) }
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
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
            ) {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = null) },
                    label = { Text("تقویم") },
                    colors = navItemColors(),
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Default.List, contentDescription = null) },
                    label = { Text("شیفت‌ها") },
                    colors = navItemColors(),
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                    label = { Text("موقعیت") },
                    colors = navItemColors(),
                )
                NavigationBarItem(
                    selected = tab == 3,
                    onClick = { tab = 3 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text("تنظیمات") },
                    colors = navItemColors(),
                )
            }
        },
    ) { innerPadding ->
        if (backup == null || plan == null || engine == null) {
            Box(Modifier.padding(innerPadding).fillMaxSize()) {
                MissingData(onImport = { importLauncher.launch(arrayOf("*/*")) })
            }
        } else {
            val todayJdn = Jalali.todayJdn()
            val status = engine.status(plan, now)

            Box(Modifier.fillMaxSize().padding(innerPadding)) {
                when (tab) {
                    0 -> CalendarScreen(
                        todayJdn = todayJdn,
                        status = status,
                        engine = engine,
                        plan = plan,
                        backup = backup,
                        now = now,
                        onSettings = { tab = 3 },
                    )
                    1 -> ShiftsScreen(
                        backup = backup,
                        plan = plan,
                        engine = engine,
                        todayJdn = todayJdn,
                    )
                    2 -> LocationScreen(
                        tracker = tracker,
                        onOpenPanel = { openUrl(context, tracker.panelUrl) },
                    )
                    else -> SettingsScreen(
                        backup = backup,
                        plan = plan,
                        hasImported = vm.importedBackupExists,
                        onSelectPlan = { vm.selectPlan(it) },
                        onImport = { importLauncher.launch(arrayOf("*/*")) },
                        onReset = { vm.resetToBuiltIn() },
                    )
                }
            }
        }
    }
}

@Composable
private fun navItemColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = MaterialTheme.colorScheme.primary,
    selectedTextColor = MaterialTheme.colorScheme.primary,
    indicatorColor = Palette.Accent.copy(alpha = 0.35f),
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun MissingData(onImport: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "فایل پشتیبان پیدا نشد",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "فایل پشتیبان تقویم شیفت (JSON) را انتخاب کن تا برنامه بارگذاری شود.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onImport) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Box(Modifier.width(8.dp))
                Text("بارگذاری فایل پشتیبان")
            }
        }
    }
}