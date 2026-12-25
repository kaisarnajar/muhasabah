package com.kaisarnajar.muhasabah.domain

import com.kaisarnajar.muhasabah.data.Transaction
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

class MoneyTest {
    private var id = 0
    private fun entry(amount: String, category: String = "General", type: String = "EXPENSE", description: String = "x") =
        Transaction(++id, BigDecimal(amount), description, category, type, LocalDate.of(2026, 12, 25), Instant.EPOCH)

    @Test
    fun `sums are exact`() {
        val sums = (List(10) { entry("0.10") } + entry("1000000.01", type = "INCOME")).summary()
        assertEquals(BigDecimal("1.00"), sums.expense)
        assertEquals(BigDecimal("999999.01"), sums.net)
    }

    @Test
    fun `the breakdown is sorted and leaves income out`() {
        val parts = listOf(entry("25", "Rent"), entry("50", "Travel"), entry("25", "Rent"), entry("100", "Shopping"), entry("999", "Salary", "INCOME")).breakdown()
        assertEquals("Shopping", parts.first().category)
        assertEquals(0.5f, parts.first().share)
        assertEquals(setOf("Rent", "Travel"), parts.drop(1).map { it.category }.toSet())
        assertEquals(1f, parts.map { it.share }.sum(), 0.001f)
    }

    @Test
    fun `nothing spent has no breakdown`() = assertEquals(emptyList<CategoryShare>(), listOf(entry("5", type = "INCOME")).breakdown())

    @Test
    fun `the export quotes text and keeps two decimals`() {
        val csv = listOf(entry("12.5", "Food & Dining", description = "Tea, \"special\"")).toCsv()
        assertEquals("\uFEFFDate,Description,Category,Type,Amount\n2026-12-25,\"Tea, \"\"special\"\"\",\"Food & Dining\",EXPENSE,12.50", csv)
    }
}
