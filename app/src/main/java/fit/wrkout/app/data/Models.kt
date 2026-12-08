package fit.wrkout.app.data

import kotlinx.serialization.Serializable

@Serializable
enum class Goal(val label: String, val blurb: String) {
    BUILD_MUSCLE("Build muscle", "Hypertrophy: moderate weight, 8–12 reps"),
    LOSE_WEIGHT("Lose weight", "Higher reps, short rest, cardio finishers"),
    GET_STRONGER("Get stronger", "Heavy compound lifts, low reps, long rest"),
}

@Serializable
enum class Level(val label: String, val blurb: String) {
    BEGINNER("Beginner", "New to training or coming back after a break"),
    INTERMEDIATE("Intermediate", "Training consistently for 6+ months"),
    ADVANCED("Advanced", "Several years of structured training"),
}

@Serializable
enum class Place(val label: String) { HOME("Home"), GYM("Gym") }

@Serializable
enum class Equipment(val label: String) {
    DUMBBELL("Dumbbells"),
    BENCH("Bench"),
    PULLUP_BAR("Pull-up bar"),
    BAND("Resistance band"),
    KETTLEBELL("Kettlebell"),
    BARBELL("Barbell"),
    CABLE("Cable machine"),
    MACHINE("Machines"),
}

@Serializable
enum class Muscle(val label: String) {
    CHEST("Chest"), BACK("Back"), SHOULDERS("Shoulders"), TRAPS("Traps"), BICEPS("Biceps"), TRICEPS("Triceps"),
    ABS("Abs"), QUADS("Quads"), HAMSTRINGS("Hamstrings"), GLUTES("Glutes"), CALVES("Calves"),
    CARDIO("Cardio"),
}

data class Exercise(
    val id: String,
    val name: String,
    val primary: Muscle,
    val secondary: List<Muscle> = emptyList(),
    /** Every item listed is required. Empty = bodyweight. */
    val equipment: Set<Equipment> = emptySet(),
    val difficulty: Level = Level.BEGINNER,
    val compound: Boolean = false,
    val timed: Boolean = false,
    val steps: List<String>,
    val tip: String = "",
)

/** One exercise inside a workout. [target] = reps, or seconds when the exercise is timed. */
data class WorkoutItem(val exerciseId: String, val sets: Int, val target: Int, val restSec: Int)

data class Workout(
    val id: String,
    val title: String,
    val subtitle: String,
    val level: Level,
    val items: List<WorkoutItem>,
) {
    val estMinutes: Int
        get() {
            val sec = items.sumOf { item ->
                val ex = ExerciseDb.byId(item.exerciseId)
                val work = if (ex?.timed == true) item.target else item.target * 3
                item.sets * (work + item.restSec)
            }
            return ((sec + 59) / 60).coerceAtLeast(5)
        }
}

/**
 * How weights are shown and typed. Logs always store kilograms, so switching units converts every past
 * set on screen and loses nothing.
 */
@Serializable
enum class WeightUnit(val label: String, private val kgPerUnit: Double) {
    KG("kg", 1.0),
    LB("lbs", 0.45359237);

    fun fromKg(kg: Double): Double = kg / kgPerUnit
    fun toKg(value: Double): Double = value * kgPerUnit

    /** The number in this unit, rounded to 0.1 without a trailing zero: "61.2", "135". */
    fun amount(kg: Double, decimal: Char = decimalSeparator()): String {
        val tenths = Math.round(fromKg(kg) * 10)
        val frac = Math.abs(tenths % 10)
        return if (frac == 0L) (tenths / 10).toString() else "${tenths / 10}$decimal$frac"
    }

    /** "60 kg", "132.3 lbs". */
    fun format(kg: Double, decimal: Char = decimalSeparator()): String = "${amount(kg, decimal)} $label"

    /** What the user typed (comma or dot as the decimal mark), in kilograms; null if it isn't a number. */
    fun parse(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()?.let(::toKg)

    companion object {
        fun decimalSeparator(): Char = java.text.DecimalFormatSymbols.getInstance().decimalSeparator
    }
}

@Serializable
data class Profile(
    val goal: Goal = Goal.BUILD_MUSCLE,
    val level: Level = Level.BEGINNER,
    val place: Place = Place.HOME,
    val equipment: Set<Equipment> = emptySet(),
    val daysPerWeek: Int = 3,
    val minutes: Int = 30,
    val planSeed: Int = 0,
    /** When on, [customDays] decides what is trained on each weekday instead of the automatic split. */
    val customPlan: Boolean = false,
    /** Muscles per weekday (1 = Mon … 7 = Sun). Days missing or empty are rest days. */
    val customDays: Map<Int, Set<Muscle>> = emptyMap(),
    val weightUnit: WeightUnit = WeightUnit.KG,
) {
    val available: Set<Equipment>
        get() = if (place == Place.GYM) Equipment.entries.toSet() else equipment

    /** The custom schedule is in use (turned on and has at least one training day). */
    val usesCustomPlan: Boolean get() = customPlan && customDays.values.any { it.isNotEmpty() }

    val trainingDays: Int get() = if (usesCustomPlan) customDays.count { it.value.isNotEmpty() } else daysPerWeek
}

@Serializable
data class SetLog(val exerciseId: String, val reps: Int = 0, val weightKg: Double = 0.0, val seconds: Int = 0)

@Serializable
data class WorkoutLog(
    val id: Long,
    val key: String,
    val title: String,
    val startedAt: Long,
    val durationSec: Int,
    val sets: List<SetLog>,
) {
    val volumeKg: Double get() = sets.sumOf { it.reps * it.weightKg }
}

@Serializable
data class AppState(
    val profile: Profile? = null,
    val logs: List<WorkoutLog> = emptyList(),
    val challengeDone: Set<Int> = emptySet(),
)
