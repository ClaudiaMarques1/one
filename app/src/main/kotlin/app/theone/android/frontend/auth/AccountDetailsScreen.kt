package app.theone.android.frontend.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.R
import app.theone.android.backend.auth.PasswordChangeState
import app.theone.android.backend.auth.SignInMethod
import app.theone.android.backend.auth.SignOutState
import app.theone.android.backend.auth.UserProfile
import app.theone.android.frontend.shared.BackTopBar
import app.theone.android.frontend.shared.ProfileAvatar
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.DeleteRed
import app.theone.android.frontend.shared.theme.NeutralTheme
import app.theone.android.frontend.shared.theme.SignOutPressed
import app.theone.android.frontend.shared.theme.WarmButtonOutline
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmDivider
import app.theone.android.frontend.shared.theme.WarmMutedIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WarmSurface
import app.theone.android.frontend.utils.profileInitials

// 1c in the home handoff. Read-only, except the password of an email account (#154); Sign out moved here from Home's top bar. It only asks when changes aren't saved yet (#155).

private val CardShape = RoundedCornerShape(20.dp)

@Composable
fun AccountDetailsScreen(
    profile: UserProfile?,
    onBack: () -> Unit,
    signOutState: SignOutState,
    onSignOut: () -> Unit,
    onSignOutAnyway: () -> Unit,
    onStaySignedIn: () -> Unit,
    passwordState: PasswordChangeState = PasswordChangeState(),
    onChangePassword: (current: String, new: String, repeated: String) -> Unit = { _, _, _ -> },
    onPasswordClosed: () -> Unit = {}
) {
    var passwordOpen by rememberSaveable { mutableStateOf(false) }
    if (passwordOpen) {
        ChangePasswordDialog(passwordState, onSave = onChangePassword) {
            passwordOpen = false
            onPasswordClosed()
        }
    }
    if (signOutState == SignOutState.UNSAVED) UnsavedChangesDialog(onSignOutAnyway, onStaySignedIn)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmSurface)
    ) {
        BackTopBar(title = "Account details", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ProfileAvatar(
                photoUrl = profile?.photoUrl,
                initials = profileInitials(profile?.name.orEmpty(), profile?.email.orEmpty()),
                size = 88.dp,
                initialsSize = 32.sp
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CardShape)
                    .background(CardSurface)
                    .border(1.dp, WarmCardBorder, CardShape)
            ) {
                AccountRow(label = "Name", value = nameLabel(profile?.name.orEmpty()))
                HorizontalDivider(color = WarmDivider)
                AccountRow(label = "Email", value = profile?.email.orEmpty())
                HorizontalDivider(color = WarmDivider)
                AccountRow(label = "Sign-in method", value = (profile?.signInMethod ?: SignInMethod.OTHER).label())
                // Google accounts change theirs with Google.
                if (profile?.signInMethod == SignInMethod.EMAIL_PASSWORD) {
                    HorizontalDivider(color = WarmDivider)
                    ChangePasswordRow(onClick = { passwordOpen = true })
                }
            }
            SignOutButton(enabled = signOutState == SignOutState.IDLE, onClick = onSignOut)
        }
    }
}

@Composable
private fun AccountRow(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(label, fontSize = 12.sp, color = WarmSecondaryText)
        Text(value, fontSize = 16.sp, color = WarmOnSurface)
    }
}

@Composable
private fun ChangePasswordRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(R.string.password_change), fontSize = 16.sp, color = WarmOnSurface, modifier = Modifier.weight(1f))
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = WarmMutedIcon, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun UnsavedChangesDialog(onSignOutAnyway: () -> Unit, onStaySignedIn: () -> Unit) {
    AlertDialog(
        onDismissRequest = onStaySignedIn,
        title = { Text(stringResource(R.string.sign_out_unsaved_title)) },
        text = { Text(stringResource(R.string.sign_out_unsaved_text)) },
        confirmButton = {
            TextButton(onClick = onSignOutAnyway) { Text(stringResource(R.string.sign_out_anyway), color = DeleteRed) }
        },
        dismissButton = {
            TextButton(onClick = onStaySignedIn) { Text(stringResource(R.string.sign_out_stay)) }
        }
    )
}

@Composable
private fun SignOutButton(enabled: Boolean, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        border = BorderStroke(1.dp, WarmButtonOutline),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (pressed) SignOutPressed else CardSurface,
            contentColor = DeleteRed
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Sign out", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Preview(showBackground = true)
@Composable
private fun AccountDetailsScreenPreview() {
    NeutralTheme {
        AccountDetailsScreen(
            profile = UserProfile(name = "Claudia Marques", email = "claudia@example.com", signInMethod = SignInMethod.GOOGLE),
            onBack = {},
            signOutState = SignOutState.IDLE,
            onSignOut = {},
            onSignOutAnyway = {},
            onStaySignedIn = {}
        )
    }
}
