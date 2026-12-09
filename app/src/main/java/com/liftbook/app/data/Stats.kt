package com.liftbook.app.data

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class Session(val day: Long, val sets: List<SetEntry>)

fun List<SetEntry>.sessionsFor(exerciseId: String): List<Session> =
    filter { it.exerciseId == exerciseId }
        .groupBy { it.epochDay }
        .toSortedMap()
        .map { (day, sets) -> Session(day, sets) }

/** Epley estimated one-rep max. */
fun e1rm(weight: Double, reps: Int): Double = when {
    reps <= 0 -> 0.0
    reps == 1 -> weight
    else -> weight * (1 + reps / 30.0)
}

/** Single number used to rank one set against another (PR detection, set comparison). */
fun setScore(s: SetEntry, type: TrackType): Double = when (type) {
    TrackType.WEIGHT_REPS -> e1rm(s.weight, s.reps)
    TrackType.BODYWEIGHT_REPS -> s.reps + s.weight / 100.0
    TrackType.TIME -> s.reps + s.weight / 100.0
}

enum class Metric(val label: String) {
    EST_1RM("Est. 1RM"),
    TOP_WEIGHT("Top weight"),
    VOLUME("Volume"),
    MAX_REPS("Best set"),
    TOTAL_REPS("Total reps"),
    MAX_TIME("Longest"),
    TOTAL_TIME("Total time"),
}

fun metricsFor(type: TrackType): List<Metric> = when (type) {
    TrackType.WEIGHT_REPS -> listOf(Metric.EST_1RM, Metric.TOP_WEIGHT, Metric.VOLUME)
    TrackType.BODYWEIGHT_REPS -> listOf(Metric.MAX_REPS, Metric.TOTAL_REPS)
    TrackType.TIME -> listOf(Metric.MAX_TIME, Metric.TOTAL_TIME)
}

fun Session.value(m: Metric): Double = when (m) {
    Metric.EST_1RM -> sets.maxOfOrNull { e1rm(it.weight, it.reps) } ?: 0.0
    Metric.TOP_WEIGHT -> sets.maxOfOrNull { it.weight } ?: 0.0
    Metric.VOLUME -> sets.sumOf { it.weight * it.reps }
    Metric.MAX_REPS, Metric.MAX_TIME -> (sets.maxOfOrNull { it.reps } ?: 0).toDouble()
    Metric.TOTAL_REPS, Metric.TOTAL_TIME -> sets.sumOf { it.reps }.toDouble()
}

/**
 * How strong a session was, for trends and "% change": the average over the working sets (the sets at the
 * session's top weight) of estimated 1RM, or of reps / seconds for bodyweight and timed moves.
 * Unlike the single best set, an extra rep on any working set shows up (11-10-10-9 → 11-11-11-10 is progress).
 */
fun Session.strength(type: TrackType): Double {
    if (sets.isEmpty()) return 0.0
    val top = sets.maxOf { it.weight }
    val working = sets.filter { abs(it.weight - top) < 1e-6 }
    return when (type) {
        TrackType.WEIGHT_REPS -> working.map { e1rm(it.weight, it.reps) }.average()
        TrackType.BODYWEIGHT_REPS, TrackType.TIME -> working.map { it.reps.toDouble() }.average()
    }
}

fun formatMetric(m: Metric, v: Double): String = when (m) {
    Metric.EST_1RM, Metric.TOP_WEIGHT -> "${fmtW(v)} kg"
    Metric.VOLUME -> "${String.format(Locale.US, "%,d", v.roundToInt())} kg"
    Metric.MAX_REPS, Metric.TOTAL_REPS -> "${v.roundToInt()} reps"
    Metric.MAX_TIME, Metric.TOTAL_TIME -> fmtSec(v.roundToInt())
}

fun pctChange(current: Double, previous: Double): Double? =
    if (previous <= 0.0) null else (current - previous) / previous * 100.0

fun fmtPct(p: Double): String {
    val r = (p * 10).roundToInt() / 10.0
    val s = if (abs(r) >= 10) abs(r).roundToInt().toString() else fmtW(abs(r))
    return if (r > 0) "+$s%" else if (r < 0) "−$s%" else "0%"
}

fun fmtW(v: Double): String =
    String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')

fun fmtSec(s: Int): String = if (s >= 60) String.format(Locale.US, "%d:%02d", s / 60, s % 60) else "${s}s"

fun setText(s: SetEntry, type: TrackType): String = when (type) {
    TrackType.WEIGHT_REPS -> "${fmtW(s.weight)} × ${s.reps}"
    TrackType.BODYWEIGHT_REPS -> if (s.weight > 0) "+${fmtW(s.weight)} × ${s.reps}" else "${s.reps} reps"
    TrackType.TIME -> if (s.weight > 0) "${fmtW(s.weight)} kg · ${fmtSec(s.reps)}" else fmtSec(s.reps)
}

fun setTextLong(s: SetEntry, type: TrackType): String = when (type) {
    TrackType.WEIGHT_REPS -> "${fmtW(s.weight)} kg × ${s.reps}"
    TrackType.BODYWEIGHT_REPS -> if (s.weight > 0) "+${fmtW(s.weight)} kg × ${s.reps}" else "${s.reps} reps"
    TrackType.TIME -> if (s.weight > 0) "${fmtW(s.weight)} kg · ${fmtSec(s.reps)}" else fmtSec(s.reps)
}

fun setsText(sets: List<SetEntry>, type: TrackType): String = sets.joinToString("  ·  ") { setText(it, type) }

/** "+2.5 kg  +1 rep" style difference between a set and the matching set last time. */
fun setDelta(cur: SetEntry, prev: SetEntry, type: TrackType): String {
    val parts = mutableListOf<String>()
    val dw = cur.weight - prev.weight
    val dr = cur.reps - prev.reps
    if (abs(dw) > 0.001) parts += (if (dw > 0) "+" else "−") + fmtW(abs(dw)) + " kg"
    if (dr != 0) parts += (if (dr > 0) "+" else "−") + when (type) {
        TrackType.TIME -> fmtSec(abs(dr))
        else -> "${abs(dr)} rep" + if (abs(dr) == 1) "" else "s"
    }
    return if (parts.isEmpty()) "same" else parts.joinToString(" ")
}

fun volumeOf(sets: List<SetEntry>): Double = sets.sumOf { s ->
    val ex = ExerciseLibrary.get(s.exerciseId)
    if (ex?.type == TrackType.WEIGHT_REPS) s.weight * s.reps else 0.0
}

// ---------- dates ----------

// Built per call so a change of the phone's language shows up without restarting the app.
private fun shortFmt() = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())
private fun longFmt() = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())
private fun tinyFmt() = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())

fun dayLabel(epochDay: Long): String {
    val today = LocalDate.now().toEpochDay()
    return when (epochDay) {
        today -> "Today"
        today - 1 -> "Yesterday"
        else -> LocalDate.ofEpochDay(epochDay).format(shortFmt())
    }
}

fun dayLong(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(longFmt())
fun dayTiny(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(tinyFmt())

// ---------- smart suggestions ----------

/**
 * Picks the past workout that best matches what's been done on [day] so far
 * (most shared exercises, most recent on ties) and returns the exercises from it
 * that haven't been done yet. With nothing logged yet, this is simply the last workout.
 */
fun suggestNext(sets: List<SetEntry>, day: Long): Pair<Long, List<String>>? {
    val done = sets.asSequence().filter { it.epochDay == day }.map { it.exerciseId }.toSet()
    val byDay = sets.filter { it.epochDay < day }.groupBy { it.epochDay }
    if (byDay.isEmpty()) return null
    val candidates = byDay.keys.sortedDescending().take(30)
    val template = candidates.maxWith(
        compareBy<Long> { d -> byDay.getValue(d).map { it.exerciseId }.toSet().count { it in done } }.thenBy { it }
    )
    val ids = byDay.getValue(template).map { it.exerciseId }.distinct()
        .filter { it !in done && ExerciseLibrary.get(it) != null }
    return if (ids.isEmpty()) null else template to ids
}

fun recentExerciseIds(sets: List<SetEntry>, limit: Int = 8): List<String> =
    sets.sortedByDescending { it.createdAt }.asSequence().map { it.exerciseId }.distinct()
        .filter { ExerciseLibrary.get(it) != null }.take(limit).toList()
