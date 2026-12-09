package com.liftbook.app

import com.liftbook.app.data.ExerciseLibrary
import com.liftbook.app.data.PlanItem
import com.liftbook.app.data.Session
import com.liftbook.app.data.SetEntry
import com.liftbook.app.data.Step
import com.liftbook.app.data.metBy
import com.liftbook.app.data.nextGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionTest {
    private val bench = ExerciseLibrary.get("bench_press")!!
    private val plan = PlanItem("bench_press", 3, 6, 8)
    private fun session(w: Double, vararg reps: Int) = Session(1, reps.map { SetEntry(exerciseId = "bench_press", epochDay = 1, weight = w, reps = it) })

    @Test fun sevensBecomeEights() {
        val g = nextGoal(bench, plan, session(65.0, 7, 7, 7))!!
        assertEquals(65.0, g.weight, 1e-9); assertEquals(8, g.reps); assertEquals(3, g.sets); assertEquals(Step.MORE_REPS, g.step)
    }

    @Test fun topOfRangeAddsWeightAndResetsReps() {
        val g = nextGoal(bench, plan, session(65.0, 8, 8, 8))!!
        assertEquals(67.5, g.weight, 1e-9); assertEquals(6, g.reps); assertEquals(Step.ADD_WEIGHT, g.step)
    }

    @Test fun weakestSetDrivesTheGoal() {
        val g = nextGoal(bench, plan, session(65.0, 7, 6, 6))!!
        assertEquals(7, g.reps); assertEquals(65.0, g.weight, 1e-9)
    }

    @Test fun missingSetsMeansMatchFirst() {
        val g = nextGoal(bench, plan, session(65.0, 8, 8))!!
        assertEquals(Step.MATCH, g.step); assertEquals(8, g.reps); assertEquals(65.0, g.weight, 1e-9)
    }

    @Test fun noHistoryNoGoal() = assertNull(nextGoal(bench, plan, null))

    @Test fun metOnlyWhenEverySetHits() {
        val g = nextGoal(bench, plan, session(65.0, 7, 7, 7))!!
        assertTrue(g.metBy(session(65.0, 8, 8, 9).sets))
        assertFalse(g.metBy(session(65.0, 8, 8, 7).sets))
    }
}
