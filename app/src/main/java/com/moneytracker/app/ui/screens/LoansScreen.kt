package com.moneytracker.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.moneytracker.app.data.entity.ContactEntity
import com.moneytracker.app.data.model.LoanType
import com.moneytracker.app.data.repository.ContactSummary
import com.moneytracker.app.data.repository.LoanWithDetails
import com.moneytracker.app.ui.components.AmountInput
import com.moneytracker.app.ui.components.Avatar
import com.moneytracker.app.ui.components.BackHeader
import com.moneytracker.app.ui.components.ChoiceChip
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
import com.moneytracker.app.ui.components.PrimaryButton
import com.moneytracker.app.ui.components.ProgressBar
import com.moneytracker.app.ui.components.RowDivider
import com.moneytracker.app.ui.components.ScreenHeader
import com.moneytracker.app.ui.components.ScreenPadding
import com.moneytracker.app.ui.components.SectionTitle
import com.moneytracker.app.ui.components.Segmented
import com.moneytracker.app.ui.components.Stat
import com.moneytracker.app.ui.components.accountIcon
import com.moneytracker.app.ui.components.daysUntilDue
import com.moneytracker.app.ui.components.formatDate
import com.moneytracker.app.ui.components.formatMoney
import com.moneytracker.app.ui.components.isOverdue
import com.moneytracker.app.ui.components.toNoonMillis
import com.moneytracker.app.ui.viewmodel.MainViewModel
import java.time.LocalDate

private enum class LoanTab(val label: String) { LEND("借出"), BORROW("借入"), CONTACTS("對象") }

@Composable
fun LoansScreen(viewModel: MainViewModel) {
    val loans by viewModel.loansWithDetails.collectAsState()
    val contacts by viewModel.contactSummaries.collectAsState()

    var tab by remember { mutableStateOf(LoanTab.LEND) }
    var openedLoanId by remember { mutableStateOf<Long?>(null) }
    var openedContactId by remember { mutableStateOf<Long?>(null) }
    var showAddLoan by remember { mutableStateOf(false) }
    var showAddContact by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        if (tab == LoanTab.CONTACTS) ScreenHeader("借貸", "新增對象") { showAddContact = true }
        else ScreenHeader("借貸", "新增借貸") { showAddLoan = true }

        Segmented(LoanTab.entries.map { it to it.label }, tab, { tab = it }, Modifier.padding(horizontal = ScreenPadding))

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 20.dp, bottom = 24.dp)
        ) {
            if (tab == LoanTab.CONTACTS) {
                if (contacts.isEmpty()) {
                    item { EmptyState(Icons.Default.PersonAdd, "還沒有對象", "點右上角「新增對象」") }
                } else {
                    item {
                        Group(Modifier.fillMaxWidth()) {
                            contacts.forEachIndexed { index, contact ->
                                ContactRow(contact) { openedContactId = contact.contact.id }
                                if (index < contacts.lastIndex) RowDivider()
                            }
                        }
                    }
                }
            } else {
                val isLend = tab == LoanTab.LEND
                val mine = loans.filter { it.loan.type == if (isLend) LoanType.LEND else LoanType.BORROW }
                item {
                    Column(Modifier.padding(start = 4.dp, bottom = 16.dp)) {
                        Text(if (isLend) "別人還欠我" else "我還欠別人", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HeroAmount(mine.sumOf { it.remainingAmount })
                    }
                }
                loanSections(mine) { openedLoanId = it }
                if (mine.isEmpty()) {
                    item { Group(Modifier.fillMaxWidth()) { EmptyState(Icons.Default.Handshake, if (isLend) "沒有借出紀錄" else "沒有借入紀錄", "點右上角「新增借貸」") } }
                }
            }
        }
    }

    if (showAddLoan) AddLoanPage(viewModel, if (tab == LoanTab.BORROW) LoanType.BORROW else LoanType.LEND, null) { showAddLoan = false }
    if (showAddContact) ContactFormPage(null, viewModel, { showAddContact = false })

    // 先畫對象再畫借貸，從對象頁點進借貸明細時，返回會回到對象頁
    openedContactId?.let { id ->
        val contact = contacts.find { it.contact.id == id }
        if (contact != null) ContactDetailPage(contact, viewModel, { openedContactId = null }) { openedLoanId = it }
        else LaunchedEffect(id) { openedContactId = null }
    }
    openedLoanId?.let { id ->
        val loan = loans.find { it.loan.id == id }
        if (loan != null) LoanDetailPage(loan, viewModel) { openedLoanId = null }
        else LaunchedEffect(id) { openedLoanId = null }
    }
}

/** 未結清依到期日排序（最急的在前），已結清另外放。 */
private fun LazyListScope.loanSections(loans: List<LoanWithDetails>, showType: Boolean = false, onOpen: (Long) -> Unit) {
    val (settled, open) = loans.partition { it.remainingAmount == 0L }
    @Composable
    fun Section(list: List<LoanWithDetails>) = Group(Modifier.fillMaxWidth()) {
        list.forEachIndexed { index, loan ->
            LoanRow(loan, showType) { onOpen(loan.loan.id) }
            if (index < list.lastIndex) RowDivider()
        }
    }
    if (open.isNotEmpty()) item { Section(open.sortedBy { it.loan.dueDateMillis ?: Long.MAX_VALUE }) }
    if (settled.isNotEmpty()) {
        item { SectionTitle("已結清", Modifier.padding(start = 4.dp, top = 16.dp, bottom = 4.dp)) }
        item { Section(settled.sortedByDescending { it.loan.dateMillis }) }
    }
}

private fun dueText(loan: LoanWithDetails): String {
    if (loan.remainingAmount == 0L) return formatDate(loan.loan.dateMillis)
    val days = loan.daysUntilDue() ?: return "未設還款日"
    return when {
        days < 0 -> "逾期 ${-days} 天"
        days == 0L -> "今天到期"
        days <= 30 -> "$days 天後到期"
        else -> "${formatDate(loan.loan.dueDateMillis!!)} 到期"
    }
}

@Composable
private fun LoanRow(loan: LoanWithDetails, showType: Boolean, onClick: () -> Unit) {
    val settled = loan.remainingAmount == 0L
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        ListRow(
            title = if (showType) loan.loan.type.label else loan.contact?.name ?: "已停用對象",
            subtitle = dueText(loan),
            subtitleColor = if (loan.isOverdue()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            leading = {
                when {
                    !showType -> Avatar(loan.contact?.name ?: "?")
                    loan.loan.type == LoanType.LEND -> IconTile(Icons.AutoMirrored.Filled.CallMade)
                    else -> IconTile(Icons.AutoMirrored.Filled.CallReceived)
                }
            },
            value = formatMoney(if (settled) loan.loan.amount else loan.remainingAmount),
            valueColor = if (settled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            valueCaption = if (!settled && loan.repaidAmount > 0) "共 ${formatMoney(loan.loan.amount)}" else null
        )
        if (!settled && loan.repaidAmount > 0) {
            ProgressBar(
                loan.repaidAmount.toFloat() / loan.loan.amount,
                Modifier.padding(start = 70.dp, end = 16.dp, bottom = 14.dp), height = 4
            )
        }
    }
}

@Composable
private fun ContactRow(summary: ContactSummary, onClick: () -> Unit) {
    val net = summary.outstandingLend - summary.outstandingBorrow
    ListRow(
        title = summary.contact.name,
        subtitle = listOf(summary.contact.phone, summary.contact.note).filter { it.isNotBlank() }.joinToString(" · "),
        leading = { Avatar(summary.contact.name) },
        value = if (net == 0L) "已結清" else formatMoney(kotlin.math.abs(net)),
        valueColor = if (net == 0L) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        valueCaption = when {
            net > 0 -> "欠我"
            net < 0 -> "我欠"
            else -> null
        },
        onClick = onClick
    )
}

@Composable
private fun LoanDetailPage(loan: LoanWithDetails, viewModel: MainViewModel, onBack: () -> Unit) {
    var showRepay by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var repaymentToDelete by remember { mutableStateOf<Long?>(null) }
    val accounts by viewModel.accounts.collectAsState()
    val name = loan.contact?.name ?: "已停用對象"
    val isLend = loan.loan.type == LoanType.LEND

    FullScreen(onBack) {
        Column(Modifier.fillMaxSize()) {
            BackHeader(name, onBack) {
                IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, contentDescription = "刪除借貸") }
            }
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 8.dp, bottom = 16.dp)) {
                item {
                    Column(Modifier.padding(horizontal = 4.dp)) {
                        val label = if (loan.remainingAmount == 0L) "已結清" else if (isLend) "還欠我" else "我還欠"
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HeroAmount(if (loan.remainingAmount == 0L) loan.loan.amount else loan.remainingAmount)
                        ColumnGap(12)
                        ProgressBar(loan.repaidAmount.toFloat() / loan.loan.amount.coerceAtLeast(1), height = 8)
                        ColumnGap(8)
                        Row {
                            Text("已還 ${formatMoney(loan.repaidAmount)}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            if (loan.remainingAmount > 0 && loan.loan.dueDateMillis != null) {
                                Text(
                                    dueText(loan), style = MaterialTheme.typography.bodyMedium,
                                    color = if (loan.isOverdue()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                item {
                    Group(Modifier.fillMaxWidth().padding(top = 20.dp)) {
                        FactRow(if (isLend) "借出金額" else "借入金額", formatMoney(loan.loan.amount)); RowDivider(16)
                        FactRow("借貸日期", formatDate(loan.loan.dateMillis)); RowDivider(16)
                        FactRow("預計還款", loan.loan.dueDateMillis?.let(::formatDate) ?: "未設定"); RowDivider(16)
                        FactRow("帳戶", loan.account?.name ?: "已刪除帳戶")
                        if (loan.loan.note.isNotBlank()) { RowDivider(16); FactRow("備註", loan.loan.note) }
                    }
                }
                item { SectionTitle("還款紀錄", Modifier.padding(start = 4.dp, top = 16.dp, bottom = 4.dp)) }
                item {
                    Group(Modifier.fillMaxWidth()) {
                        if (loan.repayments.isEmpty()) {
                            Text(
                                "還沒有還款", style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp)
                            )
                        }
                        val sorted = loan.repayments.sortedByDescending { it.dateMillis }
                        sorted.forEachIndexed { index, repayment ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val account = accounts.find { it.id == repayment.accountId }?.name
                                ListRow(
                                    title = formatMoney(repayment.amount),
                                    subtitle = listOfNotNull(formatDate(repayment.dateMillis), account, repayment.note.ifBlank { null }).joinToString(" · "),
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { repaymentToDelete = repayment.id }, modifier = Modifier.padding(end = 4.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "刪除還款", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (index < sorted.lastIndex) RowDivider(16)
                        }
                    }
                }
            }
            if (loan.remainingAmount > 0) {
                PrimaryButton(
                    if (isLend) "記錄收到還款" else "記錄還款", { showRepay = true },
                    Modifier.fillMaxWidth().padding(horizontal = ScreenPadding).padding(top = 8.dp, bottom = 16.dp)
                )
            }
        }

        if (showRepay) RepaymentPage(loan, viewModel) { showRepay = false }
        if (confirmDelete) {
            ConfirmDialog(
                "刪除借貸", "這筆借貸、所有還款紀錄與對應的帳戶金流都會刪除，無法復原。", "刪除",
                onConfirm = { viewModel.deleteLoan(loan.loan.id); onBack() }, onDismiss = { confirmDelete = false }
            )
        }
        repaymentToDelete?.let { id ->
            ConfirmDialog(
                "刪除還款", "帳戶餘額會一併還原，無法復原。", "刪除",
                onConfirm = { viewModel.deleteLoanRepayment(id) }, onDismiss = { repaymentToDelete = null }
            )
        }
    }
}

@Composable
private fun ContactDetailPage(summary: ContactSummary, viewModel: MainViewModel, onBack: () -> Unit, onOpenLoan: (Long) -> Unit) {
    val loans by viewModel.loansWithDetails.collectAsState()
    val mine = loans.filter { it.loan.contactId == summary.contact.id }
    var showEdit by remember { mutableStateOf(false) }
    var showAddLoan by remember { mutableStateOf(false) }
    var confirmDisable by remember { mutableStateOf(false) }

    FullScreen(onBack) {
        Column(Modifier.fillMaxSize()) {
            BackHeader(summary.contact.name, onBack) {
                IconButton(onClick = { showEdit = true }) { Icon(Icons.Default.Edit, contentDescription = "編輯對象") }
                IconButton(onClick = { confirmDisable = true }) { Icon(Icons.Default.Delete, contentDescription = "停用對象") }
            }
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 8.dp, bottom = 16.dp)) {
                item {
                    Group(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Stat("欠我", formatMoney(summary.outstandingLend), Modifier.weight(1f))
                            Stat("我欠", formatMoney(summary.outstandingBorrow), Modifier.weight(1f))
                        }
                        if (summary.contact.phone.isNotBlank()) { RowDivider(16); FactRow("電話", summary.contact.phone) }
                        if (summary.contact.note.isNotBlank()) { RowDivider(16); FactRow("備註", summary.contact.note) }
                    }
                }
                item { SectionTitle("借貸紀錄", Modifier.padding(start = 4.dp, top = 16.dp, bottom = 4.dp)) }
                if (mine.isEmpty()) item { Group(Modifier.fillMaxWidth()) { EmptyState(Icons.Default.Handshake, "還沒有借貸紀錄") } }
                loanSections(mine, showType = true, onOpen = onOpenLoan)
            }
            PrimaryButton(
                "新增借貸", { showAddLoan = true },
                Modifier.fillMaxWidth().padding(horizontal = ScreenPadding).padding(top = 8.dp, bottom = 16.dp)
            )
        }
        if (showEdit) ContactFormPage(summary.contact, viewModel, { showEdit = false })
        if (showAddLoan) AddLoanPage(viewModel, LoanType.LEND, summary.contact.id) { showAddLoan = false }
        if (confirmDisable) {
            ConfirmDialog(
                "停用對象", "過去的借貸紀錄會保留，但不能再對「${summary.contact.name}」新增借貸。", "停用",
                onConfirm = { viewModel.deleteContact(summary.contact.id); onBack() }, onDismiss = { confirmDisable = false }
            )
        }
    }
}

@Composable
private fun AddLoanPage(viewModel: MainViewModel, initialType: LoanType, initialContactId: Long?, onClose: () -> Unit) {
    val contacts by viewModel.contactSummaries.collectAsState()
    val accounts by viewModel.accounts.collectAsState()

    var type by remember { mutableStateOf(initialType) }
    var contactId by remember { mutableStateOf(initialContactId) }
    var amount by remember { mutableStateOf("") }
    var accountId by remember { mutableStateOf<Long?>(null) }
    val today = remember { LocalDate.now() }
    var date by remember { mutableStateOf(today) }
    var due by remember { mutableStateOf<LocalDate?>(null) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var showAddContact by remember { mutableStateOf(false) }
    val account = accounts.find { it.id == accountId } ?: accounts.firstOrNull()

    fun save() {
        val value = amount.toLongOrNull() ?: 0L
        val dueDate = due
        error = when {
            value <= 0 -> "請輸入金額"
            contactId == null -> "請選擇對象"
            account == null -> "請先到設定新增帳戶"
            dueDate != null && dueDate < date -> "還款日不能早於借貸日期"
            else -> null
        }
        if (error != null || account == null) return
        saving = true
        viewModel.addLoan(
            contactName = contacts.find { it.contact.id == contactId }?.contact?.name ?: "",
            type = type, amount = value,
            dateMillis = date.toNoonMillis(), dueDateMillis = dueDate?.toNoonMillis(),
            accountId = account.id, note = note.trim(), contactId = contactId,
            onSuccess = onClose,
            onError = { saving = false; error = it }
        )
    }

    FormPage("新增借貸", "儲存", onClose, ::save, saving, error = error) {
        Segmented(LoanType.entries.map { it to it.label }, type, { type = it })
        AmountInput(amount, { amount = it; error = null })
        FormSection(if (type == LoanType.LEND) "借給誰" else "向誰借") {
            ChoiceChips(contacts, { it.contact.name }, { it.contact.id == contactId }, { contactId = it.contact.id; error = null }) {
                ChoiceChip("新增對象", false, { showAddContact = true }, Icons.Default.Add)
            }
        }
        FormSection(if (type == LoanType.LEND) "從哪個帳戶借出" else "存入哪個帳戶") {
            ChoiceChips(accounts, { it.name }, { it.id == account?.id }, { accountId = it.id }, icon = { accountIcon(it.type) })
        }
        FormSection("借貸日期") {
            DateChips(date, { if (it != null) date = it; error = null }, listOf("今天" to today, "昨天" to today.minusDays(1)))
        }
        FormSection("預計還款日") {
            DateChips(due, { due = it; error = null }, listOf("一週後" to date.plusWeeks(1), "一個月後" to date.plusMonths(1)), allowNone = true)
        }
        FormSection("備註") { InputField(note, { note = it }, "選填") }
        if (showAddContact) ContactFormPage(null, viewModel, { showAddContact = false }) { contactId = it; error = null }
    }
}

@Composable
private fun RepaymentPage(loan: LoanWithDetails, viewModel: MainViewModel, onClose: () -> Unit) {
    val accounts by viewModel.accounts.collectAsState()
    var amount by remember { mutableStateOf("") }
    var accountId by remember { mutableStateOf(loan.loan.accountId) }
    val today = remember { LocalDate.now() }
    var date by remember { mutableStateOf(today) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val account = accounts.find { it.id == accountId } ?: accounts.firstOrNull()

    fun save() {
        val value = amount.toLongOrNull() ?: 0L
        error = when {
            value <= 0 -> "請輸入金額"
            value > loan.remainingAmount -> "最多只能還 ${formatMoney(loan.remainingAmount)}"
            account == null -> "請先到設定新增帳戶"
            else -> null
        }
        if (error != null || account == null) return
        saving = true
        viewModel.addLoanRepayment(
            loanId = loan.loan.id, amount = value, dateMillis = date.toNoonMillis(),
            accountId = account.id, note = note.trim(),
            onSuccess = onClose,
            onError = { saving = false; error = it }
        )
    }

    val isLend = loan.loan.type == LoanType.LEND
    FormPage(if (isLend) "收到還款" else "還款", "儲存", onClose, ::save, saving, error = error) {
        AmountInput(amount, { amount = it; error = null }, label = "剩餘 ${formatMoney(loan.remainingAmount)}") {
            ChoiceChip("全部還清", amount == loan.remainingAmount.toString(), { amount = loan.remainingAmount.toString(); error = null })
        }
        FormSection(if (isLend) "存入哪個帳戶" else "從哪個帳戶付") {
            ChoiceChips(accounts, { it.name }, { it.id == account?.id }, { accountId = it.id }, icon = { accountIcon(it.type) })
        }
        FormSection("還款日期") {
            DateChips(date, { if (it != null) date = it }, listOf("今天" to today, "昨天" to today.minusDays(1)))
        }
        FormSection("備註") { InputField(note, { note = it }, "選填") }
    }
}

@Composable
private fun ContactFormPage(contact: ContactEntity?, viewModel: MainViewModel, onClose: () -> Unit, onSaved: (Long) -> Unit = {}) {
    var name by remember { mutableStateOf(contact?.name ?: "") }
    var phone by remember { mutableStateOf(contact?.phone ?: "") }
    var note by remember { mutableStateOf(contact?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    fun save() {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            error = "請輸入姓名"
            return
        }
        saving = true
        val onError: (String) -> Unit = { saving = false; error = it }
        if (contact == null) {
            viewModel.addContact(cleanName, phone.trim(), note.trim(), onSuccess = { onSaved(it); onClose() }, onError = onError)
        } else {
            viewModel.updateContact(
                contact.copy(name = cleanName, phone = phone.trim(), note = note.trim()),
                onSuccess = { onSaved(contact.id); onClose() }, onError = onError
            )
        }
    }

    FormPage(if (contact == null) "新增對象" else "編輯對象", "儲存", onClose, ::save, saving, error = error) {
        FormSection("姓名") { InputField(name, { name = it; error = null }, "例如：小明") }
        FormSection("電話") { InputField(phone, { phone = it }, "選填", keyboardType = KeyboardType.Phone) }
        FormSection("備註") { InputField(note, { note = it }, "選填") }
    }
}
