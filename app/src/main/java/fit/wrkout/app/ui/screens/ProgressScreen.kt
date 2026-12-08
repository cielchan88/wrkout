package fit.wrkout.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import fit.wrkout.app.AppViewModel
import fit.wrkout.app.data.*
import fit.wrkout.app.ui.*
import fit.wrkout.app.ui.theme.*
import java.text.DateFormat
import java.time.format.DateTimeFormatter
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(state: AppState, vm: AppViewModel, nav: NavHostController) {
    val logs = remember(state.logs) { state.logs.sortedByDescending { it.startedAt } }
    val unit = state.profile?.weightUnit ?: WeightUnit.KG
    var open by remember { mutableStateOf<WorkoutLog?>(null) }

    val bar = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(Modifier.nestedScroll(bar.nestedScrollConnection), topBar = { TopAppBar(title = { Text("Progress") }, scrollBehavior = bar) }) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(horizontal = 16.dp)) {
            item {
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("Workouts", logs.size.toString(), Icons.Filled.FitnessCenter, Modifier.weight(1f))
                    StatTile("Minutes", (logs.sumOf { it.durationSec } / 60).toString(), Icons.Filled.Timer, Modifier.weight(1f))
                    StatTile("Streak", Stats.streak(logs).toString(), Icons.Filled.LocalFireDepartment, Modifier.weight(1f))
                }
            }
            if (logs.isEmpty()) {
                item {
                    Spacer(Modifier.height(40.dp))
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Insights, null, tint = TextDim, modifier = Modifier.size(56.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Finish your first workout to see your progress here.", color = TextDim)
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { nav.navigate("plan") { popUpTo("plan") } }) { Text("Go to my plan") }
                    }
                }
                return@LazyColumn
            }

            item {
                SectionTitle("Workouts per week")
                WeeklyChart(Stats.weeklyCounts(logs), target = state.profile?.trainingDays ?: 0)
            }

            val muscles = Stats.setsByMuscle(logs)
            if (muscles.isNotEmpty()) item {
                SectionTitle("Sets per muscle · last 30 days")
                val max = muscles.maxOf { it.second }.toFloat()
                Panel {
                    muscles.forEach { (m, n) ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 5.dp)) {
                            Text(m.label, modifier = Modifier.width(92.dp), style = MaterialTheme.typography.bodyMedium)
                            Box(Modifier.weight(1f).height(10.dp).clip(CircleShape).background(Surface2)) {
                                Box(Modifier.fillMaxWidth(n / max).fillMaxHeight().clip(CircleShape).background(muscleColor(m)))
                            }
                            Text("$n", modifier = Modifier.width(36.dp).padding(start = 8.dp), color = TextDim)
                        }
                    }
                }
            }

            val records = Stats.records(logs).take(8)
            if (records.isNotEmpty()) {
                item { SectionTitle("Personal records") }
                items(records, key = { "pr-" + it.exercise.id }) { r ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { nav.openExercise(r.exercise.id) }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExerciseThumb(r.exercise, 44.dp, 12.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(r.exercise.name, style = MaterialTheme.typography.titleMedium)
                            Text("${unit.format(r.weightKg)} × ${r.reps}", color = TextDim, style = MaterialTheme.typography.bodySmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(unit.format(r.est1Rm), fontWeight = FontWeight.Bold, color = Brand)
                            Text("est. 1RM", color = TextDim, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            item { SectionTitle("History") }
            items(logs, key = { it.id }) { l ->
                Panel(Modifier.padding(bottom = 10.dp), onClick = { open = l }) {
                    Text(l.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(l.startedAt)) +
                            " · ${clock(l.durationSec)} · ${l.sets.size} set${if (l.sets.size == 1) "" else "s"}" + (if (l.volumeKg > 0) " · ${unit.format(l.volumeKg)}" else ""),
                        color = TextDim, style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    open?.let { l ->
        AlertDialog(
            onDismissRequest = { open = null },
            title = { Text(l.title) },
            text = {
                Column {
                    l.sets.groupBy { it.exerciseId }.forEach { (id, sets) ->
                        Text(ExerciseDb.byId(id)?.name ?: id, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                        Text(
                            sets.joinToString("  ·  ") { s ->
                                when {
                                    s.seconds > 0 -> "${s.seconds}s"
                                    s.weightKg > 0 -> "${unit.format(s.weightKg)}×${s.reps}"
                                    else -> "${s.reps} reps"
                                }
                            },
                            color = TextDim, style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { open = null }) { Text("Close") } },
            dismissButton = { TextButton(onClick = { vm.deleteLog(l.id); open = null }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
        )
    }
}

@Composable
private fun WeeklyChart(data: List<Pair<java.time.LocalDate, Int>>, target: Int) {
    val max = maxOf(data.maxOf { it.second }, target, 1)
    val fmt = DateTimeFormatter.ofPattern("d MMM")
    Panel {
        Canvas(Modifier.fillMaxWidth().height(140.dp)) {
            val gap = 10.dp.toPx()
            val bw = (size.width - gap * (data.size - 1)) / data.size
            if (target > 0) {
                val y = size.height * (1 - target / max.toFloat())
                drawLine(TextDim.copy(alpha = 0.5f), Offset(0f, y), Offset(size.width, y), strokeWidth = 2f,
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
            }
            data.forEachIndexed { i, (_, n) ->
                val h = size.height * n / max
                val x = i * (bw + gap)
                drawRoundRect(Surface2, Offset(x, 0f), Size(bw, size.height), CornerRadius(8f, 8f))
                if (n > 0) drawRoundRect(if (n >= target && target > 0) Brand else BrandDeep.copy(alpha = 0.7f), Offset(x, size.height - h), Size(bw, h), CornerRadius(8f, 8f))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            data.forEachIndexed { i, (d, _) ->
                Text(if (i % 2 == 1 || i == data.lastIndex) d.format(fmt) else "", modifier = Modifier.weight(1f), color = TextDim, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
        if (target > 0) Text("Dashed line = your goal of $target per week", color = TextDim, style = MaterialTheme.typography.labelSmall)
    }
}
