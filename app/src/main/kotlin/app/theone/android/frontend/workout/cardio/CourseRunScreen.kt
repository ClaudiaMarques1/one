package app.theone.android.frontend.workout.cardio

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.view.WindowCompat
import app.theone.android.backend.database.workout.dto.Intensity
import app.theone.android.backend.database.workout.dto.Scene
import app.theone.android.backend.workout.cardio.CourseRun
import app.theone.android.backend.workout.cardio.formatClock
import app.theone.android.backend.workout.cardio.metricValue
import app.theone.android.backend.workout.cardio.targetText
import app.theone.android.frontend.shared.theme.CourseRunColors
import app.theone.android.frontend.utils.LocalUnits
import kotlin.math.roundToInt

// 5e in the cardio handoff: full screen over a road photo, the same design in light and dark.
// Minimising (keyboard_arrow_down) needs the foreground service - follow-up ticket, so it isn't shown.

private val Tabular = TextStyle(fontFeatureSettings = "tnum")
private val SoftShadow = Shadow(color = Color.Black.copy(alpha = 0.35f), blurRadius = 12f)

@Composable
fun CourseRunScreen(
    run: CourseRun,
    scene: Scene,
    endDialogOpen: Boolean,
    onNextScene: () -> Unit,
    onTogglePause: () -> Unit,
    onSkip: () -> Unit,
    onEnd: () -> Unit,
    onDismissEnd: () -> Unit,
    onConfirmEnd: (save: Boolean) -> Unit,
    onAddFiveMinutes: () -> Unit,
    onCoolDownNow: () -> Unit,
    onAddCoolDownMinutes: () -> Unit,
    onAdjustSpeed: (faster: Boolean) -> Unit
) {
    KeepScreenOnWithLightStatusIcons()
    BackHandler(onBack = onEnd)

    Box(modifier = Modifier.fillMaxSize().background(CourseRunColors.Panel)) {
        Crossfade(targetState = scene, animationSpec = tween(400), label = "scene") { shown ->
            Image(
                painterResource(shown.photo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .background(Brush.verticalGradient(listOf(CourseRunColors.ScrimTop, Color.Transparent)))
        )
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            TopBar(run, onNextScene)
            TimerRow(run)
            ProfileSection(run)
            Spacer(modifier = Modifier.weight(1f))
            BottomPanel(
                run = run,
                onTogglePause = onTogglePause,
                onSkip = onSkip,
                onEnd = onEnd,
                onAddFiveMinutes = onAddFiveMinutes,
                onCoolDownNow = onCoolDownNow,
                onAddCoolDownMinutes = onAddCoolDownMinutes,
                onAdjustSpeed = onAdjustSpeed
            )
        }
    }

    if (endDialogOpen) EndDialog(run, onDismiss = onDismissEnd, onConfirm = onConfirmEnd)
}

/** Keeps the screen on (handover: FLAG_KEEP_SCREEN_ON) and light status icons over the dark scrim. */
@Composable
private fun KeepScreenOnWithLightStatusIcons() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val wasLight = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            view.keepScreenOn = false
            if (wasLight != null) controller.isAppearanceLightStatusBars = wasLight
        }
    }
}

@Composable
private fun TopBar(run: CourseRun, onNextScene: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(modifier = Modifier.size(48.dp))
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(run.course.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(run.activity.icon, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(14.dp))
                Text(run.activity.label, fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
            }
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(CourseRunColors.SceneButton)
                .clickable(onClick = onNextScene),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Landscape, contentDescription = "Change scenery", tint = Color.White)
        }
    }
}

@Composable
private fun TimerRow(run: CourseRun) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, top = 8.dp, end = 20.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            formatClock(run.elapsedSeconds),
            style = Tabular.copy(shadow = SoftShadow),
            fontSize = 48.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.weight(1f)
        )
        Text(
            leftLabel(run, LocalUnits.current.distance),
            style = Tabular.copy(shadow = SoftShadow),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            modifier = Modifier.padding(bottom = 10.dp)
        )
    }
}

@Composable
private fun ProfileSection(run: CourseRun) {
    Column(modifier = Modifier.padding(start = 20.dp, top = 12.dp, end = 20.dp)) {
        Text(
            "COURSE PROFILE",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp,
            color = Color.White,
            style = TextStyle(shadow = SoftShadow)
        )
        SteppedProfile(
            run.segments,
            run.progress,
            modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .height(126.dp)
        )
    }
}

@Composable
private fun BottomPanel(
    run: CourseRun,
    onTogglePause: () -> Unit,
    onSkip: () -> Unit,
    onEnd: () -> Unit,
    onAddFiveMinutes: () -> Unit,
    onCoolDownNow: () -> Unit,
    onAddCoolDownMinutes: () -> Unit,
    onAdjustSpeed: (Boolean) -> Unit
) {
    val intensity = run.step.intensity
    val kmh = run.speed(intensity)
    Column(
        modifier = Modifier
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            // A real backdrop blur isn't available for Compose views; a near-solid panel keeps it readable.
            .background(CourseRunColors.Panel.copy(alpha = 0.88f))
            .padding(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StepChip(run)
            run.interval?.let { (n, of) -> Text("Interval $n of $of", fontSize = 13.sp, color = CourseRunColors.Muted) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Target", fontSize = 13.sp, color = CourseRunColors.Faint)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        run.activity.targetText(intensity, kmh, LocalUnits.current.distance),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    SpeedButton(Icons.Filled.Remove, "Slower", onClick = { onAdjustSpeed(false) })
                    SpeedButton(Icons.Filled.Add, "Faster", onClick = { onAdjustSpeed(true) })
                }
            }
            Text(
                formatClock(run.stepSecondsLeft),
                style = Tabular,
                fontSize = 52.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
        ProgressBar(run.stepProgress)
        Text(nextLabel(run, LocalUnits.current.distance), fontSize = 13.sp, color = CourseRunColors.Muted)
        MetricBar(run, kmh)
        AdjustRow(run, onAddFiveMinutes, onCoolDownNow, onAddCoolDownMinutes)
        Controls(paused = run.paused, onTogglePause = onTogglePause, onSkip = onSkip, onEnd = onEnd)
    }
}

@Composable
private fun StepChip(run: CourseRun) {
    val color = when {
        run.isWarmUp || run.isCoolDown -> Color.White
        run.step.intensity == Intensity.HARD -> CourseRunColors.Accent
        run.step.intensity == Intensity.MODERATE -> CourseRunColors.ModerateChip
        else -> Color.White
    }
    Box(
        modifier = Modifier
            .height(26.dp)
            .background(color, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            run.stepName.uppercase(),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
            color = CourseRunColors.OnAccent
        )
    }
}

@Composable
private fun SpeedButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .border(1.dp, CourseRunColors.PillBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = Color.White, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ProgressBar(progress: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(CourseRunColors.Track)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(6.dp)
                .background(CourseRunColors.Accent)
        )
    }
}

@Composable
private fun MetricBar(run: CourseRun, kmh: Double) {
    Column {
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CourseRunColors.Divider))
        Row(modifier = Modifier.padding(top = 14.dp)) {
            val activity = run.activity
            val (_, distance, _, energy) = LocalUnits.current
            val pace = activity.metricValue(run.step.intensity, kmh, distance)
            val covered = if (activity.hasDistance) twoDecimals(distance.fromKm(run.distanceKm)) else "–"
            Metric(activity.metricLabel, pace, activity.metricUnit(distance), Modifier.weight(1f))
            Metric("Distance", covered, distance.label, Modifier.weight(1f))
            // Needs a connected sensor (handover).
            Metric("Heart rate", "–", "bpm", Modifier.weight(1f))
            Metric("Calories", energy.fromKcal(run.kcal.roundToInt()).toString(), energy.label, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Metric(label: String, value: String, unit: String, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(label, fontSize = 12.sp, color = CourseRunColors.Faint)
        Text(value, style = Tabular, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        Text(unit, fontSize = 11.sp, color = CourseRunColors.Faint)
    }
}

@Composable
private fun AdjustRow(
    run: CourseRun,
    onAddFiveMinutes: () -> Unit,
    onCoolDownNow: () -> Unit,
    onAddCoolDownMinutes: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (run.isCoolDown) {
                AdjustPill(Icons.Filled.MoreTime, "+2 min cool-down", enabled = run.canAddCoolDownMinutes, onClick = onAddCoolDownMinutes)
            } else {
                // 5K / 10K can't be lengthened by time, so +5 min isn't offered there.
                if (!run.course.hasGoal) {
                    AdjustPill(Icons.Filled.MoreTime, "+5 min", enabled = run.canAddFiveMinutes, onClick = onAddFiveMinutes)
                }
                AdjustPill(Icons.Filled.AcUnit, "Cool down now", enabled = run.canCoolDownNow, onClick = onCoolDownNow)
            }
        }
        run.addedLabel?.let { Text(it, fontSize = 12.sp, color = CourseRunColors.Faint) }
    }
}

@Composable
private fun AdjustPill(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    val alpha = if (enabled) 1f else 0.4f
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, CourseRunColors.PillBorder.copy(alpha = 0.28f * alpha), RoundedCornerShape(20.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(start = 12.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = alpha), modifier = Modifier.size(18.dp))
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = alpha))
    }
}

@Composable
private fun Controls(paused: Boolean, onTogglePause: () -> Unit, onSkip: () -> Unit, onEnd: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, top = 2.dp, end = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        RoundControl(Icons.Filled.Stop, "End", 48.dp, CourseRunColors.SecondaryButton, Color.White, onEnd)
        RoundControl(
            if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
            if (paused) "Resume" else "Pause",
            72.dp,
            CourseRunColors.Accent,
            CourseRunColors.OnAccent,
            onTogglePause,
            showLabel = false
        )
        RoundControl(Icons.Filled.SkipNext, "Skip", 48.dp, CourseRunColors.SecondaryButton, Color.White, onSkip)
    }
}

@Composable
private fun RoundControl(
    icon: ImageVector,
    label: String,
    size: Dp,
    background: Color,
    tint: Color,
    onClick: () -> Unit,
    showLabel: Boolean = true
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(background)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(if (size > 60.dp) 36.dp else 24.dp))
        }
        if (showLabel) Text(label, fontSize = 12.sp, color = CourseRunColors.Muted)
    }
}

@Composable
private fun EndDialog(run: CourseRun, onDismiss: () -> Unit, onConfirm: (Boolean) -> Unit) {
    var save by rememberSaveable { mutableStateOf(true) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 312.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(CourseRunColors.Dialog)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                Icons.Filled.StopCircle,
                contentDescription = null,
                tint = CourseRunColors.Accent,
                modifier = Modifier.size(24.dp).align(Alignment.CenterHorizontally)
            )
            Text(
                "End course?",
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Text(endSummary(run, LocalUnits.current.distance), fontSize = 14.sp, lineHeight = 20.sp, color = CourseRunColors.DialogBody)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CourseRunColors.DialogRow)
                    .clickable { save = !save }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Filled.EventAvailable, contentDescription = null, tint = CourseRunColors.DialogBody)
                Text(
                    "Save to Calendar",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = save,
                    onCheckedChange = { save = it },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = CourseRunColors.Accent,
                        checkedThumbColor = CourseRunColors.OnAccent
                    )
                )
            }
            Row(modifier = Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDismiss) { Text("No", color = CourseRunColors.Accent, fontSize = labelSize) }
                Button(
                    onClick = { onConfirm(save) },
                    colors = ButtonDefaults.buttonColors(containerColor = CourseRunColors.Accent, contentColor = CourseRunColors.OnAccent)
                ) {
                    Text("Yes, end", fontSize = labelSize)
                }
            }
        }
    }
}

private val labelSize: TextUnit = 14.sp
