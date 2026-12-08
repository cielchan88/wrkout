package fit.wrkout.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import fit.wrkout.app.AppViewModel
import fit.wrkout.app.data.*
import fit.wrkout.app.ui.BigButton
import fit.wrkout.app.ui.muscleColor
import fit.wrkout.app.ui.theme.*

private val DAY_NAMES = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

/** Survives rotation: "1:CHEST,TRICEPS;3:QUADS". */
private val DaysSaver = Saver<MutableState<Map<Int, Set<Muscle>>>, String>(
    save = { st -> st.value.entries.joinToString(";") { (d, ms) -> "$d:" + ms.joinToString(",") { it.name } } },
    restore = { str ->
        mutableStateOf(
            str.split(";").filter { it.contains(':') }.associate { e ->
                val (d, ms) = e.split(":", limit = 2)
                d.toInt() to ms.split(",").filter { it.isNotBlank() }.map { Muscle.valueOf(it) }.toSet()
            },
        )
    },
)

/**
 * The user's own week: for each weekday, pick the muscles to train (or a one-tap preset such as Push or
 * Legs); days left empty are rest days. Starts from the saved custom days, or from the automatic plan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomPlanScreen(state: AppState, vm: AppViewModel, nav: NavHostController) {
    val profile = state.profile ?: return
    var days by rememberSaveable(saver = DaysSaver) {
        mutableStateOf(profile.customDays.filterValues { it.isNotEmpty() }.ifEmpty { PlanGenerator.autoDays(profile) })
    }
    var open by rememberSaveable { mutableIntStateOf(days.filterValues { it.isNotEmpty() }.keys.minOrNull() ?: 1) }
    val training = days.count { it.value.isNotEmpty() }
    val preview = remember(days, profile) {
        if (training == 0) null else PlanGenerator.weeklyPlan(profile.copy(customPlan = true, customDays = days))
    }
    val clashes = remember(days) { PlanGenerator.backToBack(days) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Custom plan") },
                navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            )
        },
        bottomBar = {
            Column(Modifier.fillMaxWidth().background(Bg).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    when (training) {
                        0 -> "Pick at least one day to train"
                        1 -> "1 training day · 6 rest days"
                        else -> "$training training days · ${7 - training} rest days"
                    },
                    color = TextDim, style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                BigButton("Save plan", enabled = training > 0, icon = Icons.Filled.Check) {
                    vm.saveCustomPlan(days)
                    nav.popBackStack()
                }
            }
        },
    ) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
            item {
                Text("Choose what you train on each day. Days with nothing picked are rest days.", color = TextDim)
                Spacer(Modifier.height(16.dp))
            }
            items(7) { i ->
                val dow = i + 1
                DayEditor(
                    dow = dow,
                    muscles = days[dow].orEmpty(),
                    workout = preview?.days?.firstOrNull { it.weekday == dow }?.workout,
                    expanded = open == dow,
                    onToggle = { open = if (open == dow) 0 else dow },
                    onChange = { days = days + (dow to it) },
                )
                Spacer(Modifier.height(10.dp))
            }
            if (training == 7) item {
                Advice("No rest day. Muscles grow while you recover, so consider keeping at least one day off.")
            }
            if (clashes.isNotEmpty()) item {
                val pairs = clashes.take(3).joinToString("; ") { (a, b, m) ->
                    "${dayName(a)}–${dayName(b)}: ${m.sortedBy { it.ordinal }.joinToString { it.label.lowercase() }}"
                } + if (clashes.size > 3) "; …" else ""
                Advice("Same muscles on back-to-back days ($pairs). Most muscles need about 48 hours to recover.")
            }
            if (profile.customPlan) item {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { vm.useAutoPlan(); nav.popBackStack() }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.AutoAwesome, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Use the automatic plan instead")
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun Advice(text: String) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(16.dp))
            .background(Brand.copy(alpha = 0.1f)).padding(14.dp),
    ) {
        Icon(Icons.Filled.Info, null, tint = Brand, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun DayEditor(
    dow: Int,
    muscles: Set<Muscle>,
    workout: Workout?,
    expanded: Boolean,
    onToggle: () -> Unit,
    onChange: (Set<Muscle>) -> Unit,
) {
    val rest = muscles.isEmpty()
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Surface1)
            .border(1.5.dp, if (expanded) Brand.copy(alpha = 0.7f) else Color.Transparent, shape),
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onToggle).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(if (rest) Surface2 else Brand.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (rest) Icons.Filled.Bedtime else Icons.Filled.FitnessCenter, null,
                    tint = if (rest) TextDim else Brand, modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(DAY_NAMES[dow - 1], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    if (rest) "Rest" else PlanGenerator.customTitle(muscles),
                    color = if (rest) TextDim else Color.White, style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                if (workout != null) {
                    Text(
                        "${workout.items.size} exercises · ${workout.estMinutes} min",
                        color = TextDim, style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, if (expanded) "Collapse" else "Edit", tint = TextDim)
        }
        AnimatedVisibility(expanded) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                Text("Quick pick", color = TextDim, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlanGenerator.presets.forEach { (label, set) ->
                        FilterChip(selected = muscles == set, onClick = { onChange(set) }, label = { Text(label) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Muscles", color = TextDim, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Muscle.entries.forEach { m ->
                        val on = m in muscles
                        FilterChip(
                            selected = on,
                            onClick = { onChange(if (on) muscles - m else muscles + m) },
                            label = { Text(m.label) },
                            leadingIcon = {
                                if (on) Icon(Icons.Filled.Check, null, Modifier.size(FilterChipDefaults.IconSize))
                                else Box(Modifier.size(10.dp).clip(CircleShape).background(muscleColor(m)))
                            },
                        )
                    }
                }
            }
        }
    }
}
