package app.theone.android.frontend.workout.mobility

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.database.workout.dto.MobilityMove
import app.theone.android.backend.database.workout.dto.MobilityRoutine
import app.theone.android.backend.workout.mobility.countLabel
import app.theone.android.backend.workout.mobility.noun
import app.theone.android.frontend.shared.BackTopBar
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.CardioColors
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WarmSurface
import app.theone.android.frontend.shared.theme.WorkoutContainer
import app.theone.android.frontend.shared.theme.WorkoutInk

// 7c / 7d in the mobility handoff. Start routine and the bookmark wait: what they open isn't designed yet (#111).

/** [routine] is null for the moment it takes to read the bundled routines. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MobilityRoutineScreen(routine: MobilityRoutine?, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmSurface)
    ) {
        BackTopBar(title = "", onBack = onBack)
        if (routine == null) return@Column
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(routine.category.icon, contentDescription = null, tint = WorkoutInk, modifier = Modifier.size(18.dp))
                    Text(routine.category.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = WorkoutInk)
                }
                Text(
                    routine.name,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.3).sp,
                    color = WarmOnSurface
                )
                Text(routine.description, fontSize = 14.sp, lineHeight = 20.sp, color = WarmSecondaryText)
                FlowRow(
                    modifier = Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("${routine.minutes} min", routine.level, routine.countLabel()).forEach { Tag(it) }
                }
            }
            Text(
                routine.category.noun.replaceFirstChar { it.uppercase() },
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = WarmSecondaryText,
                modifier = Modifier.padding(start = 8.dp, top = 8.dp, end = 8.dp)
            )
            val shape = RoundedCornerShape(20.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardSurface, shape)
                    .border(1.dp, WarmCardBorder, shape)
            ) {
                routine.moves.forEachIndexed { index, move ->
                    if (index > 0) HorizontalDivider(color = WarmCardBorder)
                    MoveRow(index + 1, move)
                }
            }
        }
    }
}

@Composable
private fun Tag(text: String) {
    Box(
        modifier = Modifier
            .height(30.dp)
            .background(CardioColors.Chip, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = WarmOnSurface)
    }
}

@Composable
private fun MoveRow(number: Int, move: MobilityMove) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(WorkoutContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("$number", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = WorkoutInk)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(move.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = WarmOnSurface)
            Text(move.cue, fontSize = 13.sp, color = WarmSecondaryText)
        }
        Text(
            move.hold,
            style = TextStyle(fontFeatureSettings = "tnum"),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = WarmOnSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(max = 96.dp)
        )
    }
}
