package fit.wrkout.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import fit.wrkout.app.data.*
import fit.wrkout.app.ui.*
import fit.wrkout.app.ui.theme.Brand
import fit.wrkout.app.ui.theme.TextDim

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutsScreen(nav: NavHostController) {
    var setting by rememberSaveable { mutableStateOf(Catalog.Setting.HOME_BODYWEIGHT) }
    var level by rememberSaveable { mutableStateOf(Level.BEGINNER) }
    val list = remember(setting, level) { Catalog.entries.filter { it.setting == setting && it.workout.level == level } }

    val bar = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(Modifier.nestedScroll(bar.nestedScrollConnection), topBar = { TopAppBar(title = { Text("Workouts") }, scrollBehavior = bar) }) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text("${Catalog.entries.size} ready-made workouts for home and gym", color = TextDim)
                Spacer(Modifier.height(12.dp))
                // Chips size to their text and scroll sideways, so large system fonts can't wrap or squash them.
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Catalog.Setting.entries.forEach { s ->
                        val (label, icon) = when (s) {
                            Catalog.Setting.HOME_BODYWEIGHT -> "Bodyweight" to Icons.Filled.AccessibilityNew
                            Catalog.Setting.HOME_DUMBBELL -> "Dumbbells" to Icons.Filled.FitnessCenter
                            Catalog.Setting.GYM -> "Gym" to Icons.Filled.Apartment
                        }
                        FilterChip(
                            selected = setting == s, onClick = { setting = s },
                            label = { Text(label, maxLines = 1) },
                            leadingIcon = { Icon(icon, null, Modifier.size(FilterChipDefaults.IconSize)) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Level.entries.forEach { l ->
                        FilterChip(selected = level == l, onClick = { level = l }, label = { Text(l.label) })
                    }
                }
            }
            items(list, key = { it.workout.id }) { e ->
                WorkoutCard(e.workout) { nav.openWorkout(e.workout.id) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkoutDetailScreen(key: String, state: AppState, nav: NavHostController) {
    val workout = remember(key, state.profile) { WorkoutResolver.resolve(key, state) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            )
        },
        bottomBar = {
            if (workout != null) Box(Modifier.navigationBarsPadding().padding(16.dp)) {
                BigButton("Start workout", icon = Icons.Filled.PlayArrow) { nav.openPlayer(key) }
            }
        },
    ) { pad ->
        if (workout == null) {
            Box(Modifier.padding(pad).padding(16.dp)) { Text("Workout not found.") }
            return@Scaffold
        }
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(horizontal = 16.dp)) {
            item {
                Text(workout.title, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(4.dp))
                Text(workout.subtitle, color = TextDim)
                Spacer(Modifier.height(16.dp))
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("Minutes", "~${workout.estMinutes}", Icons.Filled.Timer, Modifier.weight(1f))
                    StatTile("Exercises", workout.items.size.toString(), Icons.Filled.FitnessCenter, Modifier.weight(1f))
                    StatTile("Sets", workout.items.sumOf { it.sets }.toString(), Icons.Filled.Repeat, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                val muscles = workout.items.mapNotNull { ExerciseDb.byId(it.exerciseId)?.primary }.distinct()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    muscles.forEach { Pill(it.label, muscleColor(it)) }
                }
                SectionTitle("Exercises")
            }
            items(workout.items) { item -> ExerciseRow(item) { nav.openExercise(item.exerciseId) } }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
