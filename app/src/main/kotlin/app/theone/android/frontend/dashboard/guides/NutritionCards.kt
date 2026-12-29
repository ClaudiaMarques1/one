package app.theone.android.frontend.dashboard.guides

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.dashboard.guides.GuideCardUi
import app.theone.android.backend.dashboard.guides.TipCardUi
import app.theone.android.backend.database.dashboard.dto.GuideAccent
import app.theone.android.frontend.shared.theme.HomeAccent
import app.theone.android.frontend.shared.theme.HomeColors

// Home's tip card and Nutrition guides row (#94, design_handoff_home_dashboard 3a / 3b).

/** A guide's section accent on Home's neutral surfaces. */
@Composable
@ReadOnlyComposable
internal fun GuideAccent.colors(): HomeAccent = when (this) {
    GuideAccent.WORKOUT -> HomeColors.Workout
    GuideAccent.MEALS -> HomeColors.Meals
    GuideAccent.CALENDAR -> HomeColors.Calendar
    GuideAccent.DIARY -> HomeColors.Diary
}

/** The JSON `icon` key; unknown keys fall back to the tip lightbulb. */
internal fun guideIcon(key: String): ImageVector = when (key) {
    "restaurant" -> Icons.Outlined.Restaurant
    "fitness_center" -> Icons.Outlined.FitnessCenter
    "water_drop" -> Icons.Outlined.WaterDrop
    "receipt" -> Icons.Outlined.Receipt
    else -> Icons.Outlined.Lightbulb
}

private val PillShape = RoundedCornerShape(20.dp)

@Composable
fun TipCard(tip: TipCardUi, onToggleSave: () -> Unit, onNext: () -> Unit) {
    val meals = HomeColors.Meals
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(meals.tint)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = meals.ink, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(tip.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = meals.ink, modifier = Modifier.weight(1f))
            Text(tip.position, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = meals.ink)
        }
        Text(tip.text, fontSize = 15.sp, lineHeight = 21.75.sp, color = HomeColors.OnSurface)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            Row(
                modifier = Modifier
                    .height(40.dp)
                    .clip(PillShape)
                    .border(1.dp, meals.ink, PillShape)
                    .clickable(role = Role.Button, onClick = onToggleSave)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    if (tip.saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = null,
                    tint = meals.ink,
                    modifier = Modifier.size(18.dp)
                )
                Text(if (tip.saved) "Saved" else "Save", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = meals.ink)
            }
            Row(
                modifier = Modifier
                    .height(40.dp)
                    .clip(PillShape)
                    .background(meals.fill)
                    .clickable(role = Role.Button, onClick = onNext)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Next tip", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = HomeColors.OnAccent)
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = HomeColors.OnAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun GuidesSection(cards: List<GuideCardUi>, onOpenGuide: (String) -> Unit, onSeeAll: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Nutrition guides",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = HomeColors.OnSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                "See all",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = HomeColors.OnSurface,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onSeeAll).padding(4.dp)
            )
        }
        // Only this row scrolls sideways (handover); the page itself never does. A plain scrolling Row (a handful
        // of guides) so every card stretches to the tallest one, like the handover's flex row.
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .height(IntrinsicSize.Max)
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            cards.forEach { card -> GuideCard(card, onClick = { onOpenGuide(card.id) }) }
        }
    }
}

private val GuideCardShape = RoundedCornerShape(18.dp)

@Composable
private fun GuideCard(card: GuideCardUi, onClick: () -> Unit) {
    val accent = card.accent.colors()
    Column(
        modifier = Modifier
            .width(150.dp)
            .fillMaxHeight()
            .clip(GuideCardShape)
            .background(HomeColors.Card)
            .border(1.dp, HomeColors.Border, GuideCardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(accent.tint),
            contentAlignment = Alignment.Center
        ) {
            Icon(guideIcon(card.icon), contentDescription = null, tint = accent.ink, modifier = Modifier.size(22.dp))
        }
        Column {
            Text(card.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.2.sp, color = HomeColors.OnSurface)
            Text(card.readTime, fontSize = 12.sp, color = HomeColors.SecondaryText, modifier = Modifier.padding(top = 4.dp))
        }
    }
}
