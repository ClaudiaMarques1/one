package app.theone.android.frontend.shared.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/** Cycle tracking (#91, handover `design_handoff_cycle_tracking`): one rose accent, apart from Diary purple. */
data class CyclePalette(
    /** Dots, drop icons, the start button's fill, text buttons. */
    val accent: Color,
    val onAccent: Color,
    /** Icon tile and the Calendar summary card. */
    val tint: Color,
    val disabledFill: Color,
    val disabledText: Color
)

val LightCyclePalette = CyclePalette(
    accent = Color(0xFFAD1457),
    onAccent = Color(0xFFFFFFFF),
    tint = Color(0xFFFCE4EC),
    disabledFill = Color(0xFFEDE7E3),
    disabledText = Color(0xFF8A837C)
)

val DarkCyclePalette = CyclePalette(
    accent = Color(0xFFF48FB1),
    onAccent = Color(0xFF3B0A1E),
    tint = Color(0xFF2E1620),
    disabledFill = Color(0xFF2A2725),
    disabledText = Color(0xFF6F6B67)
)

/** `CycleColors.Accent` etc., resolving light or dark from the current theme. */
object CycleColors {
    private val p: CyclePalette
        @Composable @ReadOnlyComposable
        get() = if (LocalOneColors.current.isDark) DarkCyclePalette else LightCyclePalette

    val Accent: Color
        @Composable @ReadOnlyComposable
        get() = p.accent

    val OnAccent: Color
        @Composable @ReadOnlyComposable
        get() = p.onAccent

    val Tint: Color
        @Composable @ReadOnlyComposable
        get() = p.tint

    val DisabledFill: Color
        @Composable @ReadOnlyComposable
        get() = p.disabledFill

    val DisabledText: Color
        @Composable @ReadOnlyComposable
        get() = p.disabledText
}
