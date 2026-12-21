package ir.sakhtgah56.taghvimshift.ui

import android.content.Context
import android.content.Intent
import android.net.Uri

/** شناسنامهٔ برنامه. */
object Credits {
    const val APP_NAME = "تقویم شیفت مانا"
    const val CREATOR = "ساخته‌شده توسط ساختگاه ۵۶_۵۷"
    const val TELEGRAM = "@Mahdi_karimi_75"
    const val TELEGRAM_URL = "https://t.me/Mahdi_karimi_75"
    const val WEB_URL = "https://mana.mahdiboybird.workers.dev"
    const val VERSION = "2.4.0"
}

fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}