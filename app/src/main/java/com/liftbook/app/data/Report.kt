package com.liftbook.app.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** A new best set: the session's top set beat every earlier session of that exercise. */
data class PrEvent(val exerciseId: String, val day: Long, val set: SetEntry, val gainPct: Double)

/** Everything shown on a monthly report or year in review. */
data class Report(
    val start: LocalDate,
    /** Exclusive. */
    val end: LocalDate,
    val workouts: Int,
    val sets: Int,
    val reps: Int,
    val volume: Double,
    val prevWorkouts: Int,
    val prevSets: Int,
    val prevVolume: Double,
    /** Sets logged per day in the period. */
    val perDay: Map<Long, Int>,
    /** Exercise id → sets, most first. */
    val topExercises: List<Pair<String, Int>>,
    /** Sets per muscle (1 per set for prime movers, ½ for assisting muscles), most first. */
    val muscles: List<Pair<Muscle, Double>>,
    val prCount: Int,
    /** Best PR per exercise, biggest gain first. */
    val prs: List<PrEvent>,
    /** Day with the most volume and that volume. */
    val biggestDay: Pair<Long, Double>?,
    val favoriteWeekday: DayOfWeek?,
    /** Longest run of consecutive weeks with a workout, inside the period. */
    val bestWeekStreak: Int,
    /** Workouts per calendar month (only meaningful for a year). */
    val workoutsByMonth: List<Int>,
    /** The period is still running (it contains today), so comparisons use the same number of days of the previous one. */
    val partial: Boolean = false,
) {
    val isEmpty get() = sets == 0
}

fun buildReport(all: List<SetEntry>, start: LocalDate, end: LocalDate, today: Long = LocalDate.now().toEpochDay()): Report {
    val s = start.toEpochDay(); val e = end.toEpochDay()
    val len = ChronoUnit.DAYS.between(start, end)
    // Previous period of the same kind (previous month / previous year).
    val prevStart = if (len > 32) start.minusYears(1) else start.minusMonths(1)
    val ps = prevStart.toEpochDay()
    // A period still in progress is compared with the same stretch of the previous one (e.g. 1-3 Nov vs 1-3 Oct),
    // not with the whole previous month, which would always look like a big drop.
    val partial = today in s until e
    val prevEnd = if (partial) minOf(s, ps + (today - s + 1)) else s
    val cur = all.filter { it.epochDay in s until e }
    val prev = all.filter { it.epochDay in ps until prevEnd }

    val perDay = cur.groupingBy { it.epochDay }.eachCount()
    val top = cur.groupingBy { it.exerciseId }.eachCount().entries
        .filter { ExerciseLibrary.get(it.key) != null }.sortedByDescending { it.value }.map { it.key to it.value }
    val muscles = muscleSets(cur)

    // PRs: walk each exercise's sessions in order, tracking the best set so far.
    val events = mutableListOf<PrEvent>()
    val bestPerEx = mutableMapOf<String, PrEvent>()
    all.filter { it.epochDay < e }.groupBy { it.exerciseId }.forEach { (id, sets) ->
        val ex = ExerciseLibrary.get(id) ?: return@forEach
        var best = 0.0
        var baseline = -1.0 // best before the period started
        sets.groupBy { it.epochDay }.toSortedMap().forEach { (day, daySets) ->
            if (day >= s && baseline < 0) baseline = best
            val top1 = daySets.maxBy { setScore(it, ex.type) }
            val sc = setScore(top1, ex.type)
            if (day >= s && best > 0 && sc > best + 1e-9) {
                val from = if (baseline > 0) baseline else best
                val ev = PrEvent(id, day, top1, (sc - from) / from * 100)
                events += ev
                bestPerEx[id] = ev
            }
            best = maxOf(best, sc)
        }
    }

    val volByDay = cur.groupBy { it.epochDay }.mapValues { volumeOf(it.value) }
    val biggest = volByDay.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.toPair()
    val fav = perDay.keys.groupingBy { LocalDate.ofEpochDay(it).dayOfWeek }.eachCount().maxByOrNull { it.value }?.key

    // Week streak inside the period.
    val weeks = perDay.keys.map { LocalDate.ofEpochDay(it).with(DayOfWeek.MONDAY).toEpochDay() }.toSortedSet()
    var bestRun = 0; var run = 0; var last = Long.MIN_VALUE
    weeks.forEach { w -> run = if (w - last == 7L) run + 1 else 1; bestRun = maxOf(bestRun, run); last = w }

    val byMonth = List(12) { m -> perDay.keys.count { LocalDate.ofEpochDay(it).monthValue == m + 1 } }

    return Report(
        start, end,
        // Timed exercises store seconds in `reps`; they don't count towards the rep total.
        workouts = perDay.size, sets = cur.size, reps = cur.filter { ExerciseLibrary.get(it.exerciseId)?.type != TrackType.TIME }.sumOf { it.reps },
        volume = volumeOf(cur),
        prevWorkouts = prev.map { it.epochDay }.distinct().size, prevSets = prev.size, prevVolume = volumeOf(prev),
        perDay = perDay, topExercises = top,
        muscles = muscles.entries.sortedByDescending { it.value }.map { it.key to it.value },
        prCount = events.size, prs = bestPerEx.values.sortedByDescending { it.gainPct },
        biggestDay = biggest, favoriteWeekday = fav, bestWeekStreak = bestRun, workoutsByMonth = byMonth,
        partial = partial,
    )
}
