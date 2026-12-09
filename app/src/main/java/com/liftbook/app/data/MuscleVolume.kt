package com.liftbook.app.data

import java.time.LocalDate

/**
 * Hard sets per muscle, counted the way training research and coaches count them ("fractional sets"):
 * a set counts 1 for each muscle that drives the exercise and ½ for each muscle that clearly assists.
 * Stabilisers (under 15 % of the work) don't count. So 3 sets of bench = 3 chest, 1½ triceps, 1½ front delts.
 */
fun setCredit(ex: Exercise): List<Pair<Muscle, Double>> {
    val top = ex.muscles.maxOf { it.second }
    return ex.muscles.mapNotNull { (m, pct) ->
        when {
            pct >= top * 0.75 -> m to 1.0      // prime mover (ties like rows: upper back and lats both count)
            pct >= 15 -> m to 0.5              // clear assistant
            else -> null
        }
    }
}

/** Sets per muscle for [sets] (any span of days). */
fun muscleSets(sets: List<SetEntry>): Map<Muscle, Double> {
    val out = mutableMapOf<Muscle, Double>()
    sets.forEach { s ->
        val ex = ExerciseLibrary.get(s.exerciseId) ?: return@forEach
        setCredit(ex).forEach { (m, c) -> out[m] = (out[m] ?: 0.0) + c }
    }
    return out
}

/**
 * Most studies link roughly 10–20 hard sets per muscle per week with growth. Muscles that are normally
 * trained through other lifts (front delts, traps, forearms, lower back, adductors, obliques) get no target.
 */
val WEEKLY_SET_RANGE = 10.0..20.0
val TARGETED_MUSCLES = setOf(
    Muscle.CHEST, Muscle.LATS, Muscle.UPPER_BACK, Muscle.SIDE_DELTS, Muscle.REAR_DELTS,
    Muscle.BICEPS, Muscle.TRICEPS, Muscle.QUADS, Muscle.HAMSTRINGS, Muscle.GLUTES, Muscle.CALVES, Muscle.ABS,
)

/** Body regions used to group muscles and exercises on the Progress screen. */
enum class Region(val label: String, val muscles: List<Muscle>) {
    CHEST("Chest", listOf(Muscle.CHEST)),
    BACK("Back", listOf(Muscle.LATS, Muscle.UPPER_BACK, Muscle.TRAPS, Muscle.LOWER_BACK)),
    SHOULDERS("Shoulders", listOf(Muscle.SIDE_DELTS, Muscle.REAR_DELTS, Muscle.FRONT_DELTS)),
    ARMS("Arms", listOf(Muscle.BICEPS, Muscle.TRICEPS, Muscle.FOREARMS)),
    LEGS("Legs", listOf(Muscle.QUADS, Muscle.HAMSTRINGS, Muscle.GLUTES, Muscle.CALVES, Muscle.ADDUCTORS)),
    CORE("Core", listOf(Muscle.ABS, Muscle.OBLIQUES)),
}

val Category.region: Region
    get() = when (this) {
        Category.CHEST -> Region.CHEST
        Category.BACK -> Region.BACK
        Category.SHOULDERS -> Region.SHOULDERS
        Category.BICEPS, Category.TRICEPS, Category.FOREARMS -> Region.ARMS
        Category.LEGS, Category.HAMSTRINGS, Category.GLUTES, Category.CALVES -> Region.LEGS
        Category.CORE -> Region.CORE
    }

/**
 * Average sets per muscle per week over the last [weeks] × 7 days. If the log started more recently than that,
 * it divides by the time since the first workout instead, so a new log isn't averaged down by empty weeks.
 * With [weeks] = 1 it is simply the last 7 days.
 */
fun weeklyMuscleSets(all: List<SetEntry>, weeks: Int, today: Long = LocalDate.now().toEpochDay()): Map<Muscle, Double> {
    if (weeks <= 1) return muscleSets(all.filter { it.epochDay in (today - 6)..today })
    val from = today - weeks * 7L + 1
    val window = all.filter { it.epochDay in from..today }
    if (window.isEmpty()) return emptyMap()
    val first = maxOf(from, all.minOf { it.epochDay })
    val span = ((today - first + 1) / 7.0).coerceIn(1.0, weeks.toDouble())
    return muscleSets(window).mapValues { it.value / span }
}
