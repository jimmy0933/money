package com.moneytracker.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector
import com.moneytracker.app.data.entity.TransactionEntity
import com.moneytracker.app.data.model.AccountType
import com.moneytracker.app.data.model.TransactionType

/** 預設分類依名稱對應圖示；使用者自訂的分類用通用圖示。 */
fun categoryIcon(name: String?): ImageVector = when (name) {
    "餐飲" -> Icons.Default.Restaurant
    "交通" -> Icons.Default.DirectionsBus
    "購物" -> Icons.Default.ShoppingBag
    "娛樂" -> Icons.Default.SportsEsports
    "生活" -> Icons.Default.Weekend
    "醫療" -> Icons.Default.LocalHospital
    "家庭" -> Icons.Default.FamilyRestroom
    "薪資" -> Icons.Default.Work
    "獎金" -> Icons.Default.CardGiftcard
    "投資" -> Icons.AutoMirrored.Filled.TrendingUp
    "其他", "其他收入" -> Icons.Default.MoreHoriz
    else -> Icons.AutoMirrored.Filled.ReceiptLong
}

fun transactionIcon(tx: TransactionEntity, categoryName: String?): ImageVector = when {
    tx.loanId != null || tx.repaymentId != null -> Icons.Default.Handshake
    tx.type == TransactionType.TRANSFER -> Icons.Default.SwapHoriz
    else -> categoryIcon(categoryName)
}

fun accountIcon(type: AccountType): ImageVector = when (type) {
    AccountType.CASH -> Icons.Default.Payments
    AccountType.BANK -> Icons.Default.AccountBalance
    AccountType.E_PAYMENT -> Icons.Default.PhoneAndroid
    AccountType.CREDIT_CARD -> Icons.Default.CreditCard
}
