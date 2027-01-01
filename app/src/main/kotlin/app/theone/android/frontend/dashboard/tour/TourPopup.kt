package app.theone.android.frontend.dashboard.tour

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.theone.android.R
import app.theone.android.backend.dashboard.tour.TourStep
import app.theone.android.backend.dashboard.tour.TourViewModel
import app.theone.android.backend.database.settings.dao.DataStoreSettingsRepository
import app.theone.android.frontend.shared.theme.NeutralSelected
import app.theone.android.frontend.shared.theme.NeutralTheme
import app.theone.android.frontend.shared.theme.SectionAccent
import app.theone.android.frontend.shared.theme.WarmOnSurface

@Composable
fun tourViewModel(): TourViewModel = viewModel(
    factory = viewModelFactory {
        initializer { TourViewModel(DataStoreSettingsRepository(checkNotNull(this[APPLICATION_KEY]))) }
    }
)

// Enough to show it sits over the screen, not so much that the text gets hard to read.
private const val CARD_ALPHA = 0.92f
private const val SCRIM_ALPHA = 0.32f

private data class TourText(
    val accent: SectionAccent?,
    @StringRes val title: Int,
    @StringRes val body: Int,
    @StringRes val hint: Int? = null
)

private val TourStep.text: TourText
    get() = when (this) {
        TourStep.HOME -> TourText(null, R.string.tour_welcome_title, R.string.tour_welcome_body)
        TourStep.CALENDAR -> TourText(SectionAccent.Calendar, R.string.tour_calendar_title, R.string.tour_calendar_body)
        TourStep.WORKOUT -> TourText(SectionAccent.Workout, R.string.tour_workout_title, R.string.tour_workout_body)
        TourStep.MEALS -> TourText(SectionAccent.Meals, R.string.tour_meals_title, R.string.tour_meals_body)
        TourStep.DIARY -> TourText(SectionAccent.Diary, R.string.tour_diary_title, R.string.tour_diary_body, R.string.tour_diary_hint)
    }

/** One page of the app tour (#167) over its tab, in the tab's colour; Home's is grey. [onClose] is Skip and Get started. */
@Composable
fun TourPopup(step: TourStep, onBack: () -> Unit, onNext: () -> Unit, onClose: () -> Unit) {
    // The phone's back button goes a page back; a tap beside the card does nothing.
    Dialog(onDismissRequest = onBack, properties = DialogProperties(dismissOnClickOutside = false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setDimAmount(SCRIM_ALPHA) }
        NeutralTheme { TourCard(step, onBack, onNext, onClose) }
    }
}

@Composable
private fun TourCard(step: TourStep, onBack: () -> Unit, onNext: () -> Unit, onClose: () -> Unit) {
    val text = step.text
    val fill = text.accent?.current ?: NeutralSelected
    val ink = when {
        text.accent == null -> WarmOnSurface
        fill.luminance() > 0.2f -> Color.Black
        else -> Color.White
    }
    val last = step == TourStep.entries.last()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(fill.copy(alpha = CARD_ALPHA))
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(text.title),
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = ink,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onClose) { Text(stringResource(R.string.tour_skip), fontSize = 15.sp, color = ink) }
        }
        TourBody(text.body, ink)
        text.hint?.let { TourBody(it, ink) }
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(48.dp)) {
                if (step != TourStep.entries.first()) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.tour_back), tint = ink)
                    }
                }
            }
            PageDots(index = step.ordinal, ink = ink)
            if (last) {
                TextButton(onClick = onClose) {
                    Text(stringResource(R.string.tour_done), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = ink)
                }
            } else {
                IconButton(onClick = onNext) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.tour_next), tint = ink)
                }
            }
        }
    }
}

@Composable
private fun TourBody(
    @StringRes text: Int,
    ink: Color
) {
    Text(stringResource(text), fontSize = 15.sp, lineHeight = 1.5.em, color = ink, modifier = Modifier.padding(end = 12.dp))
}

@Composable
private fun PageDots(index: Int, ink: Color) {
    val position = stringResource(R.string.tour_position, index + 1, TourStep.entries.size)
    Row(
        modifier = Modifier.semantics { contentDescription = position },
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(TourStep.entries.size) { dot ->
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ink.copy(alpha = if (dot == index) 1f else 0.3f)))
        }
    }
}
