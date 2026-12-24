package com.moneytracker.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = Amber,
    onPrimary = Ink,
    primaryContainer = Color(0xFF3B3015),
    onPrimaryContainer = Color(0xFFFFE2A0),
    secondary = Color(0xFFC9C5BC),
    onSecondary = Ink,
    secondaryContainer = Color(0xFF3B3015),
    onSecondaryContainer = Color(0xFFFFE2A0),
    tertiary = Color(0xFF6CCF9C),
    onTertiary = Color(0xFF00391F),
    background = Color(0xFF101113),
    onBackground = Color(0xFFF2F1EE),
    surface = Color(0xFF1B1D20),
    onSurface = Color(0xFFF2F1EE),
    surfaceVariant = Color(0xFF2A2D32),
    onSurfaceVariant = Color(0xFFA9ABB0),
    surfaceTint = Color.Transparent,
    surfaceBright = Color(0xFF34373D),
    surfaceDim = Color(0xFF101113),
    surfaceContainerLowest = Color(0xFF101113),
    surfaceContainerLow = Color(0xFF1B1D20),
    surfaceContainer = Color(0xFF1F2125),
    surfaceContainerHigh = Color(0xFF24272B),
    surfaceContainerHighest = Color(0xFF2A2D32),
    inverseSurface = Color(0xFFF2F1EE),
    inverseOnSurface = Ink,
    inversePrimary = Color(0xFF7A5600),
    outline = Color(0xFF7D8087),
    outlineVariant = Color(0xFF2D3035),
    error = Color(0xFFFF9482),
    onError = Color(0xFF4A0F06),
    errorContainer = Color(0xFF43221D),
    onErrorContainer = Color(0xFFFFD9D2)
)

private val LightColorScheme = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE3A3),
    onPrimaryContainer = Ink,
    secondary = Color(0xFF5D5A53),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE3A3),
    onSecondaryContainer = Ink,
    tertiary = Color(0xFF1B7A50),
    onTertiary = Color.White,
    background = Color(0xFFF4F3F0),
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEFEDE8),
    onSurfaceVariant = Color(0xFF63656A),
    surfaceTint = Color.Transparent,
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFE6E4DF),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAF9F7),
    surfaceContainer = Color(0xFFFAF9F7),
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFEFEDE8),
    inverseSurface = Ink,
    inverseOnSurface = Color(0xFFF4F3F0),
    inversePrimary = Amber,
    outline = Color(0xFF8A8C91),
    outlineVariant = Color(0xFFE8E6E0),
    error = Color(0xFFBF3B2B),
    onError = Color.White,
    errorContainer = Color(0xFFFBE4DF),
    onErrorContainer = Color(0xFF5B160C)
)

/** `MaterialTheme.money.income` 之類的語意色。 */
val MaterialTheme.money: MoneyColors
    @Composable @ReadOnlyComposable get() = LocalMoneyColors.current

@Composable
fun MoneyTrackerTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // 系統列與頁面同色，畫面上下不會出現色塊
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    CompositionLocalProvider(LocalMoneyColors provides if (darkTheme) DarkMoneyColors else LightMoneyColors) {
        MaterialTheme(colorScheme = colorScheme, typography = Typography, shapes = Shapes, content = content)
    }
}
