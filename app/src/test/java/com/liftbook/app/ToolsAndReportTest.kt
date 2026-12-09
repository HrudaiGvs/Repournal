package com.liftbook.app

import com.liftbook.app.data.ExerciseLibrary
import com.liftbook.app.data.SetEntry
import com.liftbook.app.data.buildReport
import com.liftbook.app.data.plateLoad
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ToolsAndReportTest {
    @Test fun platesForCommonWeights() {
        assertEquals(listOf(20.0, 2.5), plateLoad(65.0, 20.0).perSide)
        assertEquals(0.0, plateLoad(65.0, 20.0).remainder, 1e-9)
        assertEquals(listOf(25.0, 25.0, 10.0, 1.25), plateLoad(142.5, 20.0).perSide)
        assertTrue(plateLoad(20.0, 20.0).perSide.isEmpty())
        // 21 kg can't be made exactly: 0.5 kg per side left over (1 kg total).
        assertEquals(1.0, plateLoad(21.0, 20.0).remainder, 1e-9)
    }



    @Test fun reportCountsAndPrs() {
        val nov = LocalDate.of(2026, 11, 1)
        val oct = LocalDate.of(2026, 10, 10).toEpochDay()
        val sets = listOf(
            s("bench_press", oct, 60.0, 6),
            s("bench_press", nov.plusDays(2).toEpochDay(), 62.5, 6),
            s("bench_press", nov.plusDays(9).toEpochDay(), 65.0, 6),
            s("barbell_curl", nov.plusDays(9).toEpochDay(), 20.0, 12),
        )
        val r = buildReport(sets, nov, nov.plusMonths(1))
        assertEquals(2, r.workouts)
        assertEquals(3, r.sets)
        assertEquals(1, r.prevWorkouts)
        assertEquals(2, r.prCount) // 62.5 beat Oct, then 65 beat 62.5
        assertEquals("bench_press", r.prs.single().exerciseId)
        assertEquals(65.0, r.prs.single().set.weight, 1e-9)
        assertEquals("bench_press", r.topExercises.first().first)
    }

    private var n = 0L
    private fun s(id: String, day: Long, w: Double, r: Int) = SetEntry(++n, id, day, w, r, n)
}
