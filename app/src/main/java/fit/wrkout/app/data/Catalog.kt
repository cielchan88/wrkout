package fit.wrkout.app.data

import fit.wrkout.app.data.PlanGenerator.Focus

/** Ready-made workouts: every focus × setting × level, built by the same rules as the plan. */
object Catalog {

    enum class Setting(val label: String, val equipment: Set<Equipment>) {
        HOME_BODYWEIGHT("Home · No equipment", emptySet()),
        HOME_DUMBBELL("Home · Dumbbells", setOf(Equipment.DUMBBELL)),
        GYM("Gym", Equipment.entries.toSet()),
    }

    private val foci = listOf(
        Focus.FULL_A, Focus.UPPER, Focus.LOWER, Focus.ABS_CORE, Focus.CHEST_DAY, Focus.BACK_DAY,
        Focus.ARMS, Focus.SHOULDERS_DAY, Focus.LEGS, Focus.HIIT,
    )

    data class Entry(val setting: Setting, val focus: Focus, val workout: Workout)

    val entries: List<Entry> by lazy {
        buildList {
            for (s in Setting.entries) for (f in foci) for (l in Level.entries) {
                val goal = if (f == Focus.HIIT) Goal.LOSE_WEIGHT else Goal.BUILD_MUSCLE
                val title = if (f == Focus.FULL_A) "Full body" else f.label
                val w = PlanGenerator.build(
                    id = "cat:${s.name}:${f.name}:${l.name}",
                    focus = f, goal = goal, level = l, available = s.equipment,
                    count = if (f == Focus.ABS_CORE || f == Focus.HIIT) 6 else 5,
                    variant = f.ordinal, title = title, subtitle = "${s.label} · ${l.label}",
                )
                // Skip combos that can't be filled sensibly (e.g. bodyweight-only back day for beginners).
                if (w.items.size >= 3) add(Entry(s, f, w))
            }
        }
    }

    fun byId(id: String): Workout? = entries.firstOrNull { it.workout.id == id }?.workout
}

/** 21-day challenge: progressive sessions using the user's own equipment, unlocked one day at a time. */
object Challenge {
    const val DAYS = 21

    private val rotation = listOf(
        Focus.FULL_A, Focus.ABS_CORE, Focus.LOWER, Focus.UPPER, Focus.HIIT, Focus.FULL_B, Focus.ABS_CORE,
    )

    fun day(d: Int, profile: Profile?): Workout {
        val p = profile ?: Profile()
        val week = (d - 1) / 7 // 0,1,2
        val focus = rotation[(d - 1) % rotation.size]
        val level = Level.entries[minOf(p.level.ordinal + if (week == 2) 1 else 0, Level.ADVANCED.ordinal)]
        return PlanGenerator.build(
            id = "ch:$d",
            focus = focus,
            goal = if (focus == Focus.HIIT) Goal.LOSE_WEIGHT else p.goal,
            level = level,
            available = p.available,
            count = 4 + week,
            variant = d,
            title = "Day $d · ${focus.label}",
            subtitle = "21-day challenge · week ${week + 1}",
        )
    }

    /** Days unlock in order: a day is open when every previous day is done. */
    fun nextOpenDay(done: Set<Int>): Int = (1..DAYS).firstOrNull { it !in done } ?: DAYS
}

object WorkoutResolver {
    fun resolve(key: String, state: AppState): Workout? = when {
        key.startsWith("plan:") -> state.profile?.let { p ->
            PlanGenerator.weeklyPlan(p).days.getOrNull(key.removePrefix("plan:").toIntOrNull() ?: -1)?.workout
        }
        key.startsWith("cat:") -> Catalog.byId(key)
        key.startsWith("ch:") -> key.removePrefix("ch:").toIntOrNull()?.takeIf { it in 1..Challenge.DAYS }
            ?.let { Challenge.day(it, state.profile) }
        else -> null
    }
}
