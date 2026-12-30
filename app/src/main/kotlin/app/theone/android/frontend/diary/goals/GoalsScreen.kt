package app.theone.android.frontend.diary.goals

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.R
import app.theone.android.backend.database.diary.dto.Goal
import app.theone.android.backend.database.diary.dto.Habit
import app.theone.android.backend.database.diary.dto.HabitReminder
import app.theone.android.backend.database.diary.dto.TimeOfDay
import app.theone.android.backend.database.diary.dto.partOf
import app.theone.android.backend.diary.goals.CheckItem
import app.theone.android.backend.diary.goals.GoalToday
import app.theone.android.backend.diary.goals.goalToday
import app.theone.android.frontend.shared.EditDeleteMenu
import app.theone.android.frontend.shared.dashedBorder
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.DiaryAccent
import app.theone.android.frontend.shared.theme.DiaryDeepInk
import app.theone.android.frontend.shared.theme.DiaryInk
import app.theone.android.frontend.shared.theme.OneTheme
import app.theone.android.frontend.shared.theme.WarmButtonOutline
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmDivider
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmMutedIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WarmSurface

@Composable
fun GoalsHomeContent(
    goals: List<GoalToday>,
    onSetDone: (CheckItem, Boolean) -> Unit,
    onCreateGoalClick: () -> Unit,
    onEditGoal: (Goal) -> Unit,
    onDeleteGoal: (Goal) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        // Same insets as the Journal tab's list (diary journal handoff 1a).
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(onClick = onCreateGoalClick, modifier = Modifier.fillMaxWidth()) {
                Text("New goal")
            }
        }

        if (goals.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.goals_empty),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            items(goals, key = { it.goal.id }) { today ->
                GoalCard(
                    today = today,
                    onSetDone = onSetDone,
                    onEdit = { onEditGoal(today.goal) },
                    onDelete = { onDeleteGoal(today.goal) }
                )
            }
        }
    }
}

@Composable
private fun GoalCard(today: GoalToday, onSetDone: (CheckItem, Boolean) -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(today.goal.name, style = MaterialTheme.typography.titleMedium)
                    if (today.total > 0) {
                        Text(
                            stringResource(R.string.goals_done_today, today.done, today.total),
                            fontSize = 13.sp,
                            color = WarmSecondaryText
                        )
                    }
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Goal options")
                    }
                    EditDeleteMenu(
                        expanded = menuExpanded,
                        onDismiss = { menuExpanded = false },
                        onEdit = onEdit,
                        onDelete = onDelete
                    )
                }
            }
            GoalTicks(today.items, DateFormat.is24HourFormat(LocalContext.current), onSetDone)
        }
    }
}

@Composable
fun GoalBuilderContent(
    name: String,
    habits: List<Habit>,
    isEditing: Boolean,
    canSave: Boolean,
    onNameChange: (String) -> Unit,
    onAddHabit: () -> String,
    onAddTask: () -> String,
    onRenameHabit: (habitId: String, name: String) -> Unit,
    onAddTime: (habitId: String) -> Unit,
    onChangeTime: (habitId: String, reminderId: String, hour: Int, minute: Int) -> Unit,
    onToggleReminder: (habitId: String, reminderId: String) -> Unit,
    onRemoveTime: (habitId: String, reminderId: String) -> Unit,
    onRemoveHabit: (habitId: String) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit
) {
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    var expandedHabitId by remember { mutableStateOf(habits.firstOrNull()?.id) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmSurface)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 4.dp)
        ) {
            IconButton(onClick = onCancel, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = WarmIcon, modifier = Modifier.size(24.dp))
            }
            Text(
                if (isEditing) "Edit goal" else "New goal",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = WarmOnSurface,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
        HorizontalDivider(color = WarmDivider)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item { GoalNameField(name = name, onNameChange = onNameChange) }

            items(habits, key = { it.id }) { habit ->
                if (habit.id == expandedHabitId) {
                    ExpandedHabitCard(
                        habit = habit,
                        is24Hour = is24Hour,
                        onRename = { onRenameHabit(habit.id, it) },
                        onAddTime = { onAddTime(habit.id) },
                        onChangeTime = { reminderId, h, m -> onChangeTime(habit.id, reminderId, h, m) },
                        onToggleReminder = { onToggleReminder(habit.id, it) },
                        onRemoveTime = { onRemoveTime(habit.id, it) },
                        onDelete = { onRemoveHabit(habit.id) }
                    )
                } else {
                    CollapsedHabitCard(
                        habit = habit,
                        is24Hour = is24Hour,
                        onExpand = { expandedHabitId = habit.id },
                        onDelete = { onRemoveHabit(habit.id) }
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AddRow("Add another habit") { expandedHabitId = onAddHabit() }
                    AddRow(stringResource(R.string.goal_add_task)) { expandedHabitId = onAddTask() }
                }
            }
        }

        HorizontalDivider(color = WarmDivider)
        Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp)) {
            Button(
                onClick = onSave,
                enabled = canSave,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = DiaryAccent, contentColor = MaterialTheme.colorScheme.onPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(if (isEditing) "Save changes" else "Save goal", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun AddRow(label: String, onClick: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .dashedBorder(WarmButtonOutline, 24.dp)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, tint = DiaryDeepInk, modifier = Modifier.size(20.dp))
        Text(
            label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = DiaryDeepInk,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
private fun GoalNameField(name: String, onNameChange: (String) -> Unit) {
    Column {
        Text(
            "Goal name",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = DiaryInk,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            singleLine = true,
            textStyle = TextStyle(fontSize = 16.sp),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DiaryAccent,
                unfocusedBorderColor = WarmButtonOutline,
                cursorColor = DiaryAccent,
                focusedContainerColor = CardSurface,
                unfocusedContainerColor = CardSurface
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private val HabitCardShape = RoundedCornerShape(20.dp)

@Composable
private fun Modifier.habitCard(): Modifier =
    fillMaxWidth()
        .clip(HabitCardShape)
        .background(CardSurface)
        .border(1.dp, WarmCardBorder, HabitCardShape)

@Composable
private fun ExpandedHabitCard(
    habit: Habit,
    is24Hour: Boolean,
    onRename: (String) -> Unit,
    onAddTime: () -> Unit,
    onChangeTime: (reminderId: String, hour: Int, minute: Int) -> Unit,
    onToggleReminder: (reminderId: String) -> Unit,
    onRemoveTime: (reminderId: String) -> Unit,
    onDelete: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .habitCard()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                if (habit.name.isEmpty()) {
                    Text(
                        if (habit.task) stringResource(R.string.goal_task_name) else "Habit name",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WarmMutedIcon
                    )
                }
                BasicTextField(
                    value = habit.name,
                    onValueChange = onRename,
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = WarmOnSurface),
                    cursorBrush = SolidColor(DiaryAccent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text(
                if (habit.task) stringResource(R.string.goal_task_once) else timesCountLabel(habit.reminders.size),
                fontSize = 13.sp,
                color = WarmSecondaryText,
                modifier = Modifier.padding(start = 12.dp)
            )
            HabitMenuButton(habitName = habit.name, onDelete = onDelete)
        }
        // A task is done once, so it has no daily times.
        if (habit.task) return@Column

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            habit.reminders.forEach { reminder ->
                key(reminder.id) {
                    ReminderRow(
                        reminder = reminder,
                        is24Hour = is24Hour,
                        onChangeTime = { h, m -> onChangeTime(reminder.id, h, m) },
                        onToggle = { onToggleReminder(reminder.id) },
                        onRemove = { onRemoveTime(reminder.id) }
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onAddTime,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, WarmButtonOutline),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = CardSurface, contentColor = DiaryDeepInk),
            contentPadding = PaddingValues(start = 12.dp, end = 16.dp),
            modifier = Modifier.height(40.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
            Text("Add time", fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 6.dp))
        }
    }
}

@Composable
private fun ReminderRow(
    reminder: HabitReminder,
    is24Hour: Boolean,
    onChangeTime: (hour: Int, minute: Int) -> Unit,
    onToggle: () -> Unit,
    onRemove: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ReminderTimeField(hour = reminder.hour, minute = reminder.minute, is24Hour = is24Hour, onTimeChange = onChangeTime)
        PartOfDayLabel(partOf(reminder.hour))
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onToggle, modifier = Modifier.size(44.dp)) {
            if (reminder.enabled) {
                Icon(Icons.Filled.NotificationsActive, contentDescription = "Reminder on", tint = DiaryInk)
            } else {
                Icon(Icons.Filled.NotificationsOff, contentDescription = "Reminder off", tint = WarmMutedIcon)
            }
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(44.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Remove time", tint = WarmSecondaryText, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun PartOfDayLabel(part: TimeOfDay) {
    val (background, textColor) = part.labelColors()
    Text(
        part.label,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = textColor,
        modifier = Modifier
            .background(background, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
private fun CollapsedHabitCard(habit: Habit, is24Hour: Boolean, onExpand: () -> Unit, onDelete: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .habitCard()
            .clickable(onClick = onExpand)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                habit.name.ifBlank { if (habit.task) stringResource(R.string.goal_unnamed_task) else "Unnamed habit" },
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (habit.name.isBlank()) WarmMutedIcon else WarmOnSurface
            )
            if (habit.task) {
                Text(
                    stringResource(R.string.goal_task_once),
                    fontSize = 13.sp,
                    color = WarmSecondaryText,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            if (habit.reminders.isNotEmpty()) {
                Text(
                    habit.reminders.joinToString(" · ") { it.timeLabel(is24Hour) },
                    fontSize = 13.sp,
                    color = WarmSecondaryText,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        HabitMenuButton(habitName = habit.name, onDelete = onDelete)
        Icon(Icons.Filled.ExpandMore, contentDescription = "Expand", tint = WarmMutedIcon)
    }
}

/** The habit card's ⋮ button: a Delete-only menu, styled like the journal and goal card menus. */
@Composable
private fun HabitMenuButton(habitName: String, onDelete: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(44.dp)) {
            Icon(
                Icons.Filled.MoreVert,
                contentDescription = "More options for ${habitName.ifBlank { "habit" }}",
                tint = WarmIcon,
                modifier = Modifier.size(22.dp)
            )
        }
        EditDeleteMenu(expanded = menuOpen, onDismiss = { menuOpen = false }, onDelete = onDelete)
    }
}

@Preview(showBackground = true, name = "Goal builder")
@Composable
private fun GoalBuilderContentPreview() {
    OneTheme {
        GoalBuilderContent(
            name = "Stay hydrated",
            habits = listOf(
                Habit(
                    id = "h1",
                    name = "Drink water",
                    reminders = listOf(
                        HabitReminder(id = "r1", hour = 7, minute = 30),
                        HabitReminder(id = "r2", hour = 13, minute = 15),
                        HabitReminder(id = "r3", hour = 18, minute = 45, enabled = false)
                    )
                ),
                Habit(
                    id = "h2",
                    name = "Refill bottle at work",
                    reminders = listOf(
                        HabitReminder(id = "r4", hour = 11, minute = 45),
                        HabitReminder(id = "r5", hour = 15, minute = 15)
                    )
                )
            ),
            isEditing = false,
            canSave = true,
            onNameChange = {},
            onAddHabit = { "" },
            onAddTask = { "" },
            onRenameHabit = { _, _ -> },
            onAddTime = {},
            onChangeTime = { _, _, _, _ -> },
            onToggleReminder = { _, _ -> },
            onRemoveTime = { _, _ -> },
            onRemoveHabit = {},
            onCancel = {},
            onSave = {}
        )
    }
}

@Preview(showBackground = true, name = "Goals")
@Composable
private fun GoalsHomeContentPreview() {
    OneTheme {
        GoalsHomeContent(
            goals = listOf(
                Goal(
                    id = "1",
                    name = "Better sleep",
                    habits = listOf(
                        Habit(id = "h1", name = "No screens", reminders = listOf(HabitReminder(id = "r1", hour = 21, minute = 30))),
                        Habit(
                            id = "h2",
                            name = "Drink water",
                            reminders = listOf(
                                HabitReminder(id = "r2", hour = 7, minute = 30),
                                HabitReminder(id = "r3", hour = 13, minute = 15)
                            )
                        ),
                        Habit(id = "h3", name = "Buy blackout curtains", task = true)
                    )
                )
            ).map { goalToday(it, checks = setOf("h2:r2"), day = "2026-12-30") },
            onSetDone = { _, _ -> },
            onCreateGoalClick = {},
            onEditGoal = {},
            onDeleteGoal = {}
        )
    }
}
