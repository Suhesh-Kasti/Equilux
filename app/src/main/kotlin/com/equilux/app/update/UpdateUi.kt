package com.equilux.app.update

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.equilux.app.BuildConfig
import com.equilux.app.R
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.components.pressScale
import com.equilux.core.design.surface.eqGlassSurface
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import java.util.Locale

@Composable
fun UpdatePromptHost(viewModel: UpdateViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val manifest = state.manifest
    if (state.showDialog && manifest != null) {
        UpdateDialog(
            state = state,
            manifest = manifest,
            onUpdateNow = viewModel::updateNow,
            onRemindLater = viewModel::remindLater,
            onDismiss = viewModel::dismissDialog,
        )
    }
}

@Composable
private fun UpdateDialog(
    state: UpdateUiState,
    manifest: UpdateManifest,
    onUpdateNow: () -> Unit,
    onRemindLater: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalEqColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.ink.copy(alpha = 0.32f))
                .padding(18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .eqGlassSurface(shape = RoundedCornerShape(30.dp), elevated = true)
                    .clip(RoundedCornerShape(30.dp))
                    .testTag("update_dialog"),
            ) {
                UpdateDialogHeader(manifest = manifest)
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
                ) {
                    Text(
                        stringResource(R.string.update_available_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.secondaryText,
                    )
                    UpdateChangelog(changelog = manifest.changelog)
                    if (state.downloading) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)),
                            color = colors.accent,
                            trackColor = colors.chip,
                        )
                    }
                    state.message?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                            modifier = Modifier.testTag("update_message"),
                        )
                    }
                    PrimaryPillButton(
                        text = stringResource(
                            if (state.downloading) R.string.update_downloading else R.string.update_now,
                        ),
                        enabled = !state.downloading,
                        onClick = onUpdateNow,
                        modifier = Modifier.fillMaxWidth().testTag("update_now"),
                    )
                    UpdateSecondaryButton(
                        text = stringResource(R.string.update_remind_later),
                        onClick = onRemindLater,
                        modifier = Modifier.testTag("update_later"),
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdateDialogHeader(manifest: UpdateManifest) {
    val colors = LocalEqColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        colors.accent.copy(alpha = 0.22f),
                        colors.accentContainer.copy(alpha = 0.55f),
                        colors.surfaceElevated,
                    ),
                ),
            ).padding(20.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.m),
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(colors.accent, colors.accent.copy(alpha = 0.72f)))),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_fg_daybreak),
                    contentDescription = null,
                    modifier = Modifier.size(76.dp),
                    contentScale = ContentScale.Crop,
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.update_available_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
                ) {
                    VersionPill(text = "v${manifest.versionName}")
                    VersionPill(
                        text = String.format(Locale.US, "%.1f MB", manifest.sizeBytes / 1_048_576.0),
                    )
                }
            }
        }
    }
}

@Composable
private fun VersionPill(text: String) {
    val colors = LocalEqColors.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = colors.accent,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(colors.accentContainer)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun UpdateChangelog(changelog: List<String>) {
    val colors = LocalEqColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .eqPanelSurface(shape = RoundedCornerShape(22.dp))
            .heightIn(max = 260.dp)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            stringResource(R.string.update_changelog_title),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = colors.accent,
        )
        (changelog.ifEmpty { listOf("Bug fixes and improvements") }).forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .padding(top = 7.dp)
                        .size(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent),
                )
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun UpdateSettingsCard(
    viewModel: UpdateViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalEqColors.current
    Column(
        modifier = modifier.fillMaxWidth().eqPanelSurface(shape = RoundedCornerShape(24.dp)).padding(EqSpacing.m),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.update_settings_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                )
                Text(
                    stringResource(R.string.update_settings_subtitle, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
            }
            VersionPill(text = "v${BuildConfig.VERSION_NAME}")
        }
        state.message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText) }
        if (state.checking && state.manifest == null) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)),
                color = colors.accent,
                trackColor = colors.chip,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
            PillChip(
                text = stringResource(if (state.checking) R.string.update_checking else R.string.update_check),
                onClick = { viewModel.checkForUpdates(manual = true) },
                modifier = Modifier.testTag("update_check"),
            )
            state.manifest?.let {
                PillChip(
                    text = stringResource(R.string.update_download_install),
                    selected = true,
                    onClick = viewModel::updateNow,
                    modifier = Modifier.testTag("update_download_install"),
                )
            }
        }
    }
}

@Composable
private fun UpdateSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(50)
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .pressScale(interaction)
            .clip(shape)
            .background(colors.surfaceElevated)
            .border(1.dp, colors.hairline, shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
        )
    }
}
