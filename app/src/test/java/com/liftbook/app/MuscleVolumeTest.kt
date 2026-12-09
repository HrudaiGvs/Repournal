package com.liftbook.app

import com.liftbook.app.data.ExerciseLibrary
import com.liftbook.app.data.Muscle
import com.liftbook.app.data.SetEntry
import com.liftbook.app.data.muscleSets
import com.liftbook.app.data.setCredit
import com.liftbook.app.data.weeklyMuscleSets
import com.liftbook.app.data.strength
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MuscleVolumeTest {
    private fun credit(id: String) = setCredit(ExerciseLibrary.get(id)!!).toMap()

    @Test fun benchCountsChestFullyAndHelpersHalf() {
        val c = credit("bench_press")
        assertEquals(1.0, c[Muscle.CHEST]!!, 1e-9)
        assertEquals(0.5, c[Muscle.TRICEPS]!!, 1e-9)
        assertEquals(0.5, c[Muscle.FRONT_DELTS]!!, 1e-9)
    }

    @Test fun rowsCountBothBackMuscles() {
        val c = credit("seated_cable_row")
        assertEquals(1.0, c[Muscle.UPPER_BACK]!!, 1e-9)
        assertEquals(1.0, c[Muscle.LATS]!!, 1e-9)
        assertEquals(0.5, c[Muscle.REAR_DELTS]!!, 1e-9)
    }

    @Test fun stabilisersDontCount() {
        val c = credit("lying_leg_curl")          // hamstrings 90, calves 10
        assertEquals(1.0, c[Muscle.HAMSTRINGS]!!, 1e-9)
        assertNull(c[Muscle.CALVES])
    }

    @Test fun everyExerciseCountsFullyForItsMainMuscle() {
        ExerciseLibrary.all.forEach { ex ->
            assertEquals("${ex.id} main muscle", 1.0, setCredit(ex).toMap()[ex.primaryMuscle]!!, 1e-9)
        }
    }

    @Test fun aWeekOfChestWork() {
        // 3 bench + 4 incline press + 3 crossovers = 10 direct chest sets, as you'd count them yourself.
        val day = 20_000L
        val sets = List(3) { s("bench_press", day) } + List(4) { s("incline_db_press", day + 2) } + List(3) { s("cable_crossover", day + 2) }
        val m = muscleSets(sets)
        assertEquals(10.0, m[Muscle.CHEST]!!, 1e-9)
        assertEquals(1.5 + 2.0 + 1.5, m[Muscle.FRONT_DELTS]!!, 1e-9) // bench ½, incline ½, crossover ½ (15 %)
    }

    @Test fun fourWeekAverageOnlyDividesByWeeksSinceTheLogStarted() {
        val today = 20_013L
        // Two weeks of logging, 10 chest sets each week.
        val sets = List(10) { s("cable_crossover", today - 13) } + List(10) { s("cable_crossover", today - 6) }
        assertEquals(10.0, weeklyMuscleSets(sets, 4, today)[Muscle.CHEST]!!, 1e-9)
        assertEquals(10.0, weeklyMuscleSets(sets, 1, today)[Muscle.CHEST]!!, 1e-9)
        assertTrue(weeklyMuscleSets(emptyList(), 4, today).isEmpty())
    }

    private var n = 0L
    private fun s(id: String, day: Long) = SetEntry(++n, id, day, 20.0, 10, n)
}

class StrengthTrendTest {
    private var n = 0L
    private fun s(w: Double, r: Int) = com.liftbook.app.data.SetEntry(++n, "incline_db_press", 1, w, r, n)

    @Test fun extraRepsOnLaterSetsCountAsProgress() {
        // Your incline press: same best set (22.5 × 11) both weeks, but more reps on the other sets.
        val w1 = com.liftbook.app.data.Session(1, listOf(s(22.5, 11), s(22.5, 10), s(22.5, 10), s(22.5, 9)))
        val w2 = com.liftbook.app.data.Session(8, listOf(s(22.5, 11), s(22.5, 11), s(22.5, 11), s(22.5, 10)))
        val t = com.liftbook.app.data.TrackType.WEIGHT_REPS
        org.junit.Assert.assertTrue(w2.strength(t) > w1.strength(t))
    }

    @Test fun warmUpSetsAtLowerWeightAreIgnored() {
        val t = com.liftbook.app.data.TrackType.WEIGHT_REPS
        val a = com.liftbook.app.data.Session(1, listOf(s(60.0, 5)))
        val b = com.liftbook.app.data.Session(1, listOf(s(20.0, 10), s(60.0, 5)))
        assertEquals(a.strength(t), b.strength(t), 1e-9)
    }
}
