package com.liftbook.app.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "routines")
data class Routine(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val active: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    /** Weekdays (1 = Mon … 7 = Sun, comma-separated) that are rest days: no reminder, "Rest day" on Today. */
    @androidx.room.ColumnInfo(defaultValue = "") val restDays: String = "",
)

val Routine.restDaySet: Set<Int> get() = restDays.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()

/**
 * One training day of a routine ("Day 1", "Day 2", …).
 * The column is still called `dayOfWeek` for database compatibility, but it now holds the day number (1-based).
 */
@Entity(tableName = "routine_days", primaryKeys = ["routineId", "dayOfWeek"])
data class RoutineDay(
    val routineId: Long,
    val dayOfWeek: Int,
    val title: String,
    /** Comma-separated exercise ids, in order. */
    val exerciseIds: String,
)

val RoutineDay.position: Int get() = dayOfWeek

/** A [WorkoutChoice] with this position means "rest day" (no plan, no reminder). */
const val REST_POSITION = 0

val WorkoutChoice.isRest: Boolean get() = position == REST_POSITION

/** Whether [day] is a rest day: explicitly marked, or a scheduled rest weekday of the active routine with no other choice. */
fun isRestDay(day: Long, active: Routine?, choices: Map<Long, WorkoutChoice>): Boolean {
    val c = choices[day]
    if (c != null) return c.isRest
    val weekday = java.time.LocalDate.ofEpochDay(day).dayOfWeek.value
    return active != null && weekday in active.restDaySet
}

/** Which routine day the user chose to train on a given date. */
@Entity(tableName = "workout_choices")
data class WorkoutChoice(
    @PrimaryKey val epochDay: Long,
    val routineId: Long,
    val position: Int,
)

/**
 * One exercise in a routine day, with an optional target, e.g. 3 sets × 6–10 reps.
 * Stored inside `exerciseIds` as `id` or `id:sets:repMin:repMax` (comma-separated).
 */
data class PlanItem(
    val id: String, val sets: Int = 0, val repMin: Int = 0, val repMax: Int = 0,
    /** Rest between sets, in seconds (a range when restMax > restMin; 0 = not set). */
    val restMin: Int = 0, val restMax: Int = 0,
) {
    val hasTarget get() = sets > 0
    fun encode() = when {
        restMin > 0 -> "$id:$sets:$repMin:$repMax:$restMin:$restMax"
        hasTarget -> "$id:$sets:$repMin:$repMax"
        else -> id
    }
    /** Timed exercises (planks, holds) store seconds in the rep fields. */
    val isTimed: Boolean get() = ExerciseLibrary.get(id)?.type == TrackType.TIME
    fun targetText(): String = when {
        !hasTarget -> ""
        repMin <= 0 -> "$sets sets"
        else -> "$sets × ${rangeText()}"
    }
    /** "8–12" or "30–60 s". */
    fun rangeText(): String = (if (repMax > repMin) "$repMin–$repMax" else "$repMin") + (if (isTimed) " s" else "")
    /** "Rest 2–3 min", "Rest 90 s", or "" when not set. */
    fun restText(): String {
        if (restMin <= 0) return ""
        fun t(s: Int) = if (s % 60 == 0) "${s / 60}" else if (s >= 60 && s % 30 == 0) "${s / 60}.5" else "$s"
        val allMin = restMin >= 60 && (restMax <= 0 || restMax >= 60) && restMin % 30 == 0 && restMax % 30 == 0
        return if (allMin) {
            if (restMax > restMin) "Rest ${t(restMin)}–${t(restMax)} min" else "Rest ${t(restMin)} min"
        } else {
            if (restMax > restMin) "Rest $restMin–$restMax s" else "Rest $restMin s"
        }
    }

    companion object {
        fun decode(raw: String): PlanItem {
            val p = raw.trim().split(":")
            fun n(i: Int) = p.getOrNull(i)?.toIntOrNull() ?: 0
            return PlanItem(p[0], n(1), n(2), n(3), n(4), n(5))
        }
    }
}

fun encodeItems(items: List<PlanItem>) = items.joinToString(",") { it.encode() }

fun RoutineDay?.planItems(): List<PlanItem> =
    if (this == null || exerciseIds.isBlank()) emptyList()
    else exerciseIds.split(",").map { PlanItem.decode(it) }.filter { ExerciseLibrary.get(it.id) != null }

fun RoutineDay?.exerciseList(): List<String> = planItems().map { it.id }

fun RoutineDay?.targetFor(exerciseId: String): PlanItem? = planItems().firstOrNull { it.id == exerciseId }?.takeIf { it.hasTarget }

data class RoutineWithDays(val routine: Routine, val days: List<RoutineDay>) {
    fun day(position: Int): RoutineDay? = days.firstOrNull { it.position == position }
    /** True when at least one day has exercises, i.e. the routine can actually guide a workout. */
    val hasExercises: Boolean get() = days.any { it.exerciseList().isNotEmpty() }
}

fun RoutineDay.label(): String = "Day $position" + if (title.isNotBlank()) " · $title" else ""

/** The plan chosen for [day], if any (it may belong to a routine other than the active one). */
fun planFor(day: Long, routines: List<RoutineWithDays>?, choices: Map<Long, WorkoutChoice>): RoutineDay? {
    val c = choices[day] ?: return null
    return routines?.firstOrNull { it.routine.id == c.routineId }?.day(c.position)
}

/** Suggest the routine day that follows the last one trained before [day]. */
fun suggestedPosition(active: RoutineWithDays, day: Long, choices: Map<Long, WorkoutChoice>): Int? {
    // Days without exercises can't be trained, so they're never suggested.
    val positions = active.days.filter { it.exerciseList().isNotEmpty() }.map { it.position }.sorted()
    if (positions.isEmpty()) return null
    val last = choices.values.filter { it.routineId == active.routine.id && !it.isRest && it.epochDay < day }.maxByOrNull { it.epochDay }
        ?: return positions.first()
    return positions.firstOrNull { it > last.position } ?: positions.first()
}

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routines ORDER BY createdAt ASC")
    fun observeRoutines(): Flow<List<Routine>>

    @Query("SELECT * FROM routine_days ORDER BY dayOfWeek ASC")
    fun observeDays(): Flow<List<RoutineDay>>

    @Query("SELECT * FROM routine_days")
    suspend fun allDays(): List<RoutineDay>

    @Query("SELECT * FROM workout_choices")
    fun observeChoices(): Flow<List<WorkoutChoice>>

    @Upsert
    suspend fun upsertChoice(c: WorkoutChoice)

    @Query("SELECT * FROM workout_choices WHERE epochDay = :day")
    suspend fun choiceOn(day: Long): WorkoutChoice?

    @Query("SELECT * FROM routine_days WHERE routineId = :routineId AND dayOfWeek = :position")
    suspend fun dayOf(routineId: Long, position: Int): RoutineDay?

    @Query("DELETE FROM workout_choices WHERE epochDay = :day")
    suspend fun deleteChoice(day: Long)

    @Insert
    suspend fun insert(r: Routine): Long

    @Update
    suspend fun update(r: Routine)

    @Upsert
    suspend fun upsertDay(d: RoutineDay)

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun deleteRoutine(id: Long)

    @Query("DELETE FROM routine_days WHERE routineId = :id")
    suspend fun deleteDays(id: Long)

    @Query("UPDATE routines SET active = (id = :id)")
    suspend fun setActive(id: Long)

    @Query("UPDATE routines SET active = 0")
    suspend fun clearActive()

    @Query("SELECT COUNT(*) FROM routines")
    suspend fun count(): Int

    @Query("SELECT * FROM routines WHERE active = 1 LIMIT 1")
    suspend fun activeRoutine(): Routine?

    @Query("DELETE FROM workout_choices")
    suspend fun clearChoices()

    @Query("SELECT * FROM routines")
    suspend fun allRoutines(): List<Routine>

    // Column-level updates, so a stale copy of the row can never overwrite a newer name / rest days / active flag.
    @Query("UPDATE routines SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("UPDATE routines SET restDays = :restDays WHERE id = :id")
    suspend fun setRestDays(id: Long, restDays: String)

    @Query("SELECT * FROM routines WHERE id = :id")
    suspend fun routine(id: Long): Routine?

    @Query("SELECT * FROM workout_choices WHERE routineId = :routineId")
    suspend fun choicesFor(routineId: Long): List<WorkoutChoice>

    @Query("DELETE FROM workout_choices WHERE routineId = :routineId")
    suspend fun deleteChoicesFor(routineId: Long)

    @Query("SELECT * FROM workout_choices")
    suspend fun allChoices(): List<WorkoutChoice>

    @Query("DELETE FROM routines")
    suspend fun deleteAllRoutines()

    @Query("DELETE FROM routine_days")
    suspend fun deleteAllDays()

    @androidx.room.Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun insertRoutines(r: List<Routine>)

    @androidx.room.Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun insertDays(d: List<RoutineDay>)

    @androidx.room.Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun insertChoices(c: List<WorkoutChoice>)
}

private fun p(id: String, sets: Int, lo: Int, hi: Int) = PlanItem(id, sets, lo, hi)

/** The user's "Final Weekly Workout Plan" (Saturday & Sunday are rest, so they're not days). */
val WEEKLY_PLAN: List<Pair<String, List<PlanItem>>> = listOf(
    "Chest, Shoulder & Triceps" to listOf(
        p("bench_press", 3, 6, 10), p("incline_db_press", 3, 8, 12), p("pec_deck", 2, 12, 15),
        p("lateral_raise", 3, 12, 15), p("rope_pushdown", 3, 10, 15), p("overhead_triceps_ext", 2, 10, 12),
    ),
    "Back & Biceps" to listOf(
        p("lat_pulldown", 3, 8, 12), p("barbell_row", 3, 8, 10), p("seated_cable_row", 3, 10, 12),
        p("straight_arm_pulldown", 2, 12, 15), p("face_pull", 3, 12, 15), p("barbell_curl", 3, 8, 12), p("hammer_curl", 2, 10, 12),
    ),
    "Legs" to listOf(
        p("smith_squat", 3, 8, 12), p("leg_press", 3, 10, 12), p("leg_extension", 2, 12, 15),
        p("romanian_deadlift", 3, 8, 12), p("lying_leg_curl", 2, 10, 15), p("standing_calf_raise", 3, 12, 15),
    ),
    "Upper Body" to listOf(
        p("db_shoulder_press", 3, 8, 12), p("pull_up", 3, 6, 10), p("db_bench_press", 3, 8, 12), p("chest_supported_row", 3, 8, 12),
        p("reverse_pec_deck", 3, 12, 15), p("lateral_raise", 2, 12, 15), p("preacher_curl", 3, 10, 12), p("skull_crusher", 3, 10, 12),
    ),
    "Legs & Core" to listOf(
        p("leg_press", 3, 10, 12), p("bulgarian_split_squat", 2, 10, 10), p("lying_leg_curl", 3, 10, 15), p("leg_extension", 2, 12, 15),
        p("seated_calf_raise", 3, 12, 15), p("cable_crunch", 3, 12, 15), p("hanging_leg_raise", 3, 10, 15),
    ),
)

private fun r(id: String, sets: Int, lo: Int, hi: Int, restLo: Int, restHi: Int = restLo) = PlanItem(id, sets, lo, hi, restLo, restHi)

/** Weekdays (Mon = 1 … Sun = 7) that are rest days in [UPPER_LOWER_PLAN]. */
const val UPPER_LOWER_REST_DAYS = "3,7"

/** Upper/Lower + Arms split: Mon–Tue, Thu–Sat training; Wed & Sun rest. Rest times in seconds. */
val UPPER_LOWER_PLAN: List<Pair<String, List<PlanItem>>> = listOf(
    "Upper Heavy" to listOf(
        r("bench_press", 3, 6, 8, 180), r("pull_up", 3, 6, 8, 120, 180), r("overhead_press", 3, 6, 8, 120, 180),
        r("chest_supported_row", 3, 6, 8, 120, 180), r("skull_crusher", 3, 8, 10, 90, 120), r("barbell_curl", 3, 6, 10, 90, 120),
    ),
    "Lower Heavy" to listOf(
        r("smith_squat", 3, 6, 8, 180), r("romanian_deadlift", 3, 6, 8, 120, 180), r("leg_press", 3, 8, 10, 120),
        r("standing_calf_raise", 4, 8, 12, 60, 90), r("hanging_leg_raise", 3, 10, 15, 60),
    ),
    "Upper Hypertrophy" to listOf(
        r("incline_db_press", 4, 8, 12, 120), r("lat_pulldown", 3, 10, 12, 120), r("seated_cable_row", 3, 10, 12, 120),
        r("cable_crossover", 3, 12, 15, 60, 90), r("cable_lateral_raise", 4, 12, 20, 60), r("reverse_pec_deck", 3, 12, 15, 60),
        r("rope_pushdown", 2, 10, 15, 60),
    ),
    "Lower Hypertrophy" to listOf(
        r("bulgarian_split_squat", 3, 8, 10, 120), r("lying_leg_curl", 3, 10, 15, 90, 120), r("leg_extension", 3, 12, 15, 60, 90),
        r("seated_calf_raise", 3, 12, 15, 60), r("cable_crunch", 3, 12, 15, 60),
    ),
    "Arms & Shoulders" to listOf(
        r("db_shoulder_press", 3, 8, 10, 120), r("incline_db_curl", 3, 8, 12, 90), r("overhead_cable_ext", 3, 10, 15, 90),
        r("preacher_curl", 3, 10, 12, 90), r("rope_pushdown", 3, 10, 15, 90), r("hammer_curl", 3, 10, 12, 60),
        r("lateral_raise", 3, 15, 20, 60),
    ),
)

/** The user's split, pre-filled with typical exercises for each day. */
val STARTER_SPLIT: List<Triple<Int, String, List<String>>> = listOf(
    Triple(1, "Chest & Triceps", listOf("bench_press", "incline_db_press", "pec_deck", "rope_pushdown", "overhead_triceps_ext", "skull_crusher")),
    Triple(2, "Back & Biceps", listOf("lat_pulldown", "barbell_row", "seated_cable_row", "straight_arm_pulldown", "barbell_curl", "hammer_curl")),
    Triple(3, "Legs", listOf("back_squat", "leg_press", "romanian_deadlift", "leg_extension", "lying_leg_curl", "standing_calf_raise")),
    Triple(4, "Shoulders & Chest", listOf("overhead_press", "lateral_raise", "rear_delt_fly", "incline_bench_press", "cable_crossover")),
    Triple(5, "Back & Arms", listOf("pull_up", "db_row", "chest_supported_row", "db_curl", "preacher_curl", "rope_pushdown", "close_grip_bench")),
    Triple(6, "Core & Legs", listOf("bulgarian_split_squat", "hack_squat", "hip_thrust", "seated_calf_raise", "hanging_leg_raise", "cable_crunch", "plank")),
)
