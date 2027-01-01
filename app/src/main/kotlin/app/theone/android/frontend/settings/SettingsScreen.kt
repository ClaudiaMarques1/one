package app.theone.android.frontend.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.theone.android.R
import app.theone.android.backend.database.diary.dto.CycleSettings
import app.theone.android.backend.database.meals.dto.MealSettings
import app.theone.android.backend.database.settings.dao.DataStoreSettingsRepository
import app.theone.android.backend.database.settings.dto.ThemeMode
import app.theone.android.backend.database.settings.dto.Units
import app.theone.android.backend.database.settings.dto.WeekStart
import app.theone.android.backend.diary.cycle.CycleViewModel
import app.theone.android.backend.diary.cycle.cycleSummary
import app.theone.android.backend.diary.cycle.lastPeriodStart
import app.theone.android.backend.diary.cycle.lastStartText
import app.theone.android.backend.settings.SettingsViewModel
import app.theone.android.frontend.diary.cycle.cycleViewModel
import app.theone.android.frontend.shared.BackTopBar
import app.theone.android.frontend.shared.ErrorBanner
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.NeutralSelected
import app.theone.android.frontend.shared.theme.NeutralTheme
import app.theone.android.frontend.shared.theme.OneTheme
import app.theone.android.frontend.shared.theme.WarmButtonOutline
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WarmSurface
import app.theone.android.frontend.utils.LocalUnits

// 1d / 2d in the home handoff.

/** A [SettingsViewModel] on the device's DataStore - also used by WorkoutScreen for the rest-bar vibration. */
@Composable
fun settingsViewModel(): SettingsViewModel = viewModel(
    factory = viewModelFactory {
        initializer { SettingsViewModel(DataStoreSettingsRepository(checkNotNull(this[APPLICATION_KEY]))) }
    }
)

/** Settings: the list of sections (#62). Each row opens [SettingsSectionScreen]. */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenSection: (SettingsSection) -> Unit,
    onOpenTerms: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenTour: () -> Unit = {},
    viewModel: SettingsViewModel = settingsViewModel(),
    cycleViewModel: CycleViewModel = cycleViewModel()
) {
    val cycle by cycleViewModel.state.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val weekStart by viewModel.weekStart.collectAsState()
    val vibrateOnRestEnd by viewModel.vibrateOnRestEnd.collectAsState()
    val dndDuringWorkout by viewModel.dndDuringWorkout.collectAsState()
    val mealSettings by viewModel.mealSettings.collectAsState()
    val settingsError by viewModel.settingsError.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        SettingsListContent(
            themeMode = themeMode,
            onThemeModeChange = viewModel::setThemeMode,
            weekStart = weekStart,
            onWeekStartChange = viewModel::setWeekStart,
            summaries = mapOf(
                SettingsSection.CALENDAR to NO_SETTINGS_YET,
                SettingsSection.WORKOUT to workoutSummary(vibrateOnRestEnd, dndDuringWorkout),
                SettingsSection.MEALS to mealsSummary(mealSettings, LocalUnits.current.water),
                SettingsSection.DIARY to cycleSummary(cycle.settings)
            ),
            onBack = onBack,
            onOpenSection = onOpenSection,
            onOpenTerms = onOpenTerms,
            onOpenPrivacy = onOpenPrivacy,
            onOpenTour = onOpenTour
        )
        ErrorBanner(message = settingsError, onDismiss = viewModel::clearSettingsError, modifier = Modifier.align(Alignment.TopCenter))
    }
}

/** One Settings section on its own screen: the same controls as before the split, moved as they are. */
@Composable
fun SettingsSectionScreen(
    section: SettingsSection,
    onBack: () -> Unit,
    viewModel: SettingsViewModel = settingsViewModel(),
    cycleViewModel: CycleViewModel = cycleViewModel()
) {
    val themeMode by viewModel.themeMode.collectAsState()
    val mealSettings by viewModel.mealSettings.collectAsState()
    val units by viewModel.units.collectAsState()
    val settingsError by viewModel.settingsError.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        SettingsSectionContent(
            section = section,
            themeMode = themeMode,
            onThemeModeChange = viewModel::setThemeMode,
            onBack = onBack,
            mealSettings = mealSettings,
            onMealSettingsChange = viewModel::setMealSettings,
            units = units,
            onUnitsChange = viewModel::setUnits,
            workoutContent = { WorkoutSettingsSection(viewModel) },
            diaryContent = {
                val cycle by cycleViewModel.state.collectAsState()
                DiarySettingsSection(
                    settings = cycle.settings,
                    lastStart = lastStartText(lastPeriodStart(cycle.periods)),
                    onEnabledChange = cycleViewModel::setEnabled,
                    onShorten = cycleViewModel::shortenCycle,
                    onLengthen = cycleViewModel::lengthenCycle,
                    lengthUnit = units.length,
                    onLengthUnitChange = { viewModel.setUnits(units.copy(length = it)) }
                )
            }
        )
        ErrorBanner(message = settingsError, onDismiss = viewModel::clearSettingsError, modifier = Modifier.align(Alignment.TopCenter))
    }
}

private val CardShape = RoundedCornerShape(20.dp)

/** App-wide settings first (Appearance -> Theme, General -> Week starts on), then a row per app section (#62). */
@Composable
private fun SettingsListContent(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    weekStart: WeekStart,
    onWeekStartChange: (WeekStart) -> Unit,
    summaries: Map<SettingsSection, String>,
    onBack: () -> Unit,
    onOpenSection: (SettingsSection) -> Unit,
    onOpenTerms: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenTour: () -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxSize().background(WarmSurface)) {
        BackTopBar(title = "Settings", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionLabel("Appearance")
            ThemeCard(themeMode = themeMode, onThemeModeChange = onThemeModeChange)
            SectionLabel("General", top = 12.dp)
            WeekStartCard(weekStart = weekStart, onChange = onWeekStartChange)
            TourCard(onClick = onOpenTour)
            SectionLabel("Sections", top = 12.dp)
            SettingsSectionList(summaries = summaries, onOpen = onOpenSection)
            // About (#104, handover 1e): last.
            SectionLabel(stringResource(R.string.about_label), top = 12.dp)
            AboutCard(onOpenTerms = onOpenTerms, onOpenPrivacy = onOpenPrivacy)
        }
    }
}

/** Shows the first-time app tour again (#167). */
@Composable
private fun TourCard(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(CardSurface)
            .border(1.dp, WarmCardBorder, CardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.Explore, contentDescription = null, tint = WarmIcon, modifier = Modifier.size(24.dp))
        Text(stringResource(R.string.tour_settings_row), fontSize = 16.sp, color = WarmOnSurface)
    }
}

@Composable
private fun SectionLabel(text: String, top: Dp = 4.dp) {
    Text(
        text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = WarmSecondaryText,
        modifier = Modifier.padding(start = 8.dp, top = top, end = 8.dp)
    )
}

/** Calendar has nothing to set yet. */
@Composable
private fun NoSettingsNote(section: SettingsSection) {
    Text(
        "No ${section.title} settings yet.",
        fontSize = 14.sp,
        color = WarmSecondaryText,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp)
    )
}

@Composable
private fun SettingsSectionContent(
    section: SettingsSection,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onBack: () -> Unit,
    mealSettings: MealSettings = MealSettings(),
    onMealSettingsChange: (MealSettings) -> Unit = {},
    units: Units = Units(),
    onUnitsChange: (Units) -> Unit = {},
    workoutContent: @Composable () -> Unit = {},
    diaryContent: @Composable () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmSurface)
    ) {
        BackTopBar(title = section.title, onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Edge-to-edge doesn't resize the window for the keyboard: shrink the scroll area
                // instead, so a focused field (e.g. rest-day targets) scrolls above the number pad.
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (section) {
                SettingsSection.WORKOUT -> workoutContent()
                SettingsSection.MEALS -> MealSettingsSection(
                    settings = mealSettings,
                    onChange = onMealSettingsChange,
                    units = units,
                    onUnitsChange = onUnitsChange
                )
                SettingsSection.DIARY -> diaryContent()
                SettingsSection.CALENDAR -> NoSettingsNote(section)
            }
        }
    }
}

private val SegmentedShape = RoundedCornerShape(20.dp)

private data class ThemeOption(val mode: ThemeMode, val label: String, val icon: ImageVector)

private val ThemeOptions = listOf(
    ThemeOption(ThemeMode.LIGHT, "Light", Icons.Outlined.LightMode),
    ThemeOption(ThemeMode.DARK, "Dark", Icons.Outlined.DarkMode),
    ThemeOption(ThemeMode.SYSTEM, "System", Icons.Outlined.Contrast)
)

/** Appearance -> Theme: a 3-way segmented control; the selected segment shows a check instead of its icon. */
@Composable
private fun ThemeCard(themeMode: ThemeMode, onThemeModeChange: (ThemeMode) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(CardSurface)
            .border(1.dp, WarmCardBorder, CardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Contrast, contentDescription = null, tint = WarmIcon, modifier = Modifier.size(24.dp))
            Text("Theme", fontSize = 16.sp, color = WarmOnSurface)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(SegmentedShape)
                .border(1.dp, WarmButtonOutline, SegmentedShape)
                .selectableGroup()
        ) {
            ThemeOptions.forEachIndexed { index, option ->
                if (index > 0) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(WarmButtonOutline)
                    )
                }
                val selected = option.mode == themeMode
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(if (selected) NeutralSelected else CardSurface)
                        .selectable(selected = selected, role = Role.RadioButton, onClick = { onThemeModeChange(option.mode) }),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (selected) Icons.Outlined.Check else option.icon,
                        contentDescription = null,
                        tint = WarmOnSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        option.label,
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = WarmOnSurface
                    )
                }
            }
        }
    }
}

private val previewSummaries = mapOf(
    SettingsSection.CALENDAR to NO_SETTINGS_YET,
    SettingsSection.WORKOUT to workoutSummary(true, false),
    SettingsSection.MEALS to mealsSummary(MealSettings()),
    SettingsSection.DIARY to cycleSummary(CycleSettings())
)

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun SettingsScreenPreview() {
    NeutralTheme {
        SettingsListContent(ThemeMode.SYSTEM, {}, WeekStart.MONDAY, {}, previewSummaries, onBack = {}, onOpenSection = {})
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun SettingsScreenDarkPreview() {
    OneTheme(darkTheme = true) {
        NeutralTheme {
            SettingsListContent(ThemeMode.DARK, {}, WeekStart.SUNDAY, {}, previewSummaries, onBack = {}, onOpenSection = {})
        }
    }
}
