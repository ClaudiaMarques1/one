package app.theone.android.frontend.workout.planner.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.R
import app.theone.android.backend.workout.planner.MAX_WEEKS
import app.theone.android.backend.workout.planner.PlanSheetUi
import app.theone.android.backend.workout.planner.TrainingPlanText
import app.theone.android.frontend.shared.theme.CalendarColors

private val C = CalendarColors

/** How long the plan lasts (#95): forever, or 1-52 weeks with the day it ends. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RunsForCard(sheet: PlanSheetUi, onWeeksOn: (Boolean) -> Unit, onChange: (Int) -> Unit) {
    val weeks = sheet.draft.weeks
    PlanCard {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                stringResource(R.string.planner_runs_for),
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface)
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().height(40.dp)) {
                listOf(R.string.planner_forever to false, R.string.planner_weeks to true).forEachIndexed { index, (label, isWeeks) ->
                    val selected = isWeeks == (weeks != null)
                    SegmentedButton(
                        selected = selected,
                        onClick = { onWeeksOn(isWeeks) },
                        shape = SegmentedButtonDefaults.itemShape(index, 2, RoundedCornerShape(20.dp)),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = C.AccentContainer,
                            activeContentColor = C.AccentOnContainer,
                            activeBorderColor = C.OutlineSegmented,
                            inactiveContainerColor = Color.Transparent,
                            inactiveContentColor = C.OnSurface,
                            inactiveBorderColor = C.OutlineSegmented
                        ),
                        icon = { SegmentedButtonDefaults.Icon(active = selected) },
                        label = { Text(stringResource(label), style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium)) }
                    )
                }
            }
            if (weeks != null) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        sheet.endsOn?.let { stringResource(R.string.planner_ends, TrainingPlanText.shortDate(it)) }.orEmpty(),
                        modifier = Modifier.weight(1f),
                        style = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, color = C.SecondaryText)
                    )
                    Spacer(Modifier.width(12.dp))
                    RoundButton(Icons.Outlined.Remove, stringResource(R.string.planner_fewer_weeks), enabled = weeks > sheet.minWeeks) {
                        onChange(-1)
                    }
                    Text(
                        pluralStringResource(R.plurals.planner_week_count, weeks, weeks),
                        modifier = Modifier.defaultMinSize(minWidth = 76.dp),
                        textAlign = TextAlign.Center,
                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface)
                    )
                    RoundButton(Icons.Outlined.Add, stringResource(R.string.planner_more_weeks), enabled = weeks < MAX_WEEKS) {
                        onChange(1)
                    }
                }
            }
        }
    }
}
