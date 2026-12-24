package com.moneytracker.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moneytracker.app.data.entity.TransactionEntity
import com.moneytracker.app.ui.components.ColumnGap
import com.moneytracker.app.ui.components.EmptyState
import com.moneytracker.app.ui.components.FitText
import com.moneytracker.app.ui.components.Group
import com.moneytracker.app.ui.components.HeroAmount
import com.moneytracker.app.ui.components.IconTile
import com.moneytracker.app.ui.components.ListSpacing
import com.moneytracker.app.ui.components.RowDivider
import com.moneytracker.app.ui.components.ScreenHeader
import com.moneytracker.app.ui.components.ScreenPadding
import com.moneytracker.app.ui.components.SectionTitle
import com.moneytracker.app.ui.components.Stat
import com.moneytracker.app.ui.components.accountIcon
import com.moneytracker.app.ui.components.formatMoney
import com.moneytracker.app.ui.components.isOverdue
import com.moneytracker.app.ui.components.relativeDay
import com.moneytracker.app.ui.components.toLocalDate
import com.moneytracker.app.ui.theme.money
import com.moneytracker.app.ui.viewmodel.MainViewModel

@Composable
fun HomeScreen(viewModel: MainViewModel, onOpenTransactions: () -> Unit, onOpenLoans: () -> Unit) {
    val income by viewModel.monthlyIncome.collectAsState()
    val expense by viewModel.monthlyExpense.collectAsState()
    val total by viewModel.totalAccountBalance.collectAsState()
    val accounts by viewModel.accountsWithBalance.collectAsState()
    val lend by viewModel.outstandingLendTotal.collectAsState()
    val borrow by viewModel.outstandingBorrowTotal.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val loans by viewModel.loansWithDetails.collectAsState()
    val categories by viewModel.categories.collectAsState()

    var showAdd by remember { mutableStateOf(false) }
    var opened by remember { mutableStateOf<TransactionEntity?>(null) }
    val overdue = loans.count { it.isOverdue() }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("首頁", "記一筆") { showAdd = true }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = ListSpacing) {
            item {
                val ink = MaterialTheme.money.onAccent
                Group(Modifier.padding(horizontal = ScreenPadding).fillMaxWidth(), color = MaterialTheme.money.accent) {
                    Column(Modifier.padding(20.dp)) {
                        Text("總資產", style = MaterialTheme.typography.bodyMedium, color = ink.copy(alpha = 0.75f))
                        HeroAmount(total, color = ink)
                        ColumnGap(18)
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Stat("本月收入", formatMoney(income), Modifier.weight(1f), ink, ink.copy(alpha = 0.75f))
                            Stat("本月支出", formatMoney(expense), Modifier.weight(1f), ink, ink.copy(alpha = 0.75f))
                        }
                    }
                }
            }

            item {
                LazyRow(contentPadding = PaddingValues(horizontal = ScreenPadding), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(accounts, key = { it.account.id }) { item ->
                        Group(Modifier.width(148.dp)) {
                            Column(Modifier.padding(14.dp)) {
                                IconTile(accountIcon(item.account.type))
                                ColumnGap(12)
                                Text(
                                    item.account.name, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                                FitText(
                                    formatMoney(item.currentBalance), MaterialTheme.typography.titleMedium,
                                    color = if (item.currentBalance < 0) MaterialTheme.money.expense else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            item {
                Group(Modifier.padding(horizontal = ScreenPadding).fillMaxWidth(), onClick = onOpenLoans) {
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Stat("別人欠我", formatMoney(lend), Modifier.weight(1f))
                        Stat("我欠別人", formatMoney(borrow), Modifier.weight(1f))
                    }
                    if (overdue > 0) {
                        RowDivider(16)
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text(
                                "$overdue 筆借貸已逾期", style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }

            item {
                SectionTitle(
                    "最近交易", Modifier.padding(horizontal = ScreenPadding).padding(top = 4.dp),
                    actionText = if (transactions.isNotEmpty()) "查看全部" else null, onAction = onOpenTransactions
                )
            }
            item {
                Group(Modifier.padding(horizontal = ScreenPadding).fillMaxWidth()) {
                    if (transactions.isEmpty()) {
                        EmptyState(Icons.AutoMirrored.Filled.ReceiptLong, "還沒有交易", "點右上角「記一筆」開始")
                    } else {
                        val recent = transactions.take(6)
                        recent.forEachIndexed { index, tx ->
                            TransactionListRow(
                                tx, categories.find { it.id == tx.categoryId }?.name,
                                detail = relativeDay(tx.dateMillis.toLocalDate())
                            ) { opened = tx }
                            if (index < recent.lastIndex) RowDivider()
                        }
                    }
                }
            }
        }
    }

    if (showAdd) AddTransactionPage(viewModel) { showAdd = false }
    opened?.let { TransactionDetailPage(it, viewModel) { opened = null } }
}
