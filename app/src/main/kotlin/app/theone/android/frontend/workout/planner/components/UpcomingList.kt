package app.theone.android.frontend.workout.planner.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.workout.planner.PlanSheetUi
import app.theone.android.backend.workout.planner.TrainingPlanViewModel
import app.theone.android.frontend.shared.theme.CalendarColors
import app.theone.android.frontend.workout.planner.DayPlanEditor

private val C = CalendarColors

/** 4a Upcoming: the next two weeks' sessions; a row expands into the day editor (changes save straight away). */
@Composable
internal fun UpcomingList(sheet: PlanSheetUi, viewModel: TrainingPlanViewModel) {
    val editor by viewModel.dayEditor.collectAsState()
    val templates by viewModel.templates.collectAsState()
    Text(
        "Next two weeks. Changes apply to that day only.",
        style = TextStyle(fontSize = 13.sp, color = C.SecondaryText),
        modifier = Modifier.padding(start = 8.dp, bottom = 12.dp)
    )
    if (sheet.upcoming.isEmpty()) {
        Text(
            "Nothing planned in the next two weeks.",
            style = TextStyle(fontSize = 14.sp, color = C.SecondaryText),
            modifier = Modifier.padding(start = 8.dp)
        )
        return
    }
    PlanCard {
        sheet.upcoming.forEachIndexed { i, row ->
            if (i > 0) HorizontalDivider(color = C.InnerDivider)
            val open = editor?.date == row.date
            Column(modifier = Modifier.background(if (open) C.ExpandedRow else Color.Transparent)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            role = Role.Button,
                            onClickLabel = if (open) "Collapse" else "Expand"
                        ) { viewModel.toggleUpcomingDay(row.date) }
                        .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.width(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(row.weekday, style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = C.SecondaryText))
                        Text(row.day.toString(), style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            row.title,
                            style = TextStyle(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (row.skipped) C.Hint else C.OnSurface,
                                textDecoration = if (row.skipped) TextDecoration.LineThrough else TextDecoration.None
                            )
                        )
                        Text(row.subtitle, style = TextStyle(fontSize = 13.sp, color = C.SecondaryText))
                    }
                    Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null, tint = C.IconTint)
                }
                val shown = editor
                if (open && shown != null) {
                    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 16.dp)) {
                        DayPlanEditor(editor = shown, templates = templates, viewModel = viewModel, onDateChange = {})
                    }
                }
            }
        }
    }
}
