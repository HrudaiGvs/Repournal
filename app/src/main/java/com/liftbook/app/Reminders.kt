package com.liftbook.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.liftbook.app.data.AppDatabase
import com.liftbook.app.data.exerciseList
import com.liftbook.app.data.isRest
import com.liftbook.app.data.isRestDay
import com.liftbook.app.data.label
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import androidx.work.workDataOf
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/** Nightly "did you log today?" reminder. Settings live in SharedPreferences. */
object Reminders {
    private const val PREFS = "liftbook"
    private const val WORK = "nightly_reminder"
    const val CHANNEL = "reminders"

    fun enabled(ctx: Context) = prefs(ctx).getBoolean("reminder_on", true)
    fun hour(ctx: Context) = prefs(ctx).getInt("reminder_hour", 21)
    fun minute(ctx: Context) = prefs(ctx).getInt("reminder_minute", 0)

    fun update(ctx: Context, on: Boolean, hour: Int = hour(ctx), minute: Int = minute(ctx)) {
        prefs(ctx).edit().putBoolean("reminder_on", on).putInt("reminder_hour", hour).putInt("reminder_minute", minute).apply()
        if (on) schedule(ctx) else WorkManager.getInstance(ctx).cancelUniqueWork(WORK)
    }

    /**
     * Queue the next reminder at the chosen time (today if still ahead, else tomorrow).
     * Uses the phone's time zone, so daylight-saving days fire at the right local time. The target date
     * goes with the job, so a reminder the phone delays past midnight still checks the right day.
     */
    fun schedule(ctx: Context) {
        if (!enabled(ctx)) return
        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        var next = now.toLocalDate().atTime(LocalTime.of(hour(ctx), minute(ctx))).atZone(zone)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val delay = Duration.between(now, next).toMillis().coerceAtLeast(0)
        val req = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(KEY_DAY to next.toLocalDate().toEpochDay(), KEY_AT to next.toInstant().toEpochMilli()))
            .build()
        WorkManager.getInstance(ctx).enqueueUniqueWork(WORK, ExistingWorkPolicy.REPLACE, req)
    }

    const val KEY_DAY = "day"
    const val KEY_AT = "at"

    /** Permission granted (Android 13+) and the user hasn't switched the app's notifications off in system settings. */
    fun canNotify(ctx: Context) = NotificationManagerCompat.from(ctx).areNotificationsEnabled() && (Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    /** Opens this app's notification page in system settings (used once the permission can no longer be asked for). */
    fun openNotificationSettings(ctx: Context) {
        val intent = Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { ctx.startActivity(intent) } catch (_: Exception) {
            ctx.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", ctx.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Workout reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Nightly reminder when today's workout isn't logged"
            })
        }
    }

    /** Works out what (if anything) to remind about for [day]. Null = nothing to say. */
    suspend fun message(ctx: Context, day: Long = LocalDate.now().toEpochDay()): Pair<String, String>? {
        val db = AppDatabase.get(ctx)
        val logged = db.setDao().exercisesOn(day).toSet()
        val choice = db.routineDao().choiceOn(day)
        // Rest day (marked, or a scheduled rest weekday of the active routine): stay quiet.
        if (logged.isEmpty() && isRestDay(day, db.routineDao().activeRoutine(), choice?.let { mapOf(day to it) }.orEmpty())) return null
        if (choice?.isRest == true) return null
        val plan = choice?.let { db.routineDao().dayOf(it.routineId, it.position) }
        if (plan != null) {
            val ids = plan.exerciseList()
            val done = ids.count { it in logged }
            if (ids.isNotEmpty() && done < ids.size) {
                return "Finish today's log" to "${plan.label()}: $done of ${ids.size} exercises logged."
            }
            return null
        }
        if (logged.isEmpty()) return "No workout logged today" to "Trained today? Log it before you forget."
        return null
    }

    fun notify(ctx: Context, title: String, text: String) {
        if (!canNotify(ctx)) return
        ensureChannel(ctx)
        // Same intent as the launcher icon: brings the running app to the front as it was (no restart, nothing lost).
        val launch = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)
            ?: Intent(ctx, MainActivity::class.java).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val open = PendingIntent.getActivity(
            ctx, 0, launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFFFF7A45.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try { NotificationManagerCompat.from(ctx).notify(1, n) } catch (_: SecurityException) { }
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

class ReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val day = inputData.getLong(Reminders.KEY_DAY, LocalDate.now().toEpochDay())
        val at = inputData.getLong(Reminders.KEY_AT, System.currentTimeMillis())
        // If the phone held the job back for hours (battery saver), a reminder now would be confusing; skip it.
        val late = System.currentTimeMillis() - at > TimeUnit.HOURS.toMillis(3)
        if (!late) Reminders.message(applicationContext, day)?.let { (title, text) -> Reminders.notify(applicationContext, title, text) }
        Reminders.schedule(applicationContext) // queue tomorrow's
        return Result.success()
    }
}
