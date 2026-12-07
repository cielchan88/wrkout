package fit.wrkout.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import fit.wrkout.app.AppViewModel
import fit.wrkout.app.data.AppState
import fit.wrkout.app.data.Challenge
import fit.wrkout.app.ui.BigButton
import fit.wrkout.app.ui.openWorkout
import fit.wrkout.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChallengeScreen(state: AppState, vm: AppViewModel, nav: NavHostController) {
    val done = state.challengeDone
    val nextDay = Challenge.nextOpenDay(done)
    var confirmReset by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("21-day challenge") },
                navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = { if (done.isNotEmpty()) IconButton(onClick = { confirmReset = true }) { Icon(Icons.Filled.RestartAlt, "Restart challenge") } },
            )
        },
        bottomBar = {
            if (done.size < Challenge.DAYS) Box(Modifier.navigationBarsPadding().padding(16.dp)) {
                BigButton("Start day $nextDay", icon = Icons.Filled.PlayArrow) { nav.openWorkout("ch:$nextDay") }
            }
        },
    ) { pad ->
        LazyVerticalGrid(
            GridCells.Fixed(7), Modifier.padding(pad), contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(bottom = 12.dp)) {
                    Text("${done.size} of ${Challenge.DAYS} days complete", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Sessions get longer each week and harder in week 3. They use your equipment and goal. Days unlock in order.",
                        color = TextDim,
                    )
                }
            }
            items(Challenge.DAYS) { i ->
                val d = i + 1
                val isDone = d in done
                val open = isDone || d == nextDay
                Box(
                    Modifier.aspectRatio(1f).clip(RoundedCornerShape(12.dp))
                        .background(if (isDone) Brand else Surface1)
                        .border(2.dp, if (d == nextDay && !isDone) Brand else Color.Transparent, RoundedCornerShape(12.dp))
                        .clickable(enabled = open) { nav.openWorkout("ch:$d") },
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        isDone -> Icon(Icons.Filled.Check, "Day $d done", tint = Color.Black)
                        open -> Text("$d", fontWeight = FontWeight.Bold, color = Brand)
                        else -> Icon(Icons.Filled.Lock, "Day $d locked", tint = TextDim, modifier = Modifier.size(16.dp))
                    }
                }
            }
            if (done.size >= Challenge.DAYS) item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.EmojiEvents, null, tint = Brand, modifier = Modifier.size(64.dp))
                    Text("You finished all 21 days.", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }

    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        title = { Text("Restart the challenge?") },
        text = { Text("Your challenge progress goes back to day 1. Your workout history stays.") },
        confirmButton = { TextButton(onClick = { vm.resetChallenge(); confirmReset = false }) { Text("Restart") } },
        dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
    )
}
