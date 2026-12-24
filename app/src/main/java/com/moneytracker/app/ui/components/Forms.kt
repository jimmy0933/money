package com.moneytracker.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneytracker.app.ui.theme.money
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** 全螢幕表單：標題列、可捲動內容、固定在底部的儲存鈕。鍵盤彈出時儲存鈕會跟著上移，不會被蓋住。 */
@Composable
fun FormPage(
    title: String,
    saveText: String,
    onClose: () -> Unit,
    onSave: () -> Unit,
    isSaving: Boolean = false,
    canSave: Boolean = true,
    error: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val focus = LocalFocusManager.current
    FullScreen(onBack = { if (!isSaving) onClose() }) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose, enabled = !isSaving) { Icon(Icons.Default.Close, contentDescription = "關閉") }
                Spacer(Modifier.width(4.dp))
                Text(title, style = MaterialTheme.typography.titleLarge)
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding).padding(top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                content = content
            )
            Column(Modifier.padding(horizontal = ScreenPadding).padding(top = 8.dp, bottom = 16.dp)) {
                if (error != null) {
                    Text(error, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 10.dp))
                }
                PrimaryButton(
                    if (isSaving) "儲存中…" else saveText,
                    onClick = { focus.clearFocus(); onSave() },
                    enabled = canSave && !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** 表單的一個欄位區塊：上方標籤、下方內容，全部靠左對齊。 */
@Composable
fun FormSection(label: String, content: @Composable () -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

/** 每三位加逗號，僅影響顯示。 */
internal object ThousandsTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        fun commas(count: Int) = if (count <= 0) 0 else (count - 1) / 3
        val formatted = digits.reversed().chunked(3).joinToString(",").reversed()
        return TransformedText(AnnotatedString(formatted), object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = offset + commas(digits.length) - commas(digits.length - offset)
            override fun transformedToOriginal(offset: Int) = offset - formatted.take(offset).count { it == ',' }
        })
    }
}

/** 金額是表單主角：大字、自動聚焦並開啟數字鍵盤。 */
@Composable
fun AmountInput(value: String, onValueChange: (String) -> Unit, label: String = "金額", autoFocus: Boolean = true, helper: (@Composable () -> Unit)? = null) {
    val requester = remember { FocusRequester() }
    if (autoFocus) LaunchedEffect(Unit) { requester.requestFocus() }
    val size = when {
        value.length <= 7 -> 40.sp
        value.length <= 9 -> 32.sp
        else -> 25.sp
    }
    val style = MaterialTheme.typography.displaySmall.copy(fontSize = size, color = MaterialTheme.colorScheme.onSurface)
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.large).padding(horizontal = 18.dp, vertical = 14.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("$", style = style, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(6.dp))
            BasicTextField(
                value = value,
                onValueChange = { v -> if (v.length <= 12 && v.all { it in '0'..'9' }) onValueChange(v.trimStart('0')) },
                textStyle = style,
                singleLine = true,
                visualTransformation = ThousandsTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                cursorBrush = SolidColor(MaterialTheme.money.accent),
                modifier = Modifier.weight(1f).focusRequester(requester).semantics { contentDescription = label },
                decorationBox = { inner ->
                    if (value.isEmpty()) Text("0", style = style, color = MaterialTheme.colorScheme.outline)
                    inner()
                }
            )
        }
        helper?.invoke()
    }
}

@Composable
fun InputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    leadingIcon: ImageVector? = null,
    onClear: (() -> Unit)? = null
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyLarge) },
        textStyle = MaterialTheme.typography.bodyLarge,
        singleLine = true,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null) } },
        trailingIcon = if (onClear != null && value.isNotEmpty()) {
            { IconButton(onClick = onClear) { Icon(Icons.Default.Close, contentDescription = "清除") } }
        } else null,
        modifier = modifier.fillMaxWidth(),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.money.raised,
            unfocusedContainerColor = MaterialTheme.money.raised,
            disabledContainerColor = MaterialTheme.money.raised,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    )
}

@Composable
fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit, icon: ImageVector? = null) {
    val content = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.money.raised)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(label, style = MaterialTheme.typography.bodyMedium, color = content)
    }
}

/** 直接攤開所有選項，一次點擊就能選，不必再開下拉選單。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChoiceChips(
    items: List<T>,
    label: (T) -> String,
    isSelected: (T) -> Boolean,
    onSelect: (T) -> Unit,
    icon: ((T) -> ImageVector)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { ChoiceChip(label(it), isSelected(it), { onSelect(it) }, icon?.invoke(it)) }
        trailing?.invoke()
    }
}

/** 日期選擇：常用選項直接點，其他日期開日曆。[allowNone] 時可選「不設定」。 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DateChips(
    date: LocalDate?,
    onChange: (LocalDate?) -> Unit,
    presets: List<Pair<String, LocalDate>>,
    allowNone: Boolean = false
) {
    var showPicker by remember { mutableStateOf(false) }
    val isPreset = presets.any { it.second == date }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (allowNone) ChoiceChip("不設定", date == null, { onChange(null) })
        presets.forEach { (label, value) -> ChoiceChip(label, value == date, { onChange(value) }) }
        val custom = date != null && !isPreset
        ChoiceChip(if (custom) formatDate(date!!.toNoonMillis()) else "選日期", custom, { showPicker = true })
    }
    if (showPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (date ?: LocalDate.now()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    // DatePicker 以 UTC 表示日期，只取年月日
                    state.selectedDateMillis?.let { onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    showPicker = false
                }) { Text("確定") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("取消") } }
        ) { DatePicker(state, title = null, headline = null, showModeToggle = false, modifier = Modifier.padding(top = 12.dp)) }
    }
}
