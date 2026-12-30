package app.theone.android.frontend.dashboard.support

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.theone.android.R
import app.theone.android.backend.dashboard.support.ContactViewModel
import app.theone.android.backend.dashboard.support.FeedbackTopic
import app.theone.android.frontend.shared.theme.WarmBodyText
import app.theone.android.frontend.utils.appVersionLabel

/** Contact us / Send feedback (#104, handover 5d / 5i). [email] is the signed-in user's, for the reply. */
@Composable
fun ContactScreen(email: String, onBack: () -> Unit, viewModel: ContactViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val failed by viewModel.supportError.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val failedText = stringResource(R.string.support_send_failed)
    val retry = stringResource(R.string.support_retry)
    val send = { viewModel.send(email = email, appVersion = appVersionLabel) }

    LaunchedEffect(failed) {
        if (failed) {
            val result = snackbarHostState.showSnackbar(failedText, actionLabel = retry)
            viewModel.clearSupportError()
            if (result == SnackbarResult.ActionPerformed) send()
        }
    }

    SupportFormFrame(
        title = stringResource(R.string.contact_title),
        onBack = onBack,
        sent = state.sent,
        canSend = state.canSend,
        sending = state.sending,
        onSend = send,
        snackbarHostState = snackbarHostState,
        sentContent = {
            SentState(
                title = stringResource(R.string.contact_sent_title),
                text = if (state.sentWithReply == true && email.isNotBlank()) {
                    stringResource(R.string.contact_sent_reply, email)
                } else {
                    stringResource(R.string.contact_sent_no_reply)
                },
                onSendAnother = viewModel::reset
            )
        }
    ) {
        Text(stringResource(R.string.contact_intro), fontSize = 15.sp, lineHeight = 1.5.em, color = WarmBodyText)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FieldLabel(stringResource(R.string.contact_about_label))
            ChoiceChips(FeedbackTopic.entries, state.topic, { it.label }, viewModel::setTopic)
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FieldLabel(stringResource(R.string.contact_message_label))
            MessageField(state.message, viewModel::setMessage, stringResource(R.string.contact_message_hint), lines = 7)
        }
        if (email.isNotBlank()) {
            SwitchCard(
                title = stringResource(R.string.contact_reply_title),
                subtitle = stringResource(R.string.contact_reply_subtitle, email),
                checked = state.wantsReply,
                onCheckedChange = viewModel::setWantsReply
            )
        }
    }
}
