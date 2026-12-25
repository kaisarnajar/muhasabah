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

/** Anything the API keeps in a list. */
interface Record {
    val id: Int
}

@Serializable
data class SpiritualHabit(override val id: Int, val name: String, val isPrayer: Boolean, val isDefault: Boolean, val isOptional: Boolean) : Record

@Serializable
data class Dua(
    override val id: Int,
    val title: String,
    val content: String,
    val translation: String?,
    val category: String,
    val createdAt: Moment,
) : Record

// --- Tasks ---

@Serializable
data class Task(
    override val id: Int,
    val title: String,
    val isCompleted: Boolean,
    val targetDate: Day?,
    val category: String,
    val createdAt: Moment,
) : Record

@Serializable
data class Tracker(override val id: Int, val title: String, val lastDone: Day?, val createdAt: Moment) : Record

@Serializable
data class WeekendTask(override val id: Int, val title: String, val order: Int, val logs: List<WeekMark>) : Record

/** Whether a weekend task was done in the week that begins on [weekStartDate], a Monday. */
@Serializable
data class WeekMark(val weekStartDate: Day, val status: String)

// --- Money ---

@Serializable
data class Transaction(
    override val id: Int,
    val amount: Money,
    val description: String,
    val category: String,
    val type: String,
    val date: Day,
    val createdAt: Moment,
) : Record {
    val isIncome: Boolean get() = type == "INCOME"
}

@Serializable
data class Person(override val id: Int, val name: String, val netBalance: Money, val records: List<DebtRecord>) : Record

@Serializable
data class DebtRecord(
    val id: Int,
    val personId: Int,
    val amount: Money,
    val type: String,
    val status: String,
    val notes: String?,
    val date: Day,
    val createdAt: Moment,
)

// --- Goals ---

@Serializable
data class Goal(
    override val id: Int,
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
) : Record

@Serializable
data class JournalEntry(
    override val id: Int,
    val category: String,
    val content: String,
    val subject: String?,
    val project: String?,
    val ticketId: String?,
    val workType: String?,
    val duration: String?,
    val location: String?,
    val activity: String?,
    val tag: String?,
    val isPinned: Boolean,
    val date: Day,
    val createdAt: Moment,
) : Record

// --- Library ---

@Serializable
data class Folder(override val id: Int, val name: String, val createdAt: Moment) : Record

@Serializable
data class Note(
    override val id: Int,
    val folderId: Int?,
    val title: String,
    val content: String,
    val isPinned: Boolean,
    val createdAt: Moment,
    val updatedAt: Moment,
) : Record

@Serializable
data class Book(
    override val id: Int,
    val folderId: Int?,
    val title: String,
    val author: String?,
    val driveLink: String?,
    val notes: String?,
    val date: Day,
    val createdAt: Moment,
) : Record

@Serializable
data class Document(
    override val id: Int,
    val folderId: Int?,
    val title: String,
    val link: String?,
    val notes: String?,
    val date: Day,
    val createdAt: Moment,
) : Record

// --- Health and focus ---

@Serializable
data class FitnessLog(
    override val id: Int,
    val activity: String,
    val duration: Int,
    val distance: Money?,
    val notes: String?,
    val muscleGroup: String?,
    val exercisesCount: Int?,
    val setsCount: Int?,
    val repsCount: Int?,
    val date: Day,
    val createdAt: Moment,
) : Record

@Serializable
data class RelapseLog(override val id: Int, val date: Moment, val notes: String?, val createdAt: Moment) : Record

@Serializable
data class FocusSession(override val id: Int, val duration: Int, val label: String?, val completedAt: Moment) : Record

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
