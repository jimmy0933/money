package com.moneytracker.app.ui.components

import com.moneytracker.app.data.repository.LoanWithDetails
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

fun formatNumber(value: Long): String = NumberFormat.getNumberInstance(Locale.US).format(value)

fun formatMoney(value: Long): String = if (value < 0) "-$" + formatNumber(-value) else "$" + formatNumber(value)

fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

/** 日期一律存成當地中午，避免時區或日光節約造成日期跳動。 */
fun LocalDate.toNoonMillis(): Long = atTime(LocalTime.NOON).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

private val fullDate = DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.TAIWAN)
private val dateTime = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm", Locale.TAIWAN)
private val weekday = DateTimeFormatter.ofPattern("EEE", Locale.TAIWAN)

fun formatDate(millis: Long): String = millis.toLocalDate().format(fullDate)
fun formatDateTime(millis: Long): String = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(dateTime)

/** 今天 / 昨天 / 12月20日 週六；不同年份才帶年。 */
fun relativeDay(date: LocalDate, today: LocalDate = LocalDate.now()): String = when {
    date == today -> "今天"
    date == today.minusDays(1) -> "昨天"
    else -> (if (date.year != today.year) "${date.year}年" else "") +
        "${date.monthValue}月${date.dayOfMonth}日 ${date.format(weekday)}"
}

fun LoanWithDetails.daysUntilDue(today: LocalDate = LocalDate.now()): Long? =
    loan.dueDateMillis?.let { ChronoUnit.DAYS.between(today, it.toLocalDate()) }

/** 到期日當天不算逾期。 */
fun LoanWithDetails.isOverdue(): Boolean = remainingAmount > 0 && (daysUntilDue() ?: 0L) < 0
