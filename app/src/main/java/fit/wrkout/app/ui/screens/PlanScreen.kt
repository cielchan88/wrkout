package fit.wrkout.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import fit.wrkout.app.AppViewModel
import fit.wrkout.app.data.*
import fit.wrkout.app.ui.*
import fit.wrkout.app.ui.theme.*
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlanScreen(state: AppState, vm: AppViewModel, nav: NavHostController) {
    val profile = state.profile ?: return
    val plan = remember(profile) { PlanGenerator.weeklyPlan(profile) }
    val today = LocalDate.now()
    val todayDow = today.dayOfWeek.value
    val weekLogs = Stats.logsThisWeek(state.logs, today)
    val doneKeys = weekLogs.map { it.key }.toSet()
    val todayPlan = plan.days.withIndex().firstOrNull { it.value.weekday == todayDow }
    val next = plan.days.withIndex().firstOrNull { it.value.weekday >= todayDow && "plan:${it.index}" !in doneKeys }
        ?: plan.days.withIndex().first()

    val bar = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        Modifier.nestedScroll(bar.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text("Wrkout", style = MaterialTheme.typography.headlineSmall, color = Brand) },
                actions = { IconButton(onClick = { nav.navigate("settings") }) { Icon(Icons.Filled.Settings, "Settings") } },
                scrollBehavior = bar,
            )
        },
    ) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
            item {
                Text(
                    listOfNotNull(
                        "Custom plan".takeIf { profile.usesCustomPlan }, profile.goal.label,
                        "${profile.trainingDays}× per week", profile.place.label,
                    ).joinToString(" · "),
                    color = TextDim,
                )
                Spacer(Modifier.height(12.dp))
                WeekStrip(plan, doneKeys, todayDow)
            }

            item {
                SectionTitle(if (todayPlan != null) "Today" else "Rest day")
                val (idx, day) = todayPlan ?: next
                val key = "plan:$idx"
                HeroCard(
                    title = day.workout.title,
                    meta = "${day.workout.estMinutes} min · ${day.workout.items.size} exercises",
                    done = key in doneKeys,
                    note = if (todayPlan == null) "Recovery is part of the plan. Up next:" else null,
                    onOpen = { nav.openWorkout(key) },
                    onStart = { nav.openPlayer(key) },
                )
            }

            item {
                Spacer(Modifier.height(16.dp))
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("Day streak", Stats.streak(state.logs, today).toString(), Icons.Filled.LocalFireDepartment, Modifier.weight(1f))
                    StatTile("This week", "${plan.days.indices.count { "plan:$it" in doneKeys }}/${plan.days.size}", Icons.Filled.CheckCircle, Modifier.weight(1f))
                    StatTile("Total", state.logs.size.toString(), Icons.Filled.EmojiEvents, Modifier.weight(1f))
                }
            }

            item {
                SectionTitle("21-day challenge")
                val done = state.challengeDone.size
                Panel(onClick = { nav.navigate("challenge") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (done >= Challenge.DAYS) "Challenge complete" else "Day ${Challenge.nextOpenDay(state.challengeDone)} of 21", style = MaterialTheme.typography.titleMedium)
                            Text("Build a habit with 21 progressive sessions", color = TextDim, style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.Filled.EmojiEvents, null, tint = Brand, modifier = Modifier.size(32.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    ProgressBar({ done / 21f }, Modifier.fillMaxWidth())
                }
            }

            item {
                SectionTitle("This week")
                // Chips wrap onto a second line on narrow screens with large fonts instead of squeezing the title.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 6.dp),
                ) {
                    AssistChip(
                        onClick = { nav.navigate("custom-plan") },
                        label = { Text(if (profile.usesCustomPlan) "Edit my days" else "Customize days") },
                        leadingIcon = { Icon(Icons.Filled.EditCalendar, null, Modifier.size(AssistChipDefaults.IconSize)) },
                    )
                    AssistChip(
                        onClick = vm::regeneratePlan,
                        label = { Text("Shuffle exercises") },
                        leadingIcon = { Icon(Icons.Filled.Refresh, null, Modifier.size(AssistChipDefaults.IconSize)) },
                    )
                }
            }
            items(plan.days.size) { i ->
                val d = plan.days[i]
                val key = "plan:$i"
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
                    Text(dayName(d.weekday), color = if (d.weekday == todayDow) Brand else TextDim, fontWeight = FontWeight.Bold, modifier = Modifier.width(44.dp))
                    WorkoutCard(d.workout, Modifier.weight(1f), badge = if (key in doneKeys) "Done" else null) { nav.openWorkout(key) }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

fun dayName(dow: Int) = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")[dow - 1]

@Composable
private fun WeekStrip(plan: PlanGenerator.WeeklyPlan, doneKeys: Set<String>, todayDow: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        (1..7).forEach { dow ->
            val idx = plan.days.indexOfFirst { it.weekday == dow }
            val training = idx >= 0
            val done = training && "plan:$idx" in doneKeys
            val isToday = dow == todayDow
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(dayName(dow).take(1), color = if (isToday) Brand else TextDim, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier.size(38.dp).clip(CircleShape)
                        .background(if (done) Brand else if (training) Surface2 else Color.Transparent)
                        .border(2.dp, if (isToday) Brand else Color.Transparent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        done -> Icon(Icons.Filled.Check, null, tint = Color.Black, modifier = Modifier.size(20.dp))
                        training -> Icon(Icons.Filled.FitnessCenter, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        else -> Text("–", color = TextDim)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCard(title: String, meta: String, done: Boolean, note: String?, onOpen: () -> Unit, onStart: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Brand, BrandDeep)))
            .clickable(onClick = onOpen).padding(20.dp),
    ) {
        if (note != null) Text(note, color = Color.Black.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
        Text(title, color = Color.Black, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text(meta, color = Color.Black.copy(alpha = 0.75f))
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onStart,
            colors = ButtonDefaults.buttonColors(containerColor = Color.Black, contentColor = Brand),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(if (done) Icons.Filled.Replay else Icons.Filled.PlayArrow, null)
            Spacer(Modifier.width(6.dp))
            Text(if (done) "Do it again" else "Start workout", fontWeight = FontWeight.Bold)
        }
    }
}
