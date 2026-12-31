package app.theone.android.frontend.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.frontend.shared.theme.CardioColors
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WorkoutAccent
import app.theone.android.frontend.shared.theme.WorkoutContainer

// The left rail and search field the Cardio and Mobility tabs share (5a, 7a).

/** 104dp of choices with a 1dp divider after it; [selected] null leaves all unselected, as during a search. */
@Composable
fun <T> WorkoutRail(items: List<T>, selected: T?, label: (T) -> String, icon: (T) -> ImageVector, onSelect: (T) -> Unit) {
    Column(
        modifier = Modifier
            .width(104.dp)
            .fillMaxHeight()
            .background(CardioColors.Rail)
            .padding(vertical = 8.dp)
    ) {
        items.forEach { item ->
            val isSelected = item == selected
            Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isSelected) WorkoutContainer else CardioColors.Rail, RoundedCornerShape(12.dp))
                        .clickable { onSelect(item) }
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val ink = if (isSelected) CardioColors.SelectedRailInk else CardioColors.RailInk
                    Icon(icon(item), contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
                    Text(
                        label(item),
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = ink,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
                if (isSelected) {
                    // 3dp bar on the rail's left edge.
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(vertical = 8.dp)
                            .height(28.dp)
                            .width(3.dp)
                            .background(WorkoutAccent, RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                    )
                }
            }
        }
    }
    Box(
        modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(CardioColors.RailBorder)
    )
}

@Composable
fun WorkoutSearchField(query: String, onQueryChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 8.dp)
            .fillMaxWidth()
            .height(44.dp)
            .background(CardioColors.Search, RoundedCornerShape(22.dp))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = WarmIcon, modifier = Modifier.size(20.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) Text("Search", fontSize = 15.sp, color = WarmSecondaryText)
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = 15.sp, color = WarmOnSurface),
                cursorBrush = SolidColor(WorkoutAccent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
