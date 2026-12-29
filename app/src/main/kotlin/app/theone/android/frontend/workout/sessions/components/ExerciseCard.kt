package app.theone.android.frontend.workout.sessions.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.workout.sessions.ActiveExercise
import app.theone.android.frontend.exercise.ExerciseDemoDialog
import app.theone.android.frontend.shared.dashedBorder
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.DeleteRed
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WorkoutDashedOutline
import app.theone.android.frontend.shared.theme.WorkoutInk
import app.theone.android.frontend.shared.theme.WorkoutSoft
import app.theone.android.frontend.workout.sessions.restLabel

private val CardShape = RoundedCornerShape(20.dp)

@Composable
internal fun ExerciseCard(
    exercise: ActiveExercise,
    gifUrl: String?,
    onRepsChange: (Int, String) -> Unit,
    onWeightChange: (Int, String) -> Unit,
    onToggleSetDone: (Int) -> Unit,
    onAddSet: () -> Unit,
    onRemoveSet: (Int) -> Unit,
    onDuplicate: () -> Unit,
    onRemove: () -> Unit,
    onRestClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(CardSurface)
            .border(1.dp, WarmCardBorder, CardShape)
            .padding(start = 8.dp, top = 14.dp, end = 8.dp, bottom = 8.dp)
    ) {
        ExerciseCardHeader(
            name = exercise.name,
            gifUrl = gifUrl,
            restSeconds = exercise.restSeconds,
            onRestClick = onRestClick,
            onDuplicate = onDuplicate,
            onRemove = onRemove
        )
        SetTable(
            exercise = exercise,
            onRepsChange = onRepsChange,
            onWeightChange = onWeightChange,
            onToggleSetDone = onToggleSetDone,
            onAddSet = onAddSet,
            onRemoveSet = onRemoveSet
        )
    }
}

@Composable
private fun ExerciseCardHeader(
    name: String,
    gifUrl: String?,
    restSeconds: Int,
    onRestClick: () -> Unit,
    onDuplicate: () -> Unit,
    onRemove: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    var showDemo by rememberSaveable { mutableStateOf(false) }
    if (showDemo && gifUrl != null) {
        ExerciseDemoDialog(name = name, gifUrl = gifUrl, onDismiss = { showDemo = false })
    }
    Row(
        modifier = Modifier.padding(start = 8.dp, end = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            name,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = WorkoutInk,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                // A catalog exercise opens its demo GIF (#86); one outside the catalog stays plain text.
                .then(
                    if (gifUrl != null) {
                        Modifier.clickable(onClickLabel = "Show how it's done") { showDemo = true }
                    } else {
                        Modifier
                    }
                )
        )
        Row(
            modifier = Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(WorkoutSoft)
                .clickable(onClickLabel = "Change rest time", onClick = onRestClick)
                .padding(start = 8.dp, end = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Timer, contentDescription = "Rest", tint = WorkoutInk, modifier = Modifier.size(18.dp))
            Text(restLabel(restSeconds), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = WorkoutInk)
        }
        Box {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More options for $name", tint = WarmIcon)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Duplicate", color = WarmOnSurface) },
                    leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = WarmIcon) },
                    onClick = {
                        menuOpen = false
                        onDuplicate()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Remove exercise", color = DeleteRed) },
                    leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = DeleteRed) },
                    onClick = {
                        menuOpen = false
                        onRemove()
                    }
                )
            }
        }
    }
}

@Composable
internal fun AddExerciseButton(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .dashedBorder(WorkoutDashedOutline, 24.dp)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, tint = WorkoutInk, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Add exercise", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = WorkoutInk)
    }
}
