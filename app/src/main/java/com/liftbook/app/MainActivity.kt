package com.liftbook.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.ViewWeek
import com.liftbook.app.ui.screens.RoutineEditorScreen
import com.liftbook.app.ui.screens.RoutinesScreen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.liftbook.app.ui.components.pressScale
import com.liftbook.app.ui.theme.Gradients
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.liftbook.app.ui.AppViewModel
import com.liftbook.app.ui.screens.ExerciseDetailScreen
import com.liftbook.app.ui.screens.ExerciseProgressScreen
import com.liftbook.app.ui.screens.LibraryScreen
import com.liftbook.app.ui.screens.CategoryScreen
import com.liftbook.app.ui.screens.LogScreen
import com.liftbook.app.ui.screens.ProgressScreen
import com.liftbook.app.ui.screens.TodayScreen
import com.liftbook.app.ui.theme.LiftbookTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        Reminders.schedule(this)
        preferHighestRefreshRate()
        // Warm up the WebView engine once the first screen is idle, so opening an exercise video later doesn't hitch.
        android.os.Looper.myQueue().addIdleHandler {
            window.decorView.postDelayed({ runCatching { android.webkit.WebSettings.getDefaultUserAgent(this) } }, 1500)
            false
        }
        setContent { LiftbookTheme { App() } }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("today", "Today", Icons.Rounded.Today),
    Tab("library", "Library", Icons.Rounded.FitnessCenter),
    Tab("routines", "Routines", Icons.Rounded.ViewWeek),
    Tab("progress", "Progress", Icons.Rounded.Insights),
)

@Composable
private fun App(vm: AppViewModel = viewModel()) {
    // Ask once for notification permission so the nightly reminder can show.
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val askNotif = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        val prefs = ctx.getSharedPreferences("liftbook", android.content.Context.MODE_PRIVATE)
        if (android.os.Build.VERSION.SDK_INT >= 33 && Reminders.enabled(ctx) && !Reminders.canNotify(ctx) && !prefs.getBoolean("asked_notif", false)) {
            prefs.edit().putBoolean("asked_notif", true).apply()
            askNotif.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    // When the app returns to the foreground on a new date, move to the new today.
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        vm.refreshToday()
        onPauseOrDispose { }
    }
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = tabs.any { it.route == route }

    val isTab = { r: String? -> tabs.any { it.route == r } }
    val ease = com.liftbook.app.ui.components.Motion.Emphasized
    val push = com.liftbook.app.ui.components.Motion.PUSH
    val fade = com.liftbook.app.ui.components.Motion.FADE
    androidx.compose.material3.Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        NavHost(
            nav, startDestination = "today", modifier = Modifier.fillMaxSize(),
            // Tab ↔ tab: quick cross-fade with a hint of depth. Push/pop: full-width slide, the page underneath parallaxes and dims.
            enterTransition = {
                if (isTab(targetState.destination.route) && isTab(initialState.destination.route))
                    fadeIn(tween(fade, delayMillis = 60, easing = ease)) + scaleIn(tween(fade + 60, easing = ease), initialScale = 0.985f)
                else slideInHorizontally(tween(push, easing = ease)) { it }
            },
            exitTransition = {
                if (isTab(targetState.destination.route) && isTab(initialState.destination.route)) fadeOut(tween(110))
                else slideOutHorizontally(tween(push, easing = ease)) { -it / 4 } + fadeOut(tween(push), targetAlpha = 0.4f)
            },
            popEnterTransition = { slideInHorizontally(tween(push, easing = ease)) { -it / 4 } + fadeIn(tween(push), initialAlpha = 0.4f) },
            popExitTransition = { slideOutHorizontally(tween(push, easing = ease)) { it } },
        ) {
            composable("today") { e ->
                TabPage { TodayScreen(vm, onOpenLog = { id -> nav.goFrom(e, "log/$id/${vm.selectedDay.value}") }) }
            }
            composable("routines") { e ->
                TabPage { RoutinesScreen(vm, onOpen = { id -> nav.goFrom(e, "routine/$id") }, onCreated = { id -> nav.navigate("routine/$id") }) }
            }
            composable("routine/{rid}", arguments = listOf(navArgument("rid") { type = NavType.LongType })) { e ->
                RoutineEditorScreen(vm, e.arguments!!.getLong("rid"), onBack = { nav.popFrom(e) })
            }
            composable("library") { e ->
                TabPage { LibraryScreen(
                    onOpen = { id -> nav.goFrom(e, "exercise/$id") },
                    onCategory = { c -> nav.goFrom(e, "category/${c.name}") },
                ) }
            }
            composable("category/{c}", arguments = listOf(navArgument("c") { type = NavType.StringType })) { e ->
                val category = com.liftbook.app.data.Category.entries.firstOrNull { it.name == e.arguments?.getString("c") }
                    ?: com.liftbook.app.data.Category.entries.first()
                CategoryScreen(
                    category,
                    onBack = { nav.popFrom(e) }, onOpen = { id -> nav.goFrom(e, "exercise/$id") },
                )
            }
            composable("progress") { e ->
                TabPage { ProgressScreen(vm, onOpenExercise = { id -> nav.goFrom(e, "stats/$id") }, onReport = { y -> nav.goFrom(e, "report/$y") }) }
            }
            composable(
                "log/{id}/{day}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }, navArgument("day") { type = NavType.LongType }),
            ) { e ->
                val id = e.arguments!!.getString("id")!!
                val day = e.arguments!!.getLong("day")
                LogScreen(
                    vm, id, day,
                    onBack = { nav.popFrom(e) },
                    onInfo = { nav.goFrom(e, "exercise/$id?fromLog=true") },
                    onNext = { next ->
                        nav.goFrom(e, "log/$next/$day") { popUpTo("log/{id}/{day}") { inclusive = true } }
                    },
                )
            }
            composable(
                "exercise/{id}?fromLog={fromLog}",
                arguments = listOf(
                    navArgument("id") { type = NavType.StringType },
                    navArgument("fromLog") { type = NavType.BoolType; defaultValue = false },
                ),
            ) { e ->
                val id = e.arguments!!.getString("id")!!
                val fromLog = e.arguments!!.getBoolean("fromLog")
                ExerciseDetailScreen(
                    vm, id,
                    onBack = { nav.popFrom(e) },
                    onLog = {
                        // Logging from the library or stats is always for today, whatever date the Today tab shows.
                        if (fromLog) nav.popFrom(e) else nav.goFrom(e, "log/$id/${java.time.LocalDate.now().toEpochDay()}")
                    },
                    onProgress = { nav.goFrom(e, "stats/$id") },
                    onOpenExercise = { other -> nav.goFrom(e, "exercise/$other") },
                )
            }
            composable("report/{yearly}", arguments = listOf(navArgument("yearly") { type = NavType.BoolType })) { e ->
                com.liftbook.app.ui.screens.ReportScreen(
                    vm, e.arguments!!.getBoolean("yearly"),
                    onBack = { nav.popFrom(e) }, onOpenExercise = { id -> nav.goFrom(e, "stats/$id") },
                )
            }
            composable("stats/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                val id = e.arguments!!.getString("id")!!
                ExerciseProgressScreen(vm, id, onBack = { nav.popFrom(e) }, onInfo = { nav.goFrom(e, "exercise/$id") })
            }
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = showBar, modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter),
            enter = androidx.compose.animation.slideInVertically(tween(push, easing = ease)) { it } + fadeIn(tween(fade)),
            exit = androidx.compose.animation.slideOutVertically(tween(fade, easing = com.liftbook.app.ui.components.Motion.Standard)) { it } + fadeOut(tween(fade)),
        ) {
            TabBar(route) { t ->
                nav.navigate(t.route) {
                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
        // While resting, a small countdown floats above the tab bar on every screen except the logger (which has its own).
        val resting = RestTimer.state.collectAsStateWithLifecycle().value != null
        androidx.compose.animation.AnimatedVisibility(
            visible = resting && route?.startsWith("log/") != true,
            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter).navigationBarsPadding()
                .padding(bottom = if (showBar) 78.dp else 16.dp),
            enter = androidx.compose.animation.slideInVertically(tween(push, easing = ease)) { it / 2 } + fadeIn(tween(fade)),
            exit = androidx.compose.animation.slideOutVertically(tween(fade)) { it / 2 } + fadeOut(tween(fade)),
        ) { com.liftbook.app.ui.components.RestPill() }
    }
    }
}

/**
 * Navigation that ignores taps on a screen that is already leaving or not yet settled, so a quick
 * double-tap on Back (or on a list item) can't pop two screens or push the same screen twice.
 */
private fun androidx.navigation.NavController.popFrom(from: androidx.navigation.NavBackStackEntry) {
    if (from.lifecycle.currentState == androidx.lifecycle.Lifecycle.State.RESUMED) popBackStack()
}

private fun androidx.navigation.NavController.goFrom(
    from: androidx.navigation.NavBackStackEntry, route: String, builder: androidx.navigation.NavOptionsBuilder.() -> Unit = {},
) {
    if (from.lifecycle.currentState == androidx.lifecycle.Lifecycle.State.RESUMED) navigate(route, builder)
}

/** Floating glass capsule; the selected tab grows into a gradient pill with its label. */
@Composable
private fun TabBar(route: String?, onSelect: (Tab) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(50)
    androidx.compose.foundation.layout.Box(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        androidx.compose.foundation.layout.Row(
            Modifier.shadow(24.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape).background(Color(0xFF16161B).copy(alpha = 0.96f))
                .border(1.dp, com.liftbook.app.ui.components.GlassEdge, shape)
                .padding(6.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            tabs.forEach { t ->
                val selected = route == t.route
                val interaction = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                val spec = tween<Color>(280, easing = com.liftbook.app.ui.components.Motion.Emphasized)
                val bg by androidx.compose.animation.animateColorAsState(if (selected) com.liftbook.app.ui.theme.Coral else Color.Transparent, spec, label = "tabBg")
                val fg by androidx.compose.animation.animateColorAsState(if (selected) Color.White else cs.onSurfaceVariant, spec, label = "tabFg")
                androidx.compose.foundation.layout.Row(
                    Modifier.pressScale(interaction, 0.94f).clip(shape).background(bg)
                        .clickable(interaction, null) {
                            if (!selected) haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            onSelect(t)
                        }
                        .height(48.dp).padding(horizontal = 16.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Icon(t.icon, t.label, tint = fg, modifier = Modifier.size(22.dp))
                    androidx.compose.animation.AnimatedVisibility(
                        selected,
                        enter = androidx.compose.animation.expandHorizontally(tween(300, easing = com.liftbook.app.ui.components.Motion.Emphasized)) + fadeIn(tween(220, delayMillis = 60)),
                        exit = androidx.compose.animation.shrinkHorizontally(tween(240, easing = com.liftbook.app.ui.components.Motion.Emphasized)) + fadeOut(tween(120)),
                    ) {
                        Text(t.label, color = fg, style = MaterialTheme.typography.labelLarge, maxLines = 1, modifier = Modifier.padding(start = 8.dp, end = 2.dp))
                    }
                }
            }
        }
    }
}

/** Tab screens stop above the floating tab bar; pushed screens use the full height. */
@Composable
private fun TabPage(content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding().padding(bottom = 72.dp),
    ) { content() }
}

/** Ask for the display's fastest refresh rate (e.g. 120 Hz) at the current resolution; some phones default apps to 60 Hz. */
private fun ComponentActivity.preferHighestRefreshRate() {
    val display = if (android.os.Build.VERSION.SDK_INT >= 30) display else @Suppress("DEPRECATION") windowManager.defaultDisplay
    display ?: return
    val current = display.mode
    val best = display.supportedModes
        .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
        .maxByOrNull { it.refreshRate } ?: return
    window.attributes = window.attributes.also { it.preferredDisplayModeId = best.modeId }
}
