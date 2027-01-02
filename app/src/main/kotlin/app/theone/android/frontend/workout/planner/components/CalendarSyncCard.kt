package app.theone.android.frontend.workout.planner.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.R
import app.theone.android.frontend.shared.theme.CalendarColors

private val C = CalendarColors

/** 4a's Google Calendar card (#101): keeps every session in the calendar. Asks for calendar access when turned on. */
@Composable
internal fun CalendarSyncCard(on: Boolean, account: String?, onTurnOn: () -> Unit, onTurnOff: () -> Unit, onRefused: () -> Unit) {
    val askCalendar = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.isNotEmpty() && granted.values.all { it }) onTurnOn() else onRefused()
    }
    PlanCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = on, role = Role.Switch) { wanted ->
                    // Already allowed: Android answers at once, without a prompt.
                    if (wanted) {
                        askCalendar.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
                    } else {
                        onTurnOff()
                    }
                }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = C.IconTint, modifier = Modifier.size(24.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.planner_calendar_add),
                    style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = C.OnSurface)
                )
                Text(
                    stringResource(R.string.planner_calendar_note),
                    style = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, color = C.SecondaryText)
                )
                if (account != null) {
                    Text(
                        stringResource(R.string.planner_calendar_account, account),
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = C.OnSurface)
                    )
                }
            }
            Switch(
                checked = on,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(checkedTrackColor = C.PrimaryButton, checkedThumbColor = C.OnPrimaryButton)
            )
        }
    }
}
