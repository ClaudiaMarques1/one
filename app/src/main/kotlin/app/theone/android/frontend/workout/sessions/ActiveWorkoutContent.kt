package app.theone.android.frontend.workout.sessions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.database.exercise.dao.ExerciseCatalogLoader
import app.theone.android.backend.database.workout.dto.StrengthSet
import app.theone.android.backend.exercise.gifUrlFor
import app.theone.android.backend.exercise.gifUrlsByName
import app.theone.android.backend.workout.sessions.ActiveExercise
import app.theone.android.backend.workout.sessions.ActiveSet
import app.theone.android.backend.workout.sessions.RestState
import app.theone.android.backend.workout.sessions.TemplateUpdate
import app.theone.android.backend.workout.sessions.doneSetCount
import app.theone.android.backend.workout.sessions.hasUnfinishedSets
import app.theone.android.backend.workout.sessions.inDisplayOrder
import app.theone.android.backend.workout.sessions.totalSetCount
import app.theone.android.frontend.shared.theme.DeleteRed
import app.theone.android.frontend.shared.theme.OneTheme
import app.theone.android.frontend.shared.theme.WarmDivider
import app.theone.android.frontend.shared.theme.WarmSurface
import app.theone.android.frontend.workout.sessions.components.ActiveWorkoutHeader
import app.theone.android.frontend.workout.sessions.components.AddExerciseButton
import app.theone.android.frontend.workout.sessions.components.ExerciseCard
import app.theone.android.frontend.workout.sessions.components.FinishDialog
import app.theone.android.frontend.workout.sessions.components.RestBar
import app.theone.android.frontend.workout.sessions.components.RestSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// 1c in the workout redesign handoff. Renders StrengthViewModel's active workout; every change goes
// back through the callbacks, keyed by ActiveExercise.instanceId.

@Composable
fun ActiveWorkoutContent(
    templateName: String,
    startTimeMillis: Long?,
    exercises: List<ActiveExercise>,
    restState: RestState?,
    vibrateOnRestEnd: Boolean,
    onRepsChange: (instanceId: String, setIndex: Int, text: String) -> Unit,
    onWeightChange: (instanceId: String, setIndex: Int, text: String) -> Unit,
    onToggleSetDone: (instanceId: String, setIndex: Int) -> Unit,
    onAddSet: (instanceId: String) -> Unit,
    onRemoveSet: (instanceId: String, setIndex: Int) -> Unit,
    onDuplicateExercise: (instanceId: String) -> Unit,
    onRemoveExercise: (instanceId: String) -> Unit,
    onSetRestSeconds: (instanceId: String, seconds: Int) -> Unit,
    onAdjustRest: (deltaSeconds: Int) -> Unit,
    onEndRest: () -> Unit,
    onAddExerciseClick: () -> Unit,
    onFinish: (TemplateUpdate) -> Unit,
    onDiscard: () -> Unit,
    hasTemplate: Boolean = false
) {
    var restSheetFor by rememberSaveable { mutableStateOf<String?>(null) }
    var showFinishDialog by rememberSaveable { mutableStateOf(false) }
    val displayed = exercises.inDisplayOrder()
    val listState = rememberLazyListState()
    // Catalog GIFs for tapping an exercise's name (#86) - read once per workout, off the main thread.
    val catalogContext = LocalContext.current
    val gifUrls by produceState(emptyMap<String, String>()) {
        value = withContext(Dispatchers.IO) { ExerciseCatalogLoader.load(catalogContext).gifUrlsByName() }
    }
    // A finished exercise moves up (#64). The list otherwise holds on to the first visible card, which
    // leaves the moved card cut off above; when already at the top, stay at the top instead.
    val order = displayed.map { it.instanceId }
    var lastOrder by remember { mutableStateOf(order) }
    if (order != lastOrder) {
        if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) listState.requestScrollToItem(0)
        lastOrder = order
    }
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    val doneSets = exercises.doneSetCount()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmSurface)
    ) {
        ActiveWorkoutHeader(
            templateName = templateName,
            startTimeMillis = startTimeMillis,
            progress = progressLabel(doneSets, exercises.totalSetCount()),
            finishEnabled = doneSets > 0,
            onFinish = {
                // Only ticked sets are logged; the choice is what the template keeps (#48) - no template, no question.
                if (hasTemplate && exercises.hasUnfinishedSets()) showFinishDialog = true else onFinish(TemplateUpdate.KEEP_FULL)
            }
        )
        HorizontalDivider(color = WarmDivider)

        // Edge-to-edge doesn't resize the window for the keyboard: shrink the list (and lift the rest
        // bar) instead, so a focused kg/reps field scrolls above the number pad - same fix as Settings.
        Box(modifier = Modifier.fillMaxSize().imePadding()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                // Extra bottom room while the rest bar floats over the list.
                contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = if (restState != null) 120.dp else 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Done exercises move up, in the order finished; animateItem slides each card to its place (#64).
                items(displayed, key = { it.instanceId }) { exercise ->
                    ExerciseCard(
                        modifier = Modifier.animateItem(),
                        exercise = exercise,
                        gifUrl = gifUrls.gifUrlFor(exercise.name),
                        onRepsChange = { setIndex, text -> onRepsChange(exercise.instanceId, setIndex, text) },
                        onWeightChange = { setIndex, text -> onWeightChange(exercise.instanceId, setIndex, text) },
                        onToggleSetDone = { onToggleSetDone(exercise.instanceId, it) },
                        onAddSet = { onAddSet(exercise.instanceId) },
                        onRemoveSet = { onRemoveSet(exercise.instanceId, it) },
                        onDuplicate = { onDuplicateExercise(exercise.instanceId) },
                        onRemove = { onRemoveExercise(exercise.instanceId) },
                        onRestClick = { restSheetFor = exercise.instanceId }
                    )
                }
                item {
                    AddExerciseButton(onClick = onAddExerciseClick)
                }
                item {
                    TextButton(onClick = { showDiscardDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Discard workout", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = DeleteRed)
                    }
                }
            }

            if (restState != null) {
                RestBar(
                    rest = restState,
                    vibrate = vibrateOnRestEnd,
                    onAdjust = onAdjustRest,
                    onEnd = onEndRest,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                )
            }
        }
    }

    exercises.find { it.instanceId == restSheetFor }?.let { exercise ->
        RestSheet(
            exerciseName = exercise.name,
            selectedSeconds = exercise.restSeconds,
            onSelect = {
                onSetRestSeconds(exercise.instanceId, it)
                restSheetFor = null
            },
            onDismiss = { restSheetFor = null }
        )
    }

    if (showFinishDialog) {
        FinishDialog(
            templateName = templateName,
            doneSets = doneSets,
            totalSets = exercises.totalSetCount(),
            onSave = {
                showFinishDialog = false
                onFinish(it)
            },
            onDismiss = { showFinishDialog = false }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard this workout?") },
            text = { Text("Logged sets will be lost.") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onDiscard()
                }) {
                    Text("Discard", color = DeleteRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Keep going") }
            }
        )
    }
}

@Preview(showBackground = true, name = "Active workout")
@Composable
private fun ActiveWorkoutContentPreview() {
    OneTheme {
        ActiveWorkoutContent(
            templateName = "Push Day",
            startTimeMillis = System.currentTimeMillis() - 125_000,
            exercises = listOf(
                ActiveExercise(
                    name = "Bench Press",
                    sets = listOf(ActiveSet("8", "60", done = true), ActiveSet()),
                    previousSets = listOf(StrengthSet(8, 60.0), StrengthSet(6, 62.5)),
                    instanceId = "a"
                ),
                ActiveExercise(name = "Push-up", sets = listOf(ActiveSet()), restSeconds = 0, instanceId = "b")
            ),
            restState = RestState("Bench Press", 90, System.currentTimeMillis() + 84_000),
            vibrateOnRestEnd = true,
            onRepsChange = { _, _, _ -> },
            onWeightChange = { _, _, _ -> },
            onToggleSetDone = { _, _ -> },
            onAddSet = {},
            onRemoveSet = { _, _ -> },
            onDuplicateExercise = {},
            onRemoveExercise = {},
            onSetRestSeconds = { _, _ -> },
            onAdjustRest = {},
            onEndRest = {},
            onAddExerciseClick = {},
            onFinish = {},
            onDiscard = {}
        )
    }
}
