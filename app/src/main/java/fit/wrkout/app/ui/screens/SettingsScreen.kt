package fit.wrkout.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import fit.wrkout.app.AppViewModel
import fit.wrkout.app.data.AppState
import fit.wrkout.app.data.Place
import fit.wrkout.app.data.WeightUnit
import fit.wrkout.app.ui.BigButton
import fit.wrkout.app.ui.Panel
import fit.wrkout.app.ui.SectionTitle
import fit.wrkout.app.ui.theme.TextDim

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(state: AppState, vm: AppViewModel, nav: NavHostController) {
    val p = state.profile ?: return
    var confirmReset by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
            SectionTitle("Your plan")
            Panel {
                Row2("Goal", p.goal.label)
                Row2("Level", p.level.label)
                Row2("Training at", p.place.label)
                if (p.place == Place.HOME) Row2("Equipment", if (p.equipment.isEmpty()) "Bodyweight only" else p.equipment.joinToString { it.label })
                Row2(
                    "Schedule",
                    if (p.usesCustomPlan) {
                        "Custom: " + p.customDays.filterValues { it.isNotEmpty() }.keys.sorted().joinToString { dayName(it) } + " · ${p.minutes} min"
                    } else "${p.daysPerWeek}× per week · ${p.minutes} min",
                )
            }
            Spacer(Modifier.height(12.dp))
            BigButton("Edit preferences", icon = Icons.Filled.Tune) { nav.navigate("edit-profile") }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { nav.navigate("custom-plan") }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Icon(Icons.Filled.EditCalendar, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (p.usesCustomPlan) "Edit my training days" else "Choose my own training days")
            }

            SectionTitle("Weight unit")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                WeightUnit.entries.forEachIndexed { i, u ->
                    SegmentedButton(
                        selected = p.weightUnit == u, onClick = { vm.setWeightUnit(u) },
                        shape = SegmentedButtonDefaults.itemShape(i, WeightUnit.entries.size),
                        label = { Text(u.label, maxLines = 1) },
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Used for entering and showing weights. Past workouts are converted, nothing is lost.",
                color = TextDim, style = MaterialTheme.typography.bodySmall,
            )

            SectionTitle("Data")
            Text("All data stays on this device. There is no account and nothing is uploaded.", color = TextDim)
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Reset all data", color = MaterialTheme.colorScheme.error)
            }
            SectionTitle("About")
            Text(
                "Plans are built by fixed rules from your goal, level and equipment. They are not medical advice. " +
                    "Stop if you feel pain, and check with a doctor before starting if you have a health condition.",
                color = TextDim,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        title = { Text("Reset everything?") },
        text = { Text("This deletes your profile, workout history and challenge progress. This can't be undone.") },
        confirmButton = { TextButton(onClick = { confirmReset = false; vm.resetAll() }) { Text("Reset", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
    )
}

@Composable
private fun Row2(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, color = TextDim, modifier = Modifier.width(110.dp))
        Text(value, modifier = Modifier.weight(1f))
    }
}
