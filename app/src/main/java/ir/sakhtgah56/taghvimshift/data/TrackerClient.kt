package ir.sakhtgah56.taghvimshift.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import ir.sakhtgah56.taghvimshift.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID
import kotlin.coroutines.resume

/**
 * ارتباط با ورکر کلادفلر: فقط «ثبت دستی» موقعیت.
 * هیچ ارسال خودکار یا پس‌زمینه‌ای وجود ندارد.
 */
class TrackerClient(private val context: Context) {

    private val prefs = context.getSharedPreferences("taghvim_tracker", Context.MODE_PRIVATE)

    val serverUrl: String get() = BuildConfig.TRACKER_URL

    val panelUrl: String get() = if (serverUrl.isBlank()) "" else "$serverUrl/"

    val configured: Boolean
        get() = BuildConfig.TRACKER_URL.isNotBlank() && BuildConfig.TRACKER_KEY.isNotBlank()

    val deviceId: String
        get() = prefs.getString(KEY_DEVICE_ID, null)
            ?: UUID.randomUUID().toString().also { prefs.edit().putString(KEY_DEVICE_ID, it).apply() }

    val lastSentAt: Long get() = prefs.getLong(KEY_LAST_SENT, 0L)

    val autoEnabled: Boolean get() = prefs.getBoolean(KEY_AUTO, false)

    fun setAutoEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO, enabled).apply()
    }

    /** آیا از پنل «درخواست موقعیت فوری» رسیده است؟ */
    suspend fun isRequested(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("$serverUrl/api/pending?deviceId=" + URLEncoder.encode(deviceId, "UTF-8"))
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("x-app-key", BuildConfig.TRACKER_KEY)
            }
            val code = connection.responseCode
            val text = runCatching {
                (if (code in 200..299) connection.inputStream else connection.errorStream)
                    ?.bufferedReader()?.use { it.readText() }
            }.getOrNull().orEmpty()
            connection.disconnect()
            if (code !in 200..299) false else JSONObject(text).optBoolean("request", false)
        }.getOrDefault(false)
    }

    private fun markSent() {
        prefs.edit().putLong(KEY_LAST_SENT, System.currentTimeMillis()).apply()
    }

    private fun deviceInfo(): JSONObject = JSONObject().apply {
        put("deviceId", deviceId)
        put("model", "${Build.MANUFACTURER} ${Build.MODEL}".trim())
        put("brand", Build.BRAND)
        put("deviceName", Build.DEVICE)
        put("android", Build.VERSION.RELEASE)
        put("appVersion", appVersion())
    }

    /** ثبت دستگاه بدون موقعیت، تا در پنل دیده شود. */
    suspend fun register(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            post("/api/register", deviceInfo())
            Unit
        }
    }

    suspend fun checkIn(location: Location): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val body = deviceInfo().apply {
                put("lat", location.latitude)
                put("lon", location.longitude)
                if (location.hasAccuracy()) put("accuracy", location.accuracy.toDouble())
            }

            val (code, text) = post("/api/checkin", body)
            if (code !in 200..299) error("HTTP $code")
            val json = JSONObject(text)
            if (!json.optBoolean("ok")) error(json.optString("error", "خطای سرور"))
            markSent()
            json.optInt("total", 0)
        }
    }

    private fun post(path: String, body: JSONObject): Pair<Int, String> {
        val connection = (URL("$serverUrl$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 20_000
            doOutput = true
            setRequestProperty("content-type", "application/json; charset=utf-8")
            setRequestProperty("x-app-key", BuildConfig.TRACKER_KEY)
        }
        connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        val code = connection.responseCode
        val text = runCatching {
            (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }
        }.getOrNull().orEmpty()
        connection.disconnect()
        return code to text
    }

    @SuppressLint("MissingPermission")
    suspend fun currentLocation(): Location? = withContext(Dispatchers.Main.immediate) {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@withContext null

        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .filter { provider -> runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false) }
        if (providers.isEmpty()) return@withContext null

        val lastKnown = providers
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time }
        if (lastKnown != null && System.currentTimeMillis() - lastKnown.time < 120_000L) {
            return@withContext lastKnown
        }

        val fresh = withTimeoutOrNull(20_000L) { requestSingle(manager, providers) }
        fresh ?: lastKnown
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingle(manager: LocationManager, providers: List<String>): Location? =
        suspendCancellableCoroutine { continuation ->
            var finished = false
            fun finish(location: Location?) {
                if (finished) return
                finished = true
                if (continuation.isActive) continuation.resume(location)
            }

            val provider = providers.firstOrNull { it == LocationManager.GPS_PROVIDER } ?: providers.first()
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) = finish(location)
            }

            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    manager.getCurrentLocation(provider, null, context.mainExecutor) { location ->
                        finish(location)
                    }
                } else {
                    @Suppress("DEPRECATION")
                    manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                }
            }.onFailure { finish(null) }

            continuation.invokeOnCancellation {
                runCatching { manager.removeUpdates(listener) }
            }
        }

    private fun appVersion(): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
    }.getOrDefault("")

    private companion object {
        const val KEY_DEVICE_ID = "device_id"
        const val KEY_LAST_SENT = "last_sent_at"
        const val KEY_AUTO = "auto_enabled"
    }
}