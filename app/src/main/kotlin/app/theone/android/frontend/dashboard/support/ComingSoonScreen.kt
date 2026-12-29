package app.theone.android.frontend.dashboard.support

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.theone.android.R
import app.theone.android.frontend.shared.BackTopBar
import app.theone.android.frontend.shared.theme.NeutralIconTile
import app.theone.android.frontend.shared.theme.NeutralTheme
import app.theone.android.frontend.shared.theme.WarmBodyText
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WarmSurface

/**
 * FAQ, Terms and Privacy until their content exists (#104, handover 5a-5c / 5f-5h). [onContact] adds the
 * FAQ's "Contact us" button. When the real content is ready these can become text or a WebView behind the
 * same entry points.
 */
@Composable
fun ComingSoonScreen(title: String, icon: ImageVector, text: String, onBack: () -> Unit, onContact: (() -> Unit)? = null) {
    Column(modifier = Modifier.fillMaxSize().background(WarmSurface)) {
        BackTopBar(title = title, onBack = onBack)
        Box(modifier = Modifier.fillMaxSize().padding(start = 40.dp, end = 40.dp, bottom = 96.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier.size(72.dp).clip(CircleShape).background(NeutralIconTile),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = WarmIcon, modifier = Modifier.size(34.dp))
                }
                Text(
                    stringResource(R.string.coming_soon).uppercase(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.06.em,
                    color = WarmSecondaryText
                )
                Text(title, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = WarmOnSurface, textAlign = TextAlign.Center)
                Text(text, fontSize = 15.sp, lineHeight = 1.5.em, color = WarmBodyText, textAlign = TextAlign.Center)
                if (onContact != null) {
                    Button(
                        onClick = onContact,
                        modifier = Modifier.padding(top = 4.dp).height(40.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WarmOnSurface, contentColor = WarmSurface)
                    ) {
                        Text(stringResource(R.string.contact_title), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ComingSoonPreview() {
    NeutralTheme {
        ComingSoonScreen(
            title = stringResource(R.string.help_faq),
            icon = Icons.Outlined.Quiz,
            text = stringResource(R.string.faq_text),
            onBack = {},
            onContact = {}
        )
    }
}
