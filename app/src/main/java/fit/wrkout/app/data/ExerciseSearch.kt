package fit.wrkout.app.data

import fit.wrkout.app.data.Equipment.*
import fit.wrkout.app.data.Muscle.*

/**
 * Exercise search that works the way people type. Every word must match the start of a word in the
 * exercise's name, its main muscle, its equipment or a common nickname, in any order: "incline bench
 * press" finds the barbell and the dumbbell versions, "traps" the shrugs, "db row" the dumbbell rows.
 * Name matches come first (the exact phrase, then all words in the name), then the rest, A to Z.
 */
object ExerciseSearch {

    private val muscleWords = mapOf(
        CHEST to "chest pecs pectorals",
        BACK to "back lats",
        SHOULDERS to "shoulders delts deltoids",
        TRAPS to "traps trapezius",
        BICEPS to "biceps arms",
        TRICEPS to "triceps arms",
        ABS to "abs core abdominals obliques stomach",
        QUADS to "quads quadriceps thighs legs",
        HAMSTRINGS to "hamstrings hams legs",
        GLUTES to "glutes butt hips",
        CALVES to "calves calf legs",
        CARDIO to "cardio hiit conditioning",
    )

    private val equipmentWords = mapOf(
        DUMBBELL to "dumbbell db",
        BENCH to "bench",
        PULLUP_BAR to "pull-up bar",
        BAND to "resistance band",
        KETTLEBELL to "kettlebell kb",
        BARBELL to "barbell bb",
        CABLE to "cable pulley",
        MACHINE to "machine",
    )

    /** Other names people use for a move. */
    private val aliases = mapOf(
        "bb_bench_press" to "flat",
        "db_bench_press" to "flat",
        "bb_overhead_press" to "ohp military",
        "db_shoulder_press" to "ohp",
        "bb_rdl" to "rdl stiff-leg",
        "db_rdl" to "rdl",
        "kb_rdl" to "rdl",
        "single_leg_rdl" to "rdl",
        "db_lateral_raise" to "side",
        "db_rear_fly" to "reverse",
        "pec_deck" to "fly butterfly",
        "cable_fly" to "crossover",
        "chair_dip" to "bench",
        "inverted_row" to "inverted australian",
        "skull_crusher" to "lying",
        "back_extension" to "hyperextension",
        "rowing_machine" to "rower erg",
        "slider_leg_curl" to "slider",
        "band_lateral_walk" to "monster",
        "hollow_hold" to "body",
        "wall_angel" to "slide",
        "scapular_pull_up" to "scap",
    )

    private class Entry(val name: List<String>, val all: List<String>, val plainName: String)

    private fun entry(e: Exercise): Entry {
        val name = words(e.name)
        val extra = buildString {
            append(muscleWords[e.primary].orEmpty())
            e.equipment.forEach { append(' ').append(equipmentWords[it].orEmpty()) }
            if (e.equipment.isEmpty()) append(" bodyweight")
            aliases[e.id]?.let { append(' ').append(it) }
        }
        return Entry(name, name + words(extra), split(e.name).joinToString(" "))
    }

    private val index: Map<String, Entry> by lazy { ExerciseDb.all.associate { it.id to entry(it) } }

    /** [pool] filtered to the exercises matching [query] and ranked; a blank query keeps them all, A to Z. */
    fun search(query: String, pool: List<Exercise> = ExerciseDb.all): List<Exercise> {
        val tokens = split(query).map(::stem).distinct()
        if (tokens.isEmpty()) return pool.sortedBy { it.name }
        val phrase = split(query).joinToString(" ")
        return pool.mapNotNull { e ->
            val x = index[e.id] ?: entry(e)
            fun List<String>.has(t: String) = any { it.startsWith(t) }
            when {
                !tokens.all { x.all.has(it) } -> null
                x.plainName.contains(phrase) -> 0 to e
                tokens.all { x.name.has(it) } -> 1 to e
                else -> 2 to e
            }
        }.sortedWith(compareBy({ it.first }, { it.second.name })).map { it.second }
    }

    private fun split(text: String) = text.lowercase().split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }

    /** Words of [text], singular, plus each pair run together so "pullup" and "pushups" find "Pull-up", "Push-up". */
    private fun words(text: String): List<String> {
        val parts = split(text)
        return (parts.map(::stem) + parts.zipWithNext { a, b -> stem(a + b) }).distinct()
    }

    /** Rough singular: presses → press, crunches → crunch, flies → fly, shrugs → shrug. Same on both sides. */
    private fun stem(w: String): String = when {
        w.length < 3 || w.endsWith("ss") -> w
        w.endsWith("sses") || w.endsWith("ches") || w.endsWith("shes") || w.endsWith("xes") -> w.dropLast(2)
        w.endsWith("ies") && w.length > 4 -> w.dropLast(3) + "y"
        w == "flye" || w == "flyes" -> "fly"
        w.endsWith("s") -> w.dropLast(1)
        else -> w
    }
}
