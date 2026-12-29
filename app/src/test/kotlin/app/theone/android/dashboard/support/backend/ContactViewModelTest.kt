package app.theone.android.dashboard.support.backend

import app.theone.android.backend.database.dashboard.FakeSupportRepository
import app.theone.android.backend.database.dashboard.dto.SUPPORT_MESSAGE_MAX_LENGTH
import app.theone.android.backend.database.dashboard.dto.SupportMessage
import app.theone.android.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class ContactViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeSupportRepository()
    private val viewModel by lazy { ContactViewModel(repository = repository, now = { "2026-12-20T10:00:00Z" }) }

    @Test
    fun `starts on Idea with the reply switch on, and can't send a blank message`() {
        val state = viewModel.state.value
        assertEquals(FeedbackTopic.IDEA, state.topic)
        assertTrue(state.wantsReply)
        assertFalse(state.canSend)

        viewModel.setMessage("   ")
        assertFalse(viewModel.state.value.canSend)
    }

    @Test
    fun `send saves the feedback with the reply email and shows the sent state`() {
        viewModel.setTopic(FeedbackTopic.QUESTION)
        viewModel.setMessage("  How do I add a template?  ")

        viewModel.send(email = "me@example.com", appVersion = "0.1.0 (1)")

        assertEquals(
            SupportMessage(
                type = SupportMessage.TYPE_FEEDBACK,
                topic = "Question",
                message = "How do I add a template?",
                replyTo = "me@example.com",
                appVersion = "0.1.0 (1)",
                sentAt = "2026-12-20T10:00:00Z"
            ),
            repository.sent.single()
        )
        assertTrue(viewModel.state.value.sent)
        assertEquals(true, viewModel.state.value.sentWithReply)
    }

    @Test
    fun `with the reply switch off no email is attached`() {
        viewModel.setMessage("Love the calendar")
        viewModel.setWantsReply(false)

        viewModel.send(email = "me@example.com", appVersion = "0.1.0 (1)")

        assertNull(repository.sent.single().replyTo)
        assertEquals(false, viewModel.state.value.sentWithReply)
    }

    @Test
    fun `a failed send keeps the form and raises the error`() {
        repository.failNext = IOException("offline")
        viewModel.setMessage("Hello")

        viewModel.send(email = "me@example.com", appVersion = "0.1.0 (1)")

        assertTrue(viewModel.supportError.value)
        assertFalse(viewModel.state.value.sent)
        assertFalse(viewModel.state.value.sending)
        assertEquals("Hello", viewModel.state.value.message)
    }

    @Test
    fun `messages are capped at 2000 characters`() {
        viewModel.setMessage("a".repeat(2500))
        assertEquals(SUPPORT_MESSAGE_MAX_LENGTH, viewModel.state.value.message.length)
    }

    @Test
    fun `send another resets the form`() {
        viewModel.setTopic(FeedbackTopic.OTHER)
        viewModel.setMessage("Hi")
        viewModel.send(email = "", appVersion = "0.1.0 (1)")

        viewModel.reset()

        assertEquals(ContactFormState(), viewModel.state.value)
    }
}
