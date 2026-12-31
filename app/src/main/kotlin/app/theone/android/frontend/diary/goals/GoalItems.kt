package app.theone.android.frontend.diary.goals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.R
import app.theone.android.backend.diary.goals.CheckItem
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText

// A goal's habits and tasks (#137): no boxes (user, 2026-12-30) - a row darkens under the finger and is struck through once
// done; tapping it again undoes it. Home's Goals card uses the same row in its own colours.

/** "Drink water · 7:30 AM", or just the name for a task or a habit without times. */
internal fun CheckItem.label(is24Hour: Boolean): String = time?.let { "$name · ${it.timeLabel(is24Hour)}" } ?: name

// The usual press effect is 10%, too faint to be the only sign of a tap.
private val PressAlpha = RippleAlpha(pressedAlpha = 0.24f, focusedAlpha = 0.24f, draggedAlpha = 0.24f, hoveredAlpha = 0.08f)

/** What is tapped to mark something done. Screen readers still hear it as a checkbox, so done or not is read out. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DoneRow(
    done: Boolean,
    onSetDone: (Boolean) -> Unit,
    pressColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalRippleConfiguration provides RippleConfiguration(pressColor, PressAlpha)) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = modifier
                .clip(RoundedCornerShape(8.dp))
                .toggleable(value = done, role = Role.Checkbox, onValueChange = onSetDone)
                .heightIn(min = 48.dp)
                .padding(horizontal = 8.dp)
        ) { content() }
    }
}

@Composable
internal fun DoneText(
    text: String,
    done: Boolean,
    color: Color,
    doneColor: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE
) {
    Text(
        text,
        fontSize = 15.sp,
        color = if (done) doneColor else color,
        textDecoration = if (done) TextDecoration.LineThrough else null,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/** One row per habit or task, or the name above its times when a habit has several: each time is tapped on its own. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GoalItems(items: List<CheckItem>, is24Hour: Boolean, onSetDone: (CheckItem, Boolean) -> Unit) {
    items.groupBy { it.habitId }.values.forEach { times ->
        if (times.size == 1) {
            ItemRow(times.single(), is24Hour, onSetDone)
        } else {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                GoalText(times.first().name, done = times.all { it.done }, Modifier.padding(horizontal = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    times.forEach { TimeItem(it, is24Hour, onSetDone) }
                }
            }
        }
    }
}

@Composable
private fun ItemRow(item: CheckItem, is24Hour: Boolean, onSetDone: (CheckItem, Boolean) -> Unit) {
    DoneRow(item.done, { onSetDone(item, it) }, pressColor = WarmOnSurface, modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            GoalText(item.label(is24Hour), item.done, Modifier.weight(1f))
            if (item.task) Text(stringResource(R.string.goal_task), fontSize = 13.sp, color = WarmSecondaryText)
        }
    }
}

@Composable
private fun TimeItem(item: CheckItem, is24Hour: Boolean, onSetDone: (CheckItem, Boolean) -> Unit) {
    val label = item.label(is24Hour)
    DoneRow(
        item.done,
        { onSetDone(item, it) },
        pressColor = WarmOnSurface,
        // Read out with the habit's name; the screen only shows the time.
        modifier = Modifier.semantics { contentDescription = label }
    ) {
        GoalText(item.time?.timeLabel(is24Hour).orEmpty(), item.done)
    }
}

@Composable
private fun GoalText(text: String, done: Boolean, modifier: Modifier = Modifier) =
    DoneText(text, done, color = WarmOnSurface, doneColor = WarmSecondaryText, modifier = modifier)
