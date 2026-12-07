package fit.wrkout.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import fit.wrkout.app.data.*
import fit.wrkout.app.ui.*
import fit.wrkout.app.ui.theme.Brand
import fit.wrkout.app.ui.theme.Surface1
import fit.wrkout.app.ui.theme.TextDim
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(nav: NavHostController) {
    var query by rememberSaveable { mutableStateOf("") }
    var muscle by rememberSaveable { mutableStateOf<Muscle?>(null) }
    var bodyweightOnly by rememberSaveable { mutableStateOf(false) }
    var equipment by rememberSaveable { mutableStateOf<Equipment?>(null) }

    val list = remember(query, muscle, bodyweightOnly, equipment) {
        ExerciseDb.all.filter { e ->
            (query.isBlank() || e.name.contains(query.trim(), ignoreCase = true)) &&
                (muscle == null || e.primary == muscle || muscle in e.secondary) &&
                (!bodyweightOnly || e.equipment.isEmpty()) &&
                (equipment == null || equipment in e.equipment)
        }.sortedBy { it.name }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Exercises") }) }) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(horizontal = 16.dp)) {
            item {
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("Search ${ExerciseDb.all.size} exercises") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, "Clear") } },
                    shape = RoundedCornerShape(16.dp),
                )
                Spacer(Modifier.height(10.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = muscle == null, onClick = { muscle = null }, label = { Text("All muscles") })
                    Muscle.entries.forEach { m ->
                        FilterChip(selected = muscle == m, onClick = { muscle = if (muscle == m) null else m }, label = { Text(m.label) })
                    }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = bodyweightOnly, onClick = { bodyweightOnly = !bodyweightOnly; equipment = null }, label = { Text("Bodyweight") })
                    Equipment.entries.forEach { e ->
                        FilterChip(
                            selected = equipment == e,
                            onClick = { equipment = if (equipment == e) null else e; bodyweightOnly = false },
                            label = { Text(e.label) },
                        )
                    }
                }
                Text("${list.size} results", color = TextDim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 8.dp))
            }
            items(list, key = { it.id }) { e ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { nav.openExercise(e.id) }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ExerciseThumb(e)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(e.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            e.primary.label + " · " + (if (e.equipment.isEmpty()) "Bodyweight" else e.equipment.joinToString { it.label }),
                            color = TextDim, style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Icon(Icons.Filled.ChevronRight, null, tint = TextDim)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExerciseDetailScreen(id: String, state: AppState, nav: NavHostController) {
    val e = ExerciseDb.byId(id)
    Scaffold(
        topBar = {
            TopAppBar(title = {}, navigationIcon = {
                IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            })
        },
    ) { pad ->
        if (e == null) { Text("Exercise not found.", Modifier.padding(pad).padding(16.dp)); return@Scaffold }
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp)) {
            item {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { ExerciseThumb(e, 160.dp, 32.dp) }
                Spacer(Modifier.height(20.dp))
                Text(e.name, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill(e.primary.label, muscleColor(e.primary), filled = true)
                    e.secondary.forEach { Pill(it.label, muscleColor(it)) }
                    Pill(if (e.equipment.isEmpty()) "Bodyweight" else e.equipment.joinToString { it.label })
                    Pill(e.difficulty.label)
                    if (e.compound) Pill("Compound")
                    if (e.timed) Pill("Timed")
                }
                SectionTitle("How to do it")
            }
            items(e.steps.size) { i ->
                Row(Modifier.padding(bottom = 12.dp)) {
                    Surface(color = Brand, shape = CircleShape, modifier = Modifier.size(28.dp)) {
                        Box(contentAlignment = Alignment.Center) { Text("${i + 1}", color = Color.Black, fontWeight = FontWeight.Bold) }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(e.steps[i], modifier = Modifier.padding(top = 3.dp))
                }
            }
            if (e.tip.isNotEmpty()) item {
                Card {
                    Row {
                        Icon(Icons.Filled.Lightbulb, null, tint = Brand)
                        Spacer(Modifier.width(10.dp))
                        Text(e.tip)
                    }
                }
            }
            item {
                SectionTitle("Your history")
                val sessions = state.logs.filter { l -> l.sets.any { it.exerciseId == e.id } }.sortedByDescending { it.startedAt }
                val record = Stats.records(state.logs).firstOrNull { it.exercise.id == e.id }
                if (sessions.isEmpty()) {
                    Text("You haven't done this exercise yet.", color = TextDim)
                } else {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).padding(vertical = 4.dp)) {
                        if (record != null) Text("Best set: ${fmtKg(record.weightKg)} × ${record.reps} (est. 1RM ${fmtKg(record.est1Rm)})", fontWeight = FontWeight.Bold)
                        Text("Performed in ${sessions.size} workout${if (sessions.size == 1) "" else "s"}", color = TextDim)
                        Text("Last: ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(sessions.first().startedAt))}", color = TextDim)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Surface(color = Surface1, shape = RoundedCornerShape(12.dp)) {
                    Text(
                        "Video demos aren't included. Follow the steps above and start light.",
                        color = TextDim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
    }
}

fun fmtKg(v: Double): String = if (v % 1.0 == 0.0) "${v.toInt()} kg" else "%.1f kg".format(v)
