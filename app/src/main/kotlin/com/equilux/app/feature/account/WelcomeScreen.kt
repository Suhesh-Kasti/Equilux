package com.equilux.app.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.app.auth.GoogleSignInClient
import com.equilux.app.auth.GoogleSignInOutcome
import com.equilux.app.auth.findActivity
import com.equilux.core.design.components.EqBottomSheet
import com.equilux.core.design.components.EqIcon
import com.equilux.core.design.components.EqScaffold
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalCalmMode
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WelcomeScreen(
    account: AccountUiState,
    appearance: WelcomeAppearance,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit,
    onGoogleToken: (String, String) -> Unit,
    onForgotPassword: (String) -> Unit,
    onContinueOffline: () -> Unit,
    onServerChange: (String) -> Unit,
    onGoogleError: (String) -> Unit,
    onClearFeedback: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = remember { WelcomeScreenState() }
    val lines = welcomeLines(appearance.companionName)
    val reduced = LocalEqMotion.current.reduced || LocalCalmMode.current
    LaunchedEffect(reduced, state.authOpen) {
        if (!reduced && !state.authOpen) {
            while (true) {
                delay(3600L)
                state.lineIndex = (state.lineIndex + 1) % lines.size
            }
        }
    }
    val googleAction = rememberGoogleAction(onGoogleToken, onGoogleError)
    EqScaffold(modifier = modifier.fillMaxSize()) {
        WelcomeLayout(
            message = lines[state.lineIndex % lines.size],
            companionStyle = appearance.companionStyle,
            companionBeard = appearance.companionBeard,
            serverUrl = account.serverUrl,
            busy = account.busy,
            onBubbleClick = { state.lineIndex = (state.lineIndex + 1) % lines.size },
            onCompanionClick = {
                state.openAuth(AuthMode.SIGN_IN, line = lines.lastIndex)
                onClearFeedback()
            },
            onSignIn = {
                state.openAuth(AuthMode.SIGN_IN)
                onClearFeedback()
            },
            onSignUp = {
                state.openAuth(AuthMode.SIGN_UP)
                onClearFeedback()
            },
            onOffline = onContinueOffline,
            onServerClick = { state.serverOpen = true },
        )
    }
    WelcomeOverlays(
        state = state,
        account = account,
        noticeText = accountNoticeText(account.notice),
        onSignIn = onSignIn,
        onSignUp = onSignUp,
        onForgotPassword = onForgotPassword,
        onContinueOffline = onContinueOffline,
        onServerChange = onServerChange,
        onGoogle = googleAction,
        onClearFeedback = onClearFeedback,
    )
}

@Composable
private fun WelcomeOverlays(
    state: WelcomeScreenState,
    account: AccountUiState,
    noticeText: String?,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit,
    onForgotPassword: (String) -> Unit,
    onContinueOffline: () -> Unit,
    onServerChange: (String) -> Unit,
    onGoogle: () -> Unit,
    onClearFeedback: () -> Unit,
) {
    AuthDrawer(
        open = state.authOpen,
        mode = state.authMode,
        account = account,
        noticeText = noticeText,
        email = state.email,
        onEmailChange = {
            state.email = it
            onClearFeedback()
        },
        password = state.password,
        onPasswordChange = {
            state.password = it
            onClearFeedback()
        },
        confirmPassword = state.confirmPassword,
        onConfirmPasswordChange = {
            state.confirmPassword = it
            onClearFeedback()
        },
        onModeChange = {
            state.authMode = it
            onClearFeedback()
        },
        onDismiss = {
            state.authOpen = false
            onClearFeedback()
        },
        onSubmit = {
            if (state.authMode == AuthMode.SIGN_IN) {
                onSignIn(state.email.trim(), state.password)
            } else {
                onSignUp(state.email.trim(), state.password, state.confirmPassword)
            }
        },
        onForgot = { state.forgotOpen = true },
        onGoogle = onGoogle,
        onOffline = {
            state.authOpen = false
            onContinueOffline()
        },
    )
    WelcomeDialogs(
        state = state,
        serverUrl = account.serverUrl,
        onForgotPassword = onForgotPassword,
        onServerChange = onServerChange,
    )
}

@Composable
private fun WelcomeDialogs(
    state: WelcomeScreenState,
    serverUrl: String,
    onForgotPassword: (String) -> Unit,
    onServerChange: (String) -> Unit,
) {
    if (state.forgotOpen) {
        ForgotPasswordDialog(
            initialEmail = state.email,
            onDismiss = { state.forgotOpen = false },
            onSubmit = { value ->
                state.forgotOpen = false
                onForgotPassword(value)
            },
        )
    }
    if (state.serverOpen) {
        ServerDialog(
            currentUrl = serverUrl,
            onDismiss = { state.serverOpen = false },
            onSave = { value ->
                state.serverOpen = false
                onServerChange(value)
            },
        )
    }
}

@Composable
private fun welcomeLines(companionName: String): List<String> {
    val name = companionName.ifBlank { "Kamini" }
    return listOf(
        stringResource(R.string.welcome_line_welcome),
        stringResource(R.string.welcome_line_intro, name),
        stringResource(R.string.welcome_line_care),
        stringResource(R.string.welcome_line_tap),
    )
}

@Composable
private fun WelcomeLayout(
    message: String,
    companionStyle: com.equilux.core.domain.preferences.CompanionStyle,
    companionBeard: Boolean,
    serverUrl: String,
    busy: Boolean,
    onBubbleClick: () -> Unit,
    onCompanionClick: () -> Unit,
    onSignIn: () -> Unit,
    onSignUp: () -> Unit,
    onOffline: () -> Unit,
    onServerClick: () -> Unit,
) {
    val colors = LocalEqColors.current
    Box(modifier = Modifier.fillMaxSize().testTag("welcome_screen")) {
        WelcomeDecorations(modifier = Modifier.matchParentSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = EqSpacing.page),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WelcomeBrand()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CompanionStage(
                    companionStyle = companionStyle,
                    companionBeard = companionBeard,
                    message = message,
                    onCompanionClick = onCompanionClick,
                    onBubbleClick = onBubbleClick,
                )
                Spacer(modifier = Modifier.height(EqSpacing.s))
            }
            WelcomeActions(
                busy = busy,
                onSignIn = onSignIn,
                onSignUp = onSignUp,
                onOffline = onOffline,
            )
            Spacer(modifier = Modifier.height(EqSpacing.xs))
            ServerLabel(serverUrl = serverUrl, onClick = onServerClick)
            Spacer(modifier = Modifier.height(EqSpacing.xs))
        }
    }
}

@Composable
private fun ServerLabel(
    serverUrl: String,
    onClick: () -> Unit,
) {
    val colors = LocalEqColors.current
    TextButton(onClick = onClick, modifier = Modifier.testTag("welcome_server")) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            EqIcon(icon = EqIcons.CloudDone, contentDescription = null, tint = colors.secondaryText, size = 13.dp)
            Text(
                text = stringResource(
                    R.string.welcome_server_button,
                    serverUrl.removePrefix("https://").removePrefix("http://"),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText,
            )
        }
    }
}

@Composable
private fun WelcomeActions(
    busy: Boolean,
    onSignIn: () -> Unit,
    onSignUp: () -> Unit,
    onOffline: () -> Unit,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        PrimaryPillButton(
            text = stringResource(R.string.welcome_sign_in_button),
            onClick = onSignIn,
            enabled = !busy,
            modifier = Modifier.weight(1f).testTag("welcome_sign_in"),
        )
        SecondaryPillButton(
            text = stringResource(R.string.welcome_sign_up_button),
            onClick = onSignUp,
            enabled = !busy,
            modifier = Modifier.weight(1f),
            testTag = "welcome_sign_up",
        )
    }
    TextButton(
        onClick = onOffline,
        enabled = !busy,
        modifier = Modifier.testTag("welcome_offline"),
    ) {
        Text(
            text = stringResource(R.string.welcome_offline_button),
            style = MaterialTheme.typography.labelLarge,
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun AuthDrawer(
    open: Boolean,
    mode: AuthMode,
    account: AccountUiState,
    noticeText: String?,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
    onModeChange: (AuthMode) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
    onForgot: () -> Unit,
    onGoogle: () -> Unit,
    onOffline: () -> Unit,
) {
    val titleRes = if (mode == AuthMode.SIGN_IN) R.string.welcome_sign_in_title else R.string.welcome_sign_up_title
    EqBottomSheet(
        visible = open,
        onDismiss = onDismiss,
        title = stringResource(titleRes),
    ) {
        AuthSheetContent(
            mode = mode,
            onModeChange = onModeChange,
            email = email,
            onEmailChange = onEmailChange,
            password = password,
            onPasswordChange = onPasswordChange,
            confirmPassword = confirmPassword,
            onConfirmPasswordChange = onConfirmPasswordChange,
            busy = account.busy,
            syncing = account.syncing,
            signedIn = account.signedIn,
            error = account.error,
            notice = noticeText,
            onForgot = onForgot,
            onGoogle = onGoogle,
            onOffline = onOffline,
            onSubmit = onSubmit,
        )
    }
}

@Composable
private fun rememberGoogleAction(
    onGoogleToken: (String, String) -> Unit,
    onGoogleError: (String) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val googleClient = remember(context) { GoogleSignInClient(context) }
    return {
        val activity = context.findActivity()
        if (activity == null) {
            onGoogleError("Google sign-in is unavailable right now.")
        } else {
            scope.launch {
                when (val outcome = googleClient.signIn(activity)) {
                    is GoogleSignInOutcome.Success -> onGoogleToken(outcome.idToken, outcome.nonce)
                    is GoogleSignInOutcome.Failure -> onGoogleError(outcome.message)
                }
            }
        }
    }
}
