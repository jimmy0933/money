package com.moneytracker.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.WindowManager
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.moneytracker.app.data.db.AppDatabase
import com.moneytracker.app.data.db.DatabaseInitializer
import com.moneytracker.app.data.entity.AppSettingsEntity
import com.moneytracker.app.data.entity.TransactionEntity
import com.moneytracker.app.data.model.LoanType
import com.moneytracker.app.data.model.TransactionType
import com.moneytracker.app.data.repository.AppRepository
import com.moneytracker.app.ui.components.toNoonMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/**
 * 以真實 Activity 走過每個畫面與主要操作。
 * 加上 -Dshots.dir=<資料夾>（需傳給測試 JVM）會另外輸出 PNG，方便檢查版面。
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UiScreenshotTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private val db by lazy { AppDatabase.getDatabase(ApplicationProvider.getApplicationContext<Context>()) }
    private val repo by lazy { AppRepository(db) }

    @Test
    @Config(qualifiers = "w411dp-h891dp-night-xhdpi")
    fun darkLargeFont() = tour("dark", 1.3f)

    @Test
    @Config(qualifiers = "w411dp-h891dp-notnight-xhdpi")
    fun light() = tour("light", 1f)

    /** 最壞情況：窄螢幕加特大字。 */
    @Test
    @Config(qualifiers = "w340dp-h720dp-night-xhdpi")
    fun narrowHugeFont() = tour("narrow", 1.6f)

    @Test
    @Config(qualifiers = "w411dp-h891dp-night-xhdpi")
    fun emptyApp() {
        launch(1.3f) {
            waitText("現金")
            shot("empty-home")
            tab("借貸"); shot("empty-loans")
            tab("統計"); shot("empty-stats")
        }
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-night-xhdpi")
    fun linkedAccountAndDatePicker() {
        runBlocking(Dispatchers.IO) {
            db.settingsAndBackupDao().setSettingValue(AppSettingsEntity("google_account_email", "demo@example.com"))
            db.settingsAndBackupDao().setSettingValue(AppSettingsEntity("restore_pending_demo@example.com", "true"))
        }
        launch(1.3f) {
            click("記一筆"); click("選日期"); shot("extra-date")
            click("取消"); back()
            tab("設定"); waitText("要還原雲端備份嗎？"); shot("extra-linked")
            // 「立即備份」頁會讀 AndroidKeyStore，Robolectric 不支援，這裡不開
            click("還原雲端備份"); shot("extra-restore")
        }
    }

    private fun tour(prefix: String, fontScale: Float) {
        seed()
        launch(fontScale) {
            waitText("總資產")
            rule.waitUntil(5000) { rule.onAllNodesWithText("現金").fetchSemanticsNodes().isNotEmpty() }
            shot("$prefix-1-home")
            click("記一筆"); shot("$prefix-2-add")
            back()
            tab("記帳"); shot("$prefix-3-list")
            click("午餐"); shot("$prefix-4-detail")
            back()
            tab("借貸"); shot("$prefix-5-loans")
            click("王小明"); shot("$prefix-6-loan")
            click("記錄收到還款"); shot("$prefix-7-repay")
            back(); back()

            // 新增借貸途中新增對象，存檔後要真的寫入資料庫
            click("新增借貸")
            input("金額", "12000")
            click("新增對象"); shot("$prefix-8-contact")
            rule.onAllNodes(hasSetTextAction()).get(textFieldCount() - 3).performTextInput("張美玲")
            click("儲存")
            waitText("張美玲")
            shot("$prefix-9-addloan")
            click("儲存")
            rule.waitUntil(5000) { runBlocking { repo.getAllLoansWithDetailsFlow().first() }.any { it.contact?.name == "張美玲" } }
            val saved = runBlocking { repo.getAllLoansWithDetailsFlow().first() }.first { it.contact?.name == "張美玲" }
            assertEquals(12000L, saved.loan.amount)
            assertEquals(LoanType.LEND, saved.loan.type)

            click("對象"); shot("$prefix-10-contacts")
            click("王小明"); shot("$prefix-11-contactdetail")
            back()
            tab("統計"); shot("$prefix-12-stats")
            tab("設定"); shot("$prefix-13-settings")
            rule.onAllNodesWithText("＋ 新增")[0].performClick(); shot("$prefix-14-addaccount")
            input("目前餘額", "123456789012"); shot("$prefix-15-bigamount")
            back()
            tab("記帳"); click("午餐"); click("刪除這筆交易"); shot("$prefix-16-confirm")
            click("刪除")
            rule.waitUntil(5000) { rule.onAllNodesWithText("交易明細").fetchSemanticsNodes().isEmpty() }
        }
    }

    private fun launch(fontScale: Float, block: () -> Unit) {
        RuntimeEnvironment.setFontScale(fontScale)
        ActivityScenario.launch(MainActivity::class.java).use { scenario = it; block() }
    }

    private lateinit var scenario: ActivityScenario<MainActivity>

    private fun waitText(text: String) = rule.waitUntil(5000) { rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    /** 後加入的在上層，所以點最後一個符合的節點。 */
    private fun click(text: String) {
        waitText(text)
        val node = rule.onAllNodesWithText(text).onLast()
        runCatching { node.performScrollTo() }
        node.performClick()
        rule.waitForIdle()
    }

    private fun tab(title: String) {
        rule.onAllNodesWithText(title).onLast().performClick()
        rule.waitForIdle()
    }

    private fun input(description: String, value: String) = rule.onNodeWithContentDescription(description).performTextInput(value)

    private fun textFieldCount() = rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size

    private fun back() {
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    /** AppDatabase 是 singleton，測試之間要自行清空。 */
    @Before
    fun resetData() = runBlocking(Dispatchers.IO) {
        db.clearAllTables()
        DatabaseInitializer.resetInitializationStateForTest()
        DatabaseInitializer.ensureInitialized(db)
    }

    private fun seed() = runBlocking {
        val accounts = repo.getAllAccountsFlow().first()
        val categories = repo.getAllCategoriesFlow().first()
        val (cash, bank) = accounts
        val today = LocalDate.now()
        suspend fun add(type: TransactionType, amount: Long, category: String?, note: String, date: LocalDate, target: Long? = null, from: Long = bank.id) =
            repo.insertTransaction(TransactionEntity(type = type, amount = amount, dateMillis = date.toNoonMillis(), sourceAccountId = from,
                targetAccountId = target, categoryId = categories.find { it.name == category }?.id, note = note))
        for (i in 0L..5L) {
            val month = today.minusMonths(i).withDayOfMonth(1)
            add(TransactionType.INCOME, 52000, "薪資", "", month)
            add(TransactionType.EXPENSE, 15000 + i * 1300, "生活", "房租", month)
            add(TransactionType.EXPENSE, 4200 - i * 300, "餐飲", "", month)
        }
        add(TransactionType.EXPENSE, 1280, "購物", "全聯採買日用品與下週早餐食材", today.minusDays(1))
        add(TransactionType.EXPENSE, 45, "交通", "", today.minusDays(1), from = cash.id)
        add(TransactionType.TRANSFER, 3000, null, "", today, target = cash.id)
        add(TransactionType.EXPENSE, 135, "餐飲", "午餐", today, from = cash.id)
        val loan = repo.createLoanTransaction("王小明", LoanType.LEND, 30000, today.minusDays(40).toNoonMillis(), today.minusDays(5).toNoonMillis(), bank.id, "機車維修")
        repo.addRepayment(loan, 12000, today.minusDays(10).toNoonMillis(), bank.id, "")
        repo.createLoanTransaction("陳大文", LoanType.LEND, 5000, today.minusDays(3).toNoonMillis(), today.plusDays(12).toNoonMillis(), cash.id, "")
        repo.createLoanTransaction("媽媽", LoanType.BORROW, 100000, today.minusDays(60).toNoonMillis(), null, bank.id, "")
        Unit
    }

    @Suppress("UNCHECKED_CAST")
    private fun shot(name: String) {
        rule.waitForIdle()
        val dir = System.getProperty("shots.dir") ?: return
        val cls = Class.forName("android.view.WindowManagerGlobal")
        val inst = cls.getMethod("getInstance").invoke(null)
        val roots = cls.getDeclaredField("mViews").apply { isAccessible = true }.get(inst) as List<View>
        val base = roots.first()
        val bmp = Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        roots.forEach { v ->
            val lp = v.layoutParams as WindowManager.LayoutParams
            if (lp.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND != 0) canvas.drawColor((0x99000000).toInt())
            val loc = IntArray(2).also(v::getLocationOnScreen)
            canvas.save(); canvas.translate(loc[0].toFloat(), loc[1].toFloat()); v.draw(canvas); canvas.restore()
        }
        File(dir).mkdirs()
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
