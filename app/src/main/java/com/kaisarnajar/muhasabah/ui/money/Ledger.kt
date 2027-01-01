package com.kaisarnajar.muhasabah.ui.money

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaisarnajar.muhasabah.data.DebtRecord
import com.kaisarnajar.muhasabah.data.repo.body
import com.kaisarnajar.muhasabah.ui.Loaded
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.Notices
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.asMoney
import com.kaisarnajar.muhasabah.ui.components.Field
import com.kaisarnajar.muhasabah.ui.components.ItemRow
import com.kaisarnajar.muhasabah.ui.components.MenuItem
import com.kaisarnajar.muhasabah.ui.components.Message
import com.kaisarnajar.muhasabah.ui.components.MoreMenu
import com.kaisarnajar.muhasabah.ui.components.Page
import com.kaisarnajar.muhasabah.ui.components.Panel
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.TwoWay
import com.kaisarnajar.muhasabah.ui.forms.AmountField
import com.kaisarnajar.muhasabah.ui.forms.Confirm
import com.kaisarnajar.muhasabah.ui.forms.DateField
import com.kaisarnajar.muhasabah.ui.forms.Editor
import com.kaisarnajar.muhasabah.ui.forms.Sentences
import com.kaisarnajar.muhasabah.ui.forms.parseAmount
import com.kaisarnajar.muhasabah.ui.forms.rememberSaver
import com.kaisarnajar.muhasabah.ui.nav.LocalNavigator
import com.kaisarnajar.muhasabah.ui.nav.PersonRoute
import com.kaisarnajar.muhasabah.ui.recordsViewModel
import com.kaisarnajar.muhasabah.ui.short
import com.kaisarnajar.muhasabah.ui.tasks.TitleEditor
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import java.math.BigDecimal

@Composable
private fun balanceColor(amount: BigDecimal) = when (amount.signum()) {
    1 -> AppTheme.colors.accent
    -1 -> AppTheme.colors.negative
    else -> AppTheme.colors.quietText
}

private fun balanceLabel(amount: BigDecimal) = when (amount.signum()) {
    1 -> "Owes you"
    -1 -> "You owe"
    else -> "Settled"
}

@Composable
fun LedgerList(chips: @Composable () -> Unit) {
    val lists = LocalContainer.current.lists
    val navigator = LocalNavigator.current
    val model = recordsViewModel(lists.people)
    val state by model.state.collectAsStateWithLifecycle()
    var adding by rememberSaveable { mutableStateOf(false) }
    Notices(model)
    OnVisible { model.refresh() }
    Page("Money", state, model::refresh, add = "Add person" to { adding = true }, top = chips) { people ->
        if (people.isEmpty()) {
            item { Message(Icons.Rounded.Handshake, "Nobody here yet", "Add a person to keep track of what you lend and borrow.", action = "Add person") { adding = true } }
        } else {
            item {
                Row(Modifier.padding(bottom = 12.dp), Arrangement.spacedBy(12.dp)) {
                    val owed = people.filter { it.netBalance.signum() > 0 }.sumOf { it.netBalance }
                    val owe = people.filter { it.netBalance.signum() < 0 }.sumOf { it.netBalance }.abs()
                    listOf(Triple("Owed to you", owed, AppTheme.colors.accent), Triple("You owe", owe, AppTheme.colors.negative)).forEach { (label, amount, color) ->
                        Panel(Modifier.weight(1f).semantics(mergeDescendants = true) {}, gold = true) {
                            QuietText(label)
                            Text(amount.asMoney(), color = color, style = AppTheme.type.figure)
                        }
                    }
                }
            }
        }
        items(people, { it.id }) { person ->
            ItemRow(person.name, details = balanceLabel(person.netBalance), onClick = { navigator.open(PersonRoute(person.id)) }) {
                Text(person.netBalance.abs().asMoney(), color = balanceColor(person.netBalance), style = AppTheme.type.amount)
            }
        }
    }
    if (adding) TitleEditor("New person", "Name", { adding = false }, field = "name") { lists.people.create(it) }
}

@Composable
fun PersonScreen(id: Int) {
    val lists = LocalContainer.current.lists
    val navigator = LocalNavigator.current
    val model = recordsViewModel(lists.people)
    val all by model.state.collectAsStateWithLifecycle()
    val today = lists.today()
    val person = all.value?.find { it.id == id }
    var adding by rememberSaveable { mutableStateOf(false) }
    var deletingPerson by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<DebtRecord?>(null) }
    Notices(model)
    OnVisible { model.refresh() }
    Page(
        person?.name ?: "Person", Loaded(all.value, all.savedAt, all.refreshing, all.error), model::refresh, navigator.back, kicker = "Ledger",
        actions = { if (person != null) IconButton({ deletingPerson = true }) { Icon(Icons.Rounded.Delete, "Delete ${person.name}") } },
        add = if (person != null) "Add record" to { adding = true } else null,
    ) {
        if (person == null) {
            item { Message(Icons.Rounded.Handshake, "This person isn't here anymore", "They may have been deleted.", action = "Go back", onAction = navigator.back) }
            return@Page
        }
        item {
            Panel(Modifier.padding(bottom = 12.dp).semantics(mergeDescendants = true) {}, gold = true) {
                QuietText(balanceLabel(person.netBalance))
                Text(person.netBalance.abs().asMoney(), color = balanceColor(person.netBalance), style = AppTheme.type.number)
                QuietText("Paid records still count, as on the website.")
            }
        }
        if (person.records.isEmpty()) item { QuietText("No records yet. Add what was lent or borrowed.") }
        items(person.records, { it.id }) { record ->
            val theyOwe = record.type == "CREDIT"
            val paid = record.status == "PAID"
            ItemRow(
                record.notes ?: if (theyOwe) "They owe you" else "You owe them",
                details = listOfNotNull(
                    if (record.notes == null) null else if (theyOwe) "They owe you" else "You owe them",
                    record.date.short(today), "Paid".takeIf { paid },
                ).joinToString(", "),
                maxLines = 6,
            ) {
                Text(
                    (if (theyOwe) "+" else "−") + record.amount.asMoney(), style = AppTheme.type.amount,
                    color = if (paid) AppTheme.colors.quietText else if (theyOwe) AppTheme.colors.accent else AppTheme.colors.negative,
                )
                MoreMenu(
                    record.amount.asMoney(),
                    MenuItem(if (paid) "Mark as pending" else "Mark as paid") { model.change { lists.setDebtPaid(id, record.id, !paid) } },
                    MenuItem("Delete", true) { deleting = record },
                )
            }
        }
    }
    if (adding) DebtEditor(id) { adding = false }
    deleting?.let { record ->
        Confirm("Delete this record?", "${record.amount.asMoney()} from ${record.date.short(today)} will be deleted.", "Delete", { deleting = null }) {
            model.change { lists.deleteDebt(id, record.id) }
        }
    }
    if (deletingPerson && person != null) {
        val count = person.records.size
        Confirm(
            "Delete ${person.name}?",
            if (count == 0) "There are no records with them." else "All $count of their records are deleted too. This can't be undone.",
            "Delete", { deletingPerson = false },
        ) { model.change { lists.people.delete(id).also { if (it is com.kaisarnajar.muhasabah.data.ApiResult.Ok) navigator.back() } } }
    }
}

@Composable
private fun DebtEditor(personId: Int, onClose: () -> Unit) {
    val lists = LocalContainer.current.lists
    val saver = rememberSaver()
    var iOwe by rememberSaveable { mutableStateOf(false) }
    var amount by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf(lists.today()) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Editor("New record", saver, amount.isNotBlank() || notes.isNotBlank(), {
        val value = parseAmount(amount)
        if (value == null) saver.reject("amount" to AMOUNT_HELP)
        else saver.save(onClose) {
            lists.addDebt(personId, body("amount" to value.toPlainString(), "type" to if (iOwe) "DEBIT" else "CREDIT", "date" to date, "notes" to notes))
        }
    }, onClose) {
        TwoWay("They owe me", "I owe them", iOwe) { iOwe = it }
        AmountField(amount, { amount = it }, saver.problem("amount"), Modifier.focusRequester(focus))
        DateField(date, { date = it }, "Date", error = saver.problem("date"))
        Field(notes, { notes = it }, "Notes (optional)", error = saver.problem("notes"), minLines = 2, keyboard = Sentences)
    }
}
