package app.theone.android.frontend.workout.planner.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.database.workout.dto.WorkoutTemplate
import app.theone.android.frontend.shared.theme.CalendarColors

private val C = CalendarColors
private val ChipShape = RoundedCornerShape(8.dp)

/** Weekday row's workout menu: a filled chip when a workout is set, an outlined "Rest" chip otherwise. */
@Composable
internal fun TemplateDropdown(
    templates: List<WorkoutTemplate>,
    selected: WorkoutTemplate?,
    allowRest: Boolean,
    label: String,
    onSelect: (WorkoutTemplate?) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .defaultMinSize(minWidth = 104.dp)
                .height(32.dp)
                .clip(ChipShape)
                .background(if (selected != null) C.WorkoutTint else C.Card)
                .border(BorderStroke(1.dp, if (selected != null) C.WorkoutTint else C.OutlineButton), ChipShape)
                .clickable(role = Role.DropdownList, onClickLabel = "Choose $label") { open = true }
                .padding(start = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                selected?.name ?: "Rest",
                modifier = Modifier.weight(1f, fill = false).widthIn(max = IntrinsicWidthCap),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (selected != null) C.WorkoutInk else C.SecondaryText
                )
            )
            Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, tint = if (selected != null) C.WorkoutInk else C.IconTint)
        }
        TemplateMenu(open = open, templates = templates, allowRest = allowRest, onDismiss = { open = false }) {
            onSelect(it)
            open = false
        }
    }
}

/** Split order row: the template name as plain text with a drop-down arrow. */
@Composable
internal fun OrderTemplateMenu(
    templates: List<WorkoutTemplate>,
    selected: WorkoutTemplate?,
    label: String,
    modifier: Modifier,
    onSelect: (WorkoutTemplate) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(ChipShape)
                .clickable(role = Role.DropdownList, onClickLabel = "Choose $label") { open = true }
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                selected?.name ?: "Choose a workout",
                modifier = Modifier.weight(1f, fill = false),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(fontSize = 15.sp, color = if (selected != null) C.OnSurface else C.SecondaryText)
            )
            Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, tint = C.IconTint)
        }
        TemplateMenu(open = open, templates = templates, allowRest = false, onDismiss = { open = false }) { template ->
            template?.let(onSelect)
            open = false
        }
    }
}

@Composable
private fun TemplateMenu(
    open: Boolean,
    templates: List<WorkoutTemplate>,
    allowRest: Boolean,
    onDismiss: () -> Unit,
    onSelect: (WorkoutTemplate?) -> Unit
) {
    DropdownMenu(expanded = open, onDismissRequest = onDismiss, containerColor = C.Card) {
        templates.forEach { template ->
            DropdownMenuItem(text = { Text(template.name, color = C.OnSurface) }, onClick = { onSelect(template) })
        }
        if (allowRest) {
            DropdownMenuItem(text = { Text("Rest", color = C.SecondaryText) }, onClick = { onSelect(null) })
        }
    }
}

/** Long template names stop growing the weekday chip past this. */
private val IntrinsicWidthCap = 140.dp
