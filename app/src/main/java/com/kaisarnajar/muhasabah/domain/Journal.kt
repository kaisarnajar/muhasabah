package com.kaisarnajar.muhasabah.domain

import com.kaisarnajar.muhasabah.data.JournalEntry

enum class JournalCategory(val label: String) {
    OFFICE("Office Work"),
    LEARNING("Career Learnings"),
    RELIGIOUS("Religious Learnings"),
    MISC("Miscellaneous"),
}

val RELIGIOUS_TOPICS = listOf(
    "Quran Tafseer & Study", "Hadith & Sunnah", "Islamic Fiqh & Jurisprudence", "Seerah (Prophetic Biography)",
    "Tajweed & Recitation", "Arabic Language Studies", "Aqeedah & Islamic Beliefs",
    "Spiritual Reflections & Heart Purification", "Islamic History & Companions", "Dua & Supplications Study",
    "General Islamic Reflection",
)

val CAREER_TOPICS = listOf(
    "Android Development", "iOS Development", "React Native", "Flutter", "Frontend Development",
    "Backend Development", "Full Stack Development", "Next.js", "React", "Node.js", "TypeScript", "Java", "Kotlin",
    "Python", "C++", "C#", "Go", "Rust", "DSA", "System Design", "Computer Networks", "Operating Systems",
    "Database / SQL", "Machine Learning", "Deep Learning", "AI & ML", "AI Engineering", "LLMs & Prompt Engineering",
    "DevOps", "Docker & Kubernetes", "Cloud (AWS / GCP / Azure)", "CI/CD", "Cybersecurity", "Blockchain",
    "Open Source", "Competitive Programming", "Soft Skills",
)

val WORK_TYPES = listOf(
    "Feature", "Bug Fix", "Refactor", "Meeting", "Deployment", "Support", "Other",
)

val MISC_ACTIVITIES = listOf(
    "Projects", "Movies & Shows", "Courses & Education", "Self Improvement", "Travel", "Food", "Social", "Shopping",
    "Health", "Thoughts", "Entertainment", "Family", "Spiritual", "Finance", "Hobby", "Other",
)

/** The website's search: the text and its details. */
fun JournalEntry.matches(words: String): Boolean =
    words.isBlank() || listOfNotNull(content, subject, project, ticketId, activity, tag).any { it.contains(words.trim(), ignoreCase = true) }

/** What the entry is about, shown above its text. */
val JournalEntry.heading: String?
    get() = when (category) {
        "OFFICE" -> project ?: "General Work"
        "MISC" -> location ?: activity
        else -> subject
    }

val JournalEntry.details: List<String>
    get() = when (category) {
        "OFFICE" -> listOfNotNull(workType, ticketId, duration)
        "MISC" -> listOfNotNull(activity.takeIf { location != null }, tag)
        else -> listOfNotNull(tag)
    }
