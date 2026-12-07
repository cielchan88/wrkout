package fit.wrkout.app

import fit.wrkout.app.data.*
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class StatsTest {
    private fun at(d: LocalDate) = d.atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private fun log(d: LocalDate, sets: List<SetLog> = emptyList()) = WorkoutLog(at(d), "k", "t", at(d), 600, sets)

    @Test fun streakCountsConsecutiveDays() {
        val today = LocalDate.of(2026, 12, 7)
        val logs = listOf(log(today), log(today.minusDays(1)), log(today.minusDays(2)), log(today.minusDays(4)))
        assertEquals(3, Stats.streak(logs, today))
        // A rest day today doesn't break a streak that ran through yesterday.
        assertEquals(3, Stats.streak(logs, today.plusDays(1)))
        assertEquals(0, Stats.streak(logs, today.plusDays(2)))
    }

    @Test fun recordsUseEpley() {
        val today = LocalDate.of(2026, 12, 7)
        val logs = listOf(log(today, listOf(SetLog("goblet_squat", 10, 20.0), SetLog("goblet_squat", 5, 26.0))))
        val r = Stats.records(logs).single()
        assertEquals(26.0, r.weightKg, 0.0) // 26×(1+5/30)=30.33 beats 20×(1+10/30)=26.67
    }
}
