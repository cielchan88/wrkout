package fit.wrkout.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import fit.wrkout.app.data.AppState
import fit.wrkout.app.data.Muscle
import fit.wrkout.app.data.WeightUnit
import fit.wrkout.app.data.Profile
import fit.wrkout.app.data.Repository
import fit.wrkout.app.data.WorkoutLog
import kotlinx.coroutines.flow.StateFlow
import java.io.File

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = Repository(File(app.filesDir, "state.json"))
    val state: StateFlow<AppState> = repo.state

    fun saveProfile(p: Profile) = repo.update { it.copy(profile = p) }

    fun regeneratePlan() = repo.update { s ->
        s.copy(profile = s.profile?.let { it.copy(planSeed = it.planSeed + 1) })
    }

    /** Switch to the user's own week: [days] maps weekday (1 = Mon) to the muscles trained that day. */
    fun saveCustomPlan(days: Map<Int, Set<Muscle>>) = repo.update { s ->
        s.copy(profile = s.profile?.copy(customPlan = true, customDays = days.filterValues { it.isNotEmpty() }))
    }

    /** Back to the generated split. The custom days are kept, so switching back restores them. */
    fun useAutoPlan() = repo.update { s -> s.copy(profile = s.profile?.copy(customPlan = false)) }

    fun setWeightUnit(unit: WeightUnit) = repo.update { s -> s.copy(profile = s.profile?.copy(weightUnit = unit)) }

    fun saveLog(log: WorkoutLog) = repo.update { s ->
        val day = log.key.removePrefix("ch:").toIntOrNull()
        s.copy(
            logs = s.logs + log,
            challengeDone = if (log.key.startsWith("ch:") && day != null) s.challengeDone + day else s.challengeDone,
        )
    }

    fun deleteLog(id: Long) = repo.update { s -> s.copy(logs = s.logs.filterNot { it.id == id }) }

    fun resetChallenge() = repo.update { it.copy(challengeDone = emptySet()) }

    fun resetAll() = repo.update { AppState() }

    companion object {
        /**
         * Builds the view model from its owner's own Application. The default factory is a process-wide
         * singleton that keeps the first Application it saw, which goes stale when tests create a new one.
         */
        val Factory = viewModelFactory { initializer { AppViewModel(this[APPLICATION_KEY]!!) } }
    }
}
