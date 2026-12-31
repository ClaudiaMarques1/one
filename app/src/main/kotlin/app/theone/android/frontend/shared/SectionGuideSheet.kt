package app.theone.android.frontend.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.theone.android.R
import app.theone.android.frontend.shared.theme.DrawerSurface
import app.theone.android.frontend.shared.theme.NeutralIconTile
import app.theone.android.frontend.shared.theme.NeutralTheme
import app.theone.android.frontend.shared.theme.WarmBodyText
import app.theone.android.frontend.shared.theme.WarmHandle
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface

// The guide sheet and ⓘ button (#102, handover 4c / 4f), shared by the five sections and Support.

/** The section icons from the handover (calendar_month, fitness_center, restaurant, book, flag). */
val GuideSection.icon: ImageVector
    get() = when (this) {
        GuideSection.CALENDAR -> Icons.Outlined.CalendarMonth
        GuideSection.STRENGTH -> Icons.Outlined.FitnessCenter
        GuideSection.CARDIO -> Icons.AutoMirrored.Outlined.DirectionsRun
        GuideSection.MOBILITY -> Icons.Outlined.SelfImprovement
        GuideSection.FOOD_DIARY -> Icons.Outlined.Restaurant
        GuideSection.RECIPES -> Icons.AutoMirrored.Outlined.MenuBook
        GuideSection.DIARY -> Icons.Outlined.Book
        GuideSection.GOALS -> Icons.Outlined.Flag
    }

/** The ⓘ at the right end of a section's top row; opens that section's guide. */
@Composable
fun GuideInfoButton(section: GuideSection, tint: Color = WarmIcon, cycleTrackingOn: Boolean = false) {
    var open by rememberSaveable { mutableStateOf(false) }
    val guide = sectionGuide(section)
    IconButton(onClick = { open = true }, modifier = Modifier.size(48.dp)) {
        Icon(
            Icons.Outlined.Info,
            contentDescription = stringResource(R.string.guide_info_description, stringResource(guide.title)),
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
    }
    if (open) SectionGuideSheet(guide, cycleTrackingOn, onDismiss = { open = false })
}

/** Intro, numbered steps and Got it. Neutral colours whichever section opens it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectionGuideSheet(guide: SectionGuide, cycleTrackingOn: Boolean, onDismiss: () -> Unit) {
    NeutralTheme {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = DrawerSurface,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .size(width = 32.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(WarmHandle)
                )
            }
        ) {
            val maxHeight = LocalConfiguration.current.screenHeightDp.dp * 0.8f
            Column(
                modifier = Modifier
                    .heightIn(max = maxHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, top = 12.dp, end = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(NeutralIconTile),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(guide.section.icon, contentDescription = null, tint = WarmIcon, modifier = Modifier.size(24.dp))
                    }
                    Text(stringResource(guide.title), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = WarmOnSurface)
                }
                Text(stringResource(guide.intro), fontSize = 15.sp, lineHeight = 1.5.em, color = WarmBodyText)
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    guide.visibleSteps(cycleTrackingOn).forEachIndexed { index, step ->
                        GuideStep(number = index + 1, text = stringResource(step))
                    }
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(stringResource(R.string.guide_got_it), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun GuideStep(number: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier.size(26.dp).clip(CircleShape).background(NeutralIconTile),
            contentAlignment = Alignment.Center
        ) {
            Text(number.toString(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = WarmOnSurface)
        }
        Text(
            text,
            fontSize = 15.sp,
            lineHeight = 1.45.em,
            color = WarmBodyText,
            modifier = Modifier.padding(top = 3.dp).weight(1f)
        )
    }
}
