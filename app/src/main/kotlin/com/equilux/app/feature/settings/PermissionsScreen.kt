package com.equilux.app.feature.settings

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.equilux.app.R
import com.equilux.app.steps.HealthPermissions
import com.equilux.app.steps.HealthSyncRunner
import com.equilux.core.design.components.EqDivider
import com.equilux.core.design.components.EqTopBar
import com.equilux.core.design.components.GroupedList
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.SettingRow
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import kotlinx.coroutines.launch

private data class HealthPermissionItem(
    val labelRes: Int,
    val permission: String,
)

private val healthItems = listOf(
    HealthPermissionItem(R.string.permissions_health_steps, HealthPermissions.steps),
    HealthPermissionItem(R.string.permissions_health_sleep, HealthPermissions.sleep),
    HealthPermissionItem(R.string.permissions_health_exercise, HealthPermissions.exercise),
    HealthPermissionItem(R.string.permissions_health_distance, HealthPermissions.distance),
    HealthPermissionItem(R.string.permissions_health_calories, HealthPermissions.activeCalories),
    HealthPermissionItem(R.string.permissions_health_heart, HealthPermissions.heartRate),
    HealthPermissionItem(R.string.permissions_health_weight, HealthPermissions.weight),
    HealthPermissionItem(R.string.permissions_health_body_fat, HealthPermissions.bodyFat),
)

@Composable
fun PermissionsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalEqColors.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refresh by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val notificationsGranted = remember(refresh) {
        NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }
    val photosGranted = remember(refresh) { isGranted(context, Manifest.permission.READ_MEDIA_IMAGES) }
    val cameraGranted = remember(refresh) { isGranted(context, Manifest.permission.CAMERA) }
    val micGranted = remember(refresh) { isGranted(context, Manifest.permission.RECORD_AUDIO) }
    val installGranted = remember(refresh) { context.packageManager.canRequestPackageInstalls() }
    val exactAlarmGranted = remember(refresh) {
        (context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.canScheduleExactAlarms() == true
    }
    val healthAvailable = remember { HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE }
    var healthGranted by remember { mutableStateOf<Set<String>>(emptySet()) }
    LaunchedEffect(healthAvailable, refresh) {
        if (healthAvailable) {
            healthGranted = runCatching {
                HealthConnectClient.getOrCreate(context).permissionController.getGrantedPermissions()
            }.getOrDefault(emptySet())
        }
    }
    val refreshLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val healthLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { granted ->
        healthGranted = granted
        refresh++
        if (HealthPermissions.steps in granted || HealthPermissions.sleep in granted) {
            scope.launch { runCatching { HealthSyncRunner.run(context) } }
        }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                EqTopBar(
                    title = stringResource(R.string.permissions_title),
                    onBack = onDismiss,
                    modifier = Modifier.testTag("permissions_top_bar"),
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("permissions_screen"),
                    contentPadding = PaddingValues(horizontal = EqSpacing.page, vertical = EqSpacing.s),
                    verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
                ) {
                    item {
                        Text(
                            text = stringResource(R.string.permissions_intro),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.secondaryText,
                        )
                    }
                    item {
                        NotificationsSection(
                            granted = notificationsGranted,
                            onAction = {
                                if (ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS,
                                    ) ==
                                    PackageManager.PERMISSION_GRANTED
                                ) {
                                    openNotificationSettings(context)
                                } else {
                                    refreshLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                        )
                    }
                    item {
                        MediaSection(
                            photosGranted = photosGranted,
                            cameraGranted = cameraGranted,
                            micGranted = micGranted,
                            onPhotos = {
                                requestOrOpen(photosGranted, context) {
                                    refreshLauncher.launch(Manifest.permission.READ_MEDIA_IMAGES)
                                }
                            },
                            onCamera = {
                                requestOrOpen(cameraGranted, context) {
                                    refreshLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            onMic = {
                                requestOrOpen(micGranted, context) {
                                    refreshLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                        )
                    }
                    item {
                        UpdatesSection(granted = installGranted, onAction = { openUnknownSources(context) })
                    }
                    item {
                        HealthSection(
                            available = healthAvailable,
                            granted = healthGranted,
                            onManage = { healthLauncher.launch(HealthPermissions.requestSet()) },
                        )
                    }
                    item {
                        AlarmsSection(
                            granted = exactAlarmGranted,
                            onAction = { openExactAlarmSettings(context) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationsSection(
    granted: Boolean,
    onAction: () -> Unit,
) {
    GroupedList(title = stringResource(R.string.permissions_section_notifications)) {
        PermissionActionRow(
            titleRes = R.string.permissions_notifications_title,
            subtitleRes = R.string.permissions_notifications_subtitle,
            granted = granted,
            onAction = onAction,
            testTag = "permission_notifications",
        )
    }
}

@Composable
private fun MediaSection(
    photosGranted: Boolean,
    cameraGranted: Boolean,
    micGranted: Boolean,
    onPhotos: () -> Unit,
    onCamera: () -> Unit,
    onMic: () -> Unit,
) {
    GroupedList(title = stringResource(R.string.permissions_section_media)) {
        PermissionActionRow(
            titleRes = R.string.permissions_photos_title,
            subtitleRes = R.string.permissions_photos_subtitle,
            granted = photosGranted,
            onAction = onPhotos,
            testTag = "permission_photos",
        )
        EqDivider()
        PermissionActionRow(
            titleRes = R.string.permissions_camera_title,
            subtitleRes = R.string.permissions_camera_subtitle,
            granted = cameraGranted,
            onAction = onCamera,
            testTag = "permission_camera",
        )
        EqDivider()
        PermissionActionRow(
            titleRes = R.string.permissions_microphone_title,
            subtitleRes = R.string.permissions_microphone_subtitle,
            granted = micGranted,
            onAction = onMic,
            testTag = "permission_microphone",
        )
    }
}

@Composable
private fun UpdatesSection(
    granted: Boolean,
    onAction: () -> Unit,
) {
    GroupedList(title = stringResource(R.string.permissions_section_updates)) {
        PermissionActionRow(
            titleRes = R.string.permissions_install_title,
            subtitleRes = R.string.permissions_install_subtitle,
            granted = granted,
            onAction = onAction,
            testTag = "permission_install",
        )
    }
}

@Composable
private fun HealthSection(
    available: Boolean,
    granted: Set<String>,
    onManage: () -> Unit,
) {
    val colors = LocalEqColors.current
    GroupedList(title = stringResource(R.string.permissions_section_health)) {
        if (!available) {
            Text(
                text = stringResource(R.string.permissions_health_unavailable),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
                modifier = Modifier.padding(EqSpacing.m),
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(EqSpacing.m),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
            ) {
                Text(
                    text = stringResource(R.string.permissions_health_intro),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                    modifier = Modifier.weight(1f),
                )
                val actionLabel = if (granted.isEmpty()) {
                    R.string.permissions_health_grant
                } else {
                    R.string.permissions_health_manage
                }
                PillChip(
                    text = stringResource(actionLabel),
                    selected = granted.isNotEmpty(),
                    onClick = onManage,
                    modifier = Modifier.testTag("permission_health_manage"),
                )
            }
            healthItems.forEach { item ->
                EqDivider()
                SettingRow(
                    title = stringResource(item.labelRes),
                    trailing = {
                        Text(
                            text = stringResource(
                                if (item.permission in
                                    granted
                                ) {
                                    R.string.permissions_granted
                                } else {
                                    R.string.permissions_not_granted
                                },
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (item.permission in granted) colors.data.positive.deep else colors.secondaryText,
                        )
                    },
                    modifier = Modifier.testTag("permission_health_${item.labelRes}"),
                )
            }
        }
    }
}

@Composable
private fun AlarmsSection(
    granted: Boolean,
    onAction: () -> Unit,
) {
    GroupedList(title = stringResource(R.string.permissions_section_alarms)) {
        PermissionActionRow(
            titleRes = R.string.permissions_exact_alarms_title,
            subtitleRes = R.string.permissions_exact_alarms_subtitle,
            granted = granted,
            onAction = onAction,
            testTag = "permission_exact_alarms",
        )
    }
}

@Composable
private fun PermissionActionRow(
    titleRes: Int,
    subtitleRes: Int,
    granted: Boolean,
    onAction: () -> Unit,
    testTag: String,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .padding(horizontal = EqSpacing.m, vertical = EqSpacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink,
            )
            Text(
                text = stringResource(subtitleRes),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        }
        PillChip(
            text = stringResource(if (granted) R.string.permissions_granted else R.string.permissions_allow),
            selected = granted,
            onClick = onAction,
        )
    }
}

private fun requestOrOpen(
    granted: Boolean,
    context: Context,
    request: () -> Unit,
) {
    if (granted) openAppDetails(context) else request()
}

private fun isGranted(
    context: Context,
    permission: String,
): Boolean = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

private fun openNotificationSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

private fun openAppDetails(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData("package:${context.packageName}".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

private fun openUnknownSources(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                .setData("package:${context.packageName}".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }.onFailure { openAppDetails(context) }
}

private fun openExactAlarmSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                .setData("package:${context.packageName}".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }.onFailure { openAppDetails(context) }
}
