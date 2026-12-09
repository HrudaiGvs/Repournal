package com.liftbook.app

import com.liftbook.app.data.ExerciseLibrary
import com.liftbook.app.data.Metric
import com.liftbook.app.data.Session
import com.liftbook.app.data.SetEntry
import com.liftbook.app.data.e1rm
import com.liftbook.app.data.fmtW
import com.liftbook.app.data.suggestNext
import com.liftbook.app.data.value
import com.liftbook.app.data.planItems
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryAndStatsTest {

    @Test fun everyExerciseIsWellFormed() {
        val ids = ExerciseLibrary.all.map { it.id }
        assertEquals("duplicate ids", ids.size, ids.toSet().size)
        ExerciseLibrary.all.forEach { ex ->
            assertEquals("${ex.id} muscle % should sum to 100", 100, ex.muscles.sumOf { it.second })
            assertEquals("${ex.id} lists a muscle twice", ex.muscles.size, ex.muscles.map { it.first }.toSet().size)
            assertTrue("${ex.id} needs steps", ex.steps.size >= 2)
        }
    }

    @Test fun coachingContentCoversEveryExercise() {
        val noMistakes = ExerciseLibrary.all.filter { com.liftbook.app.data.mistakesFor(it).size < 2 }.map { it.id }
        assertTrue("No mistakes for: $noMistakes", noMistakes.isEmpty())
        val bench = ExerciseLibrary.get("bench_press")!!
        val alts = com.liftbook.app.data.alternativesFor(bench).map { it.exercise.id }
        assertTrue("bench alternatives should include a dumbbell press: $alts", alts.contains("db_bench_press") || alts.contains("smith_bench_press"))
    }

    @Test fun planItemsRoundTrip() {
        val items = listOf(com.liftbook.app.data.PlanItem("bench_press", 3, 6, 10), com.liftbook.app.data.PlanItem("plank"))
        val day = com.liftbook.app.data.RoutineDay(1, 1, "x", com.liftbook.app.data.encodeItems(items))
        assertEquals(items, day.planItems())
        assertEquals("3 × 6–10", items[0].targetText())
        // every exercise in the user's plan must exist in the library
        com.liftbook.app.data.WEEKLY_PLAN.flatMap { it.second }.forEach { assertTrue(it.id, ExerciseLibrary.get(it.id) != null) }
        com.liftbook.app.data.UPPER_LOWER_PLAN.flatMap { it.second }.forEach { assertTrue(it.id, ExerciseLibrary.get(it.id) != null); assertEquals(it, com.liftbook.app.data.PlanItem.decode(it.encode())) }
        assertEquals("Rest 2–3 min", com.liftbook.app.data.PlanItem("x", 3, 6, 8, 120, 180).restText())
        assertEquals("Rest 1–1.5 min", com.liftbook.app.data.PlanItem("x", 3, 6, 8, 60, 90).restText())
        assertEquals("Rest 3 min", com.liftbook.app.data.PlanItem("x", 3, 6, 8, 180, 180).restText())
        assertEquals(com.liftbook.app.data.PlanItem("x", 3, 6, 8), com.liftbook.app.data.PlanItem.decode("x:3:6:8"))
    }

    @Test fun metrics() {
        val s = Session(1, listOf(set("bench_press", 1, 100.0, 5), set("bench_press", 1, 90.0, 8)))
        assertEquals(e1rm(100.0, 5), s.value(Metric.EST_1RM), 1e-9)
        assertEquals(100.0, s.value(Metric.TOP_WEIGHT), 1e-9)
        assertEquals(1220.0, s.value(Metric.VOLUME), 1e-9)
        assertEquals("62.5", fmtW(62.5)); assertEquals("60", fmtW(60.0))
    }

    @Test fun suggestsMatchingPastWorkout() {
        val sets = listOf(
            set("bench_press", 1), set("rope_pushdown", 1),          // push day
            set("deadlift", 2), set("barbell_row", 2),               // pull day (more recent)
            set("bench_press", 3),                                    // today: started pushing
        )
        val (from, ids) = suggestNext(sets, 3)!!
        assertEquals(1L, from)
        assertEquals(listOf("rope_pushdown"), ids)
        // With nothing logged today, suggest the most recent workout.
        assertEquals(2L, suggestNext(sets.filter { it.epochDay < 3 }, 3)!!.first)
    }

    private var n = 0L
    private fun set(id: String, day: Long, w: Double = 50.0, r: Int = 8) =
        SetEntry(id = ++n, exerciseId = id, epochDay = day, weight = w, reps = r, createdAt = n)
}
