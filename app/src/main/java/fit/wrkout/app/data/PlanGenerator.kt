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
        PUSH("Push: chest, shoulders, triceps", listOf(CHEST to true, SHOULDERS to true, CHEST to false, SHOULDERS to false, TRICEPS to true, TRICEPS to false, ABS to false)),
        PULL("Pull: back and biceps", listOf(BACK to true, BACK to true, SHOULDERS to false, BICEPS to false, TRAPS to false, BICEPS to false, ABS to false, BACK to false)),
        LEGS("Legs and glutes", listOf(QUADS to true, HAMSTRINGS to true, GLUTES to true, QUADS to false, HAMSTRINGS to false, CALVES to false, GLUTES to false, ABS to false)),
        ABS_CORE("Abs and core", listOf(ABS to false, ABS to false, ABS to false, ABS to false, ABS to false, ABS to false, ABS to false)),
        CHEST_DAY("Chest", listOf(CHEST to true, CHEST to true, CHEST to false, CHEST to false, TRICEPS to false, SHOULDERS to false, CHEST to false)),
        BACK_DAY("Back", listOf(BACK to true, BACK to true, BACK to false, BACK to false, TRAPS to false, SHOULDERS to false, BICEPS to false, BACK to false)),
        ARMS("Arms", listOf(BICEPS to false, TRICEPS to false, BICEPS to false, TRICEPS to false, BICEPS to false, TRICEPS to false, SHOULDERS to false)),
        SHOULDERS_DAY("Shoulders", listOf(SHOULDERS to true, SHOULDERS to false, SHOULDERS to false, TRAPS to false, SHOULDERS to false, BACK to false, TRICEPS to false)),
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

    /** Training order inside a custom day: big, multi-joint groups first, then arms, calves, core, cardio. */
    private val priority = listOf(QUADS, BACK, CHEST, HAMSTRINGS, GLUTES, SHOULDERS, TRAPS, BICEPS, TRICEPS, CALVES, ABS, CARDIO)
    private val bigMuscles = setOf(QUADS, BACK, CHEST, HAMSTRINGS, GLUTES, SHOULDERS)

    /**
     * Exercise slots for a day built from chosen muscles: one compound lift per big muscle (isolation for
     * the small ones), then further isolation rounds through the same muscles until the session is full.
     */
    fun slotsFor(muscles: Set<Muscle>): List<Pair<Muscle, Boolean>> {
        val ordered = priority.filter { it in muscles }
        if (ordered.isEmpty()) return emptyList()
        return ordered.map { it to (it in bigMuscles) } + List(3) { ordered.map { it to false } }.flatten()
    }

    val PUSH_DAY = setOf(CHEST, SHOULDERS, TRICEPS)
    val PULL_DAY = setOf(BACK, BICEPS)
    val LEG_DAY = setOf(QUADS, HAMSTRINGS, GLUTES, CALVES)
    val UPPER_DAY = setOf(CHEST, BACK, SHOULDERS, BICEPS, TRICEPS)
    val FULL_BODY = setOf(QUADS, BACK, CHEST, HAMSTRINGS, GLUTES, SHOULDERS, BICEPS, TRICEPS, ABS)

    /** One-tap choices in the custom plan editor. */
    val presets: List<Pair<String, Set<Muscle>>> = listOf(
        "Push" to PUSH_DAY, "Pull" to PULL_DAY, "Legs" to LEG_DAY, "Upper" to UPPER_DAY,
        "Full body" to FULL_BODY, "Core" to setOf(ABS), "Cardio" to setOf(CARDIO), "Rest" to emptySet(),
    )

    /** "Leg day", "Upper body", "Full body", or the muscles joined: "Chest · Shoulders · Triceps". */
    fun customTitle(muscles: Set<Muscle>): String = when {
        muscles.size >= 8 -> "Full body"
        muscles.containsAll(setOf(QUADS, HAMSTRINGS, GLUTES)) && LEG_DAY.containsAll(muscles - ABS) -> "Leg day"
        muscles - ABS == UPPER_DAY -> "Upper body"
        else -> priority.filter { it in muscles }.joinToString(" · ") { it.label }
    }

    /** The automatic plan's days as editor presets: a starting point for a custom plan. */
    fun autoDays(p: Profile): Map<Int, Set<Muscle>> {
        val foci = split(p.daysPerWeek)
        return schedule(p.daysPerWeek).withIndex().associate { (i, day) ->
            day to when (foci[i]) {
                Focus.FULL_A, Focus.FULL_B, Focus.FULL_C -> FULL_BODY
                Focus.UPPER -> UPPER_DAY
                Focus.LOWER, Focus.LEGS -> LEG_DAY
                Focus.PUSH -> PUSH_DAY
                Focus.PULL -> PULL_DAY
                Focus.HIIT -> setOf(CARDIO)
                else -> foci[i].slots.map { it.first }.toSet()
            }
        }
    }

    /** Muscles that want about two days between hard sessions; abs, calves and cardio bounce back faster. */
    private val slowRecovery = setOf(CHEST, BACK, SHOULDERS, BICEPS, TRICEPS, QUADS, HAMSTRINGS, GLUTES)

    /** Consecutive days (Sunday wraps to Monday) that load the same slow-recovering muscles. */
    fun backToBack(days: Map<Int, Set<Muscle>>): List<Triple<Int, Int, Set<Muscle>>> = (1..7).mapNotNull { d ->
        val next = d % 7 + 1
        val shared = days[d].orEmpty() intersect days[next].orEmpty() intersect slowRecovery
        if (shared.isEmpty()) null else Triple(d, next, shared)
    }

    fun weeklyPlan(p: Profile): WeeklyPlan {
        if (p.usesCustomPlan) return customWeek(p)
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

    private fun customWeek(p: Profile): WeeklyPlan {
        val days = p.customDays.filterValues { it.isNotEmpty() }.toSortedMap()
        return WeeklyPlan(days.entries.mapIndexed { i, (weekday, muscles) ->
            val cardioDay = CARDIO in muscles && muscles.all { it == CARDIO || it == ABS }
            val w = build(
                id = "plan:$i",
                slots = slotsFor(muscles),
                hiit = cardioDay,
                goal = p.goal,
                level = p.level,
                available = p.available,
                count = exercisesPerSession(p.minutes),
                variant = i + p.planSeed * 7,
                title = customTitle(muscles),
                maxMinutes = p.minutes,
            )
            PlanDay(weekday, w)
        })
    }

    /**
     * The standard moves people expect to see in a program (bench press, rows, squats, shrugs…). In each
     * slot they rank above the many variations, which stay in the library and in the ready-made workouts.
     */
    val staples = setOf(
        "bb_bench_press", "incline_bb_bench", "db_bench_press", "incline_db_press", "machine_chest_press", "push_up",
        "db_fly", "cable_fly", "pec_deck",
        "pull_up", "chin_up", "lat_pulldown", "bb_row", "db_row", "db_bent_row", "seated_cable_row", "machine_row",
        "deadlift", "inverted_row",
        "bb_overhead_press", "db_shoulder_press", "machine_shoulder_press", "arnold_press", "pike_push_up",
        "db_lateral_raise", "cable_lateral_raise", "face_pull", "db_rear_fly",
        "db_shrug", "bb_shrug", "cable_shrug", "band_shrug",
        "bb_curl", "db_curl", "hammer_curl", "cable_curl", "incline_db_curl", "machine_preacher_curl",
        "cable_pushdown", "skull_crusher", "close_grip_bench", "db_overhead_ext", "cable_overhead_ext", "diamond_push_up", "chair_dip",
        "crunch", "plank", "side_plank", "leg_raise", "hanging_knee_raise", "cable_crunch", "bicycle_crunch",
        "bb_back_squat", "leg_press", "goblet_squat", "bulgarian_split_squat", "db_lunge", "leg_extension", "hack_squat", "bw_squat", "lunge",
        "bb_rdl", "db_rdl", "leg_curl", "kb_swing", "hamstring_bridge",
        "bb_hip_thrust", "db_hip_thrust", "glute_bridge", "cable_kickback",
        "calf_raise", "db_calf_raise", "machine_calf_raise", "seated_calf_raise",
    )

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
    ): Workout = build(id, focus.slots, focus == Focus.HIIT, goal, level, available, count, variant, title, subtitle, maxMinutes)

    fun build(
        id: String,
        slots: List<Pair<Muscle, Boolean>>,
        hiit: Boolean,
        goal: Goal,
        level: Level,
        available: Set<Equipment>,
        count: Int,
        variant: Int,
        title: String,
        subtitle: String = "",
        maxMinutes: Int? = null,
    ): Workout {
        val used = mutableSetOf<String>()
        val picked = mutableListOf<Exercise>()
        var slotIdx = 0
        // Walk the slot list (wrapping) until we have enough exercises or nothing new fits.
        var misses = 0
        while (picked.size < count && slots.isNotEmpty() && misses < slots.size) {
            val (muscle, preferCompound) = slots[slotIdx % slots.size]
            slotIdx++
            val pool = candidates(muscle, available, level).filter { it.id !in used }
            if (pool.isEmpty()) { misses++; continue }
            // Rank: the kind of move the slot asks for (compound or isolation), then loaded before bodyweight
            // (a gym user isn't given push-ups), then the standard moves before their variations.
            fun tier(e: Exercise) = (if (e.compound == preferCompound) 4 else 0) +
                (if (e.equipment.isNotEmpty()) 2 else 0) + (if (e.id in staples) 1 else 0)
            val ranked = pool.sortedWith(compareByDescending<Exercise> { tier(it) }.thenByDescending { it.difficulty })
            // Rotate through the whole best tier (2–6 moves), so days, weeks and shuffles reach every standard.
            // Six at most: shuffling adds 7 to the variant, which must not be a multiple of the window.
            val best = tier(ranked.first())
            val window = ranked.count { tier(it) == best }.coerceIn(if (preferCompound) 2 else 3, 6)
            val top = ranked.take(window)
            val choice = top[Math.floorMod(variant + slotIdx, top.size)]
            used += choice.id
            picked += choice
            misses = 0
        }

        // Thin pools (one muscle, little equipment): top up with moves that also work a wanted muscle,
        // strength moves before cardio, so a shoulders-only day at home still fills the session.
        if (picked.size < count) {
            val wanted = slots.map { it.first }.distinct()
            val extra = ExerciseDb.all.filter { e ->
                e.id !in used && available.containsAll(e.equipment) && e.difficulty <= level && e.secondary.any { it in wanted }
            }.sortedWith(
                compareBy<Exercise> { it.primary == CARDIO && CARDIO !in wanted }
                    .thenBy { e -> wanted.indexOfFirst { it in e.secondary } }
                    .thenByDescending { it.equipment.size }
                    .thenByDescending { it.difficulty }
            ).toMutableList()
            var k = 0
            while (picked.size < count && extra.isNotEmpty()) {
                val top = extra.take(3)
                val choice = top[Math.floorMod(variant + k++, top.size)]
                extra.remove(choice)
                used += choice.id
                picked += choice
            }
        }

        if (goal == Goal.LOSE_WEIGHT && !hiit && picked.none { it.primary == CARDIO }) {
            val finisher = candidates(CARDIO, available, level)
            if (finisher.isNotEmpty()) {
                if (picked.size >= count) picked.removeAt(picked.lastIndex)
                picked += finisher[Math.floorMod(variant, finisher.size)]
            }
        }

        var items = picked.map { prescribe(it, goal, level, hiit) }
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
