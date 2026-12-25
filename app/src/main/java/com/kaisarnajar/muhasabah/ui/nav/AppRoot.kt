package com.kaisarnajar.muhasabah.ui.nav

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.LocalSnackbar
import com.kaisarnajar.muhasabah.ui.auth.LoginScreen
import com.kaisarnajar.muhasabah.ui.deen.AzkaarScreen
import com.kaisarnajar.muhasabah.ui.deen.CheckInScreen
import com.kaisarnajar.muhasabah.ui.deen.DuasScreen
import com.kaisarnajar.muhasabah.ui.deen.EventsScreen
import com.kaisarnajar.muhasabah.ui.deen.HabitsScreen
import com.kaisarnajar.muhasabah.ui.deen.RegisterScreen
import com.kaisarnajar.muhasabah.ui.deen.StatisticsScreen
import com.kaisarnajar.muhasabah.ui.fitness.FitnessScreen
import com.kaisarnajar.muhasabah.ui.focus.FocusScreen
import com.kaisarnajar.muhasabah.ui.goals.GoalsScreen
import com.kaisarnajar.muhasabah.ui.home.HomeScreen
import com.kaisarnajar.muhasabah.ui.journal.JournalScreen
import com.kaisarnajar.muhasabah.ui.library.BooksScreen
import com.kaisarnajar.muhasabah.ui.library.DocumentsScreen
import com.kaisarnajar.muhasabah.ui.library.NotesScreen
import com.kaisarnajar.muhasabah.ui.money.MoneyScreen
import com.kaisarnajar.muhasabah.ui.money.PersonScreen
import com.kaisarnajar.muhasabah.ui.recovery.RecoveryScreen
import com.kaisarnajar.muhasabah.ui.settings.SettingsScreen
import com.kaisarnajar.muhasabah.ui.tasks.TasksScreen
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.Radius
import com.kaisarnajar.muhasabah.ui.timetable.TimetableScreen
import java.time.LocalDate


private class Tab(val route: Any, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val tabs = listOf(
    Tab(HomeRoute, "Home", Icons.Outlined.Home, Icons.Rounded.Home),
    Tab(DeenRoute(), "Deen", Icons.Outlined.Mosque, Icons.Rounded.Mosque),
    Tab(TasksRoute(), "Tasks", Icons.Outlined.CheckCircle, Icons.Rounded.CheckCircle),
    Tab(MoneyRoute(), "Money", Icons.Outlined.AccountBalanceWallet, Icons.Rounded.AccountBalanceWallet),
    Tab(MoreRoute, "More", Icons.Rounded.Menu, Icons.Rounded.Menu),
)

private fun NavHostController.openTab(route: Any, restore: Boolean = true) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = restore
}

@Composable
fun AppRoot() {
    val container = LocalContainer.current
    val ready by container.ready.collectAsStateWithLifecycle()
    val session by container.session.session.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize().background(AppTheme.colors.background)) {
        if (ready) {
            // Everything on screen belongs to one account, so another one starts over.
            key(session?.user?.id) { if (session == null) LoginScreen() else SignedIn() }
        }
    }
}

@Composable
private fun SignedIn() {
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val entry by nav.currentBackStackEntryAsState()
    val navigator = remember(nav) { Navigator({ nav.navigate(it) { launchSingleTop = true } }, { nav.popBackStack() }) }
    val colors = AppTheme.colors
    val calm = AppTheme.reducedMotion
    var lastTab by rememberSaveable { mutableStateOf(tabs.first().label) }
    CompositionLocalProvider(LocalSnackbar provides snackbar, LocalNavigator provides navigator) {
        Scaffold(
            containerColor = colors.background,
            contentWindowInsets = WindowInsets(0),
            snackbarHost = { SnackbarHost(snackbar) { Snackbar(it, shape = Radius.control) } },
            bottomBar = {
                // Five labels share the width, so here the text grows only as far as it fits.
                val density = LocalDensity.current
                val fitted = Density(density.density, density.fontScale.coerceAtMost(MAX_TAB_SCALE))
                CompositionLocalProvider(LocalDensity provides fitted) {
                    val here = tabs.find { entry?.destination.shows(it) }
                    if (here != null) lastTab = here.label
                    Tabs(lastTab) { tab ->
                        // The lit tab leads back to its first screen.
                        if (tab.label != lastTab || !nav.popBackStack(tab.route::class, inclusive = false)) nav.openTab(tab.route)
                    }
                }
            },
        ) { padding ->
            NavHost(
                nav, HomeRoute, Modifier.padding(padding),
                enterTransition = { if (calm) EnterTransition.None else fadeIn(tween(220)) },
                exitTransition = { if (calm) ExitTransition.None else fadeOut(tween(120)) },
            ) {
                composable<HomeRoute> {
                    HomeScreen(
                        openDay = { nav.openTab(DeenRoute(it?.toString()), restore = false) },
                        openMore = { nav.openTab(MoreRoute, restore = false) },
                    )
                }
                composable<DeenRoute> { CheckInScreen(it.toRoute<DeenRoute>().date?.let(LocalDate::parse)) }
                composable<TasksRoute> { TasksScreen(it.toRoute<TasksRoute>().view) }
                composable<MoneyRoute> { MoneyScreen(it.toRoute<MoneyRoute>().ledger) }
                composable<PersonRoute> { PersonScreen(it.toRoute<PersonRoute>().id) }
                composable<StatisticsRoute> { StatisticsScreen() }
                composable<RegisterRoute> { RegisterScreen() }
                composable<AzkaarRoute> { AzkaarScreen(it.toRoute<AzkaarRoute>().sleeping) }
                composable<DuasRoute> { DuasScreen() }
                composable<EventsRoute> { EventsScreen() }
                composable<HabitsRoute> { HabitsScreen() }
                composable<MoreRoute> { MoreScreen() }
                composable<GoalsRoute> { GoalsScreen() }
                composable<JournalRoute> { JournalScreen() }
                composable<NotesRoute> { NotesScreen() }
                composable<BooksRoute> { BooksScreen() }
                composable<DocumentsRoute> { DocumentsScreen() }
                composable<FitnessRoute> { FitnessScreen() }
                composable<RecoveryRoute> { RecoveryScreen() }
                composable<TimetableRoute> { TimetableScreen() }
                composable<FocusRoute> { FocusScreen() }
                composable<SettingsRoute> { SettingsScreen() }
            }
        }
    }
}

private fun NavDestination?.shows(tab: Tab) = this?.hierarchy?.any { it.hasRoute(tab.route::class) } == true

private const val MAX_TAB_SCALE = 1.4f

@Composable
private fun Tabs(current: String, open: (Tab) -> Unit) {
    val colors = AppTheme.colors
    NavigationBar(containerColor = colors.surface, tonalElevation = 0.dp) {
        tabs.forEach { tab ->
            val selected = tab.label == current
            NavigationBarItem(
                selected = selected,
                onClick = { open(tab) },
                icon = { Icon(if (selected) tab.selectedIcon else tab.icon, null) },
                label = { Text(tab.label, style = AppTheme.type.caption, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.goldText,
                    selectedTextColor = colors.text,
                    indicatorColor = colors.goldSoft,
                    unselectedIconColor = colors.quietText,
                    unselectedTextColor = colors.quietText,
                ),
            )
        }
    }
}
