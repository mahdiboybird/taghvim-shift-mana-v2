package ir.sakhtgah56.taghvimshift.data

import android.content.Context
import java.io.File

/**
 * خواندن/نوشتن فایل پشتیبان.
 * اولویت: فایل وارد‌شدهٔ کاربر (filesDir/backup.json)، سپس نمونهٔ همراه اپ (assets/backup.json).
 */
class Repo(private val context: Context) {

    private val prefs = context.getSharedPreferences("taghvim_shift_mana", Context.MODE_PRIVATE)
    private val importedFile = File(context.filesDir, "backup.json")

    fun load(): Backup? {
        val text = runCatching {
            if (importedFile.exists()) {
                importedFile.readText()
            } else {
                context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
            }
        }.getOrNull() ?: return null
        return BackupParser.parse(text)
    }

    fun selectedPlanKey(): String? = prefs.getString(KEY_PLAN, null)

    fun saveSelectedPlanKey(key: String) {
        prefs.edit().putString(KEY_PLAN, key).apply()
    }

    /** فایل پشتیبان کاربر را جایگزین می‌کند. */
    fun importBackup(json: String): Boolean {
        val parsed = BackupParser.parse(json) ?: return false
        if (parsed.plans.isEmpty()) return false
        val written = runCatching { importedFile.writeText(json) }.isSuccess
        if (written) prefs.edit().remove(KEY_PLAN).apply()
        return written
    }

    fun hasImportedBackup(): Boolean = importedFile.exists()

    fun resetToBuiltIn(): Boolean {
        val ok = runCatching { importedFile.delete() }.getOrDefault(false)
        prefs.edit().remove(KEY_PLAN).apply()
        return ok
    }

    private companion object {
        const val ASSET_NAME = "backup.json"
        const val KEY_PLAN = "plan_key"
    }
}