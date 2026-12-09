package com.liftbook.app.data

/**
 * Double progression: keep the weight and add reps until every set reaches the top of the rep range,
 * then add weight and drop back to the bottom of the range.
 */
data class Goal(val weight: Double, val reps: Int, val sets: Int, val step: Step, val change: String)

enum class Step { MORE_REPS, ADD_WEIGHT, MATCH }

/** Weight jump when a lift graduates to the next load. */
@Suppress("UNUSED_PARAMETER") fun weightStep(ex: Exercise): Double = 2.5

fun nextGoal(ex: Exercise, target: PlanItem?, prev: Session?): Goal? {
    if (prev == null || prev.sets.isEmpty() || ex.type == TrackType.TIME) return null
    val w = prev.sets.maxOf { it.weight }
    val working = prev.sets.filter { kotlin.math.abs(it.weight - w) < 1e-6 }
    val minReps = working.minOf { it.reps }
    val sets = target?.sets?.takeIf { it > 0 } ?: working.size
    val lo = target?.repMin ?: 0
    val hi = (target?.repMax ?: 0).let { if (it <= 0) lo else it }

    if (hi <= 0) {
        // No rep range planned: just beat the weakest set by one rep.
        return Goal(w, minReps + 1, sets, Step.MORE_REPS, "+1 rep")
    }
    val allSetsDone = working.size >= sets
    return when {
        // Bodyweight moves have no plates to add: keep building reps past the top of the range instead.
        allSetsDone && minReps >= hi && ex.type == TrackType.BODYWEIGHT_REPS ->
            Goal(w, minReps + 1, sets, Step.MORE_REPS, "+1 rep")
        allSetsDone && minReps >= hi -> {
            val next = w + weightStep(ex)
            Goal(next, if (lo > 0) lo else maxOf(1, hi - 2), sets, Step.ADD_WEIGHT, "+${fmtW(weightStep(ex))} kg")
        }
        minReps >= hi -> Goal(w, hi, sets, Step.MATCH, "all $sets sets")
        else -> {
            val r = (minReps + 1).coerceAtMost(hi)
            Goal(w, r, sets, Step.MORE_REPS, if (r - minReps == 1) "+1 rep" else "+${r - minReps} reps")
        }
    }
}

fun Goal.text(type: TrackType): String = when (type) {
    TrackType.BODYWEIGHT_REPS -> if (weight > 0) "+${fmtW(weight)} kg × $reps" else "$reps reps"
    else -> "${fmtW(weight)} kg × $reps"
}

/** Whether the logged sets met the goal on every set. */
fun Goal.metBy(sets: List<SetEntry>): Boolean =
    sets.count { it.weight + 1e-6 >= weight && it.reps >= reps } >= this.sets
