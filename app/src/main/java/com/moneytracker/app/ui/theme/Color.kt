package com.moneytracker.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val Amber = Color(0xFFF4C152)
val Ink = Color(0xFF1B1C1E)

/** Material 色票之外的語意色：收入、支出、品牌強調色。 */
@Immutable
data class MoneyColors(
    val income: Color,
    val expense: Color,
    val accent: Color,
    val onAccent: Color,
    /** 圖表長條；在卡片底色上對比足夠的琥珀色 */
    val bar: Color,
    /** 比卡片再亮/暗一階的底，用於輸入框、圖示底、未選取的選項 */
    val raised: Color
)

val LightMoneyColors = MoneyColors(
    income = Color(0xFF1B7A50),
    expense = Color(0xFFBF3B2B),
    accent = Amber,
    onAccent = Ink,
    bar = Color(0xFFB97D00),
    raised = Color(0xFFEFEDE8)
)

val DarkMoneyColors = MoneyColors(
    income = Color(0xFF6CCF9C),
    expense = Color(0xFFFF9482),
    accent = Amber,
    onAccent = Ink,
    bar = Color(0xFFD9A32F),
    raised = Color(0xFF2A2D32)
)

val LocalMoneyColors = staticCompositionLocalOf { LightMoneyColors }
