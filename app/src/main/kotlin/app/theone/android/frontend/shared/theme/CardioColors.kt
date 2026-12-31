package app.theone.android.frontend.shared.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/** Cardio courses (#85, handover `design_handoff_workout_cardio`): list rail, search, profile bars. */
data class CardioPalette(
    val rail: Color,
    val railBorder: Color,
    val railInk: Color,
    val search: Color,
    val selectedTabInk: Color,
    /** Profile bars by intensity: hard uses the Workout accent. */
    val moderate: Color,
    val easy: Color,
    val warm: Color,
    /** Tags on a Mobility routine (#111). */
    val chip: Color
)

val LightCardioPalette = CardioPalette(
    rail = Color(0xFFFAF7F4),
    railBorder = Color(0xFFF0EBE6),
    railInk = Color(0xFF3B3733),
    search = Color(0xFFF3EDE7),
    selectedTabInk = Color(0xFF0A3F75),
    moderate = Color(0xFF7DB6EE),
    easy = Color(0xFFD2E7FA),
    warm = Color(0xFFEFEDEA),
    chip = Color(0xFFEFEDEA)
)

val DarkCardioPalette = CardioPalette(
    rail = Color(0xFF1A1817),
    railBorder = Color(0xFF1D1B19),
    railInk = Color(0xFFBBB8B5),
    search = Color(0xFF1C1917),
    selectedTabInk = Color(0xFFB1D3FB),
    moderate = Color(0xFF3F6E99),
    easy = Color(0xFF19222A),
    // Lightened so it shows on dark cards (handover).
    warm = Color(0xFF6B6661),
    chip = Color(0xFF2A2725)
)

/** `CardioColors.Rail` etc., resolving light or dark from the current theme. */
object CardioColors {
    private val p: CardioPalette
        @Composable @ReadOnlyComposable
        get() = if (LocalOneColors.current.isDark) DarkCardioPalette else LightCardioPalette

    val Rail: Color
        @Composable @ReadOnlyComposable
        get() = p.rail
    val RailBorder: Color
        @Composable @ReadOnlyComposable
        get() = p.railBorder
    val RailInk: Color
        @Composable @ReadOnlyComposable
        get() = p.railInk
    val Search: Color
        @Composable @ReadOnlyComposable
        get() = p.search
    val SelectedRailInk: Color
        @Composable @ReadOnlyComposable
        get() = p.selectedTabInk
    val Moderate: Color
        @Composable @ReadOnlyComposable
        get() = p.moderate
    val Easy: Color
        @Composable @ReadOnlyComposable
        get() = p.easy
    val Warm: Color
        @Composable @ReadOnlyComposable
        get() = p.warm
    val Chip: Color
        @Composable @ReadOnlyComposable
        get() = p.chip
}

/**
 * Course in progress (5e): one design in light and dark, drawn over a photo, so these are fixed.
 */
object CourseRunColors {
    val Accent = Color(0xFF8DC4FF)
    val OnAccent = Color(0xFF10202F)
    val Fill = Color(0xFF1E88E5)
    val ModerateChip = Color(0xFFC9E2FB)
    val Panel = Color(0xFF121012)
    val Muted = Color(0xFFCFCBC7)
    val Faint = Color(0xFFA9A6AD)
    val Dialog = Color(0xFF2B2930)
    val DialogRow = Color(0xFF36343B)
    val DialogBody = Color(0xFFCAC4D0)
    val ScrimTop = Color.Black.copy(alpha = 0.6f)
    val DialogScrim = Color.Black.copy(alpha = 0.55f)
    val SceneButton = Color.Black.copy(alpha = 0.28f)
    val ProfileFill = Color.Black.copy(alpha = 0.12f)
    val Track = Color.White.copy(alpha = 0.18f)
    val Divider = Color.White.copy(alpha = 0.14f)
    val PillBorder = Color.White.copy(alpha = 0.28f)
    val SecondaryButton = Color.White.copy(alpha = 0.14f)
    val Shadow = Color.Black.copy(alpha = 0.35f)
}
