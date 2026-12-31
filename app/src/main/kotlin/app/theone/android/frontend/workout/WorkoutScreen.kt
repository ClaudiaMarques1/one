package app.theone.android.frontend.workout

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.theone.android.backend.database.exercise.dto.Exercise
import app.theone.android.backend.database.workout.dto.StrengthSession
import app.theone.android.backend.database.workout.dto.WorkoutTemplate
import app.theone.android.backend.settings.SettingsViewModel
import app.theone.android.backend.workout.cardio.CardioViewModel
import app.theone.android.backend.workout.lastDoneByTemplate
import app.theone.android.backend.workout.mobility.MobilityViewModel
import app.theone.android.backend.workout.planner.PlanOptions
import app.theone.android.backend.workout.sessions.StrengthViewModel
import app.theone.android.backend.workout.templates.WorkoutTemplateViewModel
import app.theone.android.frontend.exercise.ExercisePickerDialog
import app.theone.android.frontend.settings.WorkoutSettingsSection
import app.theone.android.frontend.settings.settingsViewModel
import app.theone.android.frontend.shared.ErrorBanner
import app.theone.android.frontend.utils.LocalUnits
import app.theone.android.frontend.workout.cardio.CardioListContent
import app.theone.android.frontend.workout.cardio.cardioViewModel
import app.theone.android.frontend.workout.mobility.MobilityListContent
import app.theone.android.frontend.workout.mobility.mobilityViewModel
import app.theone.android.frontend.workout.sessions.ActiveWorkoutContent
import app.theone.android.frontend.workout.sessions.ActiveWorkoutPanel
import app.theone.android.frontend.workout.sessions.ActiveWorkoutSheet
import app.theone.android.frontend.workout.sessions.MusicPanel
import app.theone.android.frontend.workout.sessions.components.NotesCard
import app.theone.android.frontend.workout.templates.TemplateBuilderContent
import app.theone.android.notifications.WorkoutDoNotDisturb

// Split across WorkoutHomeContent.kt / templates/TemplateBuilderContent.kt /
// sessions/ActiveWorkoutContent.kt
// (see .claude/rules/architecture.md) - this file is just the entry point + mode dispatch.

/**
 * The Workout tab's [StrengthViewModel] (the active workout lives in its SavedStateHandle). Session
 * detail passes the Workout back-stack entry as [owner] so Repeat starts the workout in this same one.
 */
@Composable
fun strengthViewModel(owner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current)): StrengthViewModel = viewModel(
    viewModelStoreOwner = owner,
    factory = viewModelFactory {
        initializer { StrengthViewModel(savedStateHandle = createSavedStateHandle()) }
    }
)

@Composable
fun WorkoutScreen(
    onOpenSession: (StrengthSession) -> Unit = {},
    // Home's Start (#82): the planned template to start straight away, or the cardio activity to open (#114),
    // then cleared with onStartHandled.
    startTemplateId: String? = null,
    onStartHandled: () -> Unit = {},
    templateViewModel: WorkoutTemplateViewModel = viewModel(),
    strengthViewModel: StrengthViewModel = strengthViewModel(),
    settingsViewModel: SettingsViewModel = settingsViewModel(),
    // Cardio tab (#85): opens a course detail.
    onOpenCourse: (String) -> Unit = {},
    cardioViewModel: CardioViewModel = cardioViewModel(),
    // Mobility tab (#111): opens a routine.
    onOpenRoutine: (String) -> Unit = {},
    mobilityViewModel: MobilityViewModel = mobilityViewModel(),
    // The workout bar (#124) sits in OneNavHost, in the main bar's place; the sheet it opens is shown here.
    activePanel: ActiveWorkoutPanel? = null,
    onClosePanel: () -> Unit = {},
    onBackDuringWorkout: () -> Unit = {}
) {
    val cardioList by cardioViewModel.list.collectAsState()
    val mobilityList by mobilityViewModel.list.collectAsState()
    val cardioError by cardioViewModel.cardioError.collectAsState()
    val cardioSessions by cardioViewModel.sessions.collectAsState()
    var selectedTab by rememberSaveable { mutableStateOf(WorkoutTab.STRENGTH) }
    val templates by templateViewModel.templates.collectAsState()
    val sessions by strengthViewModel.sessions.collectAsState()
    val draftName by templateViewModel.draftName.collectAsState()
    val draftDescription by templateViewModel.draftDescription.collectAsState()
    val draftExercises by templateViewModel.draftExercises.collectAsState()
    val editingTemplate by templateViewModel.editingTemplate.collectAsState()
    val activeTemplateName by strengthViewModel.activeTemplateName.collectAsState()
    val activeTemplateId by strengthViewModel.activeTemplateId.collectAsState()
    val sessionStartTimeMillis by strengthViewModel.sessionStartTimeMillis.collectAsState()
    val currentExercises by strengthViewModel.currentExercises.collectAsState()
    val restState by strengthViewModel.restState.collectAsState()
    val notes by strengthViewModel.notes.collectAsState()
    val vibrateOnRestEnd by settingsViewModel.vibrateOnRestEnd.collectAsState()
    val dndDuringWorkout by settingsViewModel.dndDuringWorkout.collectAsState()
    // Settings -> Workout -> Default rest timer (#93): rest for exercises added from the picker.
    val defaultRestSeconds by settingsViewModel.defaultRestSeconds.collectAsState()
    val workoutError by strengthViewModel.workoutError.collectAsState()
    val templateError by templateViewModel.templateError.collectAsState()

    var isBuildingTemplate by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var showActiveWorkoutPicker by remember { mutableStateOf(false) }
    var pendingStartTemplate by remember { mutableStateOf<WorkoutTemplate?>(null) }

    // Do Not Disturb during a workout (#65): on while one runs (if the setting is on), back to how it was
    // once it's finished or discarded. The setting's initial false doesn't restore mid-workout - that
    // would flicker DND off when coming back to this tab; turning the setting off restores from Settings.
    val context = LocalContext.current
    val workoutDnd = remember(context) { WorkoutDoNotDisturb(context) }
    val workoutActive = activeTemplateName.isNotEmpty()

    val weightUnit = LocalUnits.current.weight

    // A plain Back would drop this tab's entry and the running workout with it.
    BackHandler(enabled = workoutActive, onBack = onBackDuringWorkout)

    // Waits for the templates to load; a workout already running is kept, never replaced.
    LaunchedEffect(startTemplateId, templates) {
        val id = startTemplateId ?: return@LaunchedEffect
        PlanOptions.activityOf(id)?.let { activity ->
            if (!workoutActive) {
                cardioViewModel.selectActivity(activity)
                selectedTab = WorkoutTab.CARDIO
            }
            onStartHandled()
            return@LaunchedEffect
        }
        val template = templates.firstOrNull { it.id == id }
        if (template == null && templates.isEmpty()) return@LaunchedEffect
        if (template != null && !workoutActive) strengthViewModel.startSessionFromTemplate(template)
        onStartHandled()
    }

    LaunchedEffect(workoutActive, dndDuringWorkout) {
        if (!workoutActive) {
            workoutDnd.restore()
        } else if (dndDuringWorkout) {
            workoutDnd.turnOn()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            activeTemplateName.isNotEmpty() -> {
                ActiveWorkoutContent(
                    templateName = activeTemplateName,
                    startTimeMillis = sessionStartTimeMillis,
                    exercises = currentExercises,
                    restState = restState,
                    vibrateOnRestEnd = vibrateOnRestEnd,
                    onRepsChange = strengthViewModel::updateSetReps,
                    onWeightChange = { id, index, text -> strengthViewModel.updateSetWeight(id, index, text, weightUnit) },
                    onToggleSetDone = strengthViewModel::toggleSetDone,
                    onAddSet = strengthViewModel::addSet,
                    onRemoveSet = strengthViewModel::removeSet,
                    onDuplicateExercise = strengthViewModel::duplicateExercise,
                    onRemoveExercise = strengthViewModel::removeExercise,
                    onSetRestSeconds = strengthViewModel::setRestSeconds,
                    onAdjustRest = strengthViewModel::adjustRest,
                    onEndRest = strengthViewModel::endRest,
                    onAddExerciseClick = { showActiveWorkoutPicker = true },
                    onFinish = strengthViewModel::finishSession,
                    onDiscard = strengthViewModel::discardSession,
                    hasTemplate = activeTemplateId.isNotEmpty()
                )
            }
            isBuildingTemplate -> {
                TemplateBuilderContent(
                    name = draftName,
                    description = draftDescription,
                    exercises = draftExercises,
                    isEditing = editingTemplate != null,
                    onNameChange = { templateViewModel.updateDraftName(it) },
                    onDescriptionChange = { templateViewModel.updateDraftDescription(it) },
                    onAddExercisesClick = { showPicker = true },
                    onRemoveExercise = { templateViewModel.removeDraftExercise(it) },
                    onMoveExercise = templateViewModel::moveDraftExercise,
                    onCancel = {
                        templateViewModel.clearDraft()
                        isBuildingTemplate = false
                    },
                    onSave = {
                        templateViewModel.saveDraftTemplate()
                        isBuildingTemplate = false
                    }
                )
            }
            else -> Column(modifier = Modifier.fillMaxSize()) {
                WorkoutTabRow(selected = selectedTab, onSelect = { selectedTab = it })
                if (selectedTab == WorkoutTab.CARDIO) {
                    CardioListContent(
                        state = cardioList,
                        onSelectActivity = cardioViewModel::selectActivity,
                        onQueryChange = cardioViewModel::setQuery,
                        onShorten = cardioViewModel::shorten,
                        onLengthen = cardioViewModel::lengthen,
                        onOpenCourse = onOpenCourse
                    )
                } else if (selectedTab == WorkoutTab.MOBILITY) {
                    MobilityListContent(
                        state = mobilityList,
                        onSelectCategory = mobilityViewModel::selectCategory,
                        onQueryChange = mobilityViewModel::setQuery,
                        onOpenRoutine = onOpenRoutine
                    )
                } else {
                    WorkoutHomeContent(
                        templates = templates,
                        sessions = sessions,
                        onCreateTemplateClick = { isBuildingTemplate = true },
                        onStartClick = { pendingStartTemplate = it },
                        onEditTemplate = {
                            templateViewModel.startEditingTemplate(it)
                            isBuildingTemplate = true
                        },
                        onDeleteTemplate = { templateViewModel.deleteTemplate(it) },
                        onOpenSession = onOpenSession,
                        cardioSessions = cardioSessions
                    )
                }
            }
        }

        ErrorBanner(
            message = workoutError ?: templateError ?: cardioError,
            onDismiss = {
                strengthViewModel.clearWorkoutError()
                templateViewModel.clearTemplateError()
                cardioViewModel.clearCardioError()
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    if (workoutActive) {
        when (activePanel) {
            ActiveWorkoutPanel.NOTES -> ActiveWorkoutSheet(title = "Notes", onDismiss = onClosePanel) {
                NotesCard(notes = notes, onNotesChange = strengthViewModel::updateNotes, showTitle = false, minLines = 5)
            }
            ActiveWorkoutPanel.MUSIC -> ActiveWorkoutSheet(title = "Music", onDismiss = onClosePanel) {
                val musicApp by settingsViewModel.musicApp.collectAsState()
                MusicPanel(storedApp = musicApp)
            }
            ActiveWorkoutPanel.SETTINGS -> ActiveWorkoutSheet(title = "Workout settings", onDismiss = onClosePanel) {
                WorkoutSettingsSection(settingsViewModel)
            }
            null -> Unit
        }
    }

    if (showPicker) {
        ExercisePickerDialog(
            alreadySelectedNames = draftExercises.map { it.name }.toSet(),
            onDismiss = { showPicker = false },
            onConfirm = { selected: List<Exercise> ->
                templateViewModel.setDraftExercises(selected.map { it.name }, defaultRestSeconds)
                showPicker = false
            }
        )
    }

    if (showActiveWorkoutPicker) {
        ExercisePickerDialog(
            alreadySelectedNames = currentExercises.map { it.name }.toSet(),
            onDismiss = { showActiveWorkoutPicker = false },
            onConfirm = { selected: List<Exercise> ->
                strengthViewModel.setExercises(selected.map { it.name }, defaultRestSeconds)
                showActiveWorkoutPicker = false
            }
        )
    }

    pendingStartTemplate?.let { template ->
        StartWorkoutSheet(
            template = template,
            lastDone = lastDoneByTemplate(sessions)[template.name],
            onStart = {
                strengthViewModel.startSessionFromTemplate(template)
                pendingStartTemplate = null
            },
            onEditFirst = {
                templateViewModel.startEditingTemplate(template)
                isBuildingTemplate = true
                pendingStartTemplate = null
            },
            onDismiss = { pendingStartTemplate = null }
        )
    }
}
