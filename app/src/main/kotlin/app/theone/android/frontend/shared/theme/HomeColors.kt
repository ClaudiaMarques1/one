package app.theone.android.frontend.shared.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/** A section's accent on Home: [fill] for bars and buttons, [ink] for icons and labels, [tint] for tiles. */
data class HomeAccent(val fill: Color, val ink: Color, val tint: Color)

/**
 * Home dashboard tokens (#82, design_handoff_home_dashboard 3a / 3b). Neutral surfaces; each snapshot uses
 * its own section's accent. Values are final, not derived.
 */
data class HomePalette(
    val surface: Color,
    val card: Color,
    val border: Color,
    val onSurface: Color,
    val secondaryText: Color,
    /** Ring / bar track, rest-day circle. */
    val track: Color,
    /** Text and icons on an accent fill. */
    val onAccent: Color,
    val workout: HomeAccent,
    val meals: HomeAccent,
    val calendar: HomeAccent,
    val diary: HomeAccent
)

private val LightHomePalette = HomePalette(
    surface = Color(0xFFFFFBFE),
    card = Color(0xFFFFFFFF),
    border = Color(0xFFEAE4DE),
    onSurface = Color(0xFF1D1B20),
    secondaryText = Color(0xFF6B655F),
    track = Color(0xFFEFEDEA),
    onAccent = Color(0xFFFFFFFF),
    workout = HomeAccent(fill = Color(0xFF1E88E5), ink = Color(0xFF1565C0), tint = Color(0xFFE3F0FC)),
    meals = HomeAccent(fill = Color(0xFF43A047), ink = Color(0xFF2E7D32), tint = Color(0xFFE6F4E6)),
    calendar = HomeAccent(fill = Color(0xFFFB8C00), ink = Color(0xFF8A4B00), tint = Color(0xFFFEE8CC)),
    diary = HomeAccent(fill = Color(0xFF8E24AA), ink = Color(0xFF8E24AA), tint = Color(0xFFF5E6FA))
)

private val DarkHomePalette = HomePalette(
    surface = Color(0xFF141312),
    card = Color(0xFF1F1D1B),
    border = Color(0xFF2E2B28),
    onSurface = Color(0xFFE8E4E0),
    secondaryText = Color(0xFFA39D97),
    track = Color(0xFF2A2725),
    onAccent = Color(0xFF1E1E1E),
    workout = HomeAccent(fill = Color(0xFF8DC4FF), ink = Color(0xFF8DC4FF), tint = Color(0xFF14283C)),
    meals = HomeAccent(fill = Color(0xFF82D583), ink = Color(0xFF82D583), tint = Color(0xFF1B2D1C)),
    calendar = HomeAccent(fill = Color(0xFFF1994C), ink = Color(0xFFFBC192), tint = Color(0xFF312412)),
    diary = HomeAccent(fill = Color(0xFFB07BD6), ink = Color(0xFFD7B0EE), tint = Color(0xFF2A1430))
)

/** `HomeColors.Card` etc., resolving light or dark from the current theme. */
object HomeColors {
    private val p: HomePalette
        @Composable @ReadOnlyComposable
        get() = if (LocalOneColors.current.isDark) DarkHomePalette else LightHomePalette

    val Surface: Color
        @Composable @ReadOnlyComposable
        get() = p.surface

    val Card: Color
        @Composable @ReadOnlyComposable
        get() = p.card

    val Border: Color
        @Composable @ReadOnlyComposable
        get() = p.border

    val OnSurface: Color
        @Composable @ReadOnlyComposable
        get() = p.onSurface

    val SecondaryText: Color
        @Composable @ReadOnlyComposable
        get() = p.secondaryText

    val Track: Color
        @Composable @ReadOnlyComposable
        get() = p.track

    val OnAccent: Color
        @Composable @ReadOnlyComposable
        get() = p.onAccent

    val Workout: HomeAccent
        @Composable @ReadOnlyComposable
        get() = p.workout

    val Meals: HomeAccent
        @Composable @ReadOnlyComposable
        get() = p.meals

    val Calendar: HomeAccent
        @Composable @ReadOnlyComposable
        get() = p.calendar

    val Diary: HomeAccent
        @Composable @ReadOnlyComposable
        get() = p.diary
}
