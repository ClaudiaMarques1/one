package app.theone.android.frontend.workout.sessions.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.database.workout.dto.StrengthSet
import app.theone.android.backend.workout.sessions.ActiveExercise
import app.theone.android.backend.workout.sessions.ActiveSet
import app.theone.android.backend.workout.sessions.formatWeightInput
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.DeleteRed
import app.theone.android.frontend.shared.theme.WarmField
import app.theone.android.frontend.shared.theme.WarmHint
import app.theone.android.frontend.shared.theme.WarmMutedIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WorkoutInk
import app.theone.android.frontend.shared.theme.WorkoutSoft
import app.theone.android.frontend.utils.LocalUnits
import app.theone.android.frontend.workout.sessions.previousLabel

private val TabularNumbers = "tnum"
private val ColumnHeaderStyle: TextStyle
    @Composable @ReadOnlyComposable
    get() = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = WarmSecondaryText, letterSpacing = 0.4.sp)

/**
 * The set table: column headers, one row per set, Add set. Shared with session detail's Edit sets (#48),
 * which passes no [onToggleSetDone] - its rows have no tick.
 */
@Composable
internal fun SetTable(
    exercise: ActiveExercise,
    onRepsChange: (Int, String) -> Unit,
    onWeightChange: (Int, String) -> Unit,
    onToggleSetDone: ((Int) -> Unit)?,
    onAddSet: () -> Unit,
    onRemoveSet: (Int) -> Unit
) {
    Column {
        SetGridRow(modifier = Modifier.padding(start = 4.dp, top = 10.dp, end = 4.dp, bottom = 4.dp)) {
            Text("SET", style = ColumnHeaderStyle, textAlign = TextAlign.Center, modifier = Modifier.width(SetColumnWidth))
            Text("PREVIOUS", style = ColumnHeaderStyle, modifier = Modifier.weight(1f))
            val unit = LocalUnits.current.weight.label.uppercase()
            Text(unit, style = ColumnHeaderStyle, textAlign = TextAlign.Center, modifier = Modifier.width(KgColumnWidth))
            Text("REPS", style = ColumnHeaderStyle, textAlign = TextAlign.Center, modifier = Modifier.width(RepsColumnWidth))
            if (onToggleSetDone != null) Spacer(modifier = Modifier.width(TickColumnWidth))
        }
        exercise.sets.forEachIndexed { setIndex, set ->
            SetRow(
                number = setIndex + 1,
                set = set,
                previous = exercise.previous(setIndex),
                onRepsChange = { onRepsChange(setIndex, it) },
                onWeightChange = { onWeightChange(setIndex, it) },
                onToggleDone = onToggleSetDone?.let { toggle -> { toggle(setIndex) } },
                onRemove = { onRemoveSet(setIndex) }
            )
        }
        TextButton(
            onClick = onAddSet,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = WorkoutInk, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add set", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = WorkoutInk)
        }
    }
}

private val SetColumnWidth = 36.dp
private val KgColumnWidth = 72.dp
private val RepsColumnWidth = 64.dp
private val TickColumnWidth = 48.dp

/** The set grid: 36 | flexible | 72 | 64 | 48, 6dp gaps - shared by the column headers and set rows. */
@Composable
private fun SetGridRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SetRow(
    number: Int,
    set: ActiveSet,
    previous: StrengthSet?,
    onRepsChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    onToggleDone: (() -> Unit)?,
    onRemove: () -> Unit
) {
    val rowColor by animateColorAsState(if (set.done) WorkoutSoft else Color.Transparent, tween(150), label = "setRow")
    val fieldColor by animateColorAsState(if (set.done) CardSurface else WarmField, tween(150), label = "setField")
    val tickColor by animateColorAsState(if (set.done) MaterialTheme.colorScheme.primary else WarmField, tween(150), label = "tick")
    var menuOpen by remember { mutableStateOf(false) }
    val unit = LocalUnits.current.weight

    Box {
        SetGridRow(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(rowColor)
                // Long press is the only way to remove a set - the row has no trash icon.
                .combinedClickable(onClick = {}, onLongClickLabel = "Remove set", onLongClick = { menuOpen = true })
                .padding(horizontal = 4.dp, vertical = 3.dp)
        ) {
            Text(
                "$number",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (set.done) WorkoutInk else WarmSecondaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(SetColumnWidth)
            )
            Text(
                previousLabel(previous, unit),
                style = TextStyle(fontSize = 13.sp, color = WarmHint, fontFeatureSettings = TabularNumbers),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            SetField(
                value = set.weightTextIn(unit, previous?.weightKg),
                placeholder = previous?.weightKg?.let { formatWeightInput(it, unit) }.orEmpty(),
                keyboardType = KeyboardType.Decimal,
                fill = fieldColor,
                onValueChange = { text -> if (text.all { it.isDigit() || it == '.' || it == ',' }) onWeightChange(text) },
                modifier = Modifier.width(KgColumnWidth)
            )
            SetField(
                value = set.repsText,
                placeholder = previous?.reps?.toString().orEmpty(),
                keyboardType = KeyboardType.Number,
                fill = fieldColor,
                onValueChange = { text -> if (text.all { it.isDigit() }) onRepsChange(text) },
                modifier = Modifier.width(RepsColumnWidth)
            )
            if (onToggleDone != null) {
                Box(modifier = Modifier.width(TickColumnWidth), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(width = 44.dp, height = 40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tickColor)
                            .clickable(onClick = onToggleDone),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = if (set.done) "Set done" else "Mark set done",
                            tint = if (set.done) MaterialTheme.colorScheme.onPrimary else WarmMutedIcon,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text("Remove set", color = DeleteRed) },
                leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = DeleteRed) },
                onClick = {
                    menuOpen = false
                    onRemove()
                }
            )
        }
    }
}

@Composable
private fun SetField(
    value: String,
    placeholder: String,
    keyboardType: KeyboardType,
    fill: Color,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val textStyle = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = WarmOnSurface,
        textAlign = TextAlign.Center,
        fontFeatureSettings = TabularNumbers
    )
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = textStyle,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(fill),
        decorationBox = { innerTextField ->
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                if (value.isEmpty()) {
                    Text(placeholder, style = textStyle.copy(color = WarmHint), maxLines = 1)
                }
                innerTextField()
            }
        }
    )
}
