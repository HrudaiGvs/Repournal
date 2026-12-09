package com.liftbook.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liftbook.app.ui.theme.Display
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private fun shortMonth(d: LocalDate) = d.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase()
private fun shortDay(d: LocalDate) = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase()

/**
 * Text size for numbers inside fixed-size calendar cells: follows the phone's font size up to 1.3×,
 * then stops growing so two-digit dates never wrap or get clipped.
 */
@Composable
internal fun cappedSp(base: Float, max: Float = 1.3f): androidx.compose.ui.unit.TextUnit {
    val fs = androidx.compose.ui.platform.LocalDensity.current.fontScale
    return (base * minOf(fs, max) / fs).sp
}

/** A small calendar page: month on a coloured strip, the day number below. */
@Composable
fun DateBadge(epochDay: Long, modifier: Modifier = Modifier, size: Dp = 44.dp, highlight: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    val d = LocalDate.ofEpochDay(epochDay)
    val band = if (highlight) cs.primary else cs.surfaceContainerHighest
    val onBand = if (highlight) cs.onPrimary else cs.onSurfaceVariant
    Column(
        modifier.width(size).clip(RoundedCornerShape(size * 0.2f)).background(cs.surfaceContainerHigh)
            .border(1.dp, cs.outlineVariant, RoundedCornerShape(size * 0.2f)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            shortMonth(d), color = onBand, fontSize = cappedSp(size.value * 0.2f), maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().background(band).padding(vertical = 1.dp),
        )
        Text(
            "${d.dayOfMonth}", fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = cappedSp(size.value * 0.44f), maxLines = 1, softWrap = false,
            color = cs.onSurface, modifier = Modifier.padding(bottom = 2.dp),
        )
    }
}

/** One week as calendar pages; tap a day to open it. */
@Composable
fun WeekCalendar(day: Long, today: Long, workoutDays: Set<Long>, onSelect: (Long) -> Unit, modifier: Modifier = Modifier) {
    val monday = LocalDate.ofEpochDay(day).with(DayOfWeek.MONDAY).toEpochDay()
    val cs = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 0 until 7) {
            val d = monday + i
            val date = LocalDate.ofEpochDay(d)
            val selected = d == day
            val future = d > today
            val trained = d in workoutDays
            val shape = RoundedCornerShape(12.dp)
            Column(
                Modifier.weight(1f).clip(shape)
                    .background(if (selected) cs.primary else cs.surfaceContainer)
                    .then(if (d == today && !selected) Modifier.border(1.5.dp, cs.primary, shape) else Modifier.border(1.dp, cs.outlineVariant, shape))
                    .clickable(enabled = !future) { onSelect(d) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    shortDay(date).take(3), fontSize = cappedSp(10f), maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp,
                    color = when { selected -> cs.onPrimary; future -> cs.onSurfaceVariant.copy(alpha = 0.45f); else -> cs.onSurfaceVariant },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                        .background(if (selected) Color.Black.copy(alpha = 0.12f) else cs.surfaceContainerHighest.copy(alpha = if (future) 0.4f else 1f))
                        .padding(vertical = 3.dp),
                )
                Text(
                    "${date.dayOfMonth}", fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = cappedSp(20f), maxLines = 1, softWrap = false,
                    color = when { selected -> cs.onPrimary; future -> cs.onSurface.copy(alpha = 0.3f); else -> cs.onSurface },
                    modifier = Modifier.padding(top = 4.dp),
                )
                Box(
                    Modifier.padding(top = 2.dp, bottom = 6.dp).size(5.dp).clip(CircleShape)
                        .background(if (trained) (if (selected) cs.onPrimary else cs.primary) else Color.Transparent)
                )
            }
        }
    }
}

/**
 * Month calendar. Days with a logged workout are filled, today is outlined, the selected day is solid.
 * [compact] uses shorter rows for embedding on the home screen.
 */
@Composable
fun MonthCalendar(
    selected: Long, today: Long, workoutDays: Set<Long>, onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier, compact: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    var month by remember(selected) { mutableStateOf(YearMonth.from(LocalDate.ofEpochDay(selected))) }
    val thisMonth = YearMonth.from(LocalDate.ofEpochDay(today))
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    month.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault()) + " " + month.year,
                    style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                )
                val count = (1..month.lengthOfMonth()).count { month.atDay(it).toEpochDay() in workoutDays }
                Text(if (count == 1) "1 workout" else "$count workouts", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            IconButton(onClick = { month = month.minusMonths(1) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous month") }
            IconButton(onClick = { month = month.plusMonths(1) }, enabled = month < thisMonth) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next month")
            }
        }
        Spacer(Modifier.height(if (compact) 8.dp else 14.dp))
        Row(Modifier.fillMaxWidth()) {
            DayOfWeek.entries.forEach { dow ->
                Text(
                    dow.getDisplayName(TextStyle.NARROW, Locale.getDefault()), style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        val lead = month.atDay(1).dayOfWeek.value - 1
        val cells = lead + month.lengthOfMonth()
        val ratio = if (compact) 1.25f else 1f
        for (week in 0 until (cells + 6) / 7) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val n = week * 7 + col - lead + 1
                    Box(Modifier.weight(1f).aspectRatio(ratio).padding(2.dp), contentAlignment = Alignment.Center) {
                        if (n in 1..month.lengthOfMonth()) {
                            val d = month.atDay(n).toEpochDay()
                            val trained = d in workoutDays
                            val isSel = d == selected
                            val future = d > today
                            val shape = RoundedCornerShape(9.dp)
                            Box(
                                Modifier.fillMaxSize().clip(shape)
                                    .background(
                                        when {
                                            isSel -> cs.primary
                                            trained -> cs.primary.copy(alpha = 0.3f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .then(if (d == today && !isSel) Modifier.border(1.5.dp, cs.primary, shape) else Modifier)
                                    .clickable(enabled = !future) { onSelect(d) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "$n", fontFamily = Display, fontWeight = if (trained || isSel) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = cappedSp(if (compact) 15f else 17f), maxLines = 1, softWrap = false,
                                    color = when {
                                        isSel -> cs.onPrimary
                                        trained -> cs.onSurface
                                        future -> cs.onSurface.copy(alpha = 0.3f)
                                        else -> cs.onSurface
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The same calendar in a bottom sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthCalendarSheet(selected: Long, today: Long, workoutDays: Set<Long>, onSelect: (Long) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 28.dp)) {
            MonthCalendar(selected, today, workoutDays, onSelect = { onSelect(it); onDismiss() })
            if (selected != today) {
                TextButton(onClick = { onSelect(today); onDismiss() }, modifier = Modifier.align(Alignment.End)) { Text("Go to today") }
            }
        }
    }
}
