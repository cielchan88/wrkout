package fit.wrkout.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import fit.wrkout.app.data.*
import fit.wrkout.app.ui.BigButton
import fit.wrkout.app.ui.ChoiceCard
import fit.wrkout.app.ui.Panel
import fit.wrkout.app.ui.ProgressBar
import fit.wrkout.app.ui.theme.Brand
import fit.wrkout.app.ui.theme.TextDim

private enum class Step { GOAL, LEVEL, PLACE, EQUIPMENT, SCHEDULE }

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(initial: Profile?, onDone: (Profile) -> Unit, onCancel: (() -> Unit)? = null) {
    var p by remember { mutableStateOf(initial ?: Profile()) }
    var stepIdx by remember { mutableIntStateOf(0) }
    val steps = remember(p.place) {
        Step.entries.filter { it != Step.EQUIPMENT || p.place == Place.HOME }
    }
    val step = steps[stepIdx.coerceAtMost(steps.lastIndex)]

    fun back() { if (stepIdx > 0) stepIdx-- else onCancel?.invoke() }
    BackHandler(enabled = stepIdx > 0 || onCancel != null) { back() }

    Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (stepIdx > 0 || onCancel != null) {
                IconButton(onClick = ::back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            } else Spacer(Modifier.size(48.dp))
            ProgressBar({ (stepIdx + 1f) / steps.size }, Modifier.weight(1f).padding(horizontal = 12.dp))
            Text("${stepIdx + 1}/${steps.size}", color = TextDim, style = MaterialTheme.typography.labelMedium)
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 24.dp)) {
            when (step) {
                Step.GOAL -> {
                    Header("What's your main goal?", "Your plan's sets, reps and rest are tuned to this.")
                    val icons = mapOf(Goal.BUILD_MUSCLE to Icons.Filled.FitnessCenter, Goal.LOSE_WEIGHT to Icons.Filled.LocalFireDepartment, Goal.GET_STRONGER to Icons.Filled.EmojiEvents)
                    Goal.entries.forEach { g ->
                        ChoiceCard(g.label, g.blurb, p.goal == g, icons[g]) { p = p.copy(goal = g) }
                        Spacer(Modifier.height(12.dp))
                    }
                }
                Step.LEVEL -> {
                    Header("What's your fitness level?", "Harder exercises unlock as your level goes up.")
                    Level.entries.forEach { l ->
                        ChoiceCard(l.label, l.blurb, p.level == l, Icons.Filled.SignalCellularAlt) { p = p.copy(level = l) }
                        Spacer(Modifier.height(12.dp))
                    }
                }
                Step.PLACE -> {
                    Header("Where will you train?", "Gym plans can use every machine. Home plans use only what you own.")
                    ChoiceCard("At home", "Bodyweight plus any equipment you have", p.place == Place.HOME, Icons.Filled.Home) { p = p.copy(place = Place.HOME) }
                    Spacer(Modifier.height(12.dp))
                    ChoiceCard("At the gym", "Barbells, dumbbells, cables and machines", p.place == Place.GYM, Icons.Filled.FitnessCenter) { p = p.copy(place = Place.GYM) }
                }
                Step.EQUIPMENT -> {
                    Header("What equipment do you have?", "Select all that apply. Leave it empty for bodyweight only.")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Equipment.entries.filter { it != Equipment.CABLE && it != Equipment.MACHINE }.forEach { e ->
                            val on = e in p.equipment
                            FilterChip(
                                selected = on,
                                onClick = { p = p.copy(equipment = if (on) p.equipment - e else p.equipment + e) },
                                label = { Text(e.label) },
                                leadingIcon = if (on) {{ Icon(Icons.Filled.Check, null, Modifier.size(18.dp)) }} else null,
                            )
                        }
                    }
                }
                Step.SCHEDULE -> {
                    Header("Your weekly schedule", "Pick a schedule you can keep up. Consistency beats intensity.")
                    if (p.usesCustomPlan) {
                        // The days slider only drives the automatic split; say so instead of showing a control that does nothing.
                        Panel {
                            Text("You're on a custom weekly plan", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            p.customDays.filterValues { it.isNotEmpty() }.toSortedMap().forEach { (d, m) ->
                                Text("${dayName(d)} · ${PlanGenerator.customTitle(m)}", color = TextDim, style = MaterialTheme.typography.bodyMedium)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("Change days and muscles from Plan → Customize days.", color = TextDim, style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { p = p.copy(customPlan = false) }, contentPadding = PaddingValues(0.dp)) {
                                Text("Switch to the automatic plan")
                            }
                        }
                    } else {
                        Text("Workouts per week: ${p.daysPerWeek}", style = MaterialTheme.typography.titleMedium)
                        Slider(
                            value = p.daysPerWeek.toFloat(), onValueChange = { p = p.copy(daysPerWeek = it.toInt()) },
                            valueRange = 2f..6f, steps = 3,
                            // Quiet tick marks: Material's default paints the unselected ones in the brand colour.
                            colors = SliderDefaults.colors(
                                activeTickColor = Color.Black.copy(alpha = 0.35f), inactiveTickColor = TextDim.copy(alpha = 0.6f),
                            ),
                        )
                        Text(
                            when (p.daysPerWeek) {
                                2, 3 -> "Full-body sessions"
                                4 -> "Upper / lower split"
                                5 -> "Push / pull / legs + upper / lower"
                                else -> "Push / pull / legs, twice a week"
                            },
                            color = TextDim, style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Spacer(Modifier.height(28.dp))
                    Text("Minutes per session", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    // Number-only labels keep all four options on one row even with very large system fonts.
                    val lengths = listOf(20, 30, 45, 60)
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        lengths.forEachIndexed { i, m ->
                            SegmentedButton(
                                selected = p.minutes == m, onClick = { p = p.copy(minutes = m) },
                                shape = SegmentedButtonDefaults.itemShape(i, lengths.size),
                                label = { Text("$m", maxLines = 1) },
                            )
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                    Text("Weight unit", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        WeightUnit.entries.forEachIndexed { i, u ->
                            SegmentedButton(
                                selected = p.weightUnit == u, onClick = { p = p.copy(weightUnit = u) },
                                shape = SegmentedButtonDefaults.itemShape(i, WeightUnit.entries.size),
                                label = { Text(u.label, maxLines = 1) },
                            )
                        }
                    }
                }
            }
        }

        val last = stepIdx >= steps.lastIndex
        BigButton(
            if (last) (if (initial == null) "Build my plan" else "Save and rebuild plan") else "Continue",
            modifier = Modifier.padding(vertical = 16.dp),
        ) {
            if (last) onDone(p) else stepIdx++
        }
    }
}

@Composable
private fun Header(title: String, sub: String) {
    Text(title, style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(6.dp))
    Text(sub, color = TextDim)
    Spacer(Modifier.height(24.dp))
}
