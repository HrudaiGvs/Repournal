package com.liftbook.app.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.liftbook.app.data.AppDatabase
import com.liftbook.app.data.Routine
import com.liftbook.app.data.RoutineDay
import com.liftbook.app.data.RoutineWithDays
import com.liftbook.app.data.SetEntry
import com.liftbook.app.data.WorkoutChoice
import com.liftbook.app.data.exerciseList
import com.liftbook.app.data.ExerciseNote
import com.liftbook.app.data.PlanItem
import com.liftbook.app.data.encodeItems
import com.liftbook.app.data.isRest
import com.liftbook.app.data.restDaySet
import com.liftbook.app.data.REST_POSITION
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val dao = db.setDao()
    private val routineDao = db.routineDao()
    private val noteDao = db.noteDao()

    /** Every logged set, oldest first. `null` until the database has loaded. */
    val sets: StateFlow<List<SetEntry>?> =
        dao.observeAll().stateIn<List<SetEntry>?>(viewModelScope, SharingStarted.Eagerly, null)

    /** All routines with their days (ordered Day 1, Day 2, …). `null` until loaded. */
    val routines: StateFlow<List<RoutineWithDays>?> =
        combine(routineDao.observeRoutines(), routineDao.observeDays()) { rs, ds ->
            val byRoutine = ds.groupBy { it.routineId }
            rs.map { r -> RoutineWithDays(r, byRoutine[r.id].orEmpty().sortedBy { it.dayOfWeek }) }
        }.stateIn<List<RoutineWithDays>?>(viewModelScope, SharingStarted.Eagerly, null)

    val activeRoutine: StateFlow<RoutineWithDays?> =
        routines.map { list -> list?.firstOrNull { it.routine.active } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Which routine day was picked for each date. */
    val choices: StateFlow<Map<Long, WorkoutChoice>> =
        routineDao.observeChoices().map { list -> list.associateBy { it.epochDay } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** The current calendar date. Kept up to date across midnight (see [refreshToday]). */
    private val _today = MutableStateFlow(LocalDate.now().toEpochDay())
    val today: StateFlow<Long> = _today.asStateFlow()

    private val _selectedDay = MutableStateFlow(_today.value)
    val selectedDay: StateFlow<Long> = _selectedDay.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = app.getSharedPreferences("liftbook", Context.MODE_PRIVATE)
            // New installs start empty: no routines or workouts are pre-loaded.
            // One-time: weekday-based routines → numbered days. Empty (rest) days are dropped, the rest renumbered,
            // and past workout choices are re-pointed at the renumbered days. All-or-nothing, so a crash can't lose days.
            if (!prefs.getBoolean("days_numbered", false)) {
                db.withTransaction {
                    routineDao.allDays().groupBy { it.routineId }.forEach { (rid, days) ->
                        val kept = days.sortedBy { it.dayOfWeek }.filter { it.exerciseList().isNotEmpty() }
                        val newPos = kept.mapIndexed { i, d -> d.dayOfWeek to i + 1 }.toMap()
                        routineDao.deleteDays(rid)
                        kept.forEachIndexed { i, d -> routineDao.upsertDay(d.copy(dayOfWeek = i + 1)) }
                        routineDao.choicesFor(rid).forEach { c ->
                            if (c.isRest) return@forEach
                            val p = newPos[c.position]
                            if (p == null) routineDao.deleteChoice(c.epochDay)
                            else if (p != c.position) routineDao.upsertChoice(c.copy(position = p))
                        }
                    }
                }
                prefs.edit().putBoolean("days_numbered", true).apply()
            }
        }
        // Roll over to the new date at midnight while the app stays open.
        viewModelScope.launch {
            while (true) {
                delay(30_000)
                refreshToday()
            }
        }
    }

    /**
     * Call when the app comes back to the foreground. If the date changed while it was away,
     * jump to the new today, so sets are never logged under yesterday by accident.
     */
    fun refreshToday() {
        val now = LocalDate.now().toEpochDay()
        if (now != _today.value) {
            _today.value = now
            _selectedDay.value = now
        } else if (_selectedDay.value > now) {
            _selectedDay.value = now
        }
    }

    /** Mark [day] as a rest day (a choice with position 0). */
    fun markRest(day: Long, routineId: Long) = viewModelScope.launch {
        routineDao.upsertChoice(WorkoutChoice(day, routineId, REST_POSITION))
    }

    /** Flips one weekday, reading the stored value first, so quick taps on several days can't undo each other. */
    fun toggleRestDay(routineId: Long, weekday: Int) = viewModelScope.launch {
        db.withTransaction {
            val current = routineDao.routine(routineId)?.restDaySet ?: return@withTransaction
            val next = if (weekday in current) current - weekday else current + weekday
            routineDao.setRestDays(routineId, next.sorted().joinToString(","))
        }
    }

    // ── notes ──
    /** The user's note per exercise id. */
    val notes: StateFlow<Map<String, String>> =
        noteDao.observeAll().map { list -> list.associate { it.exerciseId to it.text } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    fun saveNote(exerciseId: String, text: String) = viewModelScope.launch {
        if (text.isBlank()) noteDao.delete(exerciseId) else noteDao.upsert(ExerciseNote(exerciseId, text))
    }

    fun selectDay(day: Long) {
        refreshToday()
        _selectedDay.value = minOf(day, _today.value)
    }

    // ── sets ──
    fun addSet(exerciseId: String, day: Long, weight: Double, reps: Int) = viewModelScope.launch {
        dao.insert(SetEntry(exerciseId = exerciseId, epochDay = day, weight = weight, reps = reps))
    }
    fun updateSet(set: SetEntry) = viewModelScope.launch { dao.update(set) }
    fun deleteSet(set: SetEntry) = viewModelScope.launch { dao.delete(set) }
    fun restoreSet(set: SetEntry) = viewModelScope.launch { dao.insert(set) }

    // ── today's workout choice ──
    fun chooseWorkout(day: Long, routineId: Long, position: Int) = viewModelScope.launch {
        routineDao.upsertChoice(WorkoutChoice(day, routineId, position))
    }
    fun clearChoice(day: Long) = viewModelScope.launch { routineDao.deleteChoice(day) }

    // ── routines ──
    private var creatingRoutine = false

    /** Creates an empty routine (with Day 1) and opens it. Ignores repeat taps while one is being created. */
    fun createRoutine(onCreated: (Long) -> Unit) {
        if (creatingRoutine) return
        creatingRoutine = true
        viewModelScope.launch {
            try {
                val id = db.withTransaction {
                    // Ask the database, not the in-memory state, which may not have loaded yet.
                    val makeActive = routineDao.activeRoutine() == null
                    val id = routineDao.insert(Routine(name = "New routine", active = false))
                    routineDao.upsertDay(RoutineDay(id, 1, "", ""))
                    if (makeActive) routineDao.setActive(id)
                    id
                }
                onCreated(id)
            } finally {
                creatingRoutine = false
            }
        }
    }

    fun renameRoutine(routineId: Long, name: String) = viewModelScope.launch { routineDao.rename(routineId, name) }

    fun setActive(id: Long, active: Boolean) = viewModelScope.launch {
        if (active) routineDao.setActive(id) else routineDao.clearActive()
    }

    fun saveDay(routineId: Long, position: Int, title: String, items: List<PlanItem>) = viewModelScope.launch {
        routineDao.upsertDay(RoutineDay(routineId, position, title, encodeItems(items)))
    }

    /**
     * Rewrites all days of a routine after Day [removedPosition] was removed, so numbering stays 1…n.
     * Workout choices made for that routine follow their day to its new number; choices for the removed
     * day are dropped (the logged sets themselves are kept).
     */
    fun removeDay(routineId: Long, removedPosition: Int, days: List<Pair<String, List<PlanItem>>>) = viewModelScope.launch {
        db.withTransaction {
            routineDao.deleteDays(routineId)
            days.forEachIndexed { i, (title, items) -> routineDao.upsertDay(RoutineDay(routineId, i + 1, title, encodeItems(items))) }
            routineDao.choicesFor(routineId).forEach { c ->
                when {
                    c.isRest -> Unit
                    c.position == removedPosition -> routineDao.deleteChoice(c.epochDay)
                    c.position > removedPosition -> routineDao.upsertChoice(c.copy(position = c.position - 1))
                }
            }
        }
    }

    /** Deletes a routine with its days and day picks. If it was the active one, the oldest remaining routine takes over. */
    fun deleteRoutine(id: Long) = viewModelScope.launch {
        db.withTransaction {
            val wasActive = routineDao.routine(id)?.active == true
            routineDao.deleteDays(id)
            routineDao.deleteChoicesFor(id)
            routineDao.deleteRoutine(id)
            if (wasActive) routineDao.allRoutines().minByOrNull { it.createdAt }?.let { routineDao.setActive(it.id) }
        }
    }
}
