package com.kaisarnajar.muhasabah.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class PeriodTest {
    private fun day(text: String) = LocalDate.parse(text)
    private fun range(from: String, to: String) = DateRange(day(from), day(to))

    @Test
    fun `a week runs from Monday to Sunday, also over the new year`() {
        assertEquals(range("2026-12-28", "2027-01-03"), Period.WEEK.range(day("2027-01-03")))
        assertEquals(range("2026-12-28", "2027-01-03"), Period.WEEK.range(day("2026-12-28")))
        assertEquals(range("2026-12-21", "2026-12-27"), Period.WEEK.range(day("2026-12-27")))
    }

    @Test
    fun `months, quarters and years end on their last day`() {
        assertEquals(range("2028-02-01", "2028-02-29"), Period.MONTH.range(day("2028-02-10")))
        assertEquals(range("2026-10-01", "2026-12-31"), Period.QUARTER.range(day("2026-12-31")))
        assertEquals(range("2026-01-01", "2026-03-31"), Period.QUARTER.range(day("2026-01-01")))
        assertEquals(range("2026-01-01", "2026-12-31"), Period.YEAR.range(day("2026-06-15")))
    }

    @Test
    fun `both ends count, and a missing end is open`() {
        val december = range("2026-12-01", "2026-12-31")
        assertTrue(day("2026-12-01") in december && day("2026-12-31") in december)
        assertFalse(day("2027-01-01") in december)
        assertTrue(day("1999-01-01") in DateRange(to = day("2026-01-01")))
        assertTrue(day("2099-01-01") in Period.ALL.range(day("2026-01-01")))
    }

    @Test
    fun `the day changes at midnight in India`() {
        assertEquals(day("2026-12-24"), Instant.parse("2026-12-24T18:29:59Z").appDate())
        assertEquals(day("2026-12-25"), Instant.parse("2026-12-24T18:30:00Z").appDate())
    }
}
