package ir.sakhtgah56.taghvimshift

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import ir.sakhtgah56.taghvimshift.data.Backup
import ir.sakhtgah56.taghvimshift.data.Plan
import ir.sakhtgah56.taghvimshift.data.Repo
import ir.sakhtgah56.taghvimshift.domain.ShiftEngine

class ShiftViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = Repo(app)

    var backup: Backup? by mutableStateOf(repo.load())
        private set

    var plan: Plan? by mutableStateOf(pickPlan(backup, repo.selectedPlanKey()))
        private set

    val engine: ShiftEngine? get() = backup?.let { ShiftEngine(it) }

    var importedBackupExists: Boolean by mutableStateOf(repo.hasImportedBackup())
        private set

    private fun pickPlan(backup: Backup?, key: String?): Plan? =
        backup?.planByKey(key) ?: backup?.activePlan

    fun selectPlan(plan: Plan) {
        repo.saveSelectedPlanKey(plan.key)
        this.plan = plan
    }

    fun importBackup(json: String): Boolean {
        val ok = repo.importBackup(json)
        if (!ok) return false
        backup = repo.load()
        plan = pickPlan(backup, null)
        importedBackupExists = repo.hasImportedBackup()
        return true
    }

    fun resetToBuiltIn() {
        repo.resetToBuiltIn()
        backup = repo.load()
        plan = pickPlan(backup, null)
        importedBackupExists = repo.hasImportedBackup()
    }
}