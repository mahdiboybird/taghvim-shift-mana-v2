package ir.sakhtgah56.taghvimshift.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import ir.sakhtgah56.taghvimshift.data.TrackerClient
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

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            send()
        } else {
            message = "بدون اجازهٔ موقعیت، چیزی ارسال نمی‌شود."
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenTitle("موقعیت من", "ثبت دستی روی سرور شخصی خودت") }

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
                            else -> "ثبت موقعیت من"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = message ?: "با زدن این دکمه، موقعیت فعلی و مدل گوشی به سرور شخصی تو ارسال می‌شود.",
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "دستگاه‌های نصب‌شده",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "آنلاین = ارسال در ۱۰ دقیقهٔ اخیر",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "فهرست کامل گوشی‌ها (مدل، آنلاین/آفلاین و نقشه) در پنل وب است؛ " +
                        "برای امنیت، کلید مدیریت فقط در همان پنل وارد می‌شود و داخل اپ ذخیره نمی‌شود.",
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
                    text = "• حداکثر ۳۰۰ موقعیت نگه داشته می‌شود و با هر ثبت جدید، قدیمی‌ترین‌ها پاک می‌شوند.\n" +
                        "• هر دستگاه حداکثر هر ۲۰ ثانیه یک بار ثبت می‌شود.\n" +
                        "• ارسال فقط دستی است؛ هیچ ردیابی در پس‌زمینه وجود ندارد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun dateTimeLabel(millis: Long): String {
    val format = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US)
    return format.format(Date(millis)).toFaDigits()
}