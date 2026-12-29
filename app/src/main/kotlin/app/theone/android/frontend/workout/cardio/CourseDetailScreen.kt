package app.theone.android.frontend.workout.cardio

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.database.workout.dto.Scene
import app.theone.android.backend.database.workout.dto.isValidStepGoal
import app.theone.android.backend.workout.cardio.CourseDetail
import app.theone.android.backend.workout.cardio.CourseStep
import app.theone.android.backend.workout.cardio.formatClock
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmDivider
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WarmSurface
import app.theone.android.frontend.shared.theme.WorkoutAccent
import app.theone.android.frontend.shared.theme.WorkoutInk
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// 5b / 5d in the cardio handoff.

private val CardShape = RoundedCornerShape(20.dp)

@Composable
fun CourseDetailScreen(
    detail: CourseDetail?,
    endMessage: String?,
    onEndMessageShown: () -> Unit,
    onBack: () -> Unit,
    onSelectScene: (Scene) -> Unit,
    // Steps course (#108): the typed goal - saved while valid - and the − / + buttons. Start gets the goal on screen.
    onStepGoalChange: (Int) -> Unit = {},
    onLowerStepGoal: () -> Unit = {},
    onRaiseStepGoal: () -> Unit = {},
    onStart: (stepGoal: Int?) -> Unit
) {
    // What's typed, reset whenever the saved goal changes (− / +, or a valid number saved).
    var goalText by remember(detail?.stepGoal) { mutableStateOf(detail?.stepGoal?.toString().orEmpty()) }
    val typedGoal = goalText.toIntOrNull()
    val goalValid = detail?.stepGoal == null || (typedGoal != null && isValidStepGoal(typedGoal))
    val snackbar = remember { SnackbarHostState() }
    // After a course ends: `Saved to Calendar · Today` / `Course ended · not saved`, at the top, 3 s.
    LaunchedEffect(endMessage) {
        if (endMessage == null) return@LaunchedEffect
        // Cleared only after it's gone: clearing first would change the key and cancel this effect.
        launch { snackbar.showSnackbar(endMessage) }
        delay(3000)
        snackbar.currentSnackbarData?.dismiss()
        onEndMessageShown()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmSurface)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = WarmOnSurface)
                }
                Spacer(modifier = Modifier.weight(1f))
                // Menu not designed yet (handover 5b).
                IconButton(onClick = {}, enabled = false) {
                    Icon(Icons.Filled.MoreVert, contentDescription = null, tint = WarmIcon)
                }
            }
            if (detail != null) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TitleBlock(detail)
                    if (detail.stepGoal != null) {
                        StepGoalCard(
                            text = goalText,
                            valid = goalValid,
                            onTextChange = { typed ->
                                goalText = typed
                                typed.toIntOrNull()?.let(onStepGoalChange)
                            },
                            onLower = onLowerStepGoal,
                            onRaise = onRaiseStepGoal
                        )
                    }
                    ProfileCard(detail)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile("Duration", detail.stats.duration, Modifier.weight(1f))
                        StatTile("Intervals", detail.stats.intervals, Modifier.weight(1f))
                        StatTile("Hard time", detail.stats.hardTime, Modifier.weight(1f))
                    }
                    SectionLabel("Scenery")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Scene.entries.forEach { scene ->
                            SceneTile(
                                scene = scene,
                                selected = scene == detail.scene,
                                onClick = { onSelectScene(scene) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    SectionLabel("Steps")
                    StepsCard(detail.steps)
                    Text(
                        "Targets are starting points. You can change speed, incline or level during the session.",
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = WarmSecondaryText,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
                HorizontalDivider(color = WarmDivider)
                Button(
                    onClick = { onStart(typedGoal.takeIf { detail.stepGoal != null }) },
                    enabled = goalValid,
                    shape = RoundedCornerShape(26.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    modifier = Modifier
                        .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 20.dp)
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Start course", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.TopCenter)) { Snackbar(it) }
    }
}

@Composable
private fun TitleBlock(detail: CourseDetail) {
    Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(detail.activity.icon, contentDescription = null, tint = WorkoutInk, modifier = Modifier.size(18.dp))
            Text(detail.activity.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = WorkoutInk)
        }
        Text(detail.course.name, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = WarmOnSurface)
        Text(detail.course.description, fontSize = 14.sp, lineHeight = 20.sp, color = WarmSecondaryText)
    }
}

@Composable
private fun ProfileCard(detail: CourseDetail) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(CardSurface)
            .border(1.dp, WarmCardBorder, CardShape)
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 12.dp)
    ) {
        ProfileBars(
            detail.plan.segments,
            gap = 2.dp,
            corner = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
        )
        Row(modifier = Modifier.padding(top = 8.dp)) {
            Text("0:00", fontSize = 12.sp, color = WarmSecondaryText, modifier = Modifier.weight(1f))
            Text(formatClock(detail.plan.totalSeconds), fontSize = 12.sp, color = WarmSecondaryText)
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(CardSurface)
            .border(1.dp, WarmCardBorder, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Text(label, fontSize = 12.sp, color = WarmSecondaryText)
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = WarmOnSurface, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = WarmSecondaryText,
        modifier = Modifier.padding(start = 8.dp, top = 8.dp)
    )
}

@Composable
private fun SceneTile(scene: Scene, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .border(3.dp, if (selected) WorkoutAccent else Color.Transparent, RoundedCornerShape(14.dp))
                .padding(if (selected) 3.dp else 0.dp)
                .clip(RoundedCornerShape(if (selected) 11.dp else 14.dp))
        ) {
            Image(
                painterResource(scene.photo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .padding(6.dp)
                    .size(28.dp)
                    .background(Color.Black.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(scene.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
        Text(
            scene.label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) WarmOnSurface else WarmSecondaryText,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun StepsCard(steps: List<CourseStep>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(CardSurface)
            .border(1.dp, WarmCardBorder, CardShape)
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        steps.forEachIndexed { index, step ->
            if (index > 0) HorizontalDivider(color = WarmDivider)
            StepRow(step)
            if (step.parts.isNotEmpty()) {
                Row(modifier = Modifier.padding(start = 24.dp, bottom = 8.dp).height(IntrinsicSize.Min)) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .fillMaxHeight()
                            .background(WarmDivider)
                    )
                    Column(modifier = Modifier.padding(start = 12.dp)) { step.parts.forEach { StepRow(it) } }
                }
            }
        }
    }
}

@Composable
private fun StepRow(step: CourseStep) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (step.parts.isEmpty()) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(intensityColor(step.intensity), CircleShape)
                    .border(1.dp, WarmCardBorder, CircleShape)
            )
        } else {
            Box(modifier = Modifier.size(12.dp).background(WorkoutAccent, CircleShape))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(step.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = WarmOnSurface)
            if (step.target.isNotEmpty()) Text(step.target, fontSize = 13.sp, color = WarmSecondaryText)
        }
        Text(step.time, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = WarmOnSurface)
    }
}
