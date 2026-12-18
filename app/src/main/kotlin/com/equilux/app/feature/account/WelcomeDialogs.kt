package com.equilux.app.feature.account

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.equilux.app.R
import com.equilux.core.design.components.EqDialog
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.account.normalizeServerUrl

@Composable
internal fun ForgotPasswordDialog(
    initialEmail: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var invalid by rememberSaveable { mutableStateOf(false) }
    val error = stringResource(R.string.welcome_email_invalid)
    EqDialog(
        visible = true,
        onDismiss = onDismiss,
        title = stringResource(R.string.welcome_forgot_title),
        text = stringResource(R.string.welcome_forgot_subtitle),
        confirmLabel = stringResource(R.string.welcome_forgot_send),
        onConfirm = {
            val trimmed = email.trim()
            if (trimmed.isBlank() || "@" !in trimmed) {
                invalid = true
            } else {
                onSubmit(trimmed)
            }
        },
        dismissLabel = stringResource(R.string.common_cancel),
    ) {
        AuthTextField(
            value = email,
            onValueChange = {
                email = it
                invalid = false
            },
            label = stringResource(R.string.welcome_email_label),
            placeholder = stringResource(R.string.welcome_email_placeholder),
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Done,
            enabled = true,
            testTag = "welcome_reset_email",
            leadingIcon = null,
        )
        if (invalid) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = LocalEqColors.current.data.warning.deep,
                modifier = Modifier.testTag("welcome_reset_error"),
            )
        }
    }
}

@Composable
internal fun ServerDialog(
    currentUrl: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var url by rememberSaveable { mutableStateOf(currentUrl) }
    var invalid by rememberSaveable { mutableStateOf(false) }
    val error = stringResource(R.string.welcome_server_invalid)
    EqDialog(
        visible = true,
        onDismiss = onDismiss,
        title = stringResource(R.string.welcome_change_server_title),
        text = stringResource(R.string.welcome_change_server_subtitle),
        confirmLabel = stringResource(R.string.welcome_server_save),
        onConfirm = {
            val normalized = normalizeServerUrl(url)
            if (normalized == null) {
                invalid = true
            } else {
                onSave(normalized)
            }
        },
        dismissLabel = stringResource(R.string.common_cancel),
    ) {
        AuthTextField(
            value = url,
            onValueChange = {
                url = it
                invalid = false
            },
            label = stringResource(R.string.welcome_change_server_title),
            placeholder = stringResource(R.string.welcome_server_hint),
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Done,
            enabled = true,
            testTag = "welcome_server_url",
            leadingIcon = null,
        )
        if (invalid) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = LocalEqColors.current.data.warning.deep,
                modifier = Modifier.testTag("welcome_server_error"),
            )
        }
    }
}
