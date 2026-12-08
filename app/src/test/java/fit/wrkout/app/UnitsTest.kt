package fit.wrkout.app

import fit.wrkout.app.data.*
import fit.wrkout.app.data.WeightUnit.KG
import fit.wrkout.app.data.WeightUnit.LB
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class UnitsTest {

    @Test fun formatsWithoutTrailingZero() {
        assertEquals("60 kg", KG.format(60.0, '.'))
        assertEquals("61.3 kg", KG.format(61.25, '.'))
        assertEquals("0 kg", KG.format(0.0, '.'))
        assertEquals("44.1 lbs", LB.format(20.0, '.'))
        assertEquals("44,1 lbs", LB.format(20.0, ',')) // decimal comma, as on an Indonesian phone
    }

    @Test fun whatYouTypeInPoundsIsWhatYouSeeNextTime() {
        // Kilograms are stored unrounded, so a pound value survives the trip through storage.
        for (v in listOf(2.5, 5.0, 7.5, 12.5, 45.0, 135.0, 225.0, 315.5, 1000.0)) {
            val shown = LB.amount(LB.parse(v.toString())!!, '.')
            assertEquals(if (v % 1.0 == 0.0) v.toLong().toString() else v.toString(), shown)
        }
        assertEquals(61.235, LB.parse("135")!!, 0.001)
    }

    @Test fun parsesCommaOrDot() {
        assertEquals(61.5, KG.parse("61,5")!!, 1e-9)
        assertEquals(61.5, KG.parse(" 61.5 ")!!, 1e-9)
        assertNull(KG.parse(""))
        assertNull(KG.parse("abc"))
    }

    @Test fun switchingUnitsConvertsLoggedWork() {
        val log = WorkoutLog(1, "plan:0", "Test", 0, 60, listOf(SetLog("db_hip_thrust", reps = 5, weightKg = 40.0)))
        assertEquals("200 kg", KG.format(log.volumeKg, '.'))
        assertEquals("440.9 lbs", LB.format(log.volumeKg, '.'))
        val pr = Stats.records(listOf(log)).single()
        assertEquals("88.2 lbs", LB.format(pr.weightKg, '.'))
        assertEquals("102.9 lbs", LB.format(pr.est1Rm, '.'))
    }

    @Test fun oldSavesDefaultToKilograms() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val old = json.decodeFromString(AppState.serializer(), """{"profile":{"goal":"BUILD_MUSCLE"}}""")
        assertEquals(KG, old.profile!!.weightUnit)
        val lb = AppState(profile = Profile(weightUnit = LB))
        assertEquals(lb, json.decodeFromString(AppState.serializer(), json.encodeToString(AppState.serializer(), lb)))
    }
}
