package com.liftbook.app.data

enum class Muscle(val label: String) {
    CHEST("Chest"),
    FRONT_DELTS("Front delts"),
    SIDE_DELTS("Side delts"),
    REAR_DELTS("Rear delts"),
    TRAPS("Traps"),
    UPPER_BACK("Upper back"),
    LATS("Lats"),
    LOWER_BACK("Lower back"),
    BICEPS("Biceps"),
    TRICEPS("Triceps"),
    FOREARMS("Forearms"),
    ABS("Abs"),
    OBLIQUES("Obliques"),
    GLUTES("Glutes"),
    QUADS("Quads"),
    HAMSTRINGS("Hamstrings"),
    ADDUCTORS("Adductors"),
    CALVES("Calves"),
}

enum class Category(val label: String) {
    CHEST("Chest"),
    BACK("Back"),
    SHOULDERS("Shoulders"),
    BICEPS("Biceps"),
    TRICEPS("Triceps"),
    FOREARMS("Forearms"),
    LEGS("Quads & Legs"),
    HAMSTRINGS("Hamstrings"),
    GLUTES("Glutes"),
    CALVES("Calves"),
    CORE("Core"),
}

enum class Equipment(val label: String) {
    BARBELL("Barbell"),
    DUMBBELL("Dumbbell"),
    EZ_BAR("EZ bar"),
    MACHINE("Machine"),
    CABLE("Cable"),
    KETTLEBELL("Kettlebell"),
    SMITH("Smith machine"),
    BAND("Band"),
    BODYWEIGHT("Bodyweight"),
}

/** How a set is recorded: the `reps` column holds reps, or seconds for [TIME]. */
enum class TrackType { WEIGHT_REPS, BODYWEIGHT_REPS, TIME }

data class Exercise(
    val id: String,
    val name: String,
    val category: Category,
    val equipment: Equipment,
    /** Approximate share of the work done by each muscle, in percent (sums to ~100). */
    val muscles: List<Pair<Muscle, Int>>,
    val steps: List<String>,
    val tips: List<String>,
    val type: TrackType = TrackType.WEIGHT_REPS,
) {
    val primaryMuscle: Muscle get() = muscles.maxBy { it.second }.first

    /** 0..1 intensity per muscle, relative to the most-worked muscle. */
    val intensity: Map<Muscle, Float>
        get() {
            val max = muscles.maxOf { it.second }.toFloat()
            return muscles.associate { it.first to it.second / max }
        }
}
