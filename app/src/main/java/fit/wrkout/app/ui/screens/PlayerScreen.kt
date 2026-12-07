package fit.wrkout.app.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import fit.wrkout.app.AppViewModel
import fit.wrkout.app.data.*
import fit.wrkout.app.ui.ExerciseThumb
import fit.wrkout.app.ui.BigButton
import fit.wrkout.app.ui.Pill
import fit.wrkout.app.ui.muscleColor
import fit.wrkout.app.ui.theme.Brand
import fit.wrkout.app.ui.theme.Good
import fit.wrkout.app.ui.theme.Surface1
import fit.wrkout.app.ui.theme.Surface2
import fit.wrkout.app.ui.theme.TextDim
import kotlinx.coroutines.delay

data class PlayerStep(val item: WorkoutItem, val exercise: Exercise, val setNo: Int)

enum class Phase { WORK, REST, DONE }

/** Lives in the nav back-stack entry, so a rotation or theme change doesn't lose the session. */
class PlayerViewModel : ViewModel() {
    var steps: List<PlayerStep> = emptyList(); private set
    var idx by mutableIntStateOf(0)
    var phase by mutableStateOf(Phase.WORK)
    var remaining by mutableIntStateOf(0)
    var timerRunning by mutableStateOf(false)
    var reps by mutableIntStateOf(0)
    var weight by mutableStateOf("")
    val logs = mutableStateListOf<SetLog>()
    val startedAt = System.currentTimeMillis()
    var finishedAt = 0L
    private var history: List<WorkoutLog> = emptyList()

    fun init(w: Workout, history: List<WorkoutLog>) {
        if (steps.isNotEmpty()) return
        this.history = history
        steps = w.items.flatMap { item ->
            val ex = ExerciseDb.byId(item.exerciseId) ?: return@flatMap emptyList()
            (1..item.sets).map { PlayerStep(item, ex, it) }
        }
        if (steps.isEmpty()) phase = Phase.DONE else prepare()
    }

    val current: PlayerStep? get() = steps.getOrNull(idx)

    private fun prepare() {
        val s = current ?: return
        timerRunning = false
        remaining = if (s.exercise.timed) s.item.target else 0
        reps = s.item.target
        // Reuse the weight from this session's previous set, else from history.
        val prev = logs.lastOrNull { it.exerciseId == s.exercise.id } ?: Stats.lastSet(history, s.exercise.id)
        weight = prev?.weightKg?.takeIf { it > 0 }?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: ""
    }

    fun completeSet() {
        val s = current ?: return
        logs += if (s.exercise.timed) {
            SetLog(s.exercise.id, seconds = s.item.target - remaining.coerceAtLeast(0))
        } else {
            SetLog(s.exercise.id, reps = reps, weightKg = weight.replace(',', '.').toDoubleOrNull() ?: 0.0)
        }
        advanceToRest()
    }

    private fun advanceToRest() {
        val s = current ?: return
        if (idx >= steps.lastIndex) finish() else {
            phase = Phase.REST
            remaining = s.item.restSec
        }
    }

    fun next() {
        if (idx >= steps.lastIndex) { finish(); return }
        idx++
        phase = Phase.WORK
        prepare()
    }

    fun skipExercise() {
        val id = current?.exercise?.id ?: return
        val nextIdx = (idx + 1 until steps.size).firstOrNull { steps[it].exercise.id != id }
        if (nextIdx == null) finish() else { idx = nextIdx; phase = Phase.WORK; prepare() }
    }

    fun finish() {
        phase = Phase.DONE
        timerRunning = false
        if (finishedAt == 0L) finishedAt = System.currentTimeMillis()
    }
}

@Composable
fun PlayerScreen(key: String, state: AppState, app: AppViewModel, nav: NavHostController) {
    val workout = remember(key) { WorkoutResolver.resolve(key, state) }
    if (workout == null) { Text("Workout not found.", Modifier.systemBarsPadding().padding(16.dp)); return }
    val vm: PlayerViewModel = viewModel()
    vm.init(workout, state.logs) // idempotent; must run before first read of steps

    // Keep the screen awake during a session.
    val view = LocalView.current
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }

    val tone = remember { runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80) }.getOrNull() }
    DisposableEffect(Unit) { onDispose { tone?.release() } }
    fun beep() { tone?.startTone(ToneGenerator.TONE_PROP_BEEP2, 250) }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = System.currentTimeMillis() } }

    val step = vm.current
    LaunchedEffect(vm.phase, vm.idx, vm.timerRunning) {
        val counting = vm.phase == Phase.REST || (vm.phase == Phase.WORK && step?.exercise?.timed == true && vm.timerRunning)
        if (!counting) return@LaunchedEffect
        while (vm.remaining > 0) { delay(1000); vm.remaining-- }
        beep()
        if (vm.phase == Phase.REST) vm.next() else vm.completeSet()
    }

    var confirmExit by remember { mutableStateOf(false) }
    fun save() {
        if (vm.logs.isNotEmpty()) {
            app.saveLog(
                WorkoutLog(
                    id = vm.startedAt, key = key, title = workout.title, startedAt = vm.startedAt,
                    durationSec = (((if (vm.finishedAt > 0) vm.finishedAt else System.currentTimeMillis()) - vm.startedAt) / 1000).toInt(),
                    sets = vm.logs.toList(),
                ),
            )
        }
        nav.popBackStack()
    }
    BackHandler(enabled = vm.phase != Phase.DONE) { confirmExit = true }

    if (confirmExit) AlertDialog(
        onDismissRequest = { confirmExit = false },
        title = { Text("End workout?") },
        text = { Text(if (vm.logs.isEmpty()) "Nothing has been logged yet." else "Save the ${vm.logs.size} sets you've done, or discard them.") },
        confirmButton = { TextButton(onClick = { confirmExit = false; vm.finish() }) { Text(if (vm.logs.isEmpty()) "Quit" else "Finish now") } },
        dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Keep going") } },
    )

    Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 20.dp)) {
        if (vm.phase == Phase.DONE) {
            Summary(workout, vm, onSave = ::save, onDiscard = { nav.popBackStack() })
            return@Column
        }
        // Header
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            IconButton(onClick = { confirmExit = true }) { Icon(Icons.Filled.Close, "End workout") }
            LinearProgressIndicator(
                progress = { (vm.idx + if (vm.phase == Phase.REST) 1f else 0f) / vm.steps.size },
                modifier = Modifier.weight(1f).height(6.dp).clip(CircleShape), color = Brand,
            )
            Text(clock(((now - vm.startedAt) / 1000).toInt()), modifier = Modifier.padding(start = 12.dp), color = TextDim)
        }
        step ?: return@Column

        if (vm.phase == Phase.REST) {
            val nxt = vm.steps.getOrNull(vm.idx + 1)
            Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("REST", color = TextDim, style = MaterialTheme.typography.titleMedium, letterSpacing = 4.sp)
                Text(clock(vm.remaining), fontSize = 88.sp, fontWeight = FontWeight.Black, color = Brand)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { vm.remaining += 15 }) { Text("+15s") }
                    Button(onClick = { vm.next() }) { Text("Skip rest") }
                }
                if (nxt != null) {
                    Spacer(Modifier.height(40.dp))
                    Text("Up next", color = TextDim)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExerciseThumb(nxt.exercise, 48.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(nxt.exercise.name, style = MaterialTheme.typography.titleMedium)
                            Text("Set ${nxt.setNo} of ${nxt.item.sets} · ${if (nxt.exercise.timed) "${nxt.item.target}s" else "${nxt.item.target} reps"}", color = TextDim)
                        }
                    }
                }
            }
            return@Column
        }

        // WORK
        val ex = step.exercise
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(16.dp))
            ExerciseThumb(ex, 140.dp, 28.dp)
            Spacer(Modifier.height(16.dp))
            Text(ex.name, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill("Set ${step.setNo} of ${step.item.sets}", Brand, filled = true)
                Pill(ex.primary.label, muscleColor(ex.primary))
            }
            Spacer(Modifier.height(24.dp))

            if (ex.timed) {
                Text(clock(vm.remaining), fontSize = 72.sp, fontWeight = FontWeight.Black)
                Text("Target ${step.item.target}s", color = TextDim)
            } else {
                Text("REPS", color = TextDim, style = MaterialTheme.typography.labelMedium, letterSpacing = 3.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoundIcon(Icons.Filled.Remove) { if (vm.reps > 0) vm.reps-- }
                    Text("${vm.reps}", fontSize = 64.sp, fontWeight = FontWeight.Black, modifier = Modifier.widthIn(min = 120.dp), textAlign = TextAlign.Center)
                    RoundIcon(Icons.Filled.Add) { vm.reps++ }
                }
                Text("Target ${step.item.target}", color = TextDim)
                if (ex.equipment.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = vm.weight,
                        onValueChange = { v -> if (v.length <= 6 && v.all { it.isDigit() || it == '.' || it == ',' }) vm.weight = v },
                        label = { Text("Weight (kg)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.width(180.dp), shape = RoundedCornerShape(14.dp),
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Surface1).padding(14.dp)) {
                ex.steps.forEachIndexed { i, s ->
                    Text("${i + 1}. $s", style = MaterialTheme.typography.bodyMedium, color = TextDim, modifier = Modifier.padding(vertical = 2.dp))
                }
            }
        }

        Row(Modifier.padding(vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = vm::skipExercise) { Text("Skip exercise") }
            Spacer(Modifier.weight(1f))
            if (ex.timed && !vm.timerRunning && vm.remaining == step.item.target) {
                Button(onClick = { vm.timerRunning = true }, modifier = Modifier.height(56.dp), shape = RoundedCornerShape(16.dp)) {
                    Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("Start timer", fontWeight = FontWeight.Bold)
                }
            } else {
                if (ex.timed) OutlinedButton(onClick = { vm.timerRunning = !vm.timerRunning }, modifier = Modifier.height(56.dp)) {
                    Icon(if (vm.timerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow, null)
                }
                Button(onClick = vm::completeSet, modifier = Modifier.height(56.dp), shape = RoundedCornerShape(16.dp)) {
                    Icon(Icons.Filled.Check, null); Spacer(Modifier.width(6.dp)); Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun RoundIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    FilledIconButton(
        onClick = onClick, modifier = Modifier.size(52.dp),
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = Surface2, contentColor = Color.White),
    ) { Icon(icon, null) }
}

@Composable
private fun ColumnScope.Summary(workout: Workout, vm: PlayerViewModel, onSave: () -> Unit, onDiscard: () -> Unit) {
    val duration = (((if (vm.finishedAt > 0) vm.finishedAt else System.currentTimeMillis()) - vm.startedAt) / 1000).toInt()
    val volume = vm.logs.sumOf { it.reps * it.weightKg }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(48.dp))
        Box(Modifier.size(96.dp).clip(CircleShape).background(if (vm.logs.isEmpty()) Surface2 else Good), contentAlignment = Alignment.Center) {
            Icon(if (vm.logs.isEmpty()) Icons.Filled.Close else Icons.Filled.EmojiEvents, null, tint = Color.White, modifier = Modifier.size(52.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(if (vm.logs.isEmpty()) "No sets logged" else "Workout complete!", style = MaterialTheme.typography.headlineMedium)
        Text(workout.title, color = TextDim)
        Spacer(Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryStat("Time", clock(duration), Modifier.weight(1f))
            SummaryStat("Sets", vm.logs.size.toString(), Modifier.weight(1f))
            SummaryStat("Volume", if (volume > 0) fmtKg(volume) else "–", Modifier.weight(1f))
        }
    }
    if (vm.logs.isNotEmpty()) {
        BigButton("Save workout", Modifier.padding(top = 16.dp), icon = Icons.Filled.Check, onClick = onSave)
        TextButton(onClick = onDiscard, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) { Text("Discard", color = TextDim) }
    } else {
        BigButton("Close", Modifier.padding(vertical = 16.dp), onClick = onDiscard)
    }
}

@Composable
private fun SummaryStat(label: String, value: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(Surface1).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(label, color = TextDim, style = MaterialTheme.typography.bodySmall)
    }
}

fun clock(sec: Int): String = "%d:%02d".format(sec.coerceAtLeast(0) / 60, sec.coerceAtLeast(0) % 60)
