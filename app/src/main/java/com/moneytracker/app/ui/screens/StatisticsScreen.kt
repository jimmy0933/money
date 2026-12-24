package com.moneytracker.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moneytracker.app.data.model.TransactionType
import com.moneytracker.app.ui.components.ColumnGap
import com.moneytracker.app.ui.components.EmptyState
import com.moneytracker.app.ui.components.FitText
import com.moneytracker.app.ui.components.Group
import com.moneytracker.app.ui.components.HeroAmount
import com.moneytracker.app.ui.components.IconTile
import com.moneytracker.app.ui.components.ProgressBar
import com.moneytracker.app.ui.components.ScreenHeader
import com.moneytracker.app.ui.components.ScreenPadding
import com.moneytracker.app.ui.components.SectionTitle
import com.moneytracker.app.ui.components.Segmented
import com.moneytracker.app.ui.components.categoryIcon
import com.moneytracker.app.ui.components.formatMoney
import com.moneytracker.app.ui.components.toLocalDate
import com.moneytracker.app.ui.theme.money
import com.moneytracker.app.ui.viewmodel.MainViewModel
import java.time.YearMonth
import kotlin.math.roundToInt

@Composable
fun StatisticsScreen(viewModel: MainViewModel) {
    val transactions by viewModel.transactions.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val thisMonth = remember { YearMonth.now() }
    var month by remember { mutableStateOf(thisMonth) }
    var type by remember { mutableStateOf(TransactionType.EXPENSE) }

    // 借貸本金與還款不是真實收支，不列入統計
    val real = remember(transactions) { transactions.filter { it.loanId == null && it.repaymentId == null } }
    val totals = remember(real, type) {
        real.filter { it.type == type }.groupBy { YearMonth.from(it.dateMillis.toLocalDate()) }.mapValues { (_, l) -> l.sumOf { it.amount } }
    }
    val inMonth = real.filter { YearMonth.from(it.dateMillis.toLocalDate()) == month }
    val total = totals[month] ?: 0L
    val net = inMonth.sumOf {
        when (it.type) {
            TransactionType.INCOME -> it.amount
            TransactionType.EXPENSE -> -it.amount
            TransactionType.TRANSFER -> 0L
        }
    }
    val byCategory = inMonth.filter { it.type == type }.groupBy { it.categoryId }
        .map { (id, list) -> (categories.find { it.id == id }?.name ?: "未分類") to list.sumOf { it.amount } }
        .sortedByDescending { it.second }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("統計")
        Segmented(
            listOf(TransactionType.EXPENSE to "支出", TransactionType.INCOME to "收入"), type, { type = it },
            Modifier.padding(horizontal = ScreenPadding)
        )
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 16.dp, bottom = 24.dp)) {
            item {
                Group(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${month.year}年${month.monthValue}月", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { month = month.minusMonths(1) }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "上個月")
                            }
                            IconButton(onClick = { month = month.plusMonths(1) }, enabled = month < thisMonth) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "下個月")
                            }
                        }
                        HeroAmount(total)
                        Text(
                            (if (month == thisMonth) "本月" else "當月") + "結餘 ${formatMoney(net)}",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ColumnGap(20)
                        MonthBars(month, thisMonth, totals, type.label) { month = it }
                    }
                }
            }
            item { SectionTitle("${type.label}分類", Modifier.padding(start = 4.dp, top = 16.dp, bottom = 4.dp)) }
            item {
                Group(Modifier.fillMaxWidth()) {
                    if (byCategory.isEmpty()) {
                        EmptyState(Icons.Default.BarChart, "這個月沒有${type.label}")
                    } else {
                        Column(Modifier.padding(vertical = 6.dp)) {
                            byCategory.forEach { (name, sum) -> CategoryBar(name, sum, sum.toFloat() / total, sum.toFloat() / byCategory.first().second) }
                        }
                    }
                }
            }
        }
    }
}

/** 最近六個月；點長條切換月份，選取的月份用強調色。 */
@Composable
private fun MonthBars(selected: YearMonth, thisMonth: YearMonth, totals: Map<YearMonth, Long>, typeLabel: String, onSelect: (YearMonth) -> Unit) {
    // 選到更早的月份時，視窗跟著往前移
    val end = if (selected > thisMonth.minusMonths(6)) thisMonth else selected
    val months = (5 downTo 0).map { end.minusMonths(it.toLong()) }
    val max = months.maxOf { totals[it] ?: 0L }.coerceAtLeast(1)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        months.forEach { m ->
            val value = totals[m] ?: 0L
            val isSelected = m == selected
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                    .selectable(isSelected) { onSelect(m) }
                    .semantics { contentDescription = "${m.year}年${m.monthValue}月$typeLabel ${formatMoney(value)}" }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.height(96.dp), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier.width(22.dp)
                            .fillMaxHeight((value.toFloat() / max).coerceAtLeast(0.02f))
                            .background(
                                if (isSelected) MaterialTheme.money.bar else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                            )
                    )
                }
                ColumnGap(6)
                FitText(
                    "${m.monthValue}月", MaterialTheme.typography.labelMedium,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CategoryBar(name: String, sum: Long, share: Float, ofMax: Float) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(categoryIcon(name))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row {
                Text(name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).alignByBaseline(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(formatMoney(sum), style = MaterialTheme.typography.titleSmall, maxLines = 1, modifier = Modifier.alignByBaseline())
                Text(
                    if (share < 0.01f) "<1%" else "${(share * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.widthIn(min = 48.dp).alignByBaseline()
                )
            }
            ColumnGap(7)
            ProgressBar(ofMax)
        }
    }
}
