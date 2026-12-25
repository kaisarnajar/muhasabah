package com.kaisarnajar.muhasabah.domain

import com.kaisarnajar.muhasabah.data.Transaction
import java.math.BigDecimal
import java.math.RoundingMode

val INCOME_CATEGORIES = listOf("Salary", "Freelance", "Business", "Gift", "Tax Refund", "ITR", "General", "Other")
val EXPENSE_CATEGORIES = listOf(
    "Rent", "Home Transfer", "Donation", "Education", "Electronics & Repair", "Travel", "Family & Gifts", "Shopping",
    "Food & Dining", "Bills & Utilities", "Home Appliances", "Health & Fitness", "General", "Other",
)

data class MoneySummary(val income: BigDecimal, val expense: BigDecimal) {
    val net: BigDecimal get() = income - expense
}

fun List<Transaction>.summary() = MoneySummary(
    income = filter { it.isIncome }.sumOf { it.amount },
    expense = filterNot { it.isIncome }.sumOf { it.amount },
)

/** One category's part of the whole, largest first. [share] is between 0 and 1. */
data class CategoryShare(val category: String, val amount: BigDecimal, val share: Float)

fun List<Transaction>.breakdown(income: Boolean = false): List<CategoryShare> {
    val chosen = filter { it.isIncome == income }
    val total = chosen.sumOf { it.amount }
    if (total.signum() == 0) return emptyList()
    return chosen.groupBy { it.category }
        .map { (category, items) ->
            val amount = items.sumOf { it.amount }
            CategoryShare(category, amount, amount.divide(total, 4, RoundingMode.HALF_UP).toFloat())
        }
        .sortedByDescending { it.amount }
}

/** The website's export, byte for byte: with a mark at the start so spreadsheets read it as UTF-8. */
fun List<Transaction>.toCsv(): String {
    fun quoted(text: String) = "\"${text.replace("\"", "\"\"")}\""
    val rows = map {
        listOf(it.date, quoted(it.description), quoted(it.category), it.type, it.amount.setScale(2, RoundingMode.HALF_UP).toPlainString())
            .joinToString(",")
    }
    return "\uFEFF" + (listOf("Date,Description,Category,Type,Amount") + rows).joinToString("\n")
}
