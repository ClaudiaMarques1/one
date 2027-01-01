package app.theone.android.frontend.workout.planner.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.CalendarContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.R
import app.theone.android.backend.auth.SignInMethod
import app.theone.android.backend.database.workout.dto.CalendarEvent
import app.theone.android.backend.workout.planner.CalendarButtonState
import app.theone.android.backend.workout.planner.CalendarButtonUi
import app.theone.android.frontend.shared.theme.CalendarColors
import app.theone.android.frontend.utils.LocalSignInMethod
import java.time.ZoneId

private val C = CalendarColors

/** The day editor's Google Calendar button (#101): adds this one session. */
@Composable
internal fun CalendarButton(button: CalendarButtonUi, onAdded: (CalendarEvent) -> Unit, onSaveFile: (String, CalendarEvent) -> Unit) {
    val context = LocalContext.current
    val google = LocalSignInMethod.current == SignInMethod.GOOGLE
    if (button.state != CalendarButtonState.ADD) {
        val label = when {
            button.state == CalendarButtonState.IN_CALENDAR -> R.string.planner_calendar_in
            google -> R.string.planner_calendar_added
            else -> R.string.planner_calendar_file_saved
        }
        Row(
            modifier = Modifier.heightIn(min = 40.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.EventAvailable, contentDescription = null, tint = C.MealInk, modifier = Modifier.size(20.dp))
            Text(stringResource(label), style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = C.MealInk))
        }
        return
    }
    // The event the file picker was opened for: the editor may show another day by the time it returns.
    var saving by remember { mutableStateOf<CalendarEvent?>(null) }
    val createFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")) { uri ->
        val event = saving
        if (uri != null && event != null) onSaveFile(uri.toString(), event)
        saving = null
    }
    TextButton(onClick = {
        val event = button.event
        val saveAsFile = {
            saving = event
            createFile.launch("workout-${event.start.toLocalDate()}.ics")
        }
        if (!google) {
            saveAsFile()
        } else {
            try {
                context.startActivity(insertIntent(event))
                onAdded(event)
            } catch (_: ActivityNotFoundException) {
                saveAsFile()
            }
        }
    }) {
        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = C.AccentOnContainer, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(if (google) R.string.planner_calendar_add else R.string.planner_calendar_file),
            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = C.AccentOnContainer)
        )
    }
}

/** The calendar app's new-event screen, filled in; nothing is saved until the user saves it there. */
private fun insertIntent(event: CalendarEvent): Intent {
    val start = event.start.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    return Intent(Intent.ACTION_INSERT)
        .setData(CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, start + event.minutes * 60_000)
        .putExtra(CalendarContract.Events.TITLE, event.title)
        .putExtra(CalendarContract.Events.DESCRIPTION, event.description)
}
