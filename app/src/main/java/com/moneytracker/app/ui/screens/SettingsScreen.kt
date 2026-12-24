@file:Suppress("DEPRECATION")
package com.moneytracker.app.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.api.services.drive.DriveScopes
import com.moneytracker.app.data.backup.SecureStorageManager
import com.moneytracker.app.data.model.AccountType
import com.moneytracker.app.data.model.TransactionType
import com.moneytracker.app.ui.components.AmountInput
import com.moneytracker.app.ui.components.BackHeader
import com.moneytracker.app.ui.components.ChoiceChips
import com.moneytracker.app.ui.components.ColumnGap
import com.moneytracker.app.ui.components.EmptyState
import com.moneytracker.app.ui.components.FactRow
import com.moneytracker.app.ui.components.FormPage
import com.moneytracker.app.ui.components.FormSection
import com.moneytracker.app.ui.components.FullScreen
import com.moneytracker.app.ui.components.Group
import com.moneytracker.app.ui.components.IconTile
import com.moneytracker.app.ui.components.InputField
import com.moneytracker.app.ui.components.ListRow
import com.moneytracker.app.ui.components.PrimaryButton
import com.moneytracker.app.ui.components.RowDivider
import com.moneytracker.app.ui.components.ScreenHeader
import com.moneytracker.app.ui.components.ScreenPadding
import com.moneytracker.app.ui.components.SecondaryButton
import com.moneytracker.app.ui.components.SectionTitle
import com.moneytracker.app.ui.components.Segmented
import com.moneytracker.app.ui.components.accountIcon
import com.moneytracker.app.ui.components.categoryIcon
import com.moneytracker.app.ui.components.formatDateTime
import com.moneytracker.app.ui.components.formatMoney
import com.moneytracker.app.ui.theme.money
import com.moneytracker.app.ui.viewmodel.MainViewModel
import com.moneytracker.app.ui.viewmodel.MainViewModel.AccountSaveUiState
import com.moneytracker.app.ui.viewmodel.MainViewModel.BackupUiState
import com.moneytracker.app.ui.viewmodel.MainViewModel.CloudBackupListState
import com.moneytracker.app.ui.viewmodel.MainViewModel.GoogleAuthState
import com.moneytracker.app.ui.viewmodel.MainViewModel.RestoreUiState

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val googleAccountEmail by viewModel.googleAccountEmail.collectAsState()
    val googleAuthState by viewModel.googleAuthState.collectAsState()
    val authError by viewModel.googleAuthErrorMessage.collectAsState()
    val driveAuthIntent by viewModel.driveAuthIntent.collectAsState()
    val isRestorePending by viewModel.isRestorePending.collectAsState()
    val accounts by viewModel.accountsWithBalance.collectAsState()

    var showAddAccount by remember { mutableStateOf(false) }
    var showCategories by remember { mutableStateOf(false) }
    var showBackup by remember { mutableStateOf(false) }
    var showRestore by remember { mutableStateOf(false) }
    var pendingAuthEmail by remember { mutableStateOf<String?>(null) }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val email = account?.email
            val hasDrivePermission = GoogleSignIn.hasPermissions(
                account,
                Scope(DriveScopes.DRIVE_APPDATA),
                Scope(DriveScopes.DRIVE_FILE)
            )

            if (!email.isNullOrBlank() && hasDrivePermission) {
                viewModel.onGoogleSignInSuccess(email)
            } else if (!email.isNullOrBlank()) {
                pendingAuthEmail = email
                viewModel.onGoogleSignInNeedsAuth(email, "尚未授予 Google Drive 存取權限，請確認授權後重試")
            } else {
                viewModel.onGoogleSignInFailure(null, "未取得 Google 帳號 Email")
            }
        } catch (e: ApiException) {
            viewModel.onGoogleSignInFailure(e.statusCode, e.message)
        } catch (e: Exception) {
            viewModel.onGoogleSignInFailure(null, e.message)
        }
    }

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val email = pendingAuthEmail ?: googleAccountEmail
            if (email != null) {
                viewModel.onGoogleSignInSuccess(email)
            } else {
                viewModel.onGoogleSignInFailure(null, "授權後無法取得 Email")
            }
        } else {
            val email = pendingAuthEmail ?: googleAccountEmail
            if (email != null) {
                viewModel.onGoogleSignInNeedsAuth(email, "未授權 Google Drive 存取權限，請重新授權")
            } else {
                viewModel.onGoogleSignInFailure(null, "未授權 Google Drive 存取權限")
            }
        }
    }

    LaunchedEffect(driveAuthIntent) {
        driveAuthIntent?.let { intent ->
            driveAuthLauncher.launch(intent)
        }
    }

    fun launchGoogleSignIn() {
        if (googleAuthState == GoogleAuthState.LOGGING_IN) return
        viewModel.startGoogleSignIn()

        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(DriveScopes.DRIVE_APPDATA), Scope(DriveScopes.DRIVE_FILE))
            .build()
        val client = GoogleSignIn.getClient(context, gso)
        googleSignInLauncher.launch(client.signInIntent)
    }

    fun signIn() {
        val intent = driveAuthIntent
        when {
            googleAuthState == GoogleAuthState.NEEDS_AUTH && intent != null -> driveAuthLauncher.launch(intent)
            // 先登出，下次登入才會重新詢問並補足 Drive 權限
            googleAuthState == GoogleAuthState.NEEDS_AUTH ->
                GoogleSignIn.getClient(context, GoogleSignInOptions.DEFAULT_SIGN_IN).signOut().addOnCompleteListener { launchGoogleSignIn() }
            else -> launchGoogleSignIn()
        }
    }

    fun openRestore() {
        viewModel.resetRestoreUiState()
        viewModel.fetchCloudBackups()
        showRestore = true
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("設定")
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, bottom = 24.dp)) {
            if (isRestorePending && !googleAccountEmail.isNullOrBlank()) {
                item {
                    Group(Modifier.fillMaxWidth().padding(bottom = 12.dp), color = MaterialTheme.colorScheme.errorContainer) {
                        Column(Modifier.padding(16.dp)) {
                            Text("要還原雲端備份嗎？", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                            ColumnGap(4)
                            Text(
                                "這支手機第一次連結此帳號。選擇之前會暫停自動備份，避免蓋掉雲端的舊資料。",
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            ColumnGap(14)
                            PrimaryButton("還原雲端備份", ::openRestore, Modifier.fillMaxWidth())
                            ColumnGap(8)
                            SecondaryButton("用手機目前的資料", viewModel::dismissRestorePendingAndStartFresh, Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            item {
                BackupCard(
                    viewModel, googleAccountEmail, googleAuthState, authError,
                    onSignIn = ::signIn,
                    onSignOut = {
                        GoogleSignIn.getClient(context, GoogleSignInOptions.DEFAULT_SIGN_IN).signOut()
                        viewModel.signOutGoogleAccount()
                    },
                    onBackup = { showBackup = true },
                    onRestore = ::openRestore
                )
            }

            item {
                SectionTitle("帳戶", Modifier.padding(start = 4.dp, top = 16.dp, bottom = 4.dp), actionText = "＋ 新增") {
                    viewModel.resetAccountSaveState()
                    showAddAccount = true
                }
            }
            item {
                Group(Modifier.fillMaxWidth()) {
                    accounts.forEachIndexed { index, item ->
                        ListRow(
                            title = item.account.name,
                            subtitle = item.account.type.label.takeIf { it != item.account.name },
                            leading = { IconTile(accountIcon(item.account.type)) },
                            value = formatMoney(item.currentBalance),
                            valueColor = if (item.currentBalance < 0) MaterialTheme.money.expense else MaterialTheme.colorScheme.onSurface
                        )
                        if (index < accounts.lastIndex) RowDivider()
                    }
                }
            }

            item {
                SectionTitle("收支分類", Modifier.padding(start = 4.dp, top = 16.dp, bottom = 4.dp), actionText = "＋ 新增") { showCategories = true }
            }
            item { CategoryGroup(viewModel) }
        }
    }

    if (showAddAccount) AddAccountPage(viewModel) { showAddAccount = false }
    if (showCategories) AddCategoryPage(viewModel) { showCategories = false }
    if (showBackup) BackupPage(viewModel) { showBackup = false }
    if (showRestore) RestorePage(viewModel) { showRestore = false }
}

@Composable
private fun BackupCard(
    viewModel: MainViewModel,
    email: String?,
    authState: GoogleAuthState,
    authError: String?,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit
) {
    val lastBackupTime by viewModel.lastBackupTime.collectAsState()
    val backupState by viewModel.backupUiState.collectAsState()
    val busy by viewModel.isOperationInProgress.collectAsState()
    val linked = !email.isNullOrBlank()
    val needsAuth = authState == GoogleAuthState.NEEDS_AUTH

    Group(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(if (linked && !needsAuth) Icons.Default.CloudDone else Icons.Default.CloudOff)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Google Drive 備份", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (linked) email!! else "尚未連結，資料只存在這支手機",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            ColumnGap(14)

            val message = if (needsAuth) authError ?: "授權已過期，請重新授權" else authError
            if (!message.isNullOrBlank()) {
                Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                ColumnGap(14)
            }

            when {
                authState == GoogleAuthState.LOGGING_IN -> PrimaryButton("登入中…", {}, Modifier.fillMaxWidth(), enabled = false)
                !linked -> PrimaryButton("登入 Google", onSignIn, Modifier.fillMaxWidth())
                else -> {
                    when (val state = backupState) {
                        is BackupUiState.BackingUp -> Working("正在備份…")
                        is BackupUiState.Error -> Text("備份失敗：${state.message}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        is BackupUiState.Success -> Text(
                            "備份完成，共 ${state.details.transactionCount} 筆交易、${state.details.loanCount} 筆借貸",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.money.income
                        )
                        else -> Text(
                            lastBackupTime?.let { "上次備份 ${formatDateTime(it)}" } ?: "還沒有備份過",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    ColumnGap(14)
                    if (needsAuth) {
                        PrimaryButton("重新授權", onSignIn, Modifier.fillMaxWidth())
                        ColumnGap(8)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (needsAuth) SecondaryButton("立即備份", onBackup, Modifier.weight(1f), !busy)
                        else PrimaryButton("立即備份", onBackup, Modifier.weight(1f), !busy)
                        SecondaryButton("還原", onRestore, Modifier.weight(1f), !busy)
                    }
                }
            }
        }
        if (linked && authState != GoogleAuthState.LOGGING_IN) {
            RowDivider(16)
            Text(
                "登出或切換帳號", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().clickable(enabled = !busy, role = Role.Button, onClick = onSignOut).padding(16.dp)
            )
        }
    }
}

@Composable
private fun Working(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryGroup(viewModel: MainViewModel) {
    val categories by viewModel.categories.collectAsState()
    Group(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf(TransactionType.EXPENSE, TransactionType.INCOME).forEach { type ->
                Column {
                    Text(type.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ColumnGap(10)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        categories.filter { it.type == type }.forEach {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(categoryIcon(it.name), null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(6.dp))
                                Text(it.name, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddAccountPage(viewModel: MainViewModel, onClose: () -> Unit) {
    val state by viewModel.accountSaveState.collectAsState()
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(AccountType.CASH) }
    var balance by remember { mutableStateOf("") }

    LaunchedEffect(state) {
        if (state is AccountSaveUiState.Success) {
            viewModel.resetAccountSaveState()
            onClose()
        }
    }

    FormPage(
        "新增帳戶", "儲存", onClose,
        onSave = { viewModel.addAccount(name.trim(), type, balance.toLongOrNull() ?: 0L) },
        isSaving = state is AccountSaveUiState.Saving,
        canSave = name.isNotBlank(),
        error = (state as? AccountSaveUiState.Error)?.message
    ) {
        FormSection("帳戶名稱") { InputField(name, { name = it }, "例如：國泰世華") }
        FormSection("類型") { ChoiceChips(AccountType.entries, { it.label }, { it == type }, { type = it }, icon = ::accountIcon) }
        AmountInput(balance, { balance = it }, label = "目前餘額", autoFocus = false)
    }
}

@Composable
private fun AddCategoryPage(viewModel: MainViewModel, onClose: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TransactionType.EXPENSE) }
    FormPage("新增分類", "儲存", onClose, onSave = { viewModel.addCategory(name.trim(), type); onClose() }, canSave = name.isNotBlank()) {
        Segmented(listOf(TransactionType.EXPENSE to "支出", TransactionType.INCOME to "收入"), type, { type = it })
        FormSection("分類名稱") { InputField(name, { name = it }, "例如：寵物") }
    }
}

@Composable
private fun BackupPage(viewModel: MainViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    var password by remember { mutableStateOf("") }
    var applyToAuto by remember { mutableStateOf(false) }
    val autoEncrypted = remember { SecureStorageManager.isAutoBackupEncrypted(context) }

    FormPage(
        "立即備份", "開始備份", onClose,
        onSave = {
            viewModel.performBackup(password.ifBlank { null }, saveAutoBackupPassword = applyToAuto)
            onClose()
        }
    ) {
        FormSection("備份密碼") {
            InputField(password, { password = it }, "選填，不加密就留空", keyboardType = KeyboardType.Password)
            ColumnGap(8)
            Text("設定後，還原時必須輸入同一組密碼。忘記密碼就無法還原。", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Group(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().toggleable(applyToAuto, role = Role.Switch) { applyToAuto = it }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("自動備份也用這個設定", style = MaterialTheme.typography.titleMedium)
                    Text(
                        (if (autoEncrypted) "自動備份目前有加密。" else "自動備份目前沒有加密。") +
                            if (applyToAuto && password.isBlank()) "密碼留空，之後不加密。" else "",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(applyToAuto, onCheckedChange = null)
            }
        }
    }
}

@Composable
private fun RestorePage(viewModel: MainViewModel, onClose: () -> Unit) {
    val listState by viewModel.cloudBackupListState.collectAsState()
    val restoreState by viewModel.restoreUiState.collectAsState()
    val busy by viewModel.isOperationInProgress.collectAsState()
    var password by remember { mutableStateOf("") }
    var selectedId by remember { mutableStateOf<String?>(null) }

    fun close() {
        if (busy) return
        viewModel.resetRestoreUiState()
        onClose()
    }

    FullScreen(::close) {
        Column(Modifier.fillMaxSize()) {
            BackHeader("還原備份", ::close)
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding).padding(top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                val done = restoreState as? RestoreUiState.Success
                if (done != null) {
                    val s = done.summary
                    Text("還原完成", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.money.income)
                    Counts(s.accountCount, s.categoryCount, s.transactionCount, s.contactCount, s.loanCount, s.repaymentCount)
                } else {
                    Text("還原會用備份內容取代手機上所有記帳與借貸資料。", style = MaterialTheme.typography.bodyLarge)
                    FormSection("備份密碼") {
                        InputField(password, { password = it }, "備份時有設定才需要", enabled = !busy, keyboardType = KeyboardType.Password)
                    }
                    FormSection("選擇備份") {
                        Group(Modifier.fillMaxWidth()) {
                            when (val state = listState) {
                                is CloudBackupListState.Loading, is CloudBackupListState.Idle ->
                                    Column(Modifier.padding(16.dp)) { Working("正在讀取雲端備份…") }
                                is CloudBackupListState.Empty -> EmptyState(Icons.Default.CloudUpload, "雲端沒有備份")
                                is CloudBackupListState.Error -> Column(Modifier.padding(16.dp)) {
                                    Text("讀取失敗：${state.message}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                                    ColumnGap(12)
                                    SecondaryButton("重新讀取", { viewModel.fetchCloudBackups() }, Modifier.fillMaxWidth())
                                }
                                is CloudBackupListState.Success -> state.backups.forEachIndexed { index, file ->
                                    val selected = file.fileId == selectedId
                                    Row(
                                        Modifier.fillMaxWidth().selectable(selected, enabled = !busy, role = Role.RadioButton) {
                                            selectedId = file.fileId
                                            viewModel.inspectBackupForRestore(file.fileId, password.ifBlank { null })
                                        }.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(selected, onClick = null)
                                        Spacer(Modifier.width(14.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(formatDateTime(file.createdTimeMillis), style = MaterialTheme.typography.titleMedium)
                                            val summary = listOfNotNull(
                                                "只有預設資料".takeIf { file.isDefaultOnly }, file.summaryText.ifBlank { null }
                                            ).joinToString(" · ")
                                            if (summary.isNotEmpty()) {
                                                Text(
                                                    summary, style = MaterialTheme.typography.bodySmall,
                                                    color = if (file.isDefaultOnly) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    if (index < state.backups.lastIndex) RowDivider(16)
                                }
                            }
                        }
                    }
                    when (val state = restoreState) {
                        is RestoreUiState.Downloading -> Working("正在下載並檢查備份…")
                        is RestoreUiState.Restoring -> Working("正在還原，請不要關閉 App…")
                        is RestoreUiState.Error -> Text(state.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        is RestoreUiState.Preview -> FormSection("備份內容（還沒有還原）") {
                            val p = state.payload
                            Counts(p.accounts.size, p.categories.size, p.transactions.size, p.contacts.size, p.loans.size, p.loanRepayments.size)
                        }
                        else -> {}
                    }
                }
            }

            val buttonModifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding).padding(top = 8.dp, bottom = 16.dp)
            val id = selectedId
            when (restoreState) {
                is RestoreUiState.Success -> PrimaryButton("完成", ::close, buttonModifier)
                is RestoreUiState.Preview -> PrimaryButton(
                    "取代手機資料並還原",
                    { if (id != null) viewModel.confirmAndRestoreCloudBackup(id, password.ifBlank { null }) },
                    buttonModifier, enabled = id != null && !busy
                )
                else -> PrimaryButton(
                    if (restoreState is RestoreUiState.Error) "再檢查一次" else "檢查備份內容",
                    { if (id != null) viewModel.inspectBackupForRestore(id, password.ifBlank { null }) },
                    buttonModifier, enabled = id != null && !busy
                )
            }
        }
    }
}

@Composable
private fun Counts(accounts: Int, categories: Int, transactions: Int, contacts: Int, loans: Int, repayments: Int) {
    val rows = listOf("交易" to transactions, "借貸" to loans, "還款" to repayments, "對象" to contacts, "帳戶" to accounts, "分類" to categories)
    Group(Modifier.fillMaxWidth()) {
        rows.forEachIndexed { index, (label, count) ->
            FactRow(label, "$count 筆")
            if (index < rows.lastIndex) RowDivider(16)
        }
    }
}
