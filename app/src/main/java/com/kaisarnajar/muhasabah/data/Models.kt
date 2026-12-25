package com.kaisarnajar.muhasabah.data

import kotlinx.serialization.Serializable

@Serializable
data class ErrorBody(val error: ApiErrorBody)

@Serializable
data class ApiErrorBody(val code: String, val message: String, val fields: Map<String, String> = emptyMap())

@Serializable
data class Page<T>(val items: List<T>, val page: Int, val pageSize: Int, val total: Int)

@Serializable
data class Items<T>(val items: List<T>)

// --- Account ---

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class LoginResponse(val token: String, val expiresAt: Moment, val user: User)

@Serializable
data class User(
    val id: Int,
    val name: String,
    val email: String,
    val createdAt: Moment,
    val settings: UserSettings,
)

@Serializable
data class UserSettings(
    val latitude: Double?,
    val longitude: Double?,
    val locationName: String?,
    val calculationMethod: Int,
    val asrTiming: Int,
    val hijriOffset: Int,
)

@Serializable
data class ProfileRequest(val name: String, val email: String)

// --- Prayer times ---

@Serializable
data class PrayerDay(val date: Day, val timings: Map<String, String>, val timezone: String?)

@Serializable
data class PrayerTimes(val hasLocation: Boolean, val days: List<PrayerDay>)

// --- Deen ---

@Serializable
data class HabitStatus(
    val id: Int,
    val name: String,
    val isCompleted: Boolean,
    val prayedWithJamaat: Boolean,
    val isPrayer: Boolean,
    val isDefault: Boolean,
    val isOptional: Boolean,
)

@Serializable
data class SpiritualDay(
    val date: Day,
    val habits: List<HabitStatus>,
    val quranMemorization: String,
    val otherActivities: String,
    val shortcomings: String,
)

@Serializable
data class HistoryHabit(val name: String, val isCompleted: Boolean, val prayedWithJamaat: Boolean)

@Serializable
data class SpiritualHistoryDay(
    val date: Day,
    val completedCount: Int,
    val totalCount: Int,
    val quranMemorization: String?,
    val otherActivities: String?,
    val shortcomings: String?,
    val habits: List<HistoryHabit>,
)

@Serializable
data class StatusRequest(val status: String)

@Serializable
data class Dua(
    val id: Int,
    val title: String,
    val content: String,
    val translation: String?,
    val category: String,
    val createdAt: Moment,
)

// --- Tasks ---

@Serializable
data class Task(
    val id: Int,
    val title: String,
    val isCompleted: Boolean,
    val targetDate: Day?,
    val category: String,
    val createdAt: Moment,
)

@Serializable
data class Tracker(val id: Int, val title: String, val lastDone: Day?, val createdAt: Moment)

// --- Goals ---

@Serializable
data class Goal(
    val id: Int,
    val title: String,
    val description: String?,
    val category: String,
    val priority: String,
    val progress: Int,
    val targetDate: Day?,
    val isCompleted: Boolean,
    val isTopGoal: Boolean,
    val reminders: Boolean,
    val createdAt: Moment,
)

// --- Home ---

@Serializable
data class Dashboard(
    val date: Day,
    val user: User,
    val prayerDay: PrayerDay?,
    val spiritual: SpiritualDay,
    val tasks: List<Task>,
    val topGoal: Goal?,
    val spending: Spending,
    val ledger: Ledger,
    val recovery: Recovery,
    val timetable: Timetable,
    val trackers: List<Tracker>,
    val overdueTrackers: List<OverdueTracker>,
    val upcomingIslamicEvents: List<UpcomingEvent>,
)

@Serializable
data class Spending(val today: Money, val week: Money, val month: Money, val year: Money)

@Serializable
data class Ledger(val theyOweMe: Money, val iOweThem: Money)

@Serializable
data class Recovery(val latest: Moment?, val streakDays: Int?)

@Serializable
data class OverdueTracker(val title: String, val days: Int, val lastDone: Day?)

@Serializable
data class UpcomingEvent(
    val id: String,
    val title: String,
    val dayLabel: String,
    val description: String,
    val status: String,
)

@Serializable
data class Timetable(
    val wakeUpTime: String,
    val tillSunrise: String,
    val sunriseTillOffice: String,
    val officeDeparture: String,
    val officeReturn: String,
    val gymPreference: String,
    val maghribToIsha: String,
    val ishaTillSleep: String,
    val sleepTime: String,
)
