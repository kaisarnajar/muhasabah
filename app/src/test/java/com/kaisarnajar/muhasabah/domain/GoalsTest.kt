package com.kaisarnajar.muhasabah.domain

import com.kaisarnajar.muhasabah.data.Goal
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GoalsTest {
    private val today = LocalDate.of(2026, 12, 28)
    private fun goal(id: Int, top: Boolean = false, done: Boolean = false, by: LocalDate? = null) =
        Goal(id, "Goal $id", null, "PERSONAL", "LOW", 0, by, done, top, false, Instant.EPOCH)

    @Test
    fun `the main goal leads, or else the newest open one`() {
        assertEquals(1, listOf(goal(1, top = true), goal(2)).leading()?.id)
        assertEquals(2, listOf(goal(1), goal(2), goal(3, done = true)).leading()?.id)
        assertNull(listOf(goal(1, done = true)).leading())
    }

    @Test
    fun `the days to the target are counted`() {
        assertEquals("3" to "days left", goal(1, by = today.plusDays(3)).timeLeft(today))
        assertEquals("1" to "day over", goal(1, by = today.minusDays(1)).timeLeft(today))
        assertEquals("Today" to "is the day", goal(1, by = today).timeLeft(today))
        assertNull(goal(1).timeLeft(today))
        assertNull(goal(1, done = true, by = today).timeLeft(today))
    }
}
