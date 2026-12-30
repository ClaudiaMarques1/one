package app.theone.android.frontend.meals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.frontend.shared.GuideInfoButton
import app.theone.android.frontend.shared.GuideSection
import app.theone.android.frontend.shared.theme.MealsColors
import app.theone.android.frontend.shared.theme.WarmButtonOutline
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSurface

/** Meals' top tabs (#60): Food Diary | Recipes - same shape as Diary's Journal | Goals, in Meals green. */
@Composable
internal fun MealsTabRow(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(modifier = Modifier.background(WarmSurface)) {
        Row(modifier = Modifier.fillMaxWidth().height(48.dp).selectableGroup()) {
            labels.forEachIndexed { index, label ->
                val isSelected = index == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(index) }),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        label,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) MealsColors.Deep else WarmIcon,
                        modifier = Modifier.padding(bottom = 13.dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(64.dp)
                            .height(3.dp)
                            .background(
                                if (isSelected) MealsColors.Accent else Color.Transparent,
                                RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                            )
                    )
                }
            }
            GuideInfoButton(if (selected == 0) GuideSection.FOOD_DIARY else GuideSection.RECIPES)
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(WarmCardBorder))
    }
}

/** An outlined segmented choice (40 tall, pill), selected segment in the Meals container green. */
@Composable
internal fun MealsSegmentedControl(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(shape)
            .border(1.dp, WarmButtonOutline, shape)
            .selectableGroup()
    ) {
        labels.forEachIndexed { index, label ->
            if (index > 0) Box(Modifier.width(1.dp).fillMaxHeight().background(WarmButtonOutline))
            val isSelected = index == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if (isSelected) MealsColors.Container else Color.Transparent)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(index) }),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) MealsColors.Deep else WarmOnSurface
                )
            }
        }
    }
}

/** One line of a [MealsDropdown]; [note] says why a disabled one can't be chosen. */
internal data class DropdownChoice(val label: String, val enabled: Boolean = true, val note: String? = null)

/** An outlined dropdown, as tall as a text field, showing [text] (#89). */
@Composable
internal fun MealsDropdown(
    text: String,
    choices: List<DropdownChoice>,
    onSelect: (Int) -> Unit,
    onClickLabel: String,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(shape)
                .border(1.dp, WarmButtonOutline, shape)
                .clickable(onClickLabel = onClickLabel, role = Role.DropdownList) { open = true }
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text,
                fontSize = 15.sp,
                color = WarmOnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = WarmIcon)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            choices.forEachIndexed { index, choice ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(choice.label)
                            choice.note?.let { Text(it, fontSize = 12.sp) }
                        }
                    },
                    enabled = choice.enabled,
                    onClick = {
                        open = false
                        onSelect(index)
                    }
                )
            }
        }
    }
}
