package fit.wrkout.app

import fit.wrkout.app.data.*
import fit.wrkout.app.data.Muscle.*
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class PlanGeneratorTest {

    private val allProfiles = buildList {
        for (g in Goal.entries) for (l in Level.entries) for (d in 2..6) for (m in listOf(20, 30, 45, 60)) {
            add(Profile(g, l, Place.GYM, emptySet(), d, m))
            add(Profile(g, l, Place.HOME, emptySet(), d, m))
            add(Profile(g, l, Place.HOME, setOf(Equipment.DUMBBELL), d, m))
        }
    }

    @Test fun everyProfileGetsOneWorkoutPerTrainingDay() {
        for (p in allProfiles) {
            val plan = PlanGenerator.weeklyPlan(p)
            assertEquals(p.toString(), p.daysPerWeek, plan.days.size)
            plan.days.forEach { assertTrue("$p ${it.workout.title}", it.workout.items.size >= 3) }
        }
    }

    @Test fun neverPrescribesEquipmentTheUserLacks() {
        for (p in allProfiles) for (day in PlanGenerator.weeklyPlan(p).days) for (item in day.workout.items) {
            val ex = ExerciseDb.byId(item.exerciseId)!!
            assertTrue("${ex.name} needs ${ex.equipment} but $p", p.available.containsAll(ex.equipment))
            assertTrue("${ex.name} too hard for ${p.level}", ex.difficulty <= p.level)
        }
    }

    @Test fun noDuplicateExercisesWithinAWorkout() {
        for (p in allProfiles) for (day in PlanGenerator.weeklyPlan(p).days) {
            val ids = day.workout.items.map { it.exerciseId }
            assertEquals(ids.toSet().size, ids.size)
        }
    }

    @Test fun loseWeightPlansIncludeCardio() {
        val p = Profile(goal = Goal.LOSE_WEIGHT, place = Place.HOME)
        PlanGenerator.weeklyPlan(p).days.forEach { d ->
            assertTrue(d.workout.items.any { ExerciseDb.byId(it.exerciseId)!!.primary == Muscle.CARDIO })
        }
    }

    @Test fun strengthUsesLowRepsOnLoadedCompounds() {
        val p = Profile(goal = Goal.GET_STRONGER, level = Level.INTERMEDIATE, place = Place.GYM)
        val compounds = PlanGenerator.weeklyPlan(p).days.flatMap { it.workout.items }
            .filter { ExerciseDb.byId(it.exerciseId)!!.let { e -> e.compound && e.equipment.isNotEmpty() && !e.timed } }
        assertTrue(compounds.isNotEmpty())
        compounds.forEach { assertTrue(it.target <= 6) }
    }

    @Test fun shuffleChangesThePlan() {
        val p = Profile(place = Place.GYM, daysPerWeek = 3)
        val a = PlanGenerator.weeklyPlan(p).days.flatMap { it.workout.items.map { i -> i.exerciseId } }
        val b = PlanGenerator.weeklyPlan(p.copy(planSeed = 1)).days.flatMap { it.workout.items.map { i -> i.exerciseId } }
        assertNotEquals(a, b)
    }

    @Test fun catalogAndChallengeResolve() {
        assertTrue(Catalog.entries.size > 50)
        val state = AppState(profile = Profile())
        Catalog.entries.forEach { assertNotNull(WorkoutResolver.resolve(it.workout.id, state)) }
        (1..21).forEach { assertTrue(WorkoutResolver.resolve("ch:$it", state)!!.items.isNotEmpty()) }
        assertNull(WorkoutResolver.resolve("ch:22", state))
        assertNotNull(WorkoutResolver.resolve("plan:0", state))
    }

    @Test fun plansRespectSessionLength() {
        for (p in allProfiles) for (day in PlanGenerator.weeklyPlan(p).days) {
            val w = day.workout
            // Either within budget (+10%), or already trimmed to the 3-exercise / 2-set floor.
            val atFloor = w.items.size == 3 && w.items.all { it.sets <= 2 }
            assertTrue("$p → ${w.estMinutes} min", w.estMinutes <= p.minutes + p.minutes / 10 || atFloor)
        }
    }

    @Test fun exerciseIdsAreUnique() {
        assertEquals(ExerciseDb.all.size, ExerciseDb.all.map { it.id }.toSet().size)
    }

    // ---- Standard moves (bench press, rows, shrugs…) must actually turn up in plans ----

    @Test fun everyStandardMoveTurnsUpInSomePlan() {
        assertEquals(emptySet<String>(), PlanGenerator.staples - ExerciseDb.all.map { it.id }.toSet())
        val kits = listOf(
            Place.GYM to emptySet(), Place.HOME to emptySet(), Place.HOME to setOf(Equipment.DUMBBELL),
            Place.HOME to setOf(Equipment.DUMBBELL, Equipment.BENCH), Place.HOME to setOf(Equipment.BAND, Equipment.PULLUP_BAR),
        )
        val seen = mutableSetOf<String>()
        for ((place, kit) in kits) for (g in Goal.entries) for (l in Level.entries) for (d in 2..6) for (seed in 0..6) {
            PlanGenerator.weeklyPlan(Profile(g, l, place, kit, d, 60, planSeed = seed)).days
                .forEach { day -> day.workout.items.forEach { seen += it.exerciseId } }
        }
        assertEquals("never picked", emptySet<String>(), PlanGenerator.staples - seen)
    }

    @Test fun gymBeginnersGetTheBenchPresses() {
        // Reported: the bench press and incline bench press never came up. They are beginner moves now and
        // appear within a few shuffles of the default three-day plan.
        val seen = (0..6).flatMap { seed ->
            PlanGenerator.weeklyPlan(Profile(level = Level.BEGINNER, place = Place.GYM, daysPerWeek = 3, planSeed = seed))
                .days.flatMap { d -> d.workout.items.map { it.exerciseId } }
        }.toSet()
        assertTrue(seen.toString(), seen.containsAll(listOf("bb_bench_press", "incline_bb_bench", "db_bench_press", "incline_db_press")))
    }

    @Test fun pullDaysTrainTheTraps() {
        val p = Profile(level = Level.BEGINNER, place = Place.GYM, daysPerWeek = 5, minutes = 30)
        val pull = PlanGenerator.weeklyPlan(p).days[1].workout
        assertTrue(pull.title, pull.items.any { ExerciseDb.byId(it.exerciseId)!!.primary == TRAPS })
    }

    // ---- Custom plan: the user picks the muscles for each weekday ----

    private val pushLegsPull = mapOf(
        1 to setOf(CHEST, SHOULDERS, TRICEPS),
        3 to setOf(QUADS, HAMSTRINGS, GLUTES, CALVES),
        5 to setOf(BACK, BICEPS),
    )

    @Test fun customPlanTrainsTheChosenMusclesOnTheChosenDays() {
        for (place in listOf(Place.GYM, Place.HOME)) {
            val p = Profile(place = place, customPlan = true, customDays = pushLegsPull)
            val plan = PlanGenerator.weeklyPlan(p)
            assertEquals(listOf(1, 3, 5), plan.days.map { it.weekday })
            assertEquals(listOf("Chest · Shoulders · Triceps", "Leg day", "Back · Biceps"), plan.days.map { it.workout.title })
            assertEquals(3, p.trainingDays)
            plan.days.forEach { d ->
                val chosen = pushLegsPull.getValue(d.weekday)
                assertTrue(d.workout.items.size >= 3)
                d.workout.items.forEach {
                    val ex = ExerciseDb.byId(it.exerciseId)!!
                    assertTrue("${ex.name} on ${d.weekday} ($place)", ex.primary in chosen || ex.secondary.any { m -> m in chosen })
                }
                // Every chosen muscle gets at least one exercise of its own.
                val primaries = d.workout.items.map { ExerciseDb.byId(it.exerciseId)!!.primary }.toSet()
                assertTrue("${d.workout.title} ($place): $primaries", primaries.containsAll(chosen))
            }
        }
    }

    @Test fun everySingleMuscleDayWorksWithAnyEquipment() {
        val kits = listOf(Place.GYM to emptySet(), Place.HOME to emptySet(), Place.HOME to setOf(Equipment.DUMBBELL))
        for (m in Muscle.entries) for ((place, kit) in kits) for (l in Level.entries) for (g in Goal.entries) {
            val p = Profile(g, l, place, kit, minutes = 45, customPlan = true, customDays = mapOf(2 to setOf(m)))
            val day = PlanGenerator.weeklyPlan(p).days.single()
            assertEquals(2, day.weekday)
            val ids = day.workout.items.map { it.exerciseId }
            assertTrue("$m $place $kit $l $g → ${ids.size}", ids.size >= 3)
            assertEquals(ids.toSet().size, ids.size)
            ids.forEach { id ->
                val ex = ExerciseDb.byId(id)!!
                assertTrue(p.available.containsAll(ex.equipment))
                assertTrue(ex.difficulty <= l)
                val onTarget = ex.primary == m || m in ex.secondary
                val finisher = g == Goal.LOSE_WEIGHT && ex.primary == CARDIO
                assertTrue("${ex.name} on a $m day", onTarget || finisher)
            }
        }
    }

    @Test fun customTitles() {
        assertEquals("Leg day", PlanGenerator.customTitle(setOf(GLUTES, QUADS, HAMSTRINGS, ABS)))
        assertEquals("Full body", PlanGenerator.customTitle(Muscle.entries.toSet() - CARDIO))
        assertEquals("Back · Biceps", PlanGenerator.customTitle(setOf(BICEPS, BACK)))
        assertEquals("Back · Traps · Biceps", PlanGenerator.customTitle(setOf(BICEPS, TRAPS, BACK)))
        assertEquals("Cardio", PlanGenerator.customTitle(setOf(CARDIO)))
        assertEquals("Upper body", PlanGenerator.customTitle(PlanGenerator.UPPER_DAY + ABS))
        PlanGenerator.presets.filter { it.second.isNotEmpty() }.forEach { (_, m) -> assertTrue(PlanGenerator.slotsFor(m).isNotEmpty()) }
    }

    @Test fun backToBackFlagsOnlyRepeatedSlowMuscles() {
        // The user's example: chest/shoulders/triceps Monday, legs Wednesday, back/biceps Friday. No clash.
        assertTrue(PlanGenerator.backToBack(pushLegsPull).isEmpty())
        val clash = PlanGenerator.backToBack(mapOf(1 to setOf(CHEST, ABS), 2 to setOf(CHEST, TRICEPS, ABS), 7 to setOf(TRICEPS)))
        assertEquals(listOf(Triple(1, 2, setOf(CHEST))), clash) // Sunday triceps → Monday chest is fine
        // Abs and calves every day are fine.
        assertTrue(PlanGenerator.backToBack((1..7).associateWith { setOf(ABS, CALVES) }).isEmpty())
        // The automatic splits, turned into custom days, never train a slow muscle two days running.
        for (d in 2..6) assertEquals("$d days", emptyList<Any>(), PlanGenerator.backToBack(PlanGenerator.autoDays(Profile(daysPerWeek = d))))
    }

    @Test fun cardioOnlyDayIsIntervals() {
        val p = Profile(place = Place.HOME, customPlan = true, customDays = mapOf(6 to setOf(CARDIO, ABS)))
        val w = PlanGenerator.weeklyPlan(p).days.single().workout
        assertTrue(w.items.any { ExerciseDb.byId(it.exerciseId)!!.primary == CARDIO })
    }

    @Test fun customPlanOffOrEmptyUsesTheAutomaticSplit() {
        val off = Profile(daysPerWeek = 4, customPlan = false, customDays = pushLegsPull)
        assertEquals(PlanGenerator.schedule(4), PlanGenerator.weeklyPlan(off).days.map { it.weekday })
        assertEquals(4, off.trainingDays)
        val empty = Profile(daysPerWeek = 2, customPlan = true, customDays = mapOf(1 to emptySet()))
        assertFalse(empty.usesCustomPlan)
        assertEquals(PlanGenerator.schedule(2), PlanGenerator.weeklyPlan(empty).days.map { it.weekday })
    }

    @Test fun autoDaysMirrorTheAutomaticPlan() {
        for (d in 2..6) {
            val p = Profile(daysPerWeek = d)
            val auto = PlanGenerator.autoDays(p)
            assertEquals(PlanGenerator.schedule(d), auto.keys.sorted())
            val asCustom = PlanGenerator.weeklyPlan(p.copy(customPlan = true, customDays = auto))
            assertEquals(PlanGenerator.schedule(d), asCustom.days.map { it.weekday })
        }
    }

    @Test fun customDaysSurviveSaving() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val state = AppState(profile = Profile(customPlan = true, customDays = pushLegsPull))
        val back = json.decodeFromString(AppState.serializer(), json.encodeToString(AppState.serializer(), state))
        assertEquals(state.profile, back.profile)
        // Files written before custom plans existed still load.
        val old = json.decodeFromString(AppState.serializer(), """{"profile":{"goal":"BUILD_MUSCLE","daysPerWeek":4}}""")
        assertFalse(old.profile!!.customPlan)
        assertEquals(4, old.profile!!.trainingDays)
    }
}
