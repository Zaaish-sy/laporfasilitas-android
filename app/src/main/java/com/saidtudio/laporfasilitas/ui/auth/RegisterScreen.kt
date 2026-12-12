package com.saidtudio.laporfasilitas.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.saidtudio.laporfasilitas.R
import com.saidtudio.laporfasilitas.ui.common.AppTextField
import com.saidtudio.laporfasilitas.ui.common.LoadingButton
import com.saidtudio.laporfasilitas.ui.common.PasswordField
import com.saidtudio.laporfasilitas.ui.common.asMessage
import com.saidtudio.laporfasilitas.ui.theme.Dimens

@Composable
fun RegisterRoute(
    viewModel: RegisterViewModel,
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RegisterScreen(
        state = state,
        onNameChange = viewModel::onNameChange,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onPasswordConfirmationChange = viewModel::onPasswordConfirmationChange,
        onSubmit = viewModel::submit,
        onNavigateToLogin = onNavigateToLogin,
        modifier = modifier,
    )
}

@Composable
fun RegisterScreen(
    state: RegisterUiState,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onPasswordConfirmationChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.FieldSpacing, alignment = Alignment.CenterVertically),
    ) {
        AuthHeader()
        Spacer(modifier = Modifier.height(Dimens.SectionSpacing))
        Text(text = stringResource(R.string.register_title), style = MaterialTheme.typography.headlineMedium)
        Text(
            text = stringResource(R.string.register_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        AppTextField(
            value = state.name,
            onValueChange = onNameChange,
            label = stringResource(R.string.label_name),
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isLoading,
            errorText = state.fieldErrors[RegisterField.NAME]?.message(),
            capitalization = KeyboardCapitalization.Words,
        )
        AppTextField(
            value = state.email,
            onValueChange = onEmailChange,
            label = stringResource(R.string.label_email),
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isLoading,
            errorText = state.fieldErrors[RegisterField.EMAIL]?.message(),
            keyboardType = KeyboardType.Email,
        )
        PasswordField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.label_password),
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isLoading,
            errorText = state.fieldErrors[RegisterField.PASSWORD]?.message(),
            imeAction = ImeAction.Next,
        )
        PasswordField(
            value = state.passwordConfirmation,
            onValueChange = onPasswordConfirmationChange,
            label = stringResource(R.string.label_password_confirmation),
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isLoading,
            errorText = state.fieldErrors[RegisterField.CONFIRMATION]?.message(),
            onDone = onSubmit,
        )

        state.error?.let { error ->
            Text(text = error.asMessage(), color = MaterialTheme.colorScheme.error)
        }

        LoadingButton(
            text = stringResource(R.string.action_register),
            isLoading = state.isLoading,
            onClick = onSubmit,
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(
            onClick = onNavigateToLogin,
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.register_have_account))
        }
    }
}

@Composable
private fun RegisterError.message(): String = when (this) {
    RegisterError.NAME_REQUIRED -> stringResource(R.string.field_name_required)
    RegisterError.NAME_TOO_LONG -> stringResource(R.string.field_name_too_long, AuthRules.MAX_NAME_LENGTH)
    RegisterError.NAME_REJECTED -> stringResource(R.string.field_name_rejected)
    RegisterError.EMAIL_REQUIRED -> stringResource(R.string.field_email_required)
    RegisterError.EMAIL_REJECTED -> stringResource(R.string.field_email_rejected)
    RegisterError.PASSWORD_TOO_SHORT -> stringResource(R.string.field_password_too_short, AuthRules.MIN_PASSWORD_LENGTH)
    RegisterError.PASSWORD_REJECTED -> stringResource(R.string.field_password_rejected)
    RegisterError.PASSWORDS_DIFFER -> stringResource(R.string.field_passwords_differ)
}
