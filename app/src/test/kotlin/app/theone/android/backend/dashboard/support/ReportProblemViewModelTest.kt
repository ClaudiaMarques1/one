package app.theone.android.backend.dashboard.support

import app.theone.android.backend.database.dashboard.FakeSupportRepository
import app.theone.android.backend.database.dashboard.dto.DeviceInfo
import app.theone.android.backend.database.dashboard.dto.SupportMessage
import app.theone.android.backend.database.dashboard.dto.label
import app.theone.android.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class ReportProblemViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeSupportRepository()
    private val viewModel by lazy { ReportProblemViewModel(repository = repository, now = { "2026-12-20T10:00:00Z" }) }
    private val device = DeviceInfo(model = "Pixel 7", os = "Android 15", appVersion = "0.1.0 (1)")

    @Test
    fun `needs a section and a description before it can send`() {
        assertNull(viewModel.state.value.section)
        assertFalse(viewModel.state.value.canSend)

        viewModel.setMessage("The timer froze")
        assertFalse(viewModel.state.value.canSend)

        viewModel.toggleSection(ProblemSection.WORKOUT)
        assertTrue(viewModel.state.value.canSend)
    }

    @Test
    fun `tapping the picked section again clears it`() {
        viewModel.toggleSection(ProblemSection.MEALS)
        viewModel.toggleSection(ProblemSection.MEALS)
        assertNull(viewModel.state.value.section)

        viewModel.toggleSection(ProblemSection.MEALS)
        viewModel.toggleSection(ProblemSection.DIARY)
        assertEquals(ProblemSection.DIARY, viewModel.state.value.section)
    }

    @Test
    fun `send saves the bug with device info and shows the sent state`() {
        viewModel.toggleSection(ProblemSection.WORKOUT)
        viewModel.setMessage(" The timer froze ")

        viewModel.send(device)

        assertEquals(
            SupportMessage(
                type = SupportMessage.TYPE_BUG,
                section = "Workout",
                message = "The timer froze",
                device = device,
                appVersion = "0.1.0 (1)",
                sentAt = "2026-12-20T10:00:00Z"
            ),
            repository.sent.single()
        )
        assertTrue(viewModel.state.value.sent)
    }

    @Test
    fun `with device info off the device is left out`() {
        viewModel.toggleSection(ProblemSection.HOME)
        viewModel.setMessage("Blank card")
        viewModel.setIncludeDevice(false)

        viewModel.send(device)

        assertNull(repository.sent.single().device)
    }

    @Test
    fun `a failed send keeps the form and raises the error`() {
        repository.failNext = IOException("offline")
        viewModel.toggleSection(ProblemSection.CALENDAR)
        viewModel.setMessage("Wrong month")

        viewModel.send(device)

        assertTrue(viewModel.supportError.value)
        assertFalse(viewModel.state.value.sent)
        assertEquals(ProblemSection.CALENDAR, viewModel.state.value.section)
    }

    @Test
    fun `device label reads model, OS and app version`() {
        assertEquals("Pixel 7 · Android 15 · App 0.1.0 (1)", device.label())
    }
}
