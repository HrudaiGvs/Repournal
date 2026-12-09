package com.liftbook.app

import com.liftbook.app.data.SetEntry
import com.liftbook.app.data.buildSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SummaryTest {
    private val today = 20_000L
    private fun s(ex: String, day: Long, w: Double, r: Int) = SetEntry(0, ex, day, w, r, day * 1000)

    @Test fun emptyLogHasNoSummary() = assertNull(buildSummary(emptyList(), today))

    @Test fun strengthGainsAndPrs() {
        // Bench goes 100 → 105 → 110 → 115 kg × 5, one session a week.
        val sets = (0..3).map { s("bench_press", today - 21 + it * 7, 100.0 + it * 5, 5) }
        val sum = buildSummary(sets, today)!!
        assertEquals(4, sum.workouts)
        assertEquals(3, sum.prCount)
        assertEquals(1, sum.liftsCompared)
        // Average of first two (102.5) vs last two (112.5) sessions.
        assertEquals(9.76, sum.strengthPct!!, 0.01)
        assertTrue(sum.stalled.isEmpty())
    }

    @Test fun flagsStalledLift() {
        val sets = listOf(100.0, 110.0, 105.0, 105.0, 110.0).mapIndexed { i, w -> s("bench_press", today - 28 + i * 7, w, 5) }
        val sum = buildSummary(sets, today)!!
        assertEquals(listOf("bench_press"), sum.stalled)
    }

    @Test fun tooFewSessionsGivesNoTrend() {
        val sum = buildSummary(listOf(s("bench_press", today, 100.0, 5)), today)
        assertNotNull(sum)
        assertNull(sum!!.strengthPct)
    }
}
