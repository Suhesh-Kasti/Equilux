package com.equilux.app.feature.move

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import com.equilux.app.R
import com.equilux.app.steps.HealthPermissions
import com.equilux.app.steps.HealthSyncRunner
import com.equilux.core.design.components.EqDialog
import com.equilux.core.design.components.EqIcon
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import kotlinx.coroutines.launch

@Composable
fun HealthConnectCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stepsPermission = remember { HealthPermissions.steps }
    val sleepPermission = remember { HealthPermissions.sleep }
    val sdkStatus = remember { HealthConnectClient.getSdkStatus(context) }
    val available = sdkStatus == HealthConnectClient.SDK_AVAILABLE
    var stepsGranted by remember { mutableStateOf(false) }
    var sleepGranted by remember { mutableStateOf(false) }
    var syncing by remember { mutableStateOf(false) }
    var synced by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showRationale by rememberSaveable { mutableStateOf(false) }

    fun runSync() {
        if (syncing) return
        scope.launch {
            syncing = true
            synced = false
            error = null
            val result = runCatching { HealthSyncRunner.run(context) }
            result.onFailure { error = it.message ?: "Health Connect error" }
            syncing = false
            synced = result.isSuccess
        }
    }
    val launcher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract(),
    ) { granted ->
        stepsGranted = stepsPermission in granted
        sleepGranted = sleepPermission in granted
        if (stepsGranted || sleepGranted) runSync()
    }
    LaunchedEffect(available) {
        if (available) {
            runCatching {
                val client = HealthConnectClient.getOrCreate(context)
                val permissions = client.permissionController.getGrantedPermissions()
                stepsGranted = stepsPermission in permissions
                sleepGranted = sleepPermission in permissions
            }
            if (stepsGranted || sleepGranted) runSync()
        }
    }
    HealthConnectRow(
        sdkStatus = sdkStatus,
        stepsGranted = stepsGranted,
        sleepGranted = sleepGranted,
        syncing = syncing,
        synced = synced,
        error = error,
        onAction = {
            if (stepsGranted && sleepGranted) runSync() else showRationale = true
        },
        modifier = modifier,
    )
    if (showRationale) {
        EqDialog(
            visible = true,
            onDismiss = { showRationale = false },
            title = stringResource(R.string.health_rationale_title),
            confirmLabel = stringResource(R.string.move_health_allow),
            onConfirm = {
                showRationale = false
                launcher.launch(HealthPermissions.requestSet())
            },
            dismissLabel = stringResource(R.string.common_cancel),
        ) {
            Text(
                text = stringResource(R.string.health_rationale_body),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalEqColors.current.secondaryText,
            )
        }
    }
}

@Composable
private fun HealthConnectRow(
    sdkStatus: Int,
    stepsGranted: Boolean,
    sleepGranted: Boolean,
    syncing: Boolean,
    synced: Boolean,
    error: String?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val available = sdkStatus == HealthConnectClient.SDK_AVAILABLE
    val connected = stepsGranted || sleepGranted
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .eqPanelSurface(shape = shape)
            .padding(horizontal = EqSpacing.m, vertical = EqSpacing.s)
            .testTag("move_health_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(CircleShape).eqPanelSurface(
                shape = CircleShape,
                elevated = false,
                tint = colors.accentContainer,
            ),
            contentAlignment = Alignment.Center,
        ) {
            EqIcon(icon = EqIcons.Favorite, contentDescription = null, tint = colors.accent, size = 19.dp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(healthTitleRes(available, connected)),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink,
            )
            Text(
                text = healthSubtitleText(sdkStatus, available, stepsGranted, sleepGranted, syncing, synced, error),
                style = MaterialTheme.typography.bodySmall,
                color = if (error != null) colors.data.warning.deep else colors.secondaryText,
            )
            if (available) {
                Text(
                    text = stringResource(R.string.health_wearables_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                )
            }
        }
        if (available) {
            PillChip(
                text = healthActionText(stepsGranted, sleepGranted, syncing),
                selected = connected,
                onClick = onAction,
                modifier = Modifier.testTag("move_health_action"),
            )
        }
    }
}

@Composable
private fun healthSubtitleText(
    sdkStatus: Int,
    available: Boolean,
    stepsGranted: Boolean,
    sleepGranted: Boolean,
    syncing: Boolean,
    synced: Boolean,
    error: String?,
): String =
    when {
        !available && sdkStatus == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> {
            stringResource(R.string.move_health_update_subtitle)
        }

        !available -> {
            stringResource(R.string.move_health_unavailable_subtitle)
        }

        error != null -> {
            stringResource(R.string.move_health_sync_failed, error)
        }

        syncing -> {
            stringResource(R.string.move_health_syncing_subtitle)
        }

        stepsGranted && !sleepGranted -> {
            stringResource(R.string.move_health_sleep_missing)
        }

        synced -> {
            stringResource(R.string.move_health_synced_subtitle)
        }

        stepsGranted || sleepGranted -> {
            stringResource(R.string.move_health_connected_subtitle)
        }

        else -> {
            stringResource(R.string.move_health_connect_subtitle)
        }
    }

@Composable
private fun healthActionText(
    stepsGranted: Boolean,
    sleepGranted: Boolean,
    syncing: Boolean,
): String =
    when {
        syncing -> stringResource(R.string.move_health_syncing)
        stepsGranted && !sleepGranted -> stringResource(R.string.move_health_allow_sleep)
        stepsGranted && sleepGranted -> stringResource(R.string.move_health_sync_now)
        else -> stringResource(R.string.move_health_connect_action)
    }

private fun healthTitleRes(
    available: Boolean,
    connected: Boolean,
): Int =
    when {
        !available -> R.string.move_health_unavailable_title
        connected -> R.string.move_health_connected_title
        else -> R.string.move_health_connect_title
    }
