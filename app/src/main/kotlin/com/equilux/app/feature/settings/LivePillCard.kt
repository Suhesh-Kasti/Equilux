package com.equilux.app.feature.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import com.equilux.app.R
import com.equilux.app.notifications.LivePillManager
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.wellness.WellnessSnapshot
import kotlinx.coroutines.launch

@Composable
fun LivePillCard(
    wellness: WellnessSnapshot,
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalEqColors.current
    val current = wellness.livePill
    var enabled by rememberSaveable(current.enabled) { mutableStateOf(current.enabled) }
    var status by rememberSaveable { mutableStateOf("") }
    val notificationsOn =
        remember {
            runCatching {
                NotificationManagerCompat
                    .from(
                        context,
                    ).areNotificationsEnabled()
            }.getOrDefault(false)
        }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .eqPanelSurface(
                shape = RoundedCornerShape(24.dp),
            ).padding(EqSpacing.m)
            .testTag("settings_live_pill_card"),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.s), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.settings_live_pill_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            PillChip(
                text = stringResource(if (enabled) R.string.common_on else R.string.common_off),
                selected = enabled,
                onClick = {
                    enabled = !enabled
                    val nextEnabled = enabled
                    if (nextEnabled) {
                        com.equilux.app.notifications.LivePillDismissReceiver
                            .resetDismissed(context)
                    }
                    onUpdateWellness?.invoke { snapshot ->
                        snapshot.copy(livePill = snapshot.livePill.copy(enabled = nextEnabled))
                    }
                    scope.launch {
                        kotlinx.coroutines.delay(200)
                        LivePillManager.refresh(context)
                        status = if (nextEnabled) "Automatic live pill turned on" else "Live pill turned off"
                    }
                },
                modifier = Modifier.testTag("settings_live_pill_toggle"),
            )
        }
        Text(
            text = stringResource(R.string.settings_live_pill_automatic_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
        Text(
            text = stringResource(R.string.settings_live_pill_auto_examples),
            style = MaterialTheme.typography.bodySmall,
            color = colors.ink,
        )
        Text(
            text = stringResource(R.string.settings_live_pill_auto_schedule),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
        if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        PillChip(
            text = stringResource(R.string.settings_live_pill_save),
            onClick = {
                if (enabled) {
                    com.equilux.app.notifications.LivePillDismissReceiver
                        .resetDismissed(context)
                }
                onUpdateWellness?.invoke { snapshot ->
                    snapshot.copy(livePill = snapshot.livePill.copy(enabled = enabled))
                }
                scope.launch {
                    kotlinx.coroutines.delay(200)
                    LivePillManager.refresh(context)
                    status = when {
                        !enabled -> "Live pill turned off"
                        !notificationsOn -> "Enable notifications for Equilux to see the live pill"
                        else -> "Automatic live pill turned on"
                    }
                }
            },
            modifier = Modifier.testTag("settings_live_pill_save"),
        )
        PillChip(
            text = stringResource(R.string.settings_live_pill_system),
            onClick = {
                if (android.os.Build.VERSION.SDK_INT >= 36) {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    }.onFailure { status = "Open system settings > Notifications > Live Updates" }
                } else {
                    status = "Live Updates require Android 16 or newer"
                }
            },
            modifier = Modifier.testTag("settings_live_pill_system"),
        )
    }
}
