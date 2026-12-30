package app.theone.android.frontend.dashboard.support

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.R
import app.theone.android.backend.diary.cycle.CycleViewModel
import app.theone.android.frontend.diary.cycle.cycleViewModel
import app.theone.android.frontend.shared.BackTopBar
import app.theone.android.frontend.shared.GuideSection
import app.theone.android.frontend.shared.SectionGuide
import app.theone.android.frontend.shared.SectionGuideSheet
import app.theone.android.frontend.shared.icon
import app.theone.android.frontend.shared.sectionGuide
import app.theone.android.frontend.shared.sectionGuides
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.NeutralIconTile
import app.theone.android.frontend.shared.theme.NeutralTheme
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WarmSurface

// Support (#102, handover 4b / 4e): the five section guides, opened from the profile drawer.

@Composable
fun SupportScreen(onBack: () -> Unit, cycleViewModel: CycleViewModel = cycleViewModel()) {
    val cycleState by cycleViewModel.state.collectAsState()
    SupportContent(cycleTrackingOn = cycleState.enabled, onBack = onBack)
}

@Composable
private fun SupportContent(cycleTrackingOn: Boolean, onBack: () -> Unit) {
    var openSection by rememberSaveable { mutableStateOf<GuideSection?>(null) }
    Column(modifier = Modifier.fillMaxSize().background(WarmSurface)) {
        BackTopBar(title = stringResource(R.string.support_title), onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                stringResource(R.string.support_section_label),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = WarmSecondaryText,
                modifier = Modifier.padding(start = 8.dp, top = 4.dp, end = 8.dp)
            )
            sectionGuides.forEach { guide -> SupportCard(guide) { openSection = guide.section } }
        }
    }
    openSection?.let { section ->
        SectionGuideSheet(sectionGuide(section), cycleTrackingOn, onDismiss = { openSection = null })
    }
}

@Composable
private fun SupportCard(guide: SectionGuide, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val title = stringResource(guide.title)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardSurface)
            .border(1.dp, WarmCardBorder, shape)
            .clickable(onClickLabel = stringResource(R.string.guide_info_description, title), onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(NeutralIconTile),
            contentAlignment = Alignment.Center
        ) {
            Icon(guide.section.icon, contentDescription = null, tint = WarmIcon, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = WarmOnSurface)
            Text(stringResource(guide.short), fontSize = 13.sp, color = WarmSecondaryText, modifier = Modifier.padding(top = 4.dp))
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = WarmSecondaryText, modifier = Modifier.size(22.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun SupportPreview() {
    NeutralTheme { SupportContent(cycleTrackingOn = false, onBack = {}) }
}
