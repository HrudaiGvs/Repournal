package com.liftbook.app

import com.liftbook.app.data.ExerciseLibrary
import com.liftbook.app.data.PlanItem
import com.liftbook.app.data.Session
import com.liftbook.app.data.SetEntry
import com.liftbook.app.data.Step
import com.liftbook.app.data.TrackType
import com.liftbook.app.data.buildReport
import com.liftbook.app.data.nextGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FixesTest {
    private fun set(id: String, day: LocalDate, w: Double, r: Int) = SetEntry(exerciseId = id, epochDay = day.toEpochDay(), weight = w, reps = r)

    @Test fun bodyweightAtTopOfRangeAddsRepsNotWeight() {
        val pushUp = ExerciseLibrary.get("push_up")!!
        assertEquals(TrackType.BODYWEIGHT_REPS, pushUp.type)
        val prev = Session(1, List(3) { SetEntry(exerciseId = "push_up", epochDay = 1, weight = 0.0, reps = 15) })
        val g = nextGoal(pushUp, PlanItem("push_up", 3, 10, 15), prev)!!
        assertEquals(0.0, g.weight, 1e-9)
        assertEquals(16, g.reps)
        assertEquals(Step.MORE_REPS, g.step)
    }

    @Test fun runningMonthIsComparedWithSameStretchOfLastMonth() {
        val nov = LocalDate.of(2026, 11, 1)
        val sets = listOf(
            // October: one workout on the 2nd, three later in the month.
            set("bench_press", LocalDate.of(2026, 10, 2), 60.0, 8),
            set("bench_press", LocalDate.of(2026, 10, 10), 60.0, 8),
            set("bench_press", LocalDate.of(2026, 10, 20), 60.0, 8),
            set("bench_press", LocalDate.of(2026, 10, 28), 60.0, 8),
            // November so far (today = 3 Nov): one workout.
            set("bench_press", LocalDate.of(2026, 11, 2), 60.0, 8),
        )
        val r = buildReport(sets, nov, nov.plusMonths(1), today = LocalDate.of(2026, 11, 3).toEpochDay())
        assertTrue(r.partial)
        assertEquals(1, r.workouts)
        assertEquals(1, r.prevWorkouts) // only 1–3 Oct counts, not all of October

        // A finished month compares with the whole previous month.
        val past = buildReport(sets, nov, nov.plusMonths(1), today = LocalDate.of(2026, 12, 5).toEpochDay())
        assertFalse(past.partial)
        assertEquals(4, past.prevWorkouts)
    }

    @Test fun timedSetsDontCountAsReps() {
        val d = LocalDate.of(2026, 11, 2)
        val r = buildReport(listOf(set("plank", d, 0.0, 60), set("bench_press", d, 60.0, 8)), d.withDayOfMonth(1), d.withDayOfMonth(1).plusMonths(1), today = d.toEpochDay())
        assertEquals(8, r.reps)
    }

    @Test fun timedTargetsShowSeconds() {
        assertEquals("3 × 30–60 s", PlanItem("plank", 3, 30, 60).targetText())
        assertEquals("3 × 8–12", PlanItem("bench_press", 3, 8, 12).targetText())
    }
}
