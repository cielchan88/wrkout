package fit.wrkout.app.data

import fit.wrkout.app.data.Muscle.*

/**
 * Builds workouts from a profile with fixed rules (no ML): pick exercises by muscle slot,
 * filtered by the equipment you have and your level, then set sets, reps and rest for your goal.
 */
object PlanGenerator {

    enum class Focus(val label: String, val slots: List<Pair<Muscle, Boolean>>) {
        FULL_A("Full body A", listOf(QUADS to true, CHEST to true, BACK to true, HAMSTRINGS to true, SHOULDERS to false, ABS to false, BICEPS to false, TRICEPS to false, CALVES to false)),
        FULL_B("Full body B", listOf(GLUTES to true, BACK to true, SHOULDERS to true, QUADS to false, CHEST to false, ABS to false, TRICEPS to false, BICEPS to false, CALVES to false)),
        FULL_C("Full body C", listOf(QUADS to true, BACK to true, CHEST to true, GLUTES to false, SHOULDERS to false, ABS to false, BICEPS to false, TRICEPS to false, HAMSTRINGS to false)),
        UPPER("Upper body", listOf(CHEST to true, BACK to true, SHOULDERS to true, BACK to false, CHEST to false, BICEPS to false, TRICEPS to false, SHOULDERS to false, ABS to false)),
        LOWER("Lower body", listOf(QUADS to true, HAMSTRINGS to true, GLUTES to true, QUADS to false, CALVES to false, ABS to false, GLUTES to false, ABS to false)),
        PUSH("Push: chest, shoulders, triceps", listOf(CHEST to true, SHOULDERS to true, CHEST to false, SHOULDERS to false, TRICEPS to false, TRICEPS to false, ABS to false)),
        PULL("Pull: back and biceps", listOf(BACK to true, BACK to true, SHOULDERS to false, BICEPS to false, BICEPS to false, ABS to false, BACK to false)),
        LEGS("Legs and glutes", listOf(QUADS to true, HAMSTRINGS to true, GLUTES to true, QUADS to false, CALVES to false, GLUTES to false, ABS to false, HAMSTRINGS to false)),
        ABS_CORE("Abs and core", listOf(ABS to false, ABS to false, ABS to false, ABS to false, ABS to false, ABS to false, ABS to false)),
        CHEST_DAY("Chest", listOf(CHEST to true, CHEST to true, CHEST to false, CHEST to false, TRICEPS to false, SHOULDERS to false, CHEST to false)),
        BACK_DAY("Back", listOf(BACK to true, BACK to true, BACK to false, BACK to false, SHOULDERS to false, BICEPS to false, BACK to false)),
        ARMS("Arms", listOf(BICEPS to false, TRICEPS to false, BICEPS to false, TRICEPS to false, BICEPS to false, TRICEPS to false, SHOULDERS to false)),
        SHOULDERS_DAY("Shoulders", listOf(SHOULDERS to true, SHOULDERS to false, SHOULDERS to false, SHOULDERS to false, BACK to false, TRICEPS to false)),
        HIIT("Fat-burn HIIT", listOf(CARDIO to false, QUADS to true, CARDIO to false, ABS to false, CARDIO to false, CHEST to true, CARDIO to false, ABS to false)),
    }

    data class PlanDay(val weekday: Int /* 1 = Mon … 7 = Sun */, val workout: Workout)
    data class WeeklyPlan(val days: List<PlanDay>)

    fun exercisesPerSession(minutes: Int) = when {
        minutes <= 20 -> 4
        minutes <= 30 -> 5
        minutes <= 45 -> 6
        else -> 7
    }

    fun schedule(daysPerWeek: Int): List<Int> = when (daysPerWeek.coerceIn(2, 6)) {
        2 -> listOf(1, 4)
        3 -> listOf(1, 3, 5)
        4 -> listOf(1, 2, 4, 5)
        5 -> listOf(1, 2, 3, 4, 5)
        else -> listOf(1, 2, 3, 4, 5, 6)
    }

    fun split(daysPerWeek: Int): List<Focus> = when (daysPerWeek.coerceIn(2, 6)) {
        2 -> listOf(Focus.FULL_A, Focus.FULL_B)
        3 -> listOf(Focus.FULL_A, Focus.FULL_B, Focus.FULL_C)
        4 -> listOf(Focus.UPPER, Focus.LOWER, Focus.UPPER, Focus.LOWER)
        5 -> listOf(Focus.PUSH, Focus.PULL, Focus.LEGS, Focus.UPPER, Focus.LOWER)
        else -> listOf(Focus.PUSH, Focus.PULL, Focus.LEGS, Focus.PUSH, Focus.PULL, Focus.LEGS)
    }

    fun weeklyPlan(p: Profile): WeeklyPlan {
        val days = schedule(p.daysPerWeek)
        val foci = split(p.daysPerWeek)
        return WeeklyPlan(days.mapIndexed { i, weekday ->
            val w = build(
                id = "plan:$i",
                focus = foci[i],
                goal = p.goal,
                level = p.level,
                available = p.available,
                count = exercisesPerSession(p.minutes),
                variant = i + p.planSeed * 7,
                maxMinutes = p.minutes,
            )
            PlanDay(weekday, w.copy(title = "Day ${i + 1} · ${foci[i].label}"))
        })
    }

    fun candidates(muscle: Muscle, available: Set<Equipment>, level: Level): List<Exercise> =
        ExerciseDb.all.filter {
            it.primary == muscle && available.containsAll(it.equipment) && it.difficulty <= level
        }

    fun build(
        id: String,
        focus: Focus,
        goal: Goal,
        level: Level,
        available: Set<Equipment>,
        count: Int,
        variant: Int,
        title: String = focus.label,
        subtitle: String = "",
        maxMinutes: Int? = null,
    ): Workout {
        val used = mutableSetOf<String>()
        val picked = mutableListOf<Exercise>()
        var slotIdx = 0
        // Walk the slot list (wrapping) until we have enough exercises or nothing new fits.
        var misses = 0
        while (picked.size < count && misses < focus.slots.size) {
            val (muscle, preferCompound) = focus.slots[slotIdx % focus.slots.size]
            slotIdx++
            val pool = candidates(muscle, available, level).filter { it.id !in used }
            if (pool.isEmpty()) { misses++; continue }
            // Prefer equipment-loaded, harder moves first so a gym user isn't given push-ups.
            val ranked = pool.sortedWith(
                compareByDescending<Exercise> { if (preferCompound) it.compound else !it.compound }
                    .thenByDescending { it.equipment.size }
                    .thenByDescending { it.difficulty }
            )
            val top = ranked.take(if (preferCompound) 2 else 3)
            val choice = top[Math.floorMod(variant + slotIdx, top.size)]
            used += choice.id
            picked += choice
            misses = 0
        }

        if (goal == Goal.LOSE_WEIGHT && focus != Focus.HIIT && picked.none { it.primary == CARDIO }) {
            val finisher = candidates(CARDIO, available, level)
            if (finisher.isNotEmpty()) {
                if (picked.size >= count) picked.removeAt(picked.lastIndex)
                picked += finisher[Math.floorMod(variant, finisher.size)]
            }
        }

        var items = picked.map { prescribe(it, goal, level, focus == Focus.HIIT) }
        val sub = subtitle.ifEmpty { "${goal.label} · ${level.label}" }
        if (maxMinutes != null) items = fitToTime(items, maxMinutes)
        return Workout(id, title, sub, level, items)
    }

    /** Trim sets (down to 2 each, from the last exercise up), then whole exercises (down to 3), to fit the time budget. */
    fun fitToTime(input: List<WorkoutItem>, maxMinutes: Int): List<WorkoutItem> {
        val items = input.toMutableList()
        fun minutes() = Workout("", "", "", Level.BEGINNER, items).estMinutes
        val budget = maxMinutes + maxMinutes / 10 // ~10% slack; estimates are rough anyway
        while (minutes() > budget) {
            val i = items.indices.reversed().firstOrNull { items[it].sets > 2 }
            when {
                i != null -> items[i] = items[i].copy(sets = items[i].sets - 1)
                items.size > 3 -> items.removeAt(items.lastIndex)
                else -> break
            }
        }
        return items
    }

    fun prescribe(e: Exercise, goal: Goal, level: Level, hiit: Boolean = false): WorkoutItem {
        val beginner = level == Level.BEGINNER
        if (e.timed || hiit && e.primary == CARDIO) {
            val secs = when (level) { Level.BEGINNER -> 30; Level.INTERMEDIATE -> 40; Level.ADVANCED -> 45 }
            val rest = if (goal == Goal.LOSE_WEIGHT || hiit) 20 else 45
            val target = if (e.timed) secs else 12
            return WorkoutItem(e.id, if (beginner) 2 else 3, target, rest)
        }
        val bodyweight = e.equipment.isEmpty()
        return when (goal) {
            Goal.GET_STRONGER -> when {
                bodyweight -> WorkoutItem(e.id, if (beginner) 3 else 4, if (beginner) 8 else 10, 90)
                e.compound -> WorkoutItem(e.id, if (beginner) 4 else 5, if (beginner) 6 else 5, 150)
                else -> WorkoutItem(e.id, 3, 8, 90)
            }
            Goal.BUILD_MUSCLE -> when {
                e.compound -> WorkoutItem(e.id, if (beginner) 3 else 4, if (bodyweight) 12 else if (beginner) 10 else 8, 90)
                else -> WorkoutItem(e.id, 3, 12, 60)
            }
            Goal.LOSE_WEIGHT -> WorkoutItem(e.id, if (beginner) 2 else 3, 15, if (hiit) 20 else 40)
        }
    }
}
