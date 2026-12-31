package app.theone.android.frontend.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarViewWeek
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.ui.graphics.vector.ImageVector
import app.theone.android.frontend.shared.theme.SectionAccent

/** [icon] is the outlined nav icon, [selectedIcon] the filled one shown when the tab is selected. */
sealed class Destination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
    val accent: SectionAccent? = null
) {
    data object Home : Destination("home", "Home", Icons.Outlined.Home, Icons.Filled.Home)

    data object Calendar : Destination(
        "calendar",
        "Calendar",
        Icons.Outlined.CalendarMonth,
        Icons.Filled.CalendarMonth,
        SectionAccent.Calendar
    )

    data object Workout : Destination(
        "workout",
        "Workout",
        Icons.Outlined.FitnessCenter,
        Icons.Filled.FitnessCenter,
        SectionAccent.Workout
    ) {
        // Home's Start (#82) puts a template id here on the Workout entry; Workout starts it once, then clears it.
        const val KEY_START_TEMPLATE = "startTemplate"
    }

    data object Meals : Destination("meals", "Meals", Icons.Outlined.Restaurant, Icons.Filled.Restaurant, SectionAccent.Meals) {
        // Calendar puts a date here on the Meals entry to open the Food Diary on that day (#69).
        const val KEY_OPEN_DATE = "openDate"
    }

    data object Diary : Destination("diary", "Diary", Icons.Outlined.Book, Icons.Filled.Book, SectionAccent.Diary) {
        // Home's Goals `See all` (#82) sets this on the Diary entry to open the Goals tab, then Diary clears it.
        const val KEY_OPEN_GOALS = "openGoals"
    }

    // Reached from the profile drawer on Home; not in the bottom nav, which is hidden on them.
    data object Account : Destination("account", "Account details", Icons.Filled.Person)

    data object Settings : Destination("settings", "Settings", Icons.Filled.Settings)

    // The section guides (#102), opened from the profile drawer under Settings.
    data object Support : Destination("support", "Support", Icons.Filled.Info)

    // Help (#104): from the drawer under Support (FAQ, Contact us, Report a problem) and Settings › About.
    data object Faq : Destination("faq", "FAQ", Icons.Filled.Info)

    data object Contact : Destination("contact", "Contact us", Icons.Filled.Info)

    data object ReportProblem : Destination("report-problem", "Report a problem", Icons.Filled.Info)

    data object Terms : Destination("terms", "Terms and conditions", Icons.Filled.Info)

    data object Privacy : Destination("privacy", "Privacy policy", Icons.Filled.Info)

    // A nutrition guide (#94, handover 3c), opened from Home's Nutrition guides row; outside the bottom nav.
    data object Guide : Destination("guide/{guideId}", "Guide", Icons.Filled.Info) {
        const val ARG_GUIDE_ID = "guideId"

        fun routeFor(guideId: String) = "guide/$guideId"
    }

    // One Settings section (Appearance, Workout, Meals) on its own screen, opened from the Settings list.
    data object SettingsSectionPage : Destination("settings/{section}", "Settings section", Icons.Filled.Settings) {
        const val ARG_SECTION = "section"

        fun routeFor(sectionKey: String) = "settings/$sectionKey"
    }

    // A finished workout (session detail 3a, #48), opened from Recent on Workout home; outside the bottom nav.
    data object WorkoutSession : Destination(
        "workout/session/{sessionId}",
        "Workout",
        Icons.Filled.FitnessCenter,
        accent = SectionAccent.Workout
    ) {
        const val ARG_SESSION_ID = "sessionId"

        fun routeFor(sessionId: String) = "workout/session/$sessionId"
    }

    // Cardio course detail (5b, #85), opened from Workout's Cardio tab.
    data object WorkoutCourse : Destination(
        "workout/course/{courseId}",
        "Workout",
        Icons.Filled.FitnessCenter,
        accent = SectionAccent.Workout
    ) {
        const val ARG_COURSE_ID = "courseId"

        fun routeFor(courseId: String) = "workout/course/$courseId"
    }

    // Mobility routine page (7c, #111).
    data object WorkoutMobilityRoutine : Destination(
        "workout/mobility/{routineId}",
        "Workout",
        Icons.Filled.FitnessCenter,
        accent = SectionAccent.Workout
    ) {
        const val ARG_ROUTINE_ID = "routineId"

        fun routeFor(routineId: String) = "workout/mobility/$routineId"
    }

    // Course in progress (5e, #85): full screen, edge to edge, no bottom nav.
    data object WorkoutCourseRun : Destination("workout/course-run", "Workout", Icons.Filled.FitnessCenter, accent = SectionAccent.Workout)

    // Meals' Week plan (1d), opened from the weekly view's header; outside the bottom nav.
    data object MealsWeek : Destination("meals/week", "Week plan", Icons.Filled.CalendarViewWeek, accent = SectionAccent.Meals)

    // Meals' Shopping list (1e) for the week holding {date}; from the Week plan and the Food Diary header.
    data object MealsShopping : Destination(
        "meals/shopping/{date}",
        "Shopping list",
        Icons.Filled.ShoppingCart,
        accent = SectionAccent.Meals
    ) {
        const val ARG_DATE = "date"

        fun routeFor(dayInWeek: String) = "meals/shopping/$dayInWeek"
    }
}

val bottomNavDestinations = listOf(
    Destination.Home,
    Destination.Calendar,
    Destination.Workout,
    Destination.Meals,
    Destination.Diary
)
