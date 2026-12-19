package ir.sakhtgah56.taghvimshift.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import ir.sakhtgah56.taghvimshift.data.TrackerClient
import ir.sakhtgah56.taghvimshift.tracker.TrackerService
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LocationScreen(tracker: TrackerClient, onOpenPanel: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sending by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var lastSent by remember { mutableStateOf(tracker.lastSentAt) }
    var auto by remember { mutableStateOf(tracker.autoEnabled) }
    var showConsent by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    fun startService() {
        runCatching {
            ContextCompat.startForegroundService(context, Intent(context, TrackerService::class.java))
        }.onFailure { notice = "شروع سرویس ممکن نشد: ${it.message}" }
    }

    fun enableAuto() {
        tracker.setAutoEnabled(true)
        auto = true
        notice = null
        startService()
    }

    fun disableAuto() {
        tracker.setAutoEnabled(false)
        auto = false
        runCatching { context.stopService(Intent(context, TrackerService::class.java)) }
    }

    fun send() {
        if (sending) return
        scope.launch {
            sending = true
            message = null
            val location = tracker.currentLocation()
            if (location == null) {
                sending = false
                message = "موقعیت پیدا نشد. GPS گوشی را روشن کن و دوباره بزن."
                return@launch
            }
            val result = tracker.checkIn(location)
            sending = false
            result
                .onSuccess { total ->
                    lastSent = tracker.lastSentAt
                    message = "ثبت شد ✓ — الان $total موقعیت روی سرور ذخیره است."
                }
                .onFailure { error ->
                    message = "ارسال نشد: ${error.message ?: "خطای شبکه"}"
                }
        }
    }

    val backgroundLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            notice = "اجازهٔ «همیشه» داده نشد؛ ممکن است اندروید سرویس را در پس‌زمینه بخواباند."
        }
        enableAuto()
    }

    fun requestBackgroundOrEnable() {
        val needsBackground = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION,
            ) != PackageManager.PERMISSION_GRANTED
        if (needsBackground) {
            backgroundLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        } else {
            enableAuto()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val fine = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fine) {
            requestBackgroundOrEnable()
        } else {
            notice = "بدون اجازهٔ موقعیت، ارسال خودکار ممکن نیست."
        }
    }

    fun askAutoPermissions() {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED) {
            requestBackgroundOrEnable()
        } else {
            val permissions = mutableListOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            permissionLauncher.launch(permissions.toTypedArray())
        }
    }

    fun requestSend() {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED) {
            send()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    val hasBackgroundPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_BACKGROUND_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenTitle("موقعیت من", "هر لحظه که بخواهی، از پنل موقعیت بگیر") }

        item {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "ارسال خودکار",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "فقط با درخواست تو؛ هر ۳۰ ثانیه سرور را چک می‌کند",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = auto,
                        onCheckedChange = { checked ->
                            if (checked) showConsent = true else disableAuto()
                        },
                    )
                }

                if (auto) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "سرویس روشن است؛ تا درخواست ندهی هیچ موقعیتی فرستاده نمی‌شود.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                if (auto && !hasBackgroundPermission) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "اجازهٔ «همیشه» را انتخاب نکرده‌ای؛ ممکن است سرویس در پس‌زمینه متوقف شود.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    TextButton(
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null),
                            )
                            runCatching { context.startActivity(intent) }
                        },
                    ) {
                        Text("باز کردن تنظیمات اجازه")
                    }
                }

                notice?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )

                Text(
                    text = "در پنل، کنار هر دستگاه دکمهٔ «درخواست موقعیت» هست؛ گوشی تا ۳۰ ثانیه بعد پاسخ می‌دهد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            SectionCard {
                Button(
                    onClick = { requestSend() },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    enabled = !sending && tracker.configured,
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            !tracker.configured -> "سرور تنظیم نشده"
                            sending -> "در حال ارسال…"
                            else -> "ثبت دستی موقعیت"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = message ?: "اگر ارسال خودکار خاموش است، با این دکمه یک بار موقعیت همین گوشی ثبت می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )

                Text(
                    text = if (lastSent == 0L) {
                        "هنوز چیزی از این گوشی ثبت نشده است."
                    } else {
                        "آخرین ارسال از این گوشی: ${dateTimeLabel(lastSent)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            SectionCard {
                Text(
                    text = "دستگاه‌ها و نقشه",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "فهرست کامل گوشی‌ها، وضعیت آنلاین/آفلاین، نقشه و تاریخچه در پنل وب است. " +
                        "کلید مدیریت فقط در همان پنل وارد می‌شود و داخل اپ ذخیره نمی‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onOpenPanel,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    enabled = tracker.panelUrl.isNotBlank(),
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("باز کردن پنل دستگاه‌ها")
                }
            }
        }

        item {
            SectionCard {
                Text(
                    text = "قواعد سرور",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "• حداکثر ۳۰۰ موقعیت نگه داشته می‌شود؛ با هر ثبت، قدیمی‌ترین‌ها پاک می‌شوند.\n" +
                        "• هر دستگاه حداکثر هر ۲۰ ثانیه یک بار ثبت می‌شود.\n" +
                        "• سرویس همیشه با اعلان دائمی اجرا می‌شود؛ حالت مخفی ندارد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showConsent) {
        AlertDialog(
            onDismissRequest = { showConsent = false },
            title = { Text("ارسال خودکار موقعیت") },
            text = {
                Text(
                    "با روشن کردن این گزینه، این گوشی هر زمان از پنل «درخواست موقعیت» بزنی، " +
                        "موقعیتش را یک بار به سرور شخصی تو می‌فرستد. هیچ ارسال خودکار دوره‌ای وجود ندارد. " +
                        "یک اعلان دائمی هم در نوار وضعیت نشان داده می‌شود.\n\n" +
                        "فقط روی گوشی خودت یا با اجازهٔ صاحب گوشی روشن کن.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConsent = false
                        askAutoPermissions()
                    },
                ) { Text("موافقم") }
            },
            dismissButton = {
                TextButton(onClick = { showConsent = false }) { Text("انصراف") }
            },
        )
    }
}

private fun dateTimeLabel(millis: Long): String {
    val format = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US)
    return format.format(Date(millis)).toFaDigits()
}