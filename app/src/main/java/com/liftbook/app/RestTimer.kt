package com.liftbook.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Rest countdown between sets. Runs in a small foreground service so the alert fires on time even with
 * the screen off, and shows a live countdown in the notification shade.
 */
object RestTimer {
    data class State(val endAt: Long, val total: Int, val label: String)

    private val _state = MutableStateFlow<State?>(null)
    val state: StateFlow<State?> = _state.asStateFlow()

    private const val PREFS = "liftbook"
    /** On by default: a rest countdown starts after every set logged today. Settings can switch it off. */
    fun enabled(ctx: Context) = prefs(ctx).getBoolean("rest_auto", true)
    fun defaultSeconds(ctx: Context) = prefs(ctx).getInt("rest_default", 90)
    fun setEnabled(ctx: Context, on: Boolean) {
        prefs(ctx).edit().putBoolean("rest_auto", on).apply()
        if (!on) skip(ctx)
    }
    fun setDefaultSeconds(ctx: Context, s: Int) = prefs(ctx).edit().putInt("rest_default", s).apply()
    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun start(ctx: Context, seconds: Int, label: String) {
        if (seconds <= 0) return
        _state.value = State(System.currentTimeMillis() + seconds * 1000L, seconds, label)
        sync(ctx)
    }

    fun add(ctx: Context, seconds: Int) {
        val s = _state.value ?: return
        val end = s.endAt + seconds * 1000L
        if (end <= System.currentTimeMillis()) return skip(ctx)
        _state.value = s.copy(endAt = end, total = (s.total + seconds).coerceAtLeast(1))
        sync(ctx)
    }

    fun skip(ctx: Context) {
        _state.value = null
        sync(ctx)
    }

    internal fun finished() { _state.value = null }

    private fun sync(ctx: Context) {
        val i = Intent(ctx, RestTimerService::class.java)
        if (_state.value == null) ctx.stopService(i)
        else try { androidx.core.content.ContextCompat.startForegroundService(ctx, i) } catch (_: Exception) { }
    }
}

class RestTimerService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var wake: PowerManager.WakeLock? = null
    private val done = Runnable { finish() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val s = RestTimer.state.value
        ensureChannels(this)
        if (s == null) { stopSelf(); return START_NOT_STICKY }
        ServiceCompat.startForeground(
            this, ONGOING_ID, ongoing(s),
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
        )
        if (wake == null) {
            wake = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "liftbook:rest")
                .apply { setReferenceCounted(false) }
        }
        val left = (s.endAt - System.currentTimeMillis()).coerceAtLeast(0)
        wake?.acquire(left + 10_000)
        handler.removeCallbacks(done)
        handler.postDelayed(done, left)
        NotificationManagerCompat.from(this).cancel(DONE_ID)
        return START_NOT_STICKY
    }

    private fun finish() {
        RestTimer.finished()
        vibrate()
        if (Reminders.canNotify(this)) {
            val n = NotificationCompat.Builder(this, DONE_CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Rest over")
                .setContentText("Time for your next set")
                .setContentIntent(openApp())
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setTimeoutAfter(15_000)
                .build()
            try { NotificationManagerCompat.from(this).notify(DONE_ID, n) } catch (_: SecurityException) { }
        }
        stopSelf()
    }

    private fun vibrate() {
        val v = if (Build.VERSION.SDK_INT >= 31) getSystemService(VibratorManager::class.java).defaultVibrator
        else @Suppress("DEPRECATION") getSystemService(Vibrator::class.java)
        v?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 180, 120, 180, 120, 380), -1))
    }

    private fun ongoing(s: RestTimer.State): Notification =
        NotificationCompat.Builder(this, ONGOING_CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Resting")
            .setContentText(s.label)
            .setWhen(s.endAt)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openApp())
            .addAction(0, "+30 s", action(ACTION_ADD))
            .addAction(0, "Skip", action(ACTION_SKIP))
            .build()

    private fun openApp() = PendingIntent.getActivity(
        this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun action(a: String) = PendingIntent.getBroadcast(
        this, a.hashCode(), Intent(this, RestActionReceiver::class.java).setAction(a), PendingIntent.FLAG_IMMUTABLE,
    )

    override fun onDestroy() {
        handler.removeCallbacks(done)
        wake?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }

    companion object {
        const val ONGOING_CHANNEL = "rest_timer"
        const val DONE_CHANNEL = "rest_done"
        const val ONGOING_ID = 7
        const val DONE_ID = 8
        const val ACTION_ADD = "com.liftbook.app.REST_ADD"
        const val ACTION_SKIP = "com.liftbook.app.REST_SKIP"

        fun ensureChannels(ctx: Context) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(ONGOING_CHANNEL) == null) {
                nm.createNotificationChannel(NotificationChannel(ONGOING_CHANNEL, "Rest timer", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Live countdown while you rest"
                    setShowBadge(false)
                })
            }
            if (nm.getNotificationChannel(DONE_CHANNEL) == null) {
                nm.createNotificationChannel(NotificationChannel(DONE_CHANNEL, "Rest over", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Alert when your rest is up"
                    enableVibration(false) // the service vibrates itself, with its own pattern
                    setSound(
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build(),
                    )
                })
            }
        }
    }
}

class RestActionReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        when (intent.action) {
            RestTimerService.ACTION_ADD -> RestTimer.add(ctx, 30)
            RestTimerService.ACTION_SKIP -> RestTimer.skip(ctx)
        }
    }
}
