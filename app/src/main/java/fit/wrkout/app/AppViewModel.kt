package fit.wrkout.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import fit.wrkout.app.data.AppState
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
}
