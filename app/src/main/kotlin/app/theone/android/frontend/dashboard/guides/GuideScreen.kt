package app.theone.android.frontend.dashboard.guides

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.dashboard.guides.NutritionText
import app.theone.android.backend.dashboard.guides.NutritionViewModel
import app.theone.android.backend.database.dashboard.dto.Guide
import app.theone.android.backend.database.dashboard.dto.GuideSection
import app.theone.android.backend.meals.MealsViewModel
import app.theone.android.frontend.meals.mealsViewModel
import app.theone.android.frontend.shared.theme.HomeColors
import app.theone.android.frontend.utils.LocalUnits

// Guide page (#94, design_handoff_home_dashboard 3c / 3d): route guide/{id}, outside the bottom nav.

@Composable
fun GuideScreen(
    guideId: String?,
    onBack: () -> Unit,
    onPlanMeals: (dateKey: String) -> Unit,
    viewModel: NutritionViewModel = nutritionViewModel(),
    mealsViewModel: MealsViewModel = mealsViewModel()
) {
    val guide = viewModel.content.guide(guideId)
    if (guide == null) {
        // An unknown id can't come from the app itself; just go back.
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val saved by viewModel.savedGuideIds.collectAsState()
    // The Meals ViewModel opens on today, so its day is today's targets (training ones on a training day).
    val day by mealsViewModel.day.collectAsState()
    GuideContent(
        guide = guide,
        saved = guide.id in saved,
        todayLine = NutritionText.todayLine(day.isTrainingDay, day.targets.kcal, day.targets.proteinG, LocalUnits.current.energy),
        onBack = onBack,
        onToggleSave = { viewModel.toggleGuideSaved(guide.id) },
        onPlanMeals = { onPlanMeals(mealsViewModel.todayKey) }
    )
}

@Composable
private fun GuideContent(
    guide: Guide,
    saved: Boolean,
    todayLine: String,
    onBack: () -> Unit,
    onToggleSave: () -> Unit,
    onPlanMeals: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(HomeColors.Surface)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = HomeColors.OnSurface)
            }
            IconButton(onClick = onToggleSave) {
                Icon(
                    if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = if (saved) "Saved guide" else "Save guide",
                    tint = HomeColors.OnSurface
                )
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item { GuideHeader(guide) }
            items(guide.sections) { section -> GuideSectionBlock(section) }
            item { TodayCard(todayLine, onPlanMeals) }
        }
    }
}

@Composable
private fun GuideHeader(guide: Guide) {
    val accent = guide.accent.colors()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.height(28.dp).clip(RoundedCornerShape(8.dp)).background(accent.tint).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(guideIcon(guide.icon), contentDescription = null, tint = accent.ink, modifier = Modifier.size(16.dp))
            Text(NutritionText.tagLine(guide.minutes), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = accent.ink)
        }
        Text(guide.title, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 33.6.sp, color = HomeColors.OnSurface)
        Text(guide.intro, fontSize = 15.sp, lineHeight = 22.5.sp, color = HomeColors.SecondaryText)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuideSectionBlock(section: GuideSection) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(section.heading, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = HomeColors.OnSurface)
        Text(section.body, fontSize = 15.sp, lineHeight = 22.5.sp, color = HomeColors.OnSurface)
        if (section.foods.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                section.foods.forEach { food ->
                    Box(
                        modifier = Modifier
                            .height(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(HomeColors.Track)
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(food, fontSize = 13.sp, color = HomeColors.OnSurface)
                    }
                }
            }
        }
    }
}

private val TodayShape = RoundedCornerShape(20.dp)

@Composable
private fun TodayCard(line: String, onPlanMeals: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(TodayShape)
            .background(HomeColors.Card)
            .border(1.dp, HomeColors.Border, TodayShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = HomeColors.Meals.ink, modifier = Modifier.size(22.dp))
            Text(line, fontSize = 14.sp, lineHeight = 20.3.sp, color = HomeColors.OnSurface)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(HomeColors.OnSurface)
                .clickable(role = Role.Button, onClick = onPlanMeals),
            contentAlignment = Alignment.Center
        ) {
            Text("Plan today's meals", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = HomeColors.Surface)
        }
    }
}
