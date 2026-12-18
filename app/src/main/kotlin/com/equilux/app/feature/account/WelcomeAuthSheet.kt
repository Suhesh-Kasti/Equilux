package com.equilux.app.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.components.SegmentedControl
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors

@Composable
internal fun AuthSheetContent(
    mode: AuthMode,
    onModeChange: (AuthMode) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
    busy: Boolean,
    syncing: Boolean,
    signedIn: Boolean,
    error: String?,
    notice: String?,
    onForgot: () -> Unit,
    onGoogle: () -> Unit,
    onOffline: () -> Unit,
    onSubmit: () -> Unit,
) {
    val colors = LocalEqColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 600.dp)
            .verticalScroll(rememberScrollState())
            .testTag("welcome_auth_sheet"),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        AuthModeSelector(mode = mode, onModeChange = onModeChange)
        AuthFields(
            mode = mode,
            email = email,
            onEmailChange = onEmailChange,
            password = password,
            onPasswordChange = onPasswordChange,
            confirmPassword = confirmPassword,
            onConfirmPasswordChange = onConfirmPasswordChange,
            enabled = !busy,
            onSubmit = onSubmit,
        )
        if (mode == AuthMode.SIGN_IN) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = onForgot,
                    enabled = !busy,
                    modifier = Modifier.testTag("welcome_forgot"),
                ) {
                    Text(
                        text = stringResource(R.string.welcome_forgot_password),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accent,
                    )
                }
            }
        }
        FeedbackBanner(error = error, notice = notice, syncing = syncing, signedIn = signedIn)
        AuthSubmitButton(
            mode = mode,
            busy = busy,
            syncing = syncing,
            canSubmit = email.isNotBlank() && password.isNotBlank() &&
                (mode == AuthMode.SIGN_IN || confirmPassword.isNotBlank()),
            onSubmit = onSubmit,
        )
        OrDivider()
        AuthSheetFooter(busy = busy, onGoogle = onGoogle, onOffline = onOffline)
    }
}

@Composable
private fun AuthSheetFooter(
    busy: Boolean,
    onGoogle: () -> Unit,
    onOffline: () -> Unit,
) {
    val colors = LocalEqColors.current
    GoogleButton(onClick = onGoogle, enabled = !busy)
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        TextButton(
            onClick = onOffline,
            enabled = !busy,
            modifier = Modifier.testTag("welcome_sheet_offline"),
        ) {
            Text(
                text = stringResource(R.string.welcome_offline_button),
                style = MaterialTheme.typography.labelLarge,
                color = colors.ink,
            )
        }
    }
    Spacer(modifier = Modifier.height(EqSpacing.xxs))
}

@Composable
private fun AuthModeSelector(
    mode: AuthMode,
    onModeChange: (AuthMode) -> Unit,
) {
    SegmentedControl(
        options = listOf(
            stringResource(R.string.welcome_sign_in_button),
            stringResource(R.string.welcome_create_account),
        ),
        selectedIndex = mode.ordinal,
        onSelect = { index -> onModeChange(AuthMode.entries[index]) },
        glass = true,
        modifier = Modifier.fillMaxWidth().testTag("welcome_auth_mode"),
    )
}

@Composable
private fun AuthFields(
    mode: AuthMode,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
    enabled: Boolean,
    onSubmit: () -> Unit,
) {
    AuthTextField(
        value = email,
        onValueChange = onEmailChange,
        label = stringResource(R.string.welcome_email_label),
        placeholder = stringResource(R.string.welcome_email_placeholder),
        keyboardType = KeyboardType.Email,
        imeAction = ImeAction.Next,
        enabled = enabled,
        testTag = "welcome_email",
    )
    AuthPasswordField(
        value = password,
        onValueChange = onPasswordChange,
        label = stringResource(R.string.welcome_password_label),
        placeholder = stringResource(R.string.welcome_password_placeholder),
        testTag = "welcome_password",
        enabled = enabled,
        onDone = { if (mode == AuthMode.SIGN_IN) onSubmit() },
    )
    if (mode == AuthMode.SIGN_UP) {
        AuthPasswordField(
            value = confirmPassword,
            onValueChange = onConfirmPasswordChange,
            label = stringResource(R.string.welcome_confirm_password_label),
            placeholder = stringResource(R.string.welcome_confirm_password_placeholder),
            testTag = "welcome_confirm_password",
            enabled = enabled,
            onDone = onSubmit,
        )
    }
}

@Composable
private fun AuthSubmitButton(
    mode: AuthMode,
    busy: Boolean,
    syncing: Boolean,
    canSubmit: Boolean,
    onSubmit: () -> Unit,
) {
    val text = when {
        syncing -> stringResource(R.string.welcome_syncing)
        busy && mode == AuthMode.SIGN_IN -> stringResource(R.string.welcome_signing_in)
        busy -> stringResource(R.string.welcome_creating_account)
        mode == AuthMode.SIGN_IN -> stringResource(R.string.welcome_sign_in_button)
        else -> stringResource(R.string.welcome_create_account)
    }
    PrimaryPillButton(
        text = text,
        onClick = onSubmit,
        enabled = canSubmit && !busy,
        modifier = Modifier.fillMaxWidth().testTag("welcome_auth_submit"),
    )
}
