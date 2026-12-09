package com.liftbook.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/** One logged set. A "session" is all sets of one exercise on one day. */
@Entity(tableName = "sets", indices = [Index("exerciseId"), Index("epochDay")])
data class SetEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseId: String,
    val epochDay: Long,
    /** kg; for bodyweight moves this is added weight (0 = bodyweight only). */
    val weight: Double,
    /** reps, or seconds for timed exercises. */
    val reps: Int,
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface SetDao {
    @Query("SELECT * FROM sets ORDER BY epochDay ASC, createdAt ASC")
    fun observeAll(): Flow<List<SetEntry>>

    @Query("SELECT DISTINCT exerciseId FROM sets WHERE epochDay = :day")
    suspend fun exercisesOn(day: Long): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(set: SetEntry): Long

    @Update
    suspend fun update(set: SetEntry)

    @Delete
    suspend fun delete(set: SetEntry)

    @Query("DELETE FROM sets")
    suspend fun deleteAll()

    @Query("SELECT * FROM sets ORDER BY epochDay ASC, createdAt ASC")
    suspend fun all(): List<SetEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sets: List<SetEntry>)
}

@Database(entities = [SetEntry::class, Routine::class, RoutineDay::class, WorkoutChoice::class, ExerciseNote::class], version = 5, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun setDao(): SetDao
    abstract fun routineDao(): RoutineDao
    abstract fun noteDao(): NoteDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        /** v1 → v2 adds routines; logged sets are untouched. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `routines` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `active` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `routine_days` (`routineId` INTEGER NOT NULL, `dayOfWeek` INTEGER NOT NULL, " +
                        "`title` TEXT NOT NULL, `exerciseIds` TEXT NOT NULL, PRIMARY KEY(`routineId`, `dayOfWeek`))"
                )
            }
        }

        /** v2 → v3 records which routine day was chosen on each date. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `workout_choices` (`epochDay` INTEGER NOT NULL, `routineId` INTEGER NOT NULL, " +
                        "`position` INTEGER NOT NULL, PRIMARY KEY(`epochDay`))"
                )
            }
        }

        /** v3 → v4 adds per-exercise notes. */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `exercise_notes` (`exerciseId` TEXT NOT NULL, `text` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`exerciseId`))")
            }
        }

        /** v4 → v5 adds rest weekdays to routines. */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `routines` ADD COLUMN `restDays` TEXT NOT NULL DEFAULT ''")
            }
        }

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "liftbook.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .build().also { instance = it }
        }
    }
}

/** The user's own note for an exercise (seat height, grip cues, …). */
@Entity(tableName = "exercise_notes")
data class ExerciseNote(
    @PrimaryKey val exerciseId: String,
    val text: String,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Dao
interface NoteDao {
    @Query("SELECT * FROM exercise_notes")
    fun observeAll(): Flow<List<ExerciseNote>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(n: ExerciseNote)

    @Query("DELETE FROM exercise_notes WHERE exerciseId = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM exercise_notes")
    suspend fun all(): List<ExerciseNote>

    @Query("DELETE FROM exercise_notes")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(n: List<ExerciseNote>)
}
