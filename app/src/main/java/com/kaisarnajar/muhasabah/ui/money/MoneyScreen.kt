package com.kaisarnajar.muhasabah.ui.money

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaisarnajar.muhasabah.data.Transaction
import com.kaisarnajar.muhasabah.domain.CategoryShare
import com.kaisarnajar.muhasabah.domain.MoneySummary
import com.kaisarnajar.muhasabah.domain.Period
import com.kaisarnajar.muhasabah.domain.breakdown
import com.kaisarnajar.muhasabah.domain.summary
import com.kaisarnajar.muhasabah.domain.toCsv
import com.kaisarnajar.muhasabah.ui.LocalContainer
import com.kaisarnajar.muhasabah.ui.Notices
import com.kaisarnajar.muhasabah.ui.OnVisible
import com.kaisarnajar.muhasabah.ui.asMoney
import com.kaisarnajar.muhasabah.ui.components.Chips
import com.kaisarnajar.muhasabah.ui.components.Filter
import com.kaisarnajar.muhasabah.ui.components.GroupTitle
import com.kaisarnajar.muhasabah.ui.components.ItemRow
import com.kaisarnajar.muhasabah.ui.components.Message
import com.kaisarnajar.muhasabah.ui.components.Page
import com.kaisarnajar.muhasabah.ui.components.Panel
import com.kaisarnajar.muhasabah.ui.components.PeriodChips
import com.kaisarnajar.muhasabah.ui.components.QuietText
import com.kaisarnajar.muhasabah.ui.components.SearchField
import com.kaisarnajar.muhasabah.ui.components.SectionTitle
import com.kaisarnajar.muhasabah.ui.recordsViewModel
import com.kaisarnajar.muhasabah.ui.relative
import com.kaisarnajar.muhasabah.ui.theme.AppTheme
import com.kaisarnajar.muhasabah.ui.theme.isLargeText
import com.kaisarnajar.muhasabah.ui.theme.Radius
import com.kaisarnajar.muhasabah.ui.theme.Space
import com.kaisarnajar.muhasabah.ui.title
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun MoneyScreen(startWithLedger: Boolean) {
    var ledger by rememberSaveable { mutableStateOf(startWithLedger) }
    val chips = @Composable { Chips(listOf(false, true), ledger, { ledger = it }) { if (it) "Ledger" else "Transactions" } }
    if (ledger) LedgerList(chips) else Transactions(chips)
}

/** A day as a heading of a list: "Today", "Yesterday", or its date. */
fun LocalDate.heading(today: LocalDate): String =
    if (this >= today.minusDays(1) && this <= today.plusDays(1)) relative(today) else title() + if (year != today.year) " $year" else ""

@Composable
private fun Transactions(chips: @Composable () -> Unit) {
    val lists = LocalContainer.current.lists
    val model = recordsViewModel(lists.transactions)
    val state by model.state.collectAsStateWithLifecycle()
    val today = lists.today()
    var filter by remember { mutableStateOf(Filter(Period.MONTH)) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    var adding by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Transaction?>(null) }
    val inPeriod = remember(state.value, filter, today) { state.value.orEmpty().filter { it.date in filter.range(today) } }
    val shown = remember(inPeriod, search, category) {
        inPeriod.filter {
            (category == null || it.category == category) &&
                (search.isBlank() || it.description.contains(search.trim(), true) || it.category.contains(search.trim(), true))
        }
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openOutputStream(uri)!!.use { it.write(shown.toCsv().encodeToByteArray()) } }.isSuccess
                }
                model.say(if (saved) "Exported ${shown.size} transactions" else "The file couldn't be written.")
            }
        }
    }
    Notices(model)
    OnVisible { model.refresh() }

    Page(
        "Money", state, model::refresh, add = "Add transaction" to { adding = true },
        actions = {
            IconButton({ searching = !searching; if (!searching) search = "" }) { Icon(Icons.Rounded.Search, "Search") }
            IconButton({
                if (shown.isEmpty()) model.say("There is nothing to export here.") else export.launch("transactions_export_$today.csv")
            }) { Icon(Icons.Rounded.FileDownload, "Export as CSV") }
        },
        top = {
            chips()
            PeriodChips(filter, today, { filter = it }, periods = Period.entries)
            if (searching) SearchField(search, { search = it }, "Search transactions", Modifier.padding(horizontal = Space.margin, vertical = 8.dp))
        },
    ) {
        if (shown.isNotEmpty() || category != null) {
            item("summary") { Summary(shown.summary(), filter.label(today)) }
            val parts = shown.breakdown()
            if (parts.isNotEmpty()) item("breakdown") { Breakdown(parts, category) { category = it } }
        }
        if (shown.isEmpty()) {
            item("empty") {
                if (search.isNotBlank() || category != null) Message(Icons.Rounded.Search, "Nothing found", "Try other words or another period.", action = "Clear") { search = ""; category = null }
                else Message(Icons.Rounded.Payments, "No transactions here", "Add what you spend and earn to see where it goes.", action = "Add transaction") { adding = true }
            }
        }
        shown.groupBy { it.date }.forEach { (day, items) ->
            item("day-$day") { GroupTitle(day.heading(today), trailing = items.summary().net.asMoney()) }
            items(items, { it.id }) { transaction ->
                ItemRow(transaction.description, Modifier.animateItem(), transaction.category, { editing = transaction }) {
                    Text(
                        (if (transaction.isIncome) "+" else "−") + transaction.amount.asMoney(), style = AppTheme.type.amount,
                        color = if (transaction.isIncome) AppTheme.colors.positive else AppTheme.colors.text,
                    )
                }
            }
        }
    }
    if (adding) TransactionEditor(null) { adding = false }
    editing?.let { TransactionEditor(it) { editing = null } }
}

@Composable
private fun Summary(summary: MoneySummary, period: String) {
    Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            QuietText("Left over, ${period.lowercase()}")
            Text(summary.net.asMoney(), style = AppTheme.type.display)
        }
        Row {
            listOf("Income" to summary.income, "Expenses" to summary.expense).forEach { (label, amount) ->
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                    QuietText(label)
                    Text(amount.asMoney(), style = AppTheme.type.amount, color = if (label == "Income") AppTheme.colors.positive else AppTheme.colors.text)
                }
            }
        }
    }
}

private const val SHOWN_CATEGORIES = 5

/** Where the money went: one bar cut into its parts, and the same parts by name. */
@Composable
private fun Breakdown(parts: List<CategoryShare>, selected: String?, onSelect: (String?) -> Unit) {
    val colors = AppTheme.colors
    var all by rememberSaveable { mutableStateOf(false) }
    val grow by animateFloatAsState(1f, if (AppTheme.reducedMotion) snap() else tween(600), label = "grow")
    fun shade(index: Int) = if (index >= SHOWN_CATEGORIES) colors.line else lerp(colors.gold, colors.info, index / (SHOWN_CATEGORIES - 1f))
    Panel(Modifier.padding(top = 24.dp)) {
        Column {
            SectionTitle("Where it went") {
                if (selected != null) TextButton({ onSelect(null) }) { Text("Show all") }
            }
            Canvas(Modifier.fillMaxWidth().padding(vertical = 12.dp).height(14.dp)) {
                var x = 0f
                val gap = 3.dp.toPx()
                parts.forEachIndexed { i, part ->
                    val width = part.share * size.width * grow
                    drawRoundRect(shade(i), Offset(x, 0f), Size((width - gap).coerceAtLeast(1f), size.height), CornerRadius(4.dp.toPx()))
                    x += width
                }
            }
            (if (all) parts else parts.take(SHOWN_CATEGORIES)).forEachIndexed { i, part ->
                Row(
                    Modifier.fillMaxWidth().clip(Radius.control)
                        .clickable(role = Role.Button, onClickLabel = "Show only this") { onSelect(if (selected == part.category) null else part.category) }
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Canvas(Modifier.height(10.dp).padding(end = 0.dp).then(Modifier.padding(horizontal = 5.dp))) { drawCircle(shade(i), 5.dp.toPx()) }
                    val percent = "${(part.share * 100).let { if (it < 1) "<1" else "%.0f".format(it) }}%"
                    val large = isLargeText()
                    Column(Modifier.weight(1f)) {
                        Text(part.category)
                        if (large) QuietText(percent)
                    }
                    if (!large) QuietText(percent)
                    Text(part.amount.asMoney(), style = AppTheme.type.label)
                }
            }
            if (parts.size > SHOWN_CATEGORIES) TextButton({ all = !all }) { Text(if (all) "Show fewer" else "Show all ${parts.size}") }
        }
    }
}
