package app.theone.android.frontend.diary.goals

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import app.theone.android.backend.database.diary.dto.HabitReminder
import app.theone.android.backend.database.diary.dto.TimeOfDay
import app.theone.android.frontend.shared.theme.AfternoonLabelBackground
import app.theone.android.frontend.shared.theme.AfternoonLabelText
import app.theone.android.frontend.shared.theme.EveningLabelBackground
import app.theone.android.frontend.shared.theme.EveningLabelText
import app.theone.android.frontend.shared.theme.MorningLabelBackground
import app.theone.android.frontend.shared.theme.MorningLabelText
import app.theone.android.frontend.shared.theme.NightLabelBackground
import app.theone.android.frontend.shared.theme.NightLabelText
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// Display text and colours for habit reminder times.

/** "7:30 AM" in 12-hour locales, "07:30" in 24-hour ones (pass DateFormat.is24HourFormat). */
internal fun formatReminderTime(hour: Int, minute: Int, is24Hour: Boolean): String =
    LocalTime.of(hour, minute).format(DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", Locale.getDefault()))

internal fun HabitReminder.timeLabel(is24Hour: Boolean): String = formatReminderTime(hour, minute, is24Hour)

/** "1 time" / "3 times" in the habit card header. */
internal fun timesCountLabel(count: Int): String = if (count == 1) "1 time" else "$count times"

/** Background and text colour of a part-of-day label. */
@Composable
@ReadOnlyComposable
internal fun TimeOfDay.labelColors(): Pair<Color, Color> = when (this) {
    TimeOfDay.MORNING -> MorningLabelBackground to MorningLabelText
    TimeOfDay.AFTERNOON -> AfternoonLabelBackground to AfternoonLabelText
    TimeOfDay.EVENING -> EveningLabelBackground to EveningLabelText
    TimeOfDay.NIGHT -> NightLabelBackground to NightLabelText
}
