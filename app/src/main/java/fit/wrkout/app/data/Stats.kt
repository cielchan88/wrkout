package fit.wrkout.app.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

object Stats {
    private val zone: ZoneId get() = ZoneId.systemDefault()

    fun dateOf(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    fun weekStart(date: LocalDate = LocalDate.now()): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /** Consecutive calendar days with at least one workout, ending today (or yesterday). */
    fun streak(logs: List<WorkoutLog>, today: LocalDate = LocalDate.now()): Int {
        val days = logs.map { dateOf(it.startedAt) }.toSet()
        var d = if (today in days) today else today.minusDays(1)
        var n = 0
        while (d in days) { n++; d = d.minusDays(1) }
        return n
    }

    fun logsThisWeek(logs: List<WorkoutLog>, today: LocalDate = LocalDate.now()): List<WorkoutLog> {
        val start = weekStart(today)
        return logs.filter { !dateOf(it.startedAt).isBefore(start) }
    }

    /** Workouts per week for the last [weeks] weeks, oldest first. */
    fun weeklyCounts(logs: List<WorkoutLog>, weeks: Int = 8, today: LocalDate = LocalDate.now()): List<Pair<LocalDate, Int>> {
        val current = weekStart(today)
        return (weeks - 1 downTo 0).map { back ->
            val ws = current.minusWeeks(back.toLong())
            ws to logs.count { weekStart(dateOf(it.startedAt)) == ws }
        }
    }

    /** Sets per primary muscle over the last [days] days, largest first. */
    fun setsByMuscle(logs: List<WorkoutLog>, days: Long = 30, today: LocalDate = LocalDate.now()): List<Pair<Muscle, Int>> {
        val from = today.minusDays(days)
        return logs.filter { dateOf(it.startedAt).isAfter(from) }
            .flatMap { it.sets }
            .mapNotNull { ExerciseDb.byId(it.exerciseId)?.primary }
            .groupingBy { it }.eachCount()
            .toList().sortedByDescending { it.second }
    }

    data class Record(val exercise: Exercise, val weightKg: Double, val reps: Int, val est1Rm: Double)

    /** Best set per weighted exercise, ranked by Epley estimated 1-rep max. */
    fun records(logs: List<WorkoutLog>): List<Record> =
        logs.flatMap { it.sets }.filter { it.weightKg > 0 && it.reps > 0 }
            .groupBy { it.exerciseId }
            .mapNotNull { (id, sets) ->
                val ex = ExerciseDb.byId(id) ?: return@mapNotNull null
                val best = sets.maxBy { epley(it.weightKg, it.reps) }
                Record(ex, best.weightKg, best.reps, epley(best.weightKg, best.reps))
            }
            .sortedByDescending { it.est1Rm }

    fun epley(w: Double, reps: Int) = if (reps <= 1) w else w * (1 + reps / 30.0)

    fun lastSet(logs: List<WorkoutLog>, exerciseId: String): SetLog? =
        logs.sortedByDescending { it.startedAt }.firstNotNullOfOrNull { log ->
            log.sets.lastOrNull { it.exerciseId == exerciseId }
        }
}
