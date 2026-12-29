package app.theone.android.backend.workout.cardio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.theone.android.backend.database.settings.dto.DistanceUnit
import app.theone.android.backend.database.workout.CardioRepository
import app.theone.android.backend.database.workout.dao.FirestoreCardioRepository
import app.theone.android.backend.database.workout.dto.CardioPrefs
import app.theone.android.backend.database.workout.dto.CardioSession
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

const val SAVED_MESSAGE = "Saved to Calendar · Today"
const val NOT_SAVED_MESSAGE = "Course ended · not saved"

/** One beat a second; tests pass their own flow to step the clock. */
private val everySecond: Flow<Unit> = flow {
    while (true) {
        delay(1000)
        emit(Unit)
    }
}

/**
 * A course in progress (5e) and its End dialog. Scoped to the Workout back-stack entry, so the
 * snackbar message outlives the session screen. The timer runs only while this screen's VM lives -
 * keeping it running in the background (foreground service) is a follow-up ticket.
 */
class CourseRunViewModel(
    private val repository: CardioRepository = FirestoreCardioRepository(),
    private val ticks: Flow<Unit> = everySecond,
    private val clock: () -> Long = System::currentTimeMillis,
    private val today: () -> LocalDate = LocalDate::now
) : ViewModel() {
    private val _cardioError = MutableStateFlow<String?>(null)
    val cardioError: StateFlow<String?> = _cardioError

    private val _run = MutableStateFlow<CourseRun?>(null)
    val run: StateFlow<CourseRun?> = _run

    /** The End dialog is open; [pausedBeforeDialog] is what No restores. */
    private val _endDialogOpen = MutableStateFlow(false)
    val endDialogOpen: StateFlow<Boolean> = _endDialogOpen
    private var pausedBeforeDialog = false

    /** `Saved to Calendar · Today` / `Course ended · not saved` after End, until shown. */
    private val _endMessage = MutableStateFlow<String?>(null)
    val endMessage: StateFlow<String?> = _endMessage

    private var startedAt = 0L
    private var ticker: Job? = null

    fun start(courseId: String, prefs: CardioPrefs) {
        val course = cardioCourse(courseId)?.forGoal(prefs.stepGoal) ?: return
        startedAt = clock()
        _endDialogOpen.value = false
        _run.value = CourseRun(course, prefs.activity, prefs.lengthMinutes)
        ticker?.cancel()
        ticker = viewModelScope.launch {
            ticks.collect {
                val next = _run.value?.tick() ?: return@collect
                _run.value = next
                // The course ran out: ask whether to save, as End does.
                if (next.finished && !_endDialogOpen.value) openEndDialog()
            }
        }
    }

    fun togglePause() = change { it.togglePause() }

    fun skip() = change { it.skip() }

    fun coolDownNow() = change { it.coolDownNow() }

    fun addFiveMinutes() = change { it.addFiveMinutes() }

    fun addCoolDownMinutes() = change { it.addCoolDownMinutes() }

    /** The − / + beside the Target: the current step's speed, one notch. */
    fun adjustSpeed(faster: Boolean, distance: DistanceUnit = DistanceUnit.KM) = change {
        val intensity = it.step.intensity
        it.withSpeed(intensity, it.activity.stepSpeed(intensity, it.speed(intensity), faster, distance))
    }

    /** End (or system back): pauses the timer and asks. */
    fun openEndDialog() {
        val run = _run.value ?: return
        pausedBeforeDialog = run.paused
        _run.value = if (run.paused) run else run.copy(paused = true)
        _endDialogOpen.value = true
    }

    /** No: back to the state before the dialog. A finished course has nothing to resume - stay paused. */
    fun dismissEndDialog() {
        _endDialogOpen.value = false
        _run.update { run -> run?.copy(paused = pausedBeforeDialog || run.finished) }
    }

    /** Yes, end: saves when [save], then clears the run; [endMessage] says which. */
    fun end(save: Boolean) {
        val run = _run.value ?: return
        ticker?.cancel()
        _endDialogOpen.value = false
        _run.value = null
        if (!save) {
            _endMessage.value = NOT_SAVED_MESSAGE
            return
        }
        viewModelScope.launch {
            runCatching { repository.addSession(run.toSession()) }
                .onSuccess { _endMessage.value = SAVED_MESSAGE }
                .onFailure { _cardioError.value = it.message }
        }
    }

    fun clearEndMessage() {
        _endMessage.value = null
    }

    fun clearCardioError() {
        _cardioError.value = null
    }

    private fun CourseRun.toSession() = CardioSession(
        date = today().toString(),
        courseId = course.id,
        courseName = course.name,
        activity = activity.name,
        startedAt = startedAt,
        durationSeconds = elapsedSeconds,
        distanceKm = (distanceKm * 100).roundToInt() / 100.0,
        steps = if (course.steps != null) steps.roundToInt() else 0,
        kcal = kcal.roundToInt(),
        createdAt = clock()
    )

    private fun change(transform: (CourseRun) -> CourseRun) {
        _run.update { it?.let(transform) }
    }
}
