package app.theone.android.backend.workout.cardio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.theone.android.backend.database.settings.SettingsRepository
import app.theone.android.backend.database.settings.dto.DistanceUnit
import app.theone.android.backend.database.workout.CardioRepository
import app.theone.android.backend.database.workout.dao.FirestoreCardioRepository
import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.CardioPrefs
import app.theone.android.backend.database.workout.dto.CardioSession
import app.theone.android.backend.database.workout.dto.Scene
import app.theone.android.backend.database.workout.dto.isValidStepGoal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One course row in the list (5a). */
data class CourseRow(val course: CardioCourse, val meta: String, val plan: CoursePlan)

/** The Cardio tab (5a / 5c): rail, search, length stepper, rows. */
data class CardioListState(
    val prefs: CardioPrefs = CardioPrefs(),
    val query: String = "",
    val rows: List<CourseRow> = emptyList()
) {
    /** `TREADMILL · 7`, or `3 RESULTS` while searching. */
    val heading: String
        get() = if (query.isBlank()) "${prefs.activity.label.uppercase()} · ${rows.size}" else "${rows.size} RESULTS"
    val canShorten: Boolean get() = prefs.lengthMinutes > MIN_LENGTH_MINUTES
    val canLengthen: Boolean get() = prefs.lengthMinutes < MAX_LENGTH_MINUTES
}

/** Detail (5b / 5d) for one course at the current activity and length. */
data class CourseDetail(
    val course: CardioCourse,
    val activity: CardioActivity,
    val lengthMinutes: Int,
    val scene: Scene,
    val plan: CoursePlan,
    val stats: CourseStats,
    val steps: List<CourseStep>,
    /** The goal picked for the Steps course (#108); null for every other course. */
    val stepGoal: Int? = null
)

class CardioViewModel(
    private val settings: SettingsRepository,
    repository: CardioRepository = FirestoreCardioRepository()
) : ViewModel() {
    private val _cardioError = MutableStateFlow<String?>(null)
    val cardioError: StateFlow<String?> = _cardioError

    /** Saved courses, newest first - Workout -> Recent. */
    val sessions: StateFlow<List<CardioSession>> = repository.observeSessions()
        .catch { e -> _cardioError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val query = MutableStateFlow("")

    private val prefs: StateFlow<CardioPrefs> = settings.observeCardioPrefs()
        .catch { e -> _cardioError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CardioPrefs())

    val list: StateFlow<CardioListState> = combine(prefs, query) { prefs, query ->
        val q = query.trim()
        CardioListState(
            prefs = prefs,
            query = query,
            rows = prefs.activity.courses
                .filter { q.isEmpty() || it.name.contains(q, ignoreCase = true) }
                .map { CourseRow(it, it.meta(prefs.activity, prefs.lengthMinutes), it.plan(prefs.activity, prefs.lengthMinutes)) }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CardioListState())

    fun detail(courseId: String, prefs: CardioPrefs, distance: DistanceUnit = DistanceUnit.KM): CourseDetail? {
        val course = cardioCourse(courseId)?.forGoal(prefs.stepGoal) ?: return null
        val plan = course.plan(prefs.activity, prefs.lengthMinutes)
        return CourseDetail(
            course = course,
            activity = prefs.activity,
            lengthMinutes = prefs.lengthMinutes,
            scene = prefs.scene,
            plan = plan,
            stats = course.stats(plan),
            steps = course.steps(prefs.activity, plan, distance),
            stepGoal = prefs.stepGoal.takeIf { course.steps != null }
        )
    }

    fun setQuery(text: String) {
        query.value = text
    }

    /** Changing activity clears the search (handover 5a). */
    fun selectActivity(activity: CardioActivity) {
        query.value = ""
        update { it.copy(activity = activity) }
    }

    fun lengthen() = update { it.copy(lengthMinutes = nextLength(it.lengthMinutes)) }

    fun shorten() = update { it.copy(lengthMinutes = previousLength(it.lengthMinutes)) }

    fun selectScene(scene: Scene) = update { it.copy(scene = scene) }

    /** The Steps course's goal, typed in: saved only when it's within 5,000 - 25,000 (Start is disabled otherwise). */
    fun setStepGoal(steps: Int) {
        if (isValidStepGoal(steps)) update { it.copy(stepGoal = steps) }
    }

    fun raiseStepGoal() = update { it.copy(stepGoal = nextStepGoal(it.stepGoal)) }

    fun lowerStepGoal() = update { it.copy(stepGoal = previousStepGoal(it.stepGoal)) }

    fun clearCardioError() {
        _cardioError.value = null
    }

    private fun update(change: (CardioPrefs) -> CardioPrefs) {
        viewModelScope.launch {
            runCatching { settings.setCardioPrefs(change(settings.observeCardioPrefs().first())) }
                .onFailure { _cardioError.value = it.message }
        }
    }
}
