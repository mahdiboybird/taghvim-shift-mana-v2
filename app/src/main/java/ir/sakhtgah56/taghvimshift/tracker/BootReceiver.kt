package ir.sakhtgah56.taghvimshift.tracker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import ir.sakhtgah56.taghvimshift.data.TrackerClient

/** اگر ارسال خودکار روشن باشد، بعد از روشن شدن گوشی هم سرویس دوباره بالا می‌آید. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val client = TrackerClient(context)
        if (!client.autoEnabled || !client.configured) return
        runCatching {
            ContextCompat.startForegroundService(context, Intent(context, TrackerService::class.java))
        }
    }
}