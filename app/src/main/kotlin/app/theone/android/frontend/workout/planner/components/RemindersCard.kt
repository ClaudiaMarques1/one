package app.theone.android.frontend.workout.planner.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.R
import app.theone.android.backend.database.workout.dto.ReminderOffset
import app.theone.android.backend.database.workout.dto.TrainingRoutine
import app.theone.android.frontend.shared.theme.CalendarColors

private val C = CalendarColors

private val ReminderOffset.label: Int
    get() = when (this) {
        ReminderOffset.OFF -> R.string.planner_remind_off
        ReminderOffset.MIN_30 -> R.string.planner_remind_30
        ReminderOffset.HOUR_1 -> R.string.planner_remind_1h
        ReminderOffset.HOUR_2 -> R.string.planner_remind_2h
    }

/** 4a's Reminders card (#101): how long before, and the nudge if no workout was started. */
@Composable
internal fun RemindersCard(routine: TrainingRoutine, onReminder: (ReminderOffset) -> Unit, onNudge: (Boolean) -> Unit) {
    PlanCard {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Notifications, contentDescription = null, tint = C.IconTint, modifier = Modifier.size(24.dp))
            Text(
                stringResource(R.string.planner_remind_me),
                modifier = Modifier.weight(1f),
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = C.OnSurface)
            )
            ReminderChip(routine.reminder, onReminder)
        }
        HorizontalDivider(color = C.InnerDivider)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = routine.nudgeIfNotStarted, role = Role.Switch, onValueChange = onNudge)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Alarm, contentDescription = null, tint = C.IconTint, modifier = Modifier.size(24.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.planner_nudge),
                    style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = C.OnSurface)
                )
                Text(stringResource(R.string.planner_nudge_note), style = TextStyle(fontSize = 12.sp, color = C.SecondaryText))
            }
            Switch(
                checked = routine.nudgeIfNotStarted,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(checkedTrackColor = C.PrimaryButton, checkedThumbColor = C.OnPrimaryButton)
            )
        }
    }
}

@Composable
private fun ReminderChip(selected: ReminderOffset, onSelect: (ReminderOffset) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .height(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, C.OutlineButton, RoundedCornerShape(8.dp))
                .clickable(role = Role.DropdownList) { open = true }
                .padding(start = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(selected.label), style = TextStyle(fontSize = 14.sp, color = C.OnSurface))
            Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, tint = C.IconTint)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = C.Card) {
            ReminderOffset.entries.forEach { offset ->
                DropdownMenuItem(
                    text = { Text(stringResource(offset.label), color = C.OnSurface) },
                    onClick = {
                        open = false
                        onSelect(offset)
                    }
                )
            }
        }
    }
}
