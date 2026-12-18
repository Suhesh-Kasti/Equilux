package com.equilux.app.update

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import java.util.Locale

@Composable
fun UpdatePromptHost(viewModel: UpdateViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val manifest = state.manifest
    if (state.showDialog && manifest != null) {
        val colors = LocalEqColors.current
        Dialog(
            onDismissRequest = viewModel::remindLater,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(30.dp))
                        .background(colors.surfaceElevated)
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(listOf(colors.accent, colors.accent.copy(alpha = 0.72f))),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_launcher_fg_daybreak),
                                contentDescription = null,
                                modifier = Modifier.size(70.dp),
                                contentScale = ContentScale.Crop,
                            )
                        }
                        Column {
                            Text(
                                stringResource(R.string.update_available_title),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.ink,
                            )
                            Text(
                                "v${manifest.versionName} · ${String.format(
                                    Locale.US,
                                    "%.1f MB",
                                    manifest.sizeBytes / 1_048_576.0,
                                )}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.update_available_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.secondaryText,
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .eqPanelSurface(
                                shape = RoundedCornerShape(20.dp),
                            ).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            stringResource(R.string.update_changelog_title),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.accent,
                        )
                        (manifest.changelog.ifEmpty { listOf("Bug fixes and improvements") }).forEach { line ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("•", color = colors.accent, style = MaterialTheme.typography.bodyMedium)
                                Text(line, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                            }
                        }
                    }
                    if (state.downloading) {
                        Text(
                            stringResource(R.string.update_downloading),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.accent,
                        )
                    }
                    state.message?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                        )
                    }
                    PrimaryPillButton(
                        text = stringResource(
                            if (state.downloading) R.string.update_downloading else R.string.update_now,
                        ),
                        enabled = !state.downloading,
                        onClick = viewModel::updateNow,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    PillChip(
                        text = stringResource(R.string.update_remind_later),
                        onClick = viewModel::remindLater,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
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
        state.message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText) }
        Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
            PillChip(
                text = stringResource(if (state.checking) R.string.update_checking else R.string.update_check),
                onClick = { viewModel.checkForUpdates(manual = true) },
            )
            state.manifest?.let { manifest ->
                PillChip(
                    text = stringResource(R.string.update_download_install),
                    selected = true,
                    onClick = viewModel::updateNow,
                )
            }
        }
    }
}
