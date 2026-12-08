package fit.wrkout.app

import fit.wrkout.app.data.ExerciseDb
import fit.wrkout.app.ui.figure.Demos
import fit.wrkout.app.ui.figure.blend
import fit.wrkout.app.ui.figure.solve
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Catches authoring mistakes in the exercise illustrations without looking at them. */
class DemoGeometryTest {

    @Test fun everyExerciseHasADemo() {
        val missing = ExerciseDb.all.map { it.id }.filter { it !in Demos.byId }
        val extra = Demos.byId.keys - ExerciseDb.all.map { it.id }.toSet()
        assertEquals("missing demos", emptyList<String>(), missing)
        assertEquals("demos for unknown exercises", emptySet<String>(), extra)
    }

    /** A target the limb can't reach leaves a hand or foot floating short of where it should be. */
    @Test fun handsAndFeetReachTheirTargets() {
        val problems = mutableListOf<String>()
        for ((id, demo) in Demos.byId) demo.frames.forEachIndexed { i, pose ->
            val r = solve(pose, demo.view)
            listOf("rh" to r.rArm, "lh" to r.lArm, "rf" to r.rLeg, "lf" to r.lLeg).forEach { (name, limb) ->
                val straight = if (name.endsWith("h")) pose.straightArms else pose.straightLegs
                if (!straight && limb.reach > 1.03f) problems += "$id frame $i $name reach=${"%.2f".format(limb.reach)}"
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    /** Nothing sinks through the floor, across the whole loop. */
    @Test fun bodyStaysAboveTheFloor() {
        val problems = mutableListOf<String>()
        for ((id, demo) in Demos.byId) {
            if (!demo.floor) continue
            val n = demo.frames.size
            for (i in 0 until n) for (t in listOf(0f, 0.25f, 0.5f, 0.75f)) {
                val r = solve(blend(demo.frames[i], demo.frames[(i + 1) % n], t, demo.view), demo.view)
                val pts = mapOf(
                    "head" to r.head.y - 10f, "rToe" to r.rToe.y, "lToe" to r.lToe.y, "rKnee" to r.rLeg.mid.y - 6f,
                    "lKnee" to r.lLeg.mid.y - 6f, "rHand" to r.rArm.end.y - 4f, "rElbow" to r.rArm.mid.y - 5f, "pelvis" to r.pelvis.y - 9f,
                )
                pts.filter { (k, y) -> y < -4f && (r.legs || !(k.contains("Toe") || k.contains("Knee"))) }.forEach { (k, y) -> problems += "$id frame $i+$t $k y=${"%.1f".format(y)}" }
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }
}
