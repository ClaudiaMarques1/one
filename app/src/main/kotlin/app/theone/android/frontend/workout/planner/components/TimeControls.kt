package app.theone.android.frontend.workout.planner.components

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.frontend.shared.theme.CalendarColors
import java.time.LocalTime

private val C = CalendarColors
private val ChipShape = RoundedCornerShape(8.dp)

/** Outlined 32dp chip with a clock icon; opens an M3 time picker. */
@Composable
internal fun TimeChip(time: String, label: String, onChange: (LocalTime) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val parsed = runCatching { LocalTime.parse(time) }.getOrDefault(LocalTime.of(18, 0))
    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(ChipShape)
            .background(C.Card)
            .border(1.dp, C.OutlineButton, ChipShape)
            .clickable(role = Role.Button, onClickLabel = "Change $label") { open = true }
            .padding(start = 6.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = C.IconTint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(parsed.toString(), style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = C.OnSurface))
    }
    if (open) {
        TimeDialog(title = label, time = parsed, onConfirm = {
            onChange(it)
            open = false
        }, onDismiss = { open = false })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TimeDialog(title: String, time: LocalTime, onConfirm: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val state =
        rememberTimePickerState(
            initialHour = time.hour,
            initialMinute = time.minute,
            is24Hour = DateFormat.is24HourFormat(LocalContext.current)
        )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            TimePicker(
                state = state,
                colors = TimePickerDefaults.colors(
                    selectorColor = C.PrimaryButton,
                    timeSelectorSelectedContainerColor = C.AccentContainer,
                    timeSelectorSelectedContentColor = C.AccentOnContainer,
                    periodSelectorSelectedContainerColor = C.AccentContainer
                )
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(LocalTime.of(state.hour, state.minute)) }
            ) { Text("OK", color = C.AccentOnContainer) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = C.AccentOnContainer) } },
        containerColor = C.Card
    )
}
