package ir.sakhtgah56.taghvimshift.tracker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import ir.sakhtgah56.taghvimshift.MainActivity
import ir.sakhtgah56.taghvimshift.R
import ir.sakhtgah56.taghvimshift.data.TrackerClient
import ir.sakhtgah56.taghvimshift.ui.toFaDigits
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * سرویس اعلام‌شدهٔ ارسال موقعیت.
 * - هر ۵ دقیقه یک بار موقعیت را می‌فرستد.
 * - هر ۳۰ ثانیه از سرور می‌پرسد «درخواست فوری» آمده یا نه؛ اگر آمده، همان لحظه می‌فرستد.
 * همیشه با نوتیفیکیشن دائمی اجرا می‌شود؛ هیچ حالت مخفی ندارد.
 */
class TrackerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var client: TrackerClient

    override fun onCreate() {
        super.onCreate()
        client = TrackerClient(applicationContext)
        createChannel()
        val notification = buildNotification("در حال آماده‌سازی…")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        scope.launch {
            while (isActive) {
                runCatching { tick() }
                delay(CHECK_INTERVAL_MS)
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private suspend fun tick() {
        if (!client.configured) {
            update("سرور تنظیم نشده است")
            return
        }

        val requested = client.isRequested()
        val due = System.currentTimeMillis() - client.lastSentAt >= AUTO_SEND_INTERVAL_MS
        if (!requested && !due) return

        update(if (requested) "درخواست فوری؛ در حال گرفتن موقعیت…" else "ارسال دوره‌ای…")

        val location = client.currentLocation()
        if (location == null) {
            update("موقعیت در دسترس نیست؛ GPS را روشن کن")
            return
        }

        val result = client.checkIn(location)
        update(
            result.fold(
                { "آخرین ارسال: ${clock()}" },
                { "ارسال ناموفق: ${it.message ?: "خطای شبکه"}" },
            ),
        )
    }

    private fun clock(): String =
        SimpleDateFormat("HH:mm", Locale.US).format(Date()).toFaDigits()

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "ارسال موقعیت",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "اعلان دائمی سرویس ارسال موقعیت"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("ارسال موقعیت فعال است")
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun update(text: String) {
        getSystemService(NotificationManager::class.java)
            ?.notify(NOTIFICATION_ID, buildNotification(text))
    }

    companion object {
        const val CHANNEL_ID = "tracker_service"
        private const val NOTIFICATION_ID = 4221
        private const val CHECK_INTERVAL_MS = 30_000L
        private const val AUTO_SEND_INTERVAL_MS = 5 * 60_000L
    }
}