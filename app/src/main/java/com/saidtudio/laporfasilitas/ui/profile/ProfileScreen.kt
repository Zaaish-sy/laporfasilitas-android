package com.saidtudio.laporfasilitas.ui.profile

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.saidtudio.laporfasilitas.R
import com.saidtudio.laporfasilitas.data.model.User
import com.saidtudio.laporfasilitas.ui.common.CenteredContent
import com.saidtudio.laporfasilitas.ui.common.ScreenHeader
import com.saidtudio.laporfasilitas.ui.common.SecondaryButton
import com.saidtudio.laporfasilitas.ui.common.asMessage
import com.saidtudio.laporfasilitas.ui.theme.Dimens

@Composable
fun ProfileRoute(viewModel: ProfileViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { if (viewModel.claimInitialLoad()) viewModel.load() }
    ProfileScreen(state = state, onRetry = viewModel::load, onLogout = viewModel::logout, modifier = modifier)
}

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onRetry: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val user = state.user
    val error = state.error
    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.profile_title)) {}
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.isLoading -> CenteredContent { CircularProgressIndicator() }
                error != null -> CenteredContent {
                    Text(text = error.asMessage(), color = MaterialTheme.colorScheme.error)
                    SecondaryButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
                }
                user != null -> ProfileDetails(user)
            }
        }
        // Always reachable, so a user who is offline can still sign out.
        SecondaryButton(
            onClick = onLogout,
            enabled = !state.isLoggingOut,
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.ScreenPadding),
        ) {
            Text(stringResource(R.string.action_logout))
        }
    }
}

@Composable
private fun ProfileDetails(user: User) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(Dimens.ScreenPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.SectionSpacing),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.TextSpacing),
        ) {
            Avatar(name = user.name)
            Text(text = user.name, style = MaterialTheme.typography.headlineMedium)
            Text(
                text = user.email,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(Dimens.CardBorderWidth, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(Dimens.CardPadding),
                verticalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing),
            ) {
                InfoRow(
                    label = stringResource(R.string.profile_phone),
                    value = user.phone ?: stringResource(R.string.profile_phone_empty),
                )
                InfoRow(
                    label = stringResource(R.string.profile_version),
                    value = appVersionName(LocalContext.current),
                )
            }
        }
    }
}

@Composable
private fun Avatar(name: String) {
    Box(
        modifier = Modifier
            .size(Dimens.AvatarSize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initialsOf(name),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

/** The first letters of the first two words of [name], for the avatar. */
internal fun initialsOf(name: String): String =
    name.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(AVATAR_INITIALS)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }

private const val AVATAR_INITIALS = 2

@Suppress("DEPRECATION")
private fun appVersionName(context: Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
        .getOrNull()
        .orEmpty()
