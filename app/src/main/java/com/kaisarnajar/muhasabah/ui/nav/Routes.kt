package com.kaisarnajar.muhasabah.ui.nav

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data class DeenRoute(val date: String? = null)
@Serializable data class TasksRoute(val view: String? = null)
@Serializable data class MoneyRoute(val ledger: Boolean = false)
@Serializable data object MoreRoute

@Serializable data class PersonRoute(val id: Int)
@Serializable data object StatisticsRoute
@Serializable data object RegisterRoute
@Serializable data class AzkaarRoute(val sleeping: Boolean = false)
@Serializable data object DuasRoute
@Serializable data object EventsRoute
@Serializable data object HabitsRoute
@Serializable data object GoalsRoute
@Serializable data object JournalRoute
@Serializable data object NotesRoute
@Serializable data object BooksRoute
@Serializable data object DocumentsRoute
@Serializable data object FitnessRoute
@Serializable data object RecoveryRoute
@Serializable data object TimetableRoute
@Serializable data object FocusRoute
@Serializable data object SettingsRoute

/** Moves between screens. */
class Navigator(val open: (Any) -> Unit, val back: () -> Unit)

val LocalNavigator = staticCompositionLocalOf<Navigator> { error("No Navigator") }
