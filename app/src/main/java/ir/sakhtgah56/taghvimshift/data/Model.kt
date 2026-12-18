package ir.sakhtgah56.taghvimshift.data

import org.json.JSONObject

/** یک نوع شیفت (روزکار، عصرکار، شب‌کار، استراحت) با ساعت شروع/پایان بر حسب دقیقه از نیمه‌شب. */
data class ShiftType(
    val code: String,
    val title: String,
    val shortTitle: String,
    val startMinute: Int,
    val endMinute: Int,
    val color: Int,
    val working: Boolean,
) {
    val overnight: Boolean
        get() = working && startMinute >= 0 && endMinute >= 0 && startMinute != endMinute && endMinute <= startMinute
}

/** یک برنامهٔ شیفت: شرکت + تیم + الگوی چرخه + لنگر زمانی (جولین‌دی‌نامبر). */
data class Plan(
    val company: String,
    val team: String,
    val anchorJdn: Int,
    val pattern: List<String>,
    val active: Boolean,
) {
    val key: String get() = "$company|$team"
    val label: String get() = "$company · تیم $team"
    val cycleLength: Int get() = pattern.size
    val safePattern: List<String> get() = if (pattern.isEmpty()) listOf("O") else pattern
}

/** کل فایل پشتیبان. */
class Backup(
    val plans: List<Plan>,
    val shiftTypes: Map<String, ShiftType>,
    val raw: String,
) {
    val activePlan: Plan? get() = plans.firstOrNull { it.active } ?: plans.firstOrNull()

    fun planByKey(key: String?): Plan? = plans.firstOrNull { it.key == key }

    fun type(code: String?): ShiftType? = code?.let { shiftTypes[it] }

    fun companies(): List<String> = plans.map { it.company }.distinct()
}

object BackupParser {

    fun parse(json: String): Backup? = runCatching {
        val root = JSONObject(json)

        val plans = root.optJSONArray("plans")
            ?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val pattern = o.optString("pattern")
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                    if (pattern.isEmpty()) return@mapNotNull null
                    Plan(
                        company = o.optString("company", "بدون نام"),
                        team = o.optString("team", "—"),
                        anchorJdn = o.optInt("anchorJdn", 0),
                        pattern = pattern,
                        active = o.optBoolean("active", false),
                    )
                }
            }
            .orEmpty()

        val types = LinkedHashMap<String, ShiftType>()
        root.optJSONObject("shiftTypes")
            ?.optJSONArray("profiles")
            ?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val code = o.optString("code").trim()
                    if (code.isEmpty()) continue
                    types[code] = ShiftType(
                        code = code,
                        title = o.optString("title", code),
                        shortTitle = o.optString("shortTitle", code),
                        startMinute = o.optInt("startMinute", -1),
                        endMinute = o.optInt("endMinute", -1),
                        color = o.optInt("color", UNKNOWN_COLOR),
                        working = o.optBoolean("working", code.uppercase() != "O"),
                    )
                }
            }

        // این اپ مخصوص «مانا» است؛ اگر پشتیبان تازه بود، بقیهٔ شرکت‌ها نادیده گرفته می‌شوند.
        val manaOnly = plans.filter { it.company.contains("مانا") }
        val finalPlans = if (manaOnly.isNotEmpty()) manaOnly else plans

        if (finalPlans.isEmpty()) null else Backup(plans = finalPlans, shiftTypes = types, raw = json)
    }.getOrNull()

    private const val UNKNOWN_COLOR = -7829368 // 0xFF888888
}