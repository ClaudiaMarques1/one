package app.theone.android.frontend.dashboard.support

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.theone.android.R
import app.theone.android.backend.dashboard.support.ProblemSection
import app.theone.android.backend.dashboard.support.ReportProblemViewModel
import app.theone.android.backend.database.dashboard.dto.DeviceInfo
import app.theone.android.backend.database.dashboard.dto.label
import app.theone.android.frontend.utils.appVersionLabel

/** Report a problem (#104, handover 5e / 5j). The screenshot is a later card (it needs Firebase Storage). */
@Composable
fun ReportProblemScreen(onBack: () -> Unit, viewModel: ReportProblemViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val failed by viewModel.supportError.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val failedText = stringResource(R.string.support_send_failed)
    val retry = stringResource(R.string.support_retry)
    val device = remember {
        DeviceInfo(model = Build.MODEL, os = "Android ${Build.VERSION.RELEASE}", appVersion = appVersionLabel)
    }
    val send = { viewModel.send(device) }

    LaunchedEffect(failed) {
        if (failed) {
            val result = snackbarHostState.showSnackbar(failedText, actionLabel = retry)
            viewModel.clearSupportError()
            if (result == SnackbarResult.ActionPerformed) send()
        }
    }

    SupportFormFrame(
        title = stringResource(R.string.report_title),
        onBack = onBack,
        sent = state.sent,
        canSend = state.canSend,
        sending = state.sending,
        onSend = send,
        snackbarHostState = snackbarHostState,
        sentContent = {
            SentState(
                title = stringResource(R.string.report_sent_title),
                text = stringResource(R.string.report_sent_text),
                onSendAnother = viewModel::reset
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FieldLabel(stringResource(R.string.report_where_label))
            ChoiceChips(ProblemSection.entries, state.section, { it.label }, viewModel::toggleSection)
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FieldLabel(stringResource(R.string.report_what_label))
            MessageField(state.message, viewModel::setMessage, stringResource(R.string.report_what_hint), lines = 5)
        }
        SwitchCard(
            title = stringResource(R.string.report_device_title),
            subtitle = device.label(),
            checked = state.includeDevice,
            onCheckedChange = viewModel::setIncludeDevice
        )
    }
}
