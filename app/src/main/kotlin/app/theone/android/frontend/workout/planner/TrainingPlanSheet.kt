package app.theone.android.frontend.workout.planner

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import app.theone.android.backend.database.workout.dto.ReminderOffset
import app.theone.android.backend.workout.planner.PlanSheetUi
import app.theone.android.backend.workout.planner.PlanTab
import app.theone.android.backend.workout.planner.TrainingPlanViewModel
import app.theone.android.frontend.shared.ErrorBanner
import app.theone.android.frontend.shared.theme.CalendarColors
import app.theone.android.frontend.workout.planner.components.PlanTabs
import app.theone.android.frontend.workout.planner.components.RoutineTab
import app.theone.android.frontend.workout.planner.components.UpcomingList

private val C = CalendarColors

/**
 * 4a Training plan sheet - Routine tab (#76). Edits a draft in [viewModel]; Save plan stores it, a scrim
 * tap or back closes without saving.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainingPlanSheet(sheet: PlanSheetUi, viewModel: TrainingPlanViewModel, errorMessage: String?) {
    // Asked on Save plan, when the plan has reminders. Without the permission Android just drops them.
    val context = LocalContext.current
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { viewModel.save {} }
    val save = {
        val wantsReminders = sheet.draft.reminder != ReminderOffset.OFF || sheet.draft.nudgeIfNotStarted
        if (wantsReminders && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.save {}
        }
    }
    ModalBottomSheet(
        onDismissRequest = viewModel::closeSheet,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = C.Surface,
        scrimColor = Color.Black.copy(alpha = 0.32f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(Modifier.padding(top = 10.dp, bottom = 4.dp).size(width = 32.dp, height = 4.dp).clip(CircleShape).background(C.ChevronWeak))
        }
    ) {
        Column(modifier = Modifier.fillMaxHeight(0.92f)) {
            Column(modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 12.dp)) {
                Text("Training plan", style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface))
                Spacer(Modifier.height(2.dp))
                Text(sheet.nextUp, style = TextStyle(fontSize = 14.sp, color = C.SecondaryText))
            }
            PlanTabs(tab = sheet.tab, onTabChange = viewModel::setTab)
            ErrorBanner(message = errorMessage, onDismiss = viewModel::clearPlanError)

            if (sheet.tab == PlanTab.UPCOMING) {
                Column(
                    modifier = Modifier.weight(
                        1f
                    ).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp)
                ) {
                    UpcomingList(sheet = sheet, viewModel = viewModel)
                }
            } else {
                RoutineTab(sheet = sheet, viewModel = viewModel, modifier = Modifier.weight(1f))
            }

            HorizontalDivider(color = C.InnerDivider)
            Button(
                onClick = save,
                enabled = !sheet.saving,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp).height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = C.PrimaryButton, contentColor = C.OnPrimaryButton)
            ) {
                Text("Save plan", style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
            }
        }
    }
}
