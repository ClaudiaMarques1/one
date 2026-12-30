package app.theone.android.frontend.diary

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import app.theone.android.backend.database.diary.dto.BodyCheckIn
import app.theone.android.backend.database.diary.dto.DiaryEntry
import app.theone.android.backend.diary.cycle.CycleViewModel
import app.theone.android.backend.diary.cycle.journalCycleDayText
import app.theone.android.backend.diary.goals.GoalViewModel
import app.theone.android.backend.diary.goals.applyReminderScheduling
import app.theone.android.backend.diary.goals.cancelAllReminders
import app.theone.android.backend.diary.journal.DiaryViewModel
import app.theone.android.backend.diary.measurements.BodyCheckInViewModel
import app.theone.android.frontend.diary.cycle.cycleViewModel
import app.theone.android.frontend.diary.goals.GoalBuilderContent
import app.theone.android.frontend.diary.goals.GoalsHomeContent
import app.theone.android.frontend.diary.journal.DiaryEntryComposerDialog
import app.theone.android.frontend.diary.journal.JournalContent
import app.theone.android.frontend.diary.measurements.BodyCheckInCard
import app.theone.android.frontend.diary.measurements.BodyCheckInDialog
import app.theone.android.frontend.diary.measurements.BodyCheckInHistoryDialog
import app.theone.android.frontend.shared.ErrorBanner
import app.theone.android.frontend.shared.GuideInfoButton
import app.theone.android.frontend.shared.GuideSection
import app.theone.android.frontend.shared.theme.DiaryAccent
import app.theone.android.frontend.shared.theme.DiaryInk
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmIcon
import kotlinx.coroutines.launch
import java.time.LocalDate

private val Accent: Color
    @Composable @ReadOnlyComposable
    get() = DiaryAccent
private val AccentInk: Color
    @Composable @ReadOnlyComposable
    get() = DiaryInk
private val TabInactive: Color
    @Composable @ReadOnlyComposable
    get() = WarmIcon
private val TabDivider: Color
    @Composable @ReadOnlyComposable
    get() = WarmCardBorder

@Composable
fun DiaryScreen(
    viewModel: DiaryViewModel = viewModel(),
    goalViewModel: GoalViewModel = viewModel(),
    cycleViewModel: CycleViewModel = cycleViewModel(),
    bodyCheckInViewModel: BodyCheckInViewModel = viewModel(),
    // Home's Goals `See all` (#82): open on the Goals tab once, then cleared with onOpenGoalsHandled.
    openGoals: Boolean = false,
    onOpenGoalsHandled: () -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf(0) }
    LaunchedEffect(openGoals) {
        if (openGoals) {
            selectedTab = 1
            onOpenGoalsHandled()
        }
    }
    var isBuildingGoal by remember { mutableStateOf(false) }

    val entries by viewModel.entries.collectAsState()
    val cycle by cycleViewModel.state.collectAsState()
    var showEntryComposer by remember { mutableStateOf(false) }
    var entryBeingEdited by remember { mutableStateOf<DiaryEntry?>(null) }

    val checkIns by bodyCheckInViewModel.checkIns.collectAsState()
    val checkInError by bodyCheckInViewModel.checkInError.collectAsState()
    var checkInBeingEdited by remember { mutableStateOf<BodyCheckIn?>(null) }
    var showCheckInHistory by remember { mutableStateOf(false) }

    val goals by goalViewModel.todayGoals.collectAsState()
    val draftName by goalViewModel.draftName.collectAsState()
    val draftHabits by goalViewModel.draftHabits.collectAsState()
    val canSaveGoal by goalViewModel.canSave.collectAsState()
    val editingGoal by goalViewModel.editingGoal.collectAsState()
    val diaryError by viewModel.diaryError.collectAsState()
    val goalError by goalViewModel.goalError.collectAsState()
    val cycleError by cycleViewModel.cycleError.collectAsState()

    // A new day starts with nothing done, also when the app stayed open overnight (#137).
    LifecycleResumeEffect(goalViewModel) {
        goalViewModel.refreshDay()
        onPauseOrDispose { }
    }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    LaunchedEffect(selectedTab) {
        if (selectedTab == 1 &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        // The goal builder is full-screen with its own top bar, so the tabs step aside while it's open.
        topBar = { if (!isBuildingGoal) DiaryTabRow(selectedTab = selectedTab, onSelect = { selectedTab = it }) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (selectedTab == 1) {
                if (isBuildingGoal) {
                    GoalBuilderContent(
                        name = draftName,
                        habits = draftHabits,
                        isEditing = editingGoal != null,
                        onNameChange = { goalViewModel.updateDraftName(it) },
                        canSave = canSaveGoal,
                        onAddHabit = { goalViewModel.addDraftHabit() },
                        onAddTask = { goalViewModel.addDraftTask() },
                        onRenameHabit = { habitId, name -> goalViewModel.renameDraftHabit(habitId, name) },
                        onAddTime = { goalViewModel.addReminderTime(it) },
                        onChangeTime = { habitId, reminderId, hour, minute ->
                            goalViewModel.changeReminderTime(habitId, reminderId, hour, minute)
                        },
                        onToggleReminder = { habitId, reminderId -> goalViewModel.toggleReminder(habitId, reminderId) },
                        onRemoveTime = { habitId, reminderId -> goalViewModel.removeReminderTime(habitId, reminderId) },
                        onRemoveHabit = { goalViewModel.removeDraftHabit(it) },
                        onCancel = {
                            goalViewModel.clearDraft()
                            isBuildingGoal = false
                        },
                        onSave = {
                            applyReminderScheduling(context, draftName.trim(), editingGoal?.habits.orEmpty(), goalViewModel.habitsToSave())
                            goalViewModel.saveDraftGoal()
                            isBuildingGoal = false
                        }
                    )
                } else {
                    GoalsHomeContent(
                        goals = goals,
                        onSetDone = { item, done -> goalViewModel.setDone(item, done) },
                        onCreateGoalClick = {
                            goalViewModel.addDraftHabit()
                            isBuildingGoal = true
                        },
                        onEditGoal = {
                            goalViewModel.startEditingGoal(it)
                            isBuildingGoal = true
                        },
                        onDeleteGoal = { goal ->
                            cancelAllReminders(context, goal.habits)
                            goalViewModel.deleteGoal(goal.id)
                        }
                    )
                }
            } else {
                JournalContent(
                    entries = entries,
                    onWriteTodayClick = {
                        entryBeingEdited = null
                        showEntryComposer = true
                    },
                    onEditEntry = { entry ->
                        entryBeingEdited = entry
                        showEntryComposer = true
                    },
                    onDeleteEntry = { entry ->
                        viewModel.deleteEntry(entry.id)
                        coroutineScope.launch {
                            val result = snackbarHostState.showSnackbar(
                                message = "Entry deleted",
                                actionLabel = "Undo",
                                duration = SnackbarDuration.Long
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                viewModel.restoreEntry(entry)
                            }
                        }
                    },
                    bodyCheckIn = {
                        val today = LocalDate.now().toString()
                        BodyCheckInCard(
                            checkIns = checkIns,
                            todayKey = today,
                            onCheckIn = { checkInBeingEdited = checkIns.firstOrNull { it.date == today } ?: BodyCheckIn(date = today) },
                            onOpenHistory = { showCheckInHistory = true }
                        )
                    }
                )
            }

            ErrorBanner(
                message = diaryError ?: goalError ?: cycleError ?: checkInError,
                onDismiss = {
                    viewModel.clearDiaryError()
                    goalViewModel.clearGoalError()
                    cycleViewModel.clearCycleError()
                    bodyCheckInViewModel.clearCheckInError()
                },
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }

    if (showCheckInHistory) {
        BodyCheckInHistoryDialog(
            checkIns = checkIns,
            onEdit = { checkInBeingEdited = it },
            onDelete = { bodyCheckInViewModel.delete(it.id) },
            onDismiss = { showCheckInHistory = false }
        )
    }
    // After the history, so editing from there opens on top of it.
    checkInBeingEdited?.let { checkIn ->
        BodyCheckInDialog(
            checkIn = checkIn,
            onSave = {
                bodyCheckInViewModel.save(it)
                checkInBeingEdited = null
            },
            onDismiss = { checkInBeingEdited = null }
        )
    }

    if (showEntryComposer) {
        DiaryEntryComposerDialog(
            existingEntry = entryBeingEdited,
            cycleEnabled = cycle.enabled,
            cycleDayText = journalCycleDayText(
                cycle.periods,
                entryBeingEdited?.let { runCatching { LocalDate.parse(it.date) }.getOrNull() } ?: LocalDate.now(),
                cycle.settings.cycleLength
            ),
            onDismiss = {
                showEntryComposer = false
                entryBeingEdited = null
            },
            onSave = { mood, energyLevel, sleepHours, soreness, reflection, cycleEntry ->
                val editing = entryBeingEdited
                if (editing != null) {
                    viewModel.updateEntry(
                        id = editing.id,
                        date = editing.date,
                        mood = mood,
                        energyLevel = energyLevel,
                        sleepHours = sleepHours,
                        soreness = soreness,
                        reflection = reflection,
                        createdAt = editing.createdAt,
                        cycle = cycleEntry
                    )
                } else {
                    viewModel.addEntry(mood, energyLevel, sleepHours, soreness, reflection, cycleEntry)
                }
                showEntryComposer = false
                entryBeingEdited = null
            }
        )
    }
}

@Composable
private fun DiaryTabRow(selectedTab: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            // Keep height measured even with no ripple bg.
            .border(0.dp, Color.Transparent)
    ) {
        listOf("Journal", "Goals").forEachIndexed { index, label ->
            val selected = selectedTab == index
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { onSelect(index) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    label,
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) AccentInk else TabInactive
                    ),
                    modifier = Modifier.padding(bottom = 13.dp)
                )
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(3.dp)
                        .background(
                            if (selected) Accent else Color.Transparent,
                            RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                        )
                )
            }
        }
        // The Journal tab explains Diary; the Goals tab explains Goals (#102).
        GuideInfoButton(if (selectedTab == 0) GuideSection.DIARY else GuideSection.GOALS)
    }
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(TabDivider))
}
