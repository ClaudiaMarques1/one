package app.theone.android.backend.diary.measurements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.theone.android.backend.database.diary.BodyCheckInRepository
import app.theone.android.backend.database.diary.dao.FirestoreBodyCheckInRepository
import app.theone.android.backend.database.diary.dto.BodyCheckIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The Journal's body and weight check-ins (#90). */
class BodyCheckInViewModel(private val repository: BodyCheckInRepository = FirestoreBodyCheckInRepository()) : ViewModel() {
    private val _checkInError = MutableStateFlow<String?>(null)
    val checkInError: StateFlow<String?> = _checkInError

    /** Newest first. */
    val checkIns: StateFlow<List<BodyCheckIn>> = repository.observeCheckIns()
        .catch { e -> _checkInError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun save(checkIn: BodyCheckIn) {
        viewModelScope.launch {
            runCatching { repository.save(checkIn) }
                .onFailure { _checkInError.value = it.message }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            runCatching { repository.delete(id) }
                .onFailure { _checkInError.value = it.message }
        }
    }

    fun clearCheckInError() {
        _checkInError.value = null
    }
}
