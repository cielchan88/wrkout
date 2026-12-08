package fit.wrkout.app.ui

import android.net.Uri
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import fit.wrkout.app.AppViewModel
import fit.wrkout.app.ui.screens.*
import fit.wrkout.app.ui.theme.Brand

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("plan", "Plan", Icons.Filled.CalendarMonth),
    Tab("workouts", "Workouts", Icons.Filled.FitnessCenter),
    Tab("library", "Exercises", Icons.Filled.MenuBook),
    Tab("progress", "Progress", Icons.Filled.Insights),
)

fun NavHostController.openWorkout(key: String) = navigate("workout/${Uri.encode(key)}")
fun NavHostController.openPlayer(key: String) = navigate("player/${Uri.encode(key)}")
fun NavHostController.openExercise(id: String) = navigate("exercise/$id")

@Composable
fun WrkoutApp(vm: AppViewModel = viewModel(factory = AppViewModel.Factory)) {
    val state by vm.state.collectAsStateWithLifecycle()

    if (state.profile == null) {
        OnboardingScreen(initial = null, onDone = vm::saveProfile)
        return
    }

    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = tabs.any { it.route == route }

    Scaffold(
        bottomBar = {
            if (showBar) NavigationBar {
                tabs.forEach { t ->
                    NavigationBarItem(
                        selected = route == t.route,
                        onClick = {
                            nav.navigate(t.route) {
                                popUpTo("plan") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(t.icon, null) },
                        label = { Text(t.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = androidx.compose.ui.graphics.Color.Black,
                            indicatorColor = Brand,
                        ),
                    )
                }
            }
        },
    ) { pad ->
        // Inner screens have their own Scaffolds; give them the bar's space and mark those insets consumed.
        val hostModifier = if (showBar) Modifier.padding(bottom = pad.calculateBottomPadding()).consumeWindowInsets(WindowInsets.navigationBars) else Modifier
        NavHost(nav, startDestination = "plan", modifier = hostModifier) {
            composable("plan") { PlanScreen(state, vm, nav) }
            composable("workouts") { WorkoutsScreen(nav) }
            composable("library") { LibraryScreen(nav) }
            composable("progress") { ProgressScreen(state, vm, nav) }
            composable("challenge") { ChallengeScreen(state, vm, nav) }
            composable("settings") { SettingsScreen(state, vm, nav) }
            composable("custom-plan") { CustomPlanScreen(state, vm, nav) }
            composable("edit-profile") {
                OnboardingScreen(initial = state.profile, onDone = { vm.saveProfile(it); nav.popBackStack() }, onCancel = { nav.popBackStack() })
            }
            composable("workout/{key}") { e ->
                WorkoutDetailScreen(Uri.decode(e.arguments?.getString("key").orEmpty()), state, nav)
            }
            composable("player/{key}") { e ->
                PlayerScreen(Uri.decode(e.arguments?.getString("key").orEmpty()), state, vm, nav)
            }
            composable("exercise/{id}") { e ->
                ExerciseDetailScreen(e.arguments?.getString("id").orEmpty(), state, nav)
            }
        }
    }
}
