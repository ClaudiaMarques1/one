package app.theone.android.frontend.workout.planner.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.R
import app.theone.android.backend.database.workout.dto.DEFAULT_TRAINING_TIME
import app.theone.android.backend.database.workout.dto.PlanMode
import app.theone.android.backend.workout.planner.PlanSheetUi
import app.theone.android.backend.workout.planner.TrainingPlanText
import app.theone.android.backend.workout.planner.TrainingPlanViewModel
import app.theone.android.frontend.shared.theme.CalendarColors
import java.time.DayOfWeek

private val C = CalendarColors

@Composable
internal fun RoutineTab(sheet: PlanSheetUi, viewModel: TrainingPlanViewModel, modifier: Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ModeCards(mode = sheet.draft.mode, onModeChange = viewModel::setMode)
        if (!sheet.hasTemplates) {
            Text(
                stringResource(R.string.planner_no_templates),
                style = TextStyle(fontSize = 13.sp, color = C.SecondaryText),
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
        when (sheet.draft.mode) {
            PlanMode.WEEKDAY -> WeekdayCard(sheet, viewModel)
            PlanMode.SPLIT -> SplitCards(sheet, viewModel)
        }
        TargetCard(sheet, onChange = viewModel::changeTarget)
        RunsForCard(sheet, onWeeksOn = viewModel::setRunsForWeeks, onChange = viewModel::changeWeeks)
        RemindersCard(sheet.draft, onReminder = viewModel::setReminder, onNudge = viewModel::setNudge)
        val calendarAccount by viewModel.calendarAccount.collectAsState()
        CalendarSyncCard(
            on = sheet.draft.syncGoogleCalendar,
            account = calendarAccount,
            onTurnOn = viewModel::turnOnCalendarSync,
            onTurnOff = viewModel::turnOffCalendarSync,
            onRefused = viewModel::calendarAccessRefused
        )
    }
}

@Composable
private fun ModeCards(mode: PlanMode, onModeChange: (PlanMode) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            Triple(PlanMode.WEEKDAY, "Weekday", "Each day keeps its own workout"),
            Triple(PlanMode.SPLIT, "Rotating split", "Workouts take turns on your training days")
        ).forEach { (value, title, subtitle) ->
            val selected = value == mode
            val shape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(if (selected) C.AccentSoft else C.Card)
                    .border(if (selected) 2.dp else 1.dp, if (selected) C.PrimaryButton else C.OutlineButton, shape)
                    .selectable(selected = selected, role = Role.RadioButton, onClick = { onModeChange(value) })
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (selected) Icons.Outlined.RadioButtonChecked else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (selected) C.PrimaryButton else C.IconTint,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(title, style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface))
                }
                Text(subtitle, style = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, color = C.SecondaryText))
            }
        }
    }
}

@Composable
private fun WeekdayCard(sheet: PlanSheetUi, viewModel: TrainingPlanViewModel) {
    PlanCard {
        sheet.weekDays.forEachIndexed { i, day ->
            if (i > 0) HorizontalDivider(color = C.InnerDivider)
            val slot = sheet.draft.weekdayPlan[day.name]
            val option = sheet.options.firstOrNull { it.id == slot?.templateId }
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    day.fullName(),
                    modifier = Modifier.weight(1f),
                    style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = C.OnSurface)
                )
                if (option != null) {
                    TimeChip(
                        time = slot?.time ?: DEFAULT_TRAINING_TIME,
                        label = "${day.fullName()} time"
                    ) { viewModel.setWeekdayTime(day, it) }
                }
                TemplateDropdown(
                    options = sheet.options,
                    selected = option,
                    allowRest = true,
                    label = "${day.fullName()} workout",
                    onSelect = { viewModel.setWeekdayTemplate(day, it?.id) }
                )
            }
        }
    }
}

@Composable
private fun SplitCards(sheet: PlanSheetUi, viewModel: TrainingPlanViewModel) {
    PlanCard {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Training days", style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                sheet.weekDays.forEach { day ->
                    val on = day.name in sheet.draft.splitDays
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (on) C.PrimaryButton else C.Card)
                            .border(1.dp, if (on) C.PrimaryButton else C.OutlineButton, RoundedCornerShape(20.dp))
                            .toggleable(value = on, role = Role.Checkbox, onValueChange = { viewModel.toggleSplitDay(day) })
                            .semantics { contentDescription = day.fullName() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            day.fullName().take(1),
                            style = TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (on) C.OnPrimaryButton else C.OnSurface
                            )
                        )
                    }
                }
            }
        }
    }

    PlanCard {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                "Order",
                modifier = Modifier.weight(1f),
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface)
            )
            Text("Cycles A to the end, then repeats", style = TextStyle(fontSize = 12.sp, color = C.SecondaryText))
        }
        val order = sheet.draft.splitOrder
        order.forEachIndexed { i, templateId ->
            HorizontalDivider(color = C.InnerDivider)
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(C.WorkoutTint), contentAlignment = Alignment.Center) {
                    Text(('A' + i).toString(), style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.WorkoutInk))
                }
                Spacer(Modifier.width(8.dp))
                OrderTemplateMenu(
                    options = sheet.options,
                    selected = sheet.options.firstOrNull { it.id == templateId },
                    label = "Workout ${'A' + i}",
                    modifier = Modifier.weight(1f),
                    onSelect = { viewModel.setSplitTemplate(i, it.id) }
                )
                IconButton(onClick = { viewModel.moveSplitUp(i) }, enabled = i > 0) {
                    Icon(
                        Icons.Outlined.ArrowUpward,
                        contentDescription = "Move ${'A' + i} up",
                        tint = if (i > 0) C.IconTint else C.OutlineButton
                    )
                }
                IconButton(onClick = { viewModel.removeSplit(i) }, enabled = order.size > 1) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = "Remove ${'A' + i}",
                        tint = if (order.size > 1) C.IconTint else C.OutlineButton
                    )
                }
            }
        }
        if (sheet.canAddSplit) {
            HorizontalDivider(color = C.InnerDivider)
            Row(
                modifier = Modifier.fillMaxWidth().height(
                    48.dp
                ).clickable(role = Role.Button, onClick = viewModel::addSplit).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = C.AccentOnContainer, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add a workout", style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = C.AccentOnContainer))
            }
        }
    }

    PlanCard {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Start time", style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface))
                Spacer(Modifier.height(2.dp))
                Text("Same on every training day", style = TextStyle(fontSize = 12.sp, color = C.SecondaryText))
            }
            TimeChip(time = sheet.draft.splitTime, label = "Start time", onChange = viewModel::setSplitTime)
        }
    }
}

@Composable
private fun TargetCard(sheet: PlanSheetUi, onChange: (Int) -> Unit) {
    val target = sheet.draft.weeklyTarget
    PlanCard {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Weekly target", style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface))
                Spacer(Modifier.height(2.dp))
                Text(
                    sheet.targetNote,
                    style = TextStyle(
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = if (sheet.targetShort) C.PrimaryButton else C.SecondaryText
                    )
                )
            }
            Spacer(Modifier.width(12.dp))
            RoundButton(Icons.Outlined.Remove, "Fewer days", enabled = target > 1) { onChange(-1) }
            Text(
                TrainingPlanText.targetLabel(target),
                modifier = Modifier.defaultMinSize(minWidth = 56.dp),
                textAlign = TextAlign.Center,
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface)
            )
            RoundButton(Icons.Outlined.Add, "More days", enabled = target < 7) { onChange(1) }
        }
    }
}

private fun DayOfWeek.fullName(): String = name.take(1) + name.drop(1).lowercase()
