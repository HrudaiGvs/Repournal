package com.liftbook.app.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.foundation.layout.Arrangement
import com.liftbook.app.data.AppDatabase
import com.liftbook.app.data.Backup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.liftbook.app.Reminders
import com.liftbook.app.RestTimer
import androidx.compose.material.icons.rounded.Timer
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var on by remember { mutableStateOf(Reminders.enabled(ctx)) }
    var hour by remember { mutableStateOf(Reminders.hour(ctx)) }
    var minute by remember { mutableStateOf(Reminders.minute(ctx)) }
    var picking by remember { mutableStateOf(false) }
    var restOn by remember { mutableStateOf(RestTimer.enabled(ctx)) }
    var restDefault by remember { mutableStateOf(RestTimer.defaultSeconds(ctx)) }
    var status by remember { mutableStateOf<String?>(null) }
    var allowed by remember { mutableStateOf(Reminders.canNotify(ctx)) }
    // Re-check when coming back from system settings.
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        allowed = Reminders.canNotify(ctx)
        onPauseOrDispose { }
    }
    val activity = remember(ctx) { generateSequence(ctx) { (it as? android.content.ContextWrapper)?.baseContext }.filterIsInstance<android.app.Activity>().firstOrNull() }
    var askedAt by remember { mutableStateOf(0L) }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        allowed = Reminders.canNotify(ctx)
        // Android stops showing the prompt after two refusals and answers "denied" straight away. Only in that case
        // (no dialog was shown) send the user to settings; a "Don't allow" they actually tapped is respected.
        val blocked = android.os.SystemClock.uptimeMillis() - askedAt < 400 && activity != null &&
            !androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
        if (!granted && blocked) Reminders.openNotificationSettings(ctx)
    }
    fun requestNotifications() {
        val permissionMissing = Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        if (permissionMissing) { askedAt = android.os.SystemClock.uptimeMillis(); askPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
        else Reminders.openNotificationSettings(ctx) // permission is fine, notifications are switched off in settings
    }
    /** Runs a data job that outlives this sheet; the result shows here if still open, and as a toast either way. */
    fun runJob(done: String, failed: String, job: suspend () -> String?) {
        status = "Working…"
        com.liftbook.app.data.backgroundScope.launch {
            val msg = try { job() ?: done } catch (e: Exception) { "$failed: ${e.message}" }
            withContext(Dispatchers.Main) {
                status = msg
                android.widget.Toast.makeText(ctx.applicationContext, msg, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
    var pendingRestore by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<android.net.Uri?>(null) }
    val db = remember { AppDatabase.get(ctx) }
    val saveBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runJob("Backup saved", "Backup failed") { Backup.write(ctx.applicationContext, uri, Backup.toJson(db)); null }
    }
    val saveCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) runJob("CSV exported", "Export failed") { Backup.write(ctx.applicationContext, uri, Backup.toCsv(db)); null }
    }
    val openBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> pendingRestore = uri }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = cs.surfaceContainer) {
        Column(Modifier.fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 28.dp)) {
            Text("Settings", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cs.surfaceContainerHigh)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.NotificationsActive, null, tint = cs.primary)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Nightly reminder", style = MaterialTheme.typography.titleMedium)
                    }
                    Switch(checked = on, onCheckedChange = {
                        on = it
                        Reminders.update(ctx, it, hour, minute)
                        if (it && !allowed) requestNotifications()
                    })
                }
                if (on) {
                    Row(
                        Modifier.fillMaxWidth().clickable { picking = true }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Time", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(
                            LocalTime.of(hour, minute).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)),
                            style = MaterialTheme.typography.titleMedium, color = cs.primary,
                        )
                    }
                    if (!allowed) {
                        Text(
                            "Notifications are off for repournal",
                            style = MaterialTheme.typography.bodySmall, color = cs.error,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
                        )
                        TextButton(
                            onClick = { requestNotifications() },
                            modifier = Modifier.padding(start = 6.dp),
                        ) { Text("Allow notifications") }
                    } else {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    val (t, b) = Reminders.message(ctx) ?: ("All logged" to "Today's workout is complete.")
                                    Reminders.notify(ctx, t, b)
                                }
                            },
                            modifier = Modifier.padding(start = 6.dp, bottom = 4.dp),
                        ) { Text("Send a test") }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            SectionLabel("Rest timer", Modifier.padding(start = 4.dp, bottom = 8.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cs.surfaceContainerHigh)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Timer, null, tint = cs.primary)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Rest timer", style = MaterialTheme.typography.titleMedium)
                        Text("Counts down after each set", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    Switch(checked = restOn, onCheckedChange = { restOn = it; RestTimer.setEnabled(ctx, it) })
                }
                if (restOn) {
                    Text(
                        "Uses the routine's rest time. Otherwise:",
                        style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(60, 90, 120, 180).forEach { s ->
                            val sel = s == restDefault
                            Text(
                                if (s % 60 == 0) "${s / 60} min" else "$s s",
                                style = MaterialTheme.typography.labelLarge, color = if (sel) cs.onPrimary else cs.onSurface,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(if (sel) cs.primary else cs.onSurface.copy(alpha = 0.07f))
                                    .clickable { restDefault = s; RestTimer.setDefaultSeconds(ctx, s) }.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            SectionLabel("Your data", Modifier.padding(start = 4.dp, bottom = 8.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cs.surfaceContainerHigh)) {
                DataRow(Icons.Rounded.CloudUpload, "Back up", "Save everything to a file") { saveBackup.launch(Backup.fileName("json")) }
                DataRow(Icons.Rounded.Restore, "Restore", "Replace all data from a backup") { openBackup.launch(arrayOf("application/json", "application/octet-stream", "*/*")) }
                DataRow(Icons.Rounded.TableChart, "Export CSV", "Every set, for spreadsheets") { saveCsv.launch(Backup.fileName("csv")) }
            }
            if (status != null) {
                Text(status!!, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = 10.dp))
            }
            Spacer(Modifier.height(28.dp))
            Text("repournal", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 4.dp))
            Text(
                "A journal for every rep, every set, every milestone.",
                style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 10.dp),
            )
            Text(
                "Credits · 3D body model “Human Body” by dungdao (Sketchfab), CC BY 4.0",
                style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }

    if (picking) {
        val state = rememberTimePickerState(initialHour = hour, initialMinute = minute)
        AlertDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    hour = state.hour; minute = state.minute; picking = false
                    Reminders.update(ctx, on, hour, minute)
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Cancel") } },
            text = { TimePicker(state = state) },
        )
    }

    pendingRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("Restore backup?") },
            text = { Text("Everything currently in the app is replaced by the backup.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingRestore = null
                    runJob("Restored", "Restore failed") {
                        val n = Backup.restore(db, Backup.read(ctx.applicationContext, uri))
                        "Restored $n sets"
                    }
                }) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun DataRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = cs.primary)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
    }
}
