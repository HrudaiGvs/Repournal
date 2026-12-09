package com.liftbook.app.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Full backup (JSON, restorable) and a spreadsheet-friendly CSV of every set. */
/** Runs backups/restores independently of the screen, so closing the settings sheet can't cut one off halfway. */
val backgroundScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)

object Backup {
    private const val FORMAT = 1

    /** Reads everything inside one transaction, so the file is a consistent snapshot. */
    suspend fun toJson(db: AppDatabase): String = db.withTransaction { buildJson(db) }

    private suspend fun buildJson(db: AppDatabase): String {
        val o = JSONObject()
        o.put("app", "liftbook"); o.put("format", FORMAT); o.put("exportedAt", System.currentTimeMillis())
        o.put("sets", JSONArray().apply {
            db.setDao().all().forEach { s ->
                put(JSONObject().put("id", s.id).put("exerciseId", s.exerciseId).put("epochDay", s.epochDay)
                    .put("weight", s.weight).put("reps", s.reps).put("createdAt", s.createdAt))
            }
        })
        val rd = db.routineDao()
        o.put("routines", JSONArray().apply {
            rd.allRoutines().forEach { r ->
                put(JSONObject().put("id", r.id).put("name", r.name).put("active", r.active)
                    .put("createdAt", r.createdAt).put("restDays", r.restDays))
            }
        })
        o.put("days", JSONArray().apply {
            rd.allDays().forEach { d ->
                put(JSONObject().put("routineId", d.routineId).put("position", d.dayOfWeek).put("title", d.title).put("items", d.exerciseIds))
            }
        })
        o.put("choices", JSONArray().apply {
            rd.allChoices().forEach { c -> put(JSONObject().put("epochDay", c.epochDay).put("routineId", c.routineId).put("position", c.position)) }
        })
        o.put("notes", JSONArray().apply {
            db.noteDao().all().forEach { n -> put(JSONObject().put("exerciseId", n.exerciseId).put("text", n.text).put("updatedAt", n.updatedAt)) }
        })
        return o.toString(1)
    }

    /** Replaces everything with the backup's contents. Returns the number of sets restored. */
    suspend fun restore(db: AppDatabase, json: String): Int {
        val o = try { JSONObject(json) } catch (e: org.json.JSONException) { throw IllegalArgumentException("Not a repournal backup") }
        require(o.optString("app") == "liftbook") { "Not a repournal backup" }
        require(o.optInt("format", 1) <= FORMAT) { "This backup is from a newer version of the app" }
        fun arr(k: String) = o.optJSONArray(k) ?: JSONArray()
        fun <T> JSONArray.map(f: (JSONObject) -> T): List<T> = (0 until length()).map { f(getJSONObject(it)) }
        val sets = arr("sets").map {
            SetEntry(it.getLong("id"), it.getString("exerciseId"), it.getLong("epochDay"), it.getDouble("weight"), it.getInt("reps"), it.optLong("createdAt"))
        }
        val routines = arr("routines").map {
            Routine(it.getLong("id"), it.getString("name"), it.optBoolean("active"), it.optLong("createdAt"), it.optString("restDays"))
        }
        val rawDays = arr("days").map { RoutineDay(it.getLong("routineId"), it.getInt("position"), it.optString("title"), it.optString("items")) }
        val rawChoices = arr("choices").map { WorkoutChoice(it.getLong("epochDay"), it.getLong("routineId"), it.getInt("position")) }
        // Day numbers must run 1…n without gaps (the editor relies on it); renumber and re-point choices if needed.
        val newPos = mutableMapOf<Pair<Long, Int>, Int>()
        val days = rawDays.groupBy { it.routineId }.flatMap { (rid, list) ->
            list.sortedBy { it.dayOfWeek }.mapIndexed { i, d -> newPos[rid to d.dayOfWeek] = i + 1; d.copy(dayOfWeek = i + 1) }
        }
        val choices = rawChoices.mapNotNull { c ->
            if (c.position == REST_POSITION) c else newPos[c.routineId to c.position]?.let { c.copy(position = it) }
        }
        val notes = arr("notes").map { ExerciseNote(it.getString("exerciseId"), it.getString("text"), it.optLong("updatedAt")) }
        db.withTransaction {
            val rd = db.routineDao()
            db.setDao().deleteAll(); rd.clearChoices(); rd.deleteAllDays(); rd.deleteAllRoutines(); db.noteDao().deleteAll()
            db.setDao().insertAll(sets); rd.insertRoutines(routines); rd.insertDays(days); rd.insertChoices(choices); db.noteDao().insertAll(notes)
        }
        return sets.size
    }

    suspend fun toCsv(db: AppDatabase): String {
        val sb = StringBuilder("date,exercise,exercise_id,set,weight_kg,reps_or_seconds,volume_kg\n")
        db.setDao().all().groupBy { it.epochDay to it.exerciseId }.forEach { (key, sets) ->
            val name = ExerciseLibrary.get(key.second)?.name ?: key.second
            sets.forEachIndexed { i, s ->
                sb.append(LocalDate.ofEpochDay(s.epochDay)).append(',').append(csv(name)).append(',').append(s.exerciseId).append(',')
                    .append(i + 1).append(',').append(fmtW(s.weight)).append(',').append(s.reps).append(',')
                    // Volume only means weight × reps for weighted lifts (timed sets store seconds in reps).
                    .append(if (ExerciseLibrary.get(s.exerciseId)?.type == TrackType.WEIGHT_REPS) fmtW(s.weight * s.reps) else "").append('\n')
            }
        }
        return sb.toString()
    }

    private fun csv(s: String) = if (s.any { it == ',' || it == '"' }) "\"" + s.replace("\"", "\"\"") + "\"" else s

    fun write(ctx: Context, uri: Uri, text: String) {
        ctx.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray()) }
    }

    /** Reads at most [MAX_BYTES]; a bigger file (a video picked by mistake) is rejected instead of running out of memory. */
    fun read(ctx: Context, uri: Uri): String {
        val input = ctx.contentResolver.openInputStream(uri) ?: error("Couldn't open the file")
        return input.use { s ->
            val buf = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(64 * 1024)
            while (true) {
                val n = s.read(chunk)
                if (n < 0) break
                buf.write(chunk, 0, n)
                require(buf.size() <= MAX_BYTES) { "That file is too large to be a backup" }
            }
            buf.toByteArray().decodeToString()
        }
    }

    private const val MAX_BYTES = 50 * 1024 * 1024

    fun fileName(ext: String) = "repournal-${LocalDate.now()}.$ext"
}
