package app.theone.android.frontend.diary.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.R
import app.theone.android.backend.diary.goals.CheckItem
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.DiaryAccent
import app.theone.android.frontend.shared.theme.WarmButtonOutline
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText

// The tick boxes of a goal (#137), in the shopping list's style. Home's Goals card uses the same box in its own colours.

/** "Drink water · 7:30 AM", or just the name for a task or a habit without times. */
internal fun CheckItem.label(is24Hour: Boolean): String = time?.let { "$name · ${it.timeLabel(is24Hour)}" } ?: name

/** Only the box: the row around it takes the tap. */
@Composable
internal fun TickBox(done: Boolean, fill: Color, empty: Color, outline: Color, tick: Color) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(shape)
            .background(if (done) fill else empty)
            .border(2.dp, if (done) fill else outline, shape),
        contentAlignment = Alignment.Center
    ) {
        if (done) Icon(Icons.Filled.Check, contentDescription = null, tint = tick, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun DiaryTickBox(done: Boolean) = TickBox(
    done = done,
    fill = DiaryAccent,
    empty = CardSurface,
    outline = WarmButtonOutline,
    tick = MaterialTheme.colorScheme.onPrimary
)

/** A goal's habits and tasks: one row each, or the name with a box per time when a habit has several times. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GoalTicks(items: List<CheckItem>, is24Hour: Boolean, onSetDone: (CheckItem, Boolean) -> Unit) {
    items.groupBy { it.habitId }.values.forEach { ticks ->
        if (ticks.size == 1) {
            TickRow(ticks.single(), is24Hour, onSetDone)
        } else {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                Text(ticks.first().name, fontSize = 15.sp, color = WarmOnSurface)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ticks.forEach { TimeTick(it, is24Hour, onSetDone) }
                }
            }
        }
    }
}

@Composable
private fun TickRow(item: CheckItem, is24Hour: Boolean, onSetDone: (CheckItem, Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = item.done, role = Role.Checkbox, onValueChange = { onSetDone(item, it) })
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DiaryTickBox(item.done)
        TickText(item.label(is24Hour), item.done, Modifier.weight(1f))
        if (item.task) Text(stringResource(R.string.goal_task), fontSize = 13.sp, color = WarmSecondaryText)
    }
}

@Composable
private fun TimeTick(item: CheckItem, is24Hour: Boolean, onSetDone: (CheckItem, Boolean) -> Unit) {
    val label = item.label(is24Hour)
    Row(
        modifier = Modifier
            .toggleable(value = item.done, role = Role.Checkbox, onValueChange = { onSetDone(item, it) })
            // Read out with the habit's name; the box itself only shows the time.
            .semantics { contentDescription = label }
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DiaryTickBox(item.done)
        TickText(item.time?.timeLabel(is24Hour).orEmpty(), item.done)
    }
}

@Composable
private fun TickText(text: String, done: Boolean, modifier: Modifier = Modifier) {
    Text(
        text,
        fontSize = 15.sp,
        color = if (done) WarmSecondaryText else WarmOnSurface,
        textDecoration = if (done) TextDecoration.LineThrough else null,
        modifier = modifier
    )
}
