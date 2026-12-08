package fit.wrkout.app

import fit.wrkout.app.data.Equipment
import fit.wrkout.app.data.ExerciseDb
import fit.wrkout.app.data.ExerciseSearch
import fit.wrkout.app.data.Muscle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTest {

    private fun ids(q: String) = ExerciseSearch.search(q).map { it.id }

    @Test fun benchPressSearchesFindEveryVariant() {
        // Typed as a phrase, the old search found nothing for "incline bench press".
        assertEquals(listOf("incline_bb_bench", "incline_db_press"), ids("incline bench press"))
        // The exact phrase in the name first, then moves that only use a bench.
        assertEquals(
            listOf("bb_bench_press", "close_grip_bench", "db_bench_press", "incline_bb_bench", "incline_db_press"),
            ids("bench press"),
        )
        assertEquals(ids("bench press").toSet(), ids("Press  BENCH").toSet())
        assertEquals(setOf("bb_bench_press", "db_bench_press"), ids("flat bench").toSet())
    }

    @Test fun shrugsAndTraps() {
        val shrugs = listOf("band_shrug", "bb_shrug", "cable_shrug", "db_shrug")
        assertEquals(shrugs, ids("shrug"))
        assertEquals(shrugs, ids("shrugs"))
        assertEquals(shrugs + listOf("scapular_pull_up", "wall_angel"), ids("traps"))
        assertEquals(listOf("db_shrug"), ids("db shrug"))
    }

    @Test fun nicknamesPluralsAndRunTogetherWords() {
        assertTrue(ids("pullups").take(3).containsAll(listOf("pull_up", "negative_pull_up", "scapular_pull_up")))
        assertTrue("push_up" in ids("pushups"))
        assertTrue(ids("db row").containsAll(listOf("db_row", "db_bent_row")))
        assertTrue(ids("db row").all { Equipment.DUMBBELL in ExerciseDb.byId(it)!!.equipment })
        assertEquals(setOf("bb_rdl", "db_rdl", "kb_rdl", "single_leg_rdl"), ids("rdl").toSet())
        assertTrue("bb_overhead_press" in ids("ohp"))
        assertTrue("inverted_row" in ids("inverted row"))
        assertTrue(ids("crunches").containsAll(listOf("crunch", "cable_crunch", "bicycle_crunch")))
        assertTrue(ids("flyes").containsAll(listOf("db_fly", "cable_fly", "pec_deck")))
        assertTrue(ids("calf").containsAll(ids("calves")))
    }

    @Test fun blankQueryKeepsEverythingAndUnknownWordsFindNothing() {
        assertEquals(ExerciseDb.all.sortedBy { it.name }, ExerciseSearch.search("  "))
        assertEquals(emptyList<String>(), ids("zzz"))
        assertEquals(emptyList<String>(), ids("bench zzz"))
    }

    @Test fun searchesOnlyThePoolItIsGiven() {
        val shoulders = ExerciseDb.all.filter { it.primary == Muscle.SHOULDERS }
        val found = ExerciseSearch.search("press", shoulders)
        assertTrue(found.isNotEmpty())
        assertTrue(found.all { it.primary == Muscle.SHOULDERS })
        assertTrue(found.none { it.id == "bb_bench_press" })
    }
}
