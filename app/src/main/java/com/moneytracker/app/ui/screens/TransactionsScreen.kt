package com.moneytracker.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.moneytracker.app.data.entity.TransactionEntity
import com.moneytracker.app.data.model.TransactionType
import com.moneytracker.app.ui.components.AmountInput
import com.moneytracker.app.ui.components.BackHeader
import com.moneytracker.app.ui.components.ChoiceChips
import com.moneytracker.app.ui.components.ColumnGap
import com.moneytracker.app.ui.components.ConfirmDialog
import com.moneytracker.app.ui.components.DateChips
import com.moneytracker.app.ui.components.EmptyState
import com.moneytracker.app.ui.components.FactRow
import com.moneytracker.app.ui.components.FormPage
import com.moneytracker.app.ui.components.FormSection
import com.moneytracker.app.ui.components.FullScreen
import com.moneytracker.app.ui.components.Group
import com.moneytracker.app.ui.components.HeroAmount
import com.moneytracker.app.ui.components.IconTile
import com.moneytracker.app.ui.components.InputField
import com.moneytracker.app.ui.components.ListRow
import com.moneytracker.app.ui.components.ListSpacing
import com.moneytracker.app.ui.components.RowDivider
import com.moneytracker.app.ui.components.ScreenHeader
import com.moneytracker.app.ui.components.ScreenPadding
import com.moneytracker.app.ui.components.SecondaryButton
import com.moneytracker.app.ui.components.Segmented
import com.moneytracker.app.ui.components.accountIcon
import com.moneytracker.app.ui.components.categoryIcon
import com.moneytracker.app.ui.components.formatDateTime
import com.moneytracker.app.ui.components.formatMoney
import com.moneytracker.app.ui.components.relativeDay
import com.moneytracker.app.ui.components.toLocalDate
import com.moneytracker.app.ui.components.toNoonMillis
import com.moneytracker.app.ui.components.transactionIcon
import com.moneytracker.app.ui.theme.money
import com.moneytracker.app.ui.viewmodel.MainViewModel
import java.time.LocalDate

private fun signedAmount(tx: TransactionEntity) = when (tx.type) {
    TransactionType.INCOME -> "+" + formatMoney(tx.amount)
    TransactionType.EXPENSE -> "-" + formatMoney(tx.amount)
    TransactionType.TRANSFER -> formatMoney(tx.amount)
}

/** 交易列。支出最常見，用一般文字色；只有收入上色，畫面才不會一片紅。 */
@Composable
fun TransactionListRow(tx: TransactionEntity, categoryName: String?, detail: String, onClick: () -> Unit) {
    val title = tx.note.ifBlank { categoryName ?: tx.type.label }
    ListRow(
        title = title,
        subtitle = listOfNotNull(categoryName?.takeIf { it != title }, detail).joinToString(" · "),
        leading = { IconTile(transactionIcon(tx, categoryName)) },
        value = signedAmount(tx),
        valueColor = if (tx.type == TransactionType.INCOME) MaterialTheme.money.income else MaterialTheme.colorScheme.onSurface,
        onClick = onClick
    )
}

@Composable
fun TransactionsScreen(viewModel: MainViewModel) {
    val transactions by viewModel.transactions.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val accounts by viewModel.accounts.collectAsState()

    var query by remember { mutableStateOf("") }
    var type by remember { mutableStateOf<TransactionType?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var opened by remember { mutableStateOf<TransactionEntity?>(null) }

    val categoryNames = remember(categories) { categories.associate { it.id to it.name } }
    val accountNames = remember(accounts) { accounts.associate { it.id to it.name } }
    val days = remember(transactions, query, type, categoryNames) {
        transactions.filter { tx ->
            (type == null || tx.type == type) &&
                (query.isBlank() || tx.note.contains(query.trim(), true) || categoryNames[tx.categoryId]?.contains(query.trim(), true) == true)
        }.groupBy { it.dateMillis.toLocalDate() }.toList()
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("記帳", "記一筆") { showAdd = true }
        Column(Modifier.padding(horizontal = ScreenPadding), verticalArrangement = ListSpacing) {
            Segmented(
                listOf(null to "全部", TransactionType.EXPENSE to "支出", TransactionType.INCOME to "收入", TransactionType.TRANSFER to "轉帳"),
                type, { type = it }
            )
            InputField(query, { query = it }, "搜尋備註或分類", leadingIcon = Icons.Default.Search, onClear = { query = "" })
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 8.dp, bottom = 24.dp)
        ) {
            if (days.isEmpty()) {
                item {
                    if (transactions.isEmpty()) EmptyState(Icons.AutoMirrored.Filled.ReceiptLong, "還沒有交易", "點右上角「記一筆」開始")
                    else EmptyState(Icons.Default.Search, "找不到符合的交易")
                }
            }
            items(days, key = { it.first.toString() }) { (date, list) ->
                Column {
                    // 當日合計只算一般收支，借貸與轉帳不列入
                    val real = list.filter { it.loanId == null && it.repaymentId == null }
                    val net = real.sumOf {
                        when (it.type) {
                            TransactionType.INCOME -> it.amount
                            TransactionType.EXPENSE -> -it.amount
                            TransactionType.TRANSFER -> 0L
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)) {
                        Text(relativeDay(date), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).alignByBaseline())
                        if (net != 0L) {
                            Text(
                                (if (net > 0) "+" else "") + formatMoney(net),
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.alignByBaseline()
                            )
                        }
                    }
                    Group(Modifier.fillMaxWidth()) {
                        list.forEachIndexed { index, tx ->
                            val source = accountNames[tx.sourceAccountId] ?: "已刪除帳戶"
                            val account = tx.targetAccountId?.let { "$source → ${accountNames[it] ?: "已刪除帳戶"}" } ?: source
                            TransactionListRow(tx, categoryNames[tx.categoryId], account) { opened = tx }
                            if (index < list.lastIndex) RowDivider()
                        }
                    }
                }
            }
        }
    }

    if (showAdd) AddTransactionPage(viewModel) { showAdd = false }
    opened?.let { TransactionDetailPage(it, viewModel) { opened = null } }
}

@Composable
fun TransactionDetailPage(tx: TransactionEntity, viewModel: MainViewModel, onClose: () -> Unit) {
    val categories by viewModel.categories.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    var confirmDelete by remember { mutableStateOf(false) }
    val categoryName = categories.find { it.id == tx.categoryId }?.name
    val isLoanFlow = tx.loanId != null || tx.repaymentId != null
    fun accountName(id: Long) = accounts.find { it.id == id }?.name ?: "已刪除帳戶"

    FullScreen(onClose) {
        Column(Modifier.fillMaxSize()) {
            BackHeader("交易明細", onClose)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding)) {
                ColumnGap(8)
                Text(tx.type.label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HeroAmount(tx.amount, color = if (tx.type == TransactionType.INCOME) MaterialTheme.money.income else MaterialTheme.colorScheme.onSurface)
                ColumnGap(20)
                Group(Modifier.fillMaxWidth()) {
                    if (categoryName != null) { FactRow("分類", categoryName); RowDivider(16) }
                    if (tx.targetAccountId != null) {
                        FactRow("轉出", accountName(tx.sourceAccountId)); RowDivider(16)
                        FactRow("轉入", accountName(tx.targetAccountId)); RowDivider(16)
                    } else {
                        FactRow("帳戶", accountName(tx.sourceAccountId)); RowDivider(16)
                    }
                    FactRow("時間", formatDateTime(tx.dateMillis))
                    if (tx.note.isNotBlank()) { RowDivider(16); FactRow("備註", tx.note) }
                }
                if (isLoanFlow) {
                    ColumnGap(14)
                    Text("這筆由借貸產生，請到「借貸」頁修改或刪除。", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (!isLoanFlow) {
                SecondaryButton(
                    "刪除這筆交易", { confirmDelete = true },
                    Modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 16.dp),
                    contentColor = MaterialTheme.colorScheme.error
                )
            }
        }
        if (confirmDelete) {
            ConfirmDialog(
                "刪除交易", "刪除後帳戶餘額會一併還原，無法復原。", "刪除",
                onConfirm = { viewModel.deleteTransaction(tx.id); onClose() },
                onDismiss = { confirmDelete = false }
            )
        }
    }
}

@Composable
fun AddTransactionPage(viewModel: MainViewModel, onClose: () -> Unit) {
    val categories by viewModel.categories.collectAsState()
    val accounts by viewModel.accounts.collectAsState()

    var type by remember { mutableStateOf(TransactionType.EXPENSE) }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val today = remember { LocalDate.now() }
    var date by remember { mutableStateOf(today) }
    var categoryId by remember { mutableStateOf<Long?>(null) }
    var sourceId by remember { mutableStateOf<Long?>(null) }
    var targetId by remember { mutableStateOf<Long?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    val typeCategories = categories.filter { it.type == type }
    val category = typeCategories.find { it.id == categoryId } ?: typeCategories.firstOrNull()
    val source = accounts.find { it.id == sourceId } ?: accounts.firstOrNull()
    val targets = accounts.filter { it.id != source?.id }
    val target = targets.find { it.id == targetId } ?: targets.firstOrNull()
    val isTransfer = type == TransactionType.TRANSFER

    fun save() {
        val value = amount.toLongOrNull() ?: 0L
        error = when {
            value <= 0 -> "請輸入金額"
            source == null -> "請先到設定新增帳戶"
            isTransfer && target == null -> "轉帳需要至少兩個帳戶"
            else -> null
        }
        if (error != null || source == null) return
        saving = true
        viewModel.addTransaction(
            type = type,
            amount = value,
            dateMillis = if (date == LocalDate.now()) System.currentTimeMillis() else date.toNoonMillis(),
            sourceAccountId = source.id,
            targetAccountId = if (isTransfer) target?.id else null,
            categoryId = if (isTransfer) null else category?.id,
            note = note.trim(),
            onSuccess = onClose,
            onError = { saving = false; error = it }
        )
    }

    FormPage("記一筆", "儲存", onClose, ::save, saving, error = error) {
        Segmented(TransactionType.entries.map { it to it.label }, type, { type = it })
        AmountInput(amount, { amount = it; error = null })
        if (!isTransfer) {
            FormSection("分類") {
                ChoiceChips(typeCategories, { it.name }, { it.id == category?.id }, { categoryId = it.id }, icon = { categoryIcon(it.name) })
            }
        }
        FormSection(if (isTransfer) "從哪個帳戶轉出" else "帳戶") {
            ChoiceChips(accounts, { it.name }, { it.id == source?.id }, { sourceId = it.id }, icon = { accountIcon(it.type) })
        }
        if (isTransfer) {
            FormSection("轉入哪個帳戶") {
                ChoiceChips(targets, { it.name }, { it.id == target?.id }, { targetId = it.id }, icon = { accountIcon(it.type) })
            }
        }
        FormSection("日期") {
            DateChips(date, { if (it != null) date = it }, listOf("今天" to today, "昨天" to today.minusDays(1)))
        }
        FormSection("備註") { InputField(note, { note = it }, "選填") }
    }
}
