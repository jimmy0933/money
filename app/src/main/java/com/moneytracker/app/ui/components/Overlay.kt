package com.moneytracker.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

class OverlayEntry(val content: @Composable () -> Unit)

class OverlayHostState {
    val entries = mutableStateListOf<OverlayEntry>()
}

private val LocalOverlayHost = staticCompositionLocalOf<OverlayHostState> { error("OverlayHost 未提供") }

/** 承載全螢幕頁面（表單、明細）。與主畫面同一個 window，鍵盤彈出時版面能正常縮放，並蓋住底部導覽列。 */
@Composable
fun OverlayHost(content: @Composable () -> Unit) {
    val state = remember { OverlayHostState() }
    CompositionLocalProvider(LocalOverlayHost provides state) {
        Box(Modifier.fillMaxSize()) {
            content()
            state.entries.forEach { entry -> key(entry) { entry.content() } }
        }
    }
}

/** 呼叫期間顯示一個全螢幕頁面；可巢狀（例如新增借貸 → 新增對象）。系統返回鍵等同 [onBack]。 */
@Composable
fun FullScreen(onBack: () -> Unit, content: @Composable () -> Unit) {
    val host = LocalOverlayHost.current
    val currentContent by rememberUpdatedState(content)
    val currentOnBack by rememberUpdatedState(onBack)
    DisposableEffect(host) {
        val entry = OverlayEntry {
            BackHandler { currentOnBack() }
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { currentContent() }
        }
        host.entries.add(entry)
        onDispose { host.entries.remove(entry) }
    }
}
