package fit.wrkout.app

import fit.wrkout.app.data.*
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
}
