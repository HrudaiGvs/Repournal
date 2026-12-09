package com.liftbook.app.data

import java.time.LocalDate

/** One lift's change in estimated 1RM from the start of the log to now. */
data class LiftGain(val exerciseId: String, val from: Double, val to: Double, val pct: Double)

/** All-time progress at a glance: shown at the top of the Progress tab. */
data class ProgressSummary(
    val firstDay: Long,
    val weeks: Int,
    val workouts: Int,
    val perWeek: Double,
    val sets: Int,
    val volume: Double,
    val prCount: Int,
    /** Median change in estimated 1RM across weighted lifts with enough history; null until there is some. */
    val strengthPct: Double?,
    val liftsCompared: Int,
    /** Biggest gains first. */
    val topGains: List<LiftGain>,
    /** Lifts trained recently whose last [STALL_SESSIONS] sessions didn't beat the earlier best. */
    val stalled: List<String>,
    /** Targeted muscles under 10 sets a week (4-week average), fewest first. */
    val lowMuscles: List<Pair<Muscle, Double>>,
    /** Last 28 days vs the 28 before. */
    val recentWorkouts: Int,
    val workoutsChange: Double?,
    val volumeChange: Double?,
)

/** Sessions a lift needs before it counts towards the strength trend. */
const val TREND_MIN_SESSIONS = 3
private const val STALL_SESSIONS = 3

fun buildSummary(all: List<SetEntry>, today: Long = LocalDate.now().toEpochDay()): ProgressSummary? {
    val sets = all.filter { it.epochDay <= today && ExerciseLibrary.get(it.exerciseId) != null }
    if (sets.isEmpty()) return null
    val days = sets.map { it.epochDay }.toSortedSet()
    val first = days.first()
    val weeks = maxOf(1, ((today - first) / 7 + 1).toInt())

    val gains = mutableListOf<LiftGain>()
    val stalled = mutableListOf<Pair<String, Long>>()
    var prs = 0
    sets.groupBy { it.exerciseId }.forEach { (id, exSets) ->
        val ex = ExerciseLibrary.get(id) ?: return@forEach
        val sessions = exSets.sessionsFor(id)
        // PRs: a session whose top set beats every earlier session (the first session sets the baseline).
        var best = 0.0
        val tops = sessions.map { s -> s.sets.maxOf { setScore(it, ex.type) } }
        tops.forEachIndexed { i, sc -> if (i > 0 && sc > best + 1e-9) prs++; best = maxOf(best, sc) }

        if (sessions.size < TREND_MIN_SESSIONS) return@forEach
        if (ex.type == TrackType.WEIGHT_REPS) {
            // Average the first and last two sessions so one off day doesn't swing the result.
            val n = if (sessions.size >= 4) 2 else 1
            val from = sessions.take(n).map { it.value(Metric.EST_1RM) }.average()
            val to = sessions.takeLast(n).map { it.value(Metric.EST_1RM) }.average()
            pctChange(to, from)?.let { gains += LiftGain(id, from, to, it) }
        }
        if (sessions.size > STALL_SESSIONS && sessions.last().day >= today - 21) {
            val before = tops.dropLast(STALL_SESSIONS).max()
            if (tops.takeLast(STALL_SESSIONS).max() <= before + 1e-9) stalled += id to sessions.last().day
        }
    }

    val strength = gains.map { it.pct }.sorted().takeIf { it.isNotEmpty() }?.let { g ->
        if (g.size % 2 == 1) g[g.size / 2] else (g[g.size / 2 - 1] + g[g.size / 2]) / 2
    }

    val recent = sets.filter { it.epochDay > today - 28 }
    val before = sets.filter { it.epochDay in (today - 55)..(today - 28) }
    val recentDays = recent.map { it.epochDay }.distinct().size
    val beforeDays = before.map { it.epochDay }.distinct().size
    // Only compare when the log covers the whole earlier window.
    val canCompare = first <= today - 55

    val low = if (first <= today - 13) {
        val weekly = weeklyMuscleSets(sets, 4, today)
        TARGETED_MUSCLES.map { it to (weekly[it] ?: 0.0) }.filter { it.second < WEEKLY_SET_RANGE.start }.sortedBy { it.second }
    } else emptyList()

    return ProgressSummary(
        firstDay = first, weeks = weeks, workouts = days.size, perWeek = days.size.toDouble() / weeks,
        sets = sets.size, volume = volumeOf(sets), prCount = prs,
        strengthPct = strength, liftsCompared = gains.size,
        topGains = gains.sortedByDescending { it.pct }.take(3),
        stalled = stalled.sortedByDescending { it.second }.map { it.first }.take(3),
        lowMuscles = low.take(3),
        recentWorkouts = recentDays,
        workoutsChange = if (canCompare) pctChange(recentDays.toDouble(), beforeDays.toDouble()) else null,
        volumeChange = if (canCompare) pctChange(volumeOf(recent), volumeOf(before)) else null,
    )
}

/** 312,450 kg → "312 t", 8,450 kg → "8,450 kg". */
fun fmtVolume(kg: Double): String =
    if (kg >= 10_000) "${String.format(java.util.Locale.US, "%,d", (kg / 1000).toInt())} t"
    else "${String.format(java.util.Locale.US, "%,d", kg.toInt())} kg"
