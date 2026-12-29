package app.theone.android.backend.dashboard.support

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.theone.android.backend.database.dashboard.SupportRepository
import app.theone.android.backend.database.dashboard.dao.FirestoreSupportRepository
import app.theone.android.backend.database.dashboard.dto.DeviceInfo
import app.theone.android.backend.database.dashboard.dto.SUPPORT_MESSAGE_MAX_LENGTH
import app.theone.android.backend.database.dashboard.dto.SupportMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant

// The Contact us and Report a problem forms (#104). Form state lives here, not in the composables, so it
// survives rotation; the screens pass in what only the platform knows (email, app version, device).

/** Contact us chips, in the handover's order; Idea is the default. */
enum class FeedbackTopic(val label: String) {
    IDEA("Idea"),
    LIKE("Something I like"),
    CONFUSING("Something's confusing"),
    QUESTION("Question"),
    OTHER("Other")
}

/** Report a problem chips; none is picked by default. */
enum class ProblemSection(val label: String) {
    HOME("Home"),
    CALENDAR("Calendar"),
    WORKOUT("Workout"),
    MEALS("Meals"),
    DIARY("Diary"),
    GOALS("Goals"),
    OTHER("Other")
}

data class ContactFormState(
    val topic: FeedbackTopic = FeedbackTopic.IDEA,
    val message: String = "",
    val wantsReply: Boolean = true,
    val sending: Boolean = false,
    /** The reply switch as it was when sent - picks the "Thanks for writing" text. */
    val sentWithReply: Boolean? = null
) {
    val sent: Boolean get() = sentWithReply != null
    val canSend: Boolean get() = message.isNotBlank() && !sending
}

data class ProblemFormState(
    val section: ProblemSection? = null,
    val message: String = "",
    val includeDevice: Boolean = true,
    val sending: Boolean = false,
    val sent: Boolean = false
) {
    val canSend: Boolean get() = section != null && message.isNotBlank() && !sending
}

class ContactViewModel(
    private val repository: SupportRepository = FirestoreSupportRepository(),
    private val now: () -> String = { Instant.now().toString() }
) : ViewModel() {
    private val _state = MutableStateFlow(ContactFormState())
    val state: StateFlow<ContactFormState> = _state.asStateFlow()

    /** True after a failed send: the screen shows "Couldn't send" with Retry; the form is kept. */
    private val _supportError = MutableStateFlow(false)
    val supportError: StateFlow<Boolean> = _supportError.asStateFlow()

    fun setTopic(topic: FeedbackTopic) = _state.update { it.copy(topic = topic) }

    fun setMessage(text: String) = _state.update { it.copy(message = text.take(SUPPORT_MESSAGE_MAX_LENGTH)) }

    fun setWantsReply(on: Boolean) = _state.update { it.copy(wantsReply = on) }

    fun send(email: String, appVersion: String) {
        val form = _state.value
        if (!form.canSend) return
        val replyTo = email.takeIf { form.wantsReply && it.isNotBlank() }
        val message = SupportMessage(
            type = SupportMessage.TYPE_FEEDBACK,
            topic = form.topic.label,
            message = form.message.trim(),
            replyTo = replyTo,
            appVersion = appVersion,
            sentAt = now()
        )
        _supportError.value = false
        _state.update { it.copy(sending = true) }
        viewModelScope.launch {
            runCatching { repository.send(message) }
                .onSuccess { _state.update { it.copy(sending = false, sentWithReply = form.wantsReply) } }
                .onFailure {
                    _state.update { it.copy(sending = false) }
                    _supportError.value = true
                }
        }
    }

    fun clearSupportError() {
        _supportError.value = false
    }

    /** "Send another": back to an empty form. */
    fun reset() {
        _state.value = ContactFormState()
    }
}

class ReportProblemViewModel(
    private val repository: SupportRepository = FirestoreSupportRepository(),
    private val now: () -> String = { Instant.now().toString() }
) : ViewModel() {
    private val _state = MutableStateFlow(ProblemFormState())
    val state: StateFlow<ProblemFormState> = _state.asStateFlow()

    private val _supportError = MutableStateFlow(false)
    val supportError: StateFlow<Boolean> = _supportError.asStateFlow()

    /** Tapping the picked chip again clears it (handover 5e). */
    fun toggleSection(section: ProblemSection) =
        _state.update { it.copy(section = if (it.section == section) null else section) }

    fun setMessage(text: String) = _state.update { it.copy(message = text.take(SUPPORT_MESSAGE_MAX_LENGTH)) }

    fun setIncludeDevice(on: Boolean) = _state.update { it.copy(includeDevice = on) }

    fun send(device: DeviceInfo) {
        val form = _state.value
        val section = form.section
        if (!form.canSend || section == null) return
        val message = SupportMessage(
            type = SupportMessage.TYPE_BUG,
            section = section.label,
            message = form.message.trim(),
            device = device.takeIf { form.includeDevice },
            appVersion = device.appVersion,
            sentAt = now()
        )
        _supportError.value = false
        _state.update { it.copy(sending = true) }
        viewModelScope.launch {
            runCatching { repository.send(message) }
                .onSuccess { _state.update { it.copy(sending = false, sent = true) } }
                .onFailure {
                    _state.update { it.copy(sending = false) }
                    _supportError.value = true
                }
        }
    }

    fun clearSupportError() {
        _supportError.value = false
    }

    fun reset() {
        _state.value = ProblemFormState()
    }
}
