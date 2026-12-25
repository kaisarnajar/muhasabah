package com.kaisarnajar.muhasabah.ui.money

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.kaisarnajar.muhasabah.data.Transaction
import com.kaisarnajar.muhasabah.data.repo.body
import com.kaisarnajar.muhasabah.domain.EXPENSE_CATEGORIES
import com.kaisarnajar.muhasabah.domain.INCOME_CATEGORIES
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.components.Field
import com.kaisarnajar.muhasabah.ui.components.TwoWay
import com.kaisarnajar.muhasabah.ui.forms.AmountField
import com.kaisarnajar.muhasabah.ui.forms.ChoiceField
import com.kaisarnajar.muhasabah.ui.forms.Confirm
import com.kaisarnajar.muhasabah.ui.forms.DateField
import com.kaisarnajar.muhasabah.ui.forms.Editor
import com.kaisarnajar.muhasabah.ui.forms.Sentences
import com.kaisarnajar.muhasabah.ui.forms.parseAmount
import com.kaisarnajar.muhasabah.ui.forms.rememberSaver

const val AMOUNT_HELP = "Enter an amount above 0, with at most 2 decimals."

@Composable
fun TransactionEditor(existing: Transaction?, onClose: () -> Unit) {
    val lists = LocalContainer.current.lists
    val saver = rememberSaver()
    var income by rememberSaveable { mutableStateOf(existing?.isIncome ?: false) }
    var amount by rememberSaveable { mutableStateOf(existing?.amount?.toPlainString().orEmpty()) }
    var description by rememberSaveable { mutableStateOf(existing?.description.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(existing?.category ?: "General") }
    var date by rememberSaveable { mutableStateOf(existing?.date ?: lists.today()) }
    var deleting by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    if (existing == null) LaunchedEffect(Unit) { focus.requestFocus() }
    val changed = existing?.let {
        it.isIncome != income || it.amount.toPlainString() != amount || it.description != description || it.category != category || it.date != date
    } ?: (amount.isNotBlank() || description.isNotBlank())
    Editor(
        if (existing == null) "New transaction" else "Edit transaction", saver, changed,
        onSave = {
            val value = parseAmount(amount)
            val problems = listOfNotNull(
                ("amount" to AMOUNT_HELP).takeIf { value == null },
                ("description" to "Say what it was for.").takeIf { description.isBlank() },
            )
            if (problems.isNotEmpty()) saver.reject(*problems.toTypedArray())
            else saver.save(onClose) {
                val body = body(
                    "amount" to value!!.toPlainString(), "description" to description, "category" to category,
                    "type" to if (income) "INCOME" else "EXPENSE", "date" to date,
                )
                if (existing == null) lists.transactions.create(body) else lists.transactions.replace(existing.id, body)
            }
        },
        onClose = onClose,
        actions = { if (existing != null) IconButton({ deleting = true }) { Icon(Icons.Rounded.Delete, "Delete") } },
    ) {
        TwoWay("Expense", "Income", income) {
            income = it
            if (category !in (if (it) INCOME_CATEGORIES else EXPENSE_CATEGORIES)) category = "General"
        }
        AmountField(amount, { amount = it }, saver.problem("amount"), Modifier.focusRequester(focus))
        Field(description, { description = it }, "What for", error = saver.problem("description"), keyboard = Sentences)
        // An older category that is no longer offered stays selectable.
        val options = if (income) INCOME_CATEGORIES else EXPENSE_CATEGORIES
        ChoiceField(category, if (category in options) options else options + category, { category = it }, "Category")
        DateField(date, { date = it }, "Date", error = saver.problem("date"))
    }
    if (deleting && existing != null) {
        Confirm("Delete this transaction?", "“${existing.description}” will be deleted.", "Delete", { deleting = false }) {
            saver.save(onClose) { lists.transactions.delete(existing.id) }
        }
    }
}
