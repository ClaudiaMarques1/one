package app.theone.android.backend.diary.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.theone.android.backend.database.diary.CycleRepository
import app.theone.android.backend.database.diary.DiaryRepository
import app.theone.android.backend.database.diary.dao.FirestoreCycleRepository
import app.theone.android.backend.database.diary.dao.FirestoreDiaryRepository
import app.theone.android.backend.database.diary.dto.DiaryEntry
import app.theone.android.backend.database.diary.dto.PeriodLog
import app.theone.android.backend.database.diary.dto.flow
import app.theone.android.backend.diary.cycle.CycleEntry
import app.theone.android.backend.diary.cycle.startsPeriod
import app.theone.android.backend.diary.cycle.startsReplacedBy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class DiaryViewModel(
    private val repository: DiaryRepository = FirestoreDiaryRepository(),
    // A flow on an entry can start a period (#91, 4b) - the same records the Calendar logs.
    private val cycleRepository: CycleRepository = FirestoreCycleRepository(),
    private val clock: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {
    private val _diaryError = MutableStateFlow<String?>(null)
    val diaryError: StateFlow<String?> = _diaryError

    val entries: StateFlow<List<DiaryEntry>> = repository.observeEntries()
        .catch { e -> _diaryError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun clearDiaryError() {
        _diaryError.value = null
    }

    fun addEntry(
        mood: String,
        energyLevel: Int,
        sleepHours: Int,
        soreness: Map<String, Int>,
        reflection: String,
        cycle: CycleEntry = CycleEntry()
    ) {
        val today = DiaryDateKeys.todayKey()
        viewModelScope.launch {
            runCatching {
                startPeriodIfNew(today, cycle)
                repository.addEntry(
                    DiaryEntry(
                        date = today,
                        mood = mood,
                        energyLevel = energyLevel,
                        sleepHours = sleepHours,
                        sorePartIds = soreness.keys.toList(),
                        soreness = soreness,
                        reflection = reflection,
                        periodFlow = cycle.flow?.name.orEmpty(),
                        cycleSymptoms = cycle.symptoms
                    )
                )
            }.onFailure { _diaryError.value = it.message }
        }
    }

    fun updateEntry(
        id: String,
        date: String,
        mood: String,
        energyLevel: Int,
        sleepHours: Int,
        soreness: Map<String, Int>,
        reflection: String,
        createdAt: Long,
        cycle: CycleEntry = CycleEntry()
    ) {
        viewModelScope.launch {
            runCatching {
                startPeriodIfNew(date, cycle)
                repository.updateEntry(
                    DiaryEntry(
                        id = id,
                        date = date,
                        mood = mood,
                        energyLevel = energyLevel,
                        sleepHours = sleepHours,
                        sorePartIds = soreness.keys.toList(),
                        soreness = soreness,
                        reflection = reflection,
                        periodFlow = cycle.flow?.name.orEmpty(),
                        cycleSymptoms = cycle.symptoms,
                        createdAt = createdAt
                    )
                )
            }.onFailure { _diaryError.value = it.message }
        }
    }

    // Restores a deleted entry from a cached copy (delete-with-undo), keeping its original id.
    fun restoreEntry(entry: DiaryEntry) {
        viewModelScope.launch {
            runCatching { repository.updateEntry(entry) }
                .onFailure { _diaryError.value = it.message }
        }
    }

    fun deleteEntry(id: String) {
        viewModelScope.launch {
            runCatching { repository.deleteEntry(id) }
                .onFailure { _diaryError.value = it.message }
        }
    }

    /** 4b "Period start rule": a flow on [date] with none the day before logs a new start there. */
    private suspend fun startPeriodIfNew(date: String, cycle: CycleEntry) {
        if (cycle.flow?.isBleeding != true) return
        val day = runCatching { LocalDate.parse(date) }.getOrNull() ?: return
        val dayBefore = day.minusDays(1).toString()
        val previousFlow = repository.observeEntries().first()
            .filter { it.date == dayBefore }
            .firstNotNullOfOrNull { entry -> entry.flow?.takeIf { it.isBleeding } }
        val periods = cycleRepository.observePeriods().first()
        if (startsPeriod(cycle.flow, previousFlow, periods, day)) {
            cycleRepository.logStart(PeriodLog(start = date, createdAt = clock()), startsReplacedBy(periods, day))
        }
    }
}
