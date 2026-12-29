package app.theone.android.diary.cycle.backend

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.theone.android.backend.database.diary.CycleRepository
import app.theone.android.backend.database.diary.dao.FirestoreCycleRepository
import app.theone.android.backend.database.diary.dto.CycleSettings
import app.theone.android.backend.database.diary.dto.DEFAULT_CYCLE_LENGTH
import app.theone.android.backend.database.diary.dto.PeriodLog
import app.theone.android.backend.database.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Everything the cycle UI shows, for one moment: settings, logged periods and the Calendar's view of them. */
data class CycleState(
    val settings: CycleSettings = CycleSettings(),
    val periods: List<PeriodLog> = emptyList(),
    val calendar: CycleCalendar = CycleCalendar(emptyList(), DEFAULT_CYCLE_LENGTH, LocalDate.now())
) {
    val enabled: Boolean get() = settings.enabled
}

/**
 * Cycle tracking (#91), shared by Settings > Diary (1f), the journal's Cycle block (4b) and the Calendar (6a).
 * The settings repository needs a Context, so screens build it with `cycleViewModel()` (diary/cycle/frontend).
 */
class CycleViewModel(
    private val settingsRepository: SettingsRepository,
    private val repository: CycleRepository = FirestoreCycleRepository(),
    private val today: () -> LocalDate = { LocalDate.now() },
    private val clock: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {
    private val _cycleError = MutableStateFlow<String?>(null)
    val cycleError: StateFlow<String?> = _cycleError

    val state: StateFlow<CycleState> = combine(
        settingsRepository.observeCycleSettings(),
        repository.observePeriods()
    ) { settings, periods ->
        CycleState(settings, periods, CycleCalendar(periods, settings.cycleLength, today()))
    }
        .catch { e -> _cycleError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyState())

    private fun emptyState() = CycleState(calendar = CycleCalendar(emptyList(), DEFAULT_CYCLE_LENGTH, today()))

    fun clearCycleError() {
        _cycleError.value = null
    }

    fun setEnabled(enabled: Boolean) = updateSettings { it.copy(enabled = enabled) }

    fun lengthenCycle() = updateSettings { it.copy(cycleLength = nextCycleLength(it.cycleLength)) }

    fun shortenCycle() = updateSettings { it.copy(cycleLength = previousCycleLength(it.cycleLength)) }

    /** Day sheet `Period started`: only on today or an earlier day; replaces starts in the next 4 days. */
    fun logStart(date: LocalDate) {
        if (date.isAfter(today())) return
        val current = state.value
        val period = PeriodLog(start = date.toString(), lengthDays = current.settings.periodLength, createdAt = clock())
        launchCatching { repository.logStart(period, startsReplacedBy(current.periods, date)) }
    }

    /** Day sheet `Period ended this day`: the period covering [date] now ends on it. */
    fun endPeriodOn(date: LocalDate) {
        val day = state.value.calendar.periodDay(date)?.takeIf { it.canEnd } ?: return
        launchCatching { repository.setLength(day.start.toString(), day.index) }
    }

    /** Day sheet `Remove this period`, on the period's first day. */
    fun removePeriod(date: LocalDate) {
        val day = state.value.calendar.periodDay(date)?.takeIf { it.isFirst } ?: return
        launchCatching { repository.deletePeriod(day.start.toString()) }
    }

    private fun updateSettings(change: (CycleSettings) -> CycleSettings) {
        // Read the stored settings, not state.value - that is only live while a screen collects it.
        launchCatching { settingsRepository.setCycleSettings(change(settingsRepository.observeCycleSettings().first())) }
    }

    private fun launchCatching(block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }.onFailure { _cycleError.value = it.message }
        }
    }
}
