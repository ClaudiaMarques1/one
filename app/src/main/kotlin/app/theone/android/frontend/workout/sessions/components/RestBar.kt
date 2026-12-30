package app.theone.android.frontend.workout.sessions.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.workout.sessions.RestState
import app.theone.android.backend.workout.sessions.RestVibrator
import app.theone.android.backend.workout.sessions.elapsedFraction
import app.theone.android.backend.workout.sessions.isRestCountdownTick
import app.theone.android.backend.workout.sessions.remainingSeconds
import app.theone.android.backend.workout.sessions.restOptionsSeconds
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.OnWorkoutDeep
import app.theone.android.frontend.shared.theme.WarmButtonOutline
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WarmSurface
import app.theone.android.frontend.shared.theme.WorkoutContainer
import app.theone.android.frontend.shared.theme.WorkoutDeep
import app.theone.android.frontend.shared.theme.WorkoutRestProgress
import app.theone.android.frontend.shared.theme.WorkoutRestSecondary
import app.theone.android.frontend.workout.sessions.formatRestRemaining
import app.theone.android.frontend.workout.sessions.restLabel
import kotlinx.coroutines.delay

private val TabularNumbers = "tnum"

/**
 * Floating rest countdown. Ticks on whole seconds from the wall clock. If [vibrate]: a quick tick at
 * 3, 2 and 1 seconds left, and a longer buzz when it reaches 0 and ends the rest.
 */
@Composable
internal fun RestBar(rest: RestState, vibrate: Boolean, onAdjust: (Int) -> Unit, onEnd: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val vibrator = remember(context) { RestVibrator(context) }
    val currentOnEnd by rememberUpdatedState(onEnd)
    val currentVibrate by rememberUpdatedState(vibrate)
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(rest) {
        var lastTick: Int? = null
        while (true) {
            now = System.currentTimeMillis()
            val remaining = rest.remainingSeconds(now)
            if (remaining <= 0) {
                // No buzz when coming back long after the rest ran out.
                if (currentVibrate && now - rest.endsAtMillis < 2000) vibrator.end()
                currentOnEnd()
                break
            }
            if (currentVibrate && isRestCountdownTick(remaining) && remaining != lastTick) vibrator.tick()
            lastTick = remaining
            delay((rest.endsAtMillis - now).mod(1000L).takeIf { it > 0 } ?: 1000L)
        }
    }
    val progress by animateFloatAsState(rest.elapsedFraction(now), tween(1000, easing = LinearEasing), label = "restProgress")
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(20.dp, shape, ambientColor = WorkoutDeep, spotColor = WorkoutDeep)
            .clip(shape)
            .background(WorkoutDeep)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Rest · ${rest.exerciseName}",
                    fontSize = 12.sp,
                    color = WorkoutRestSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    formatRestRemaining(rest.remainingSeconds(now)),
                    style = TextStyle(
                        fontSize = 28.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OnWorkoutDeep,
                        fontFeatureSettings = TabularNumbers
                    )
                )
            }
            RestAdjustButton("-30") { onAdjust(-30) }
            RestAdjustButton("+30") { onAdjust(30) }
            Button(
                onClick = onEnd,
                modifier = Modifier.height(40.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = OnWorkoutDeep, contentColor = WorkoutDeep)
            ) {
                Text("Skip", fontWeight = FontWeight.SemiBold)
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(progress)
                .height(4.dp)
                .background(WorkoutRestProgress)
        )
    }
}

@Composable
private fun RestAdjustButton(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.height(40.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        border = BorderStroke(1.dp, OnWorkoutDeep.copy(alpha = 0.35f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = OnWorkoutDeep)
    ) {
        Text(label, style = TextStyle(fontFeatureSettings = TabularNumbers))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RestSheet(exerciseName: String, selectedSeconds: Int, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = WarmSurface
    ) {
        Column(modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) {
            Text("Rest timer", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = WarmOnSurface)
            Text("$exerciseName · starts when you tick a set", fontSize = 14.sp, color = WarmSecondaryText)
            Spacer(modifier = Modifier.height(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                restOptionsSeconds.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { seconds ->
                            val selected = seconds == selectedSeconds
                            val shape = RoundedCornerShape(14.dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clip(shape)
                                    .background(if (selected) WorkoutContainer else CardSurface)
                                    .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else WarmButtonOutline, shape)
                                    .clickable { onSelect(seconds) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    restLabel(seconds),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) WorkoutDeep else WarmOnSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
