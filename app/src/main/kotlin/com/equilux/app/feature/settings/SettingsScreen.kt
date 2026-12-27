package com.equilux.app.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.equilux.app.BuildConfig
import com.equilux.app.R
import com.equilux.app.devToolsEnabled
import com.equilux.app.feature.account.AccountSummary
import com.equilux.app.feature.fuel.FuelAiCard
import com.equilux.app.feature.move.HealthConnectCard
import com.equilux.app.update.UpdateSettingsCard
import com.equilux.app.update.UpdateViewModel
import com.equilux.core.design.components.EqDialog
import com.equilux.core.design.components.EqDivider
import com.equilux.core.design.components.EqTopBar
import com.equilux.core.design.components.GroupedList
import com.equilux.core.design.components.SettingRow
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.domain.data.UserProfile
import com.equilux.core.domain.nutrition.Sex
import com.equilux.core.domain.preferences.IconLook
import com.equilux.core.domain.preferences.ThemeSettings
import com.equilux.core.domain.wellness.WellnessSnapshot

@Composable
fun SettingsScreen(
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
    onBack: () -> Unit,
    onOpenDesignLab: () -> Unit,
    onSelectIconLook: (IconLook) -> Unit,
    modifier: Modifier = Modifier,
    wallpaperViewModel: WallpaperViewModel? = null,
    account: AccountSummary? = null,
    onOpenAuth: (() -> Unit)? = null,
    onSyncNow: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
    profile: UserProfile? = null,
    onEditProfile: (() -> Unit)? = null,
    wellness: WellnessSnapshot = WellnessSnapshot(),
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)? = null,
    updateViewModel: UpdateViewModel? = null,
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val horizontal = Modifier.padding(horizontal = EqSpacing.page)
    val context = LocalContext.current
    var showPermissions by rememberSaveable { mutableStateOf(false) }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var showCycle by rememberSaveable { mutableStateOf(false) }
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("settings_screen"),
        contentPadding = PaddingValues(bottom = EqSpacing.section + navBottom),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
    ) {
        item {
            EqTopBar(
                title = stringResource(R.string.settings_title),
                onBack = onBack,
                modifier = Modifier.testTag("settings_top_bar"),
            )
        }
        item { AppearanceGroup(settings, onUpdateSettings, onSelectIconLook, horizontal, profile?.sex) }
        item { ProfileSettingsGroup(settings, onUpdateSettings, horizontal, profile, onEditProfile) }
        item { ProfilePhotoCard(modifier = horizontal) }
        item { ExercisePlanCard(wellness = wellness, onUpdateWellness = onUpdateWellness, modifier = horizontal) }
        if (profile?.sex == Sex.FEMALE) {
            item {
                GroupedList(title = stringResource(R.string.settings_cycle_section), modifier = horizontal) {
                    SettingRow(
                        title = stringResource(R.string.settings_cycle_row),
                        subtitle = cycleSummary(context) ?: stringResource(R.string.settings_cycle_subtitle),
                        icon = EqIcons.CalendarMonth,
                        onClick = { showCycle = true },
                        modifier = Modifier.testTag("settings_cycle"),
                    )
                }
            }
        }
        item { WallpaperSettingsGroup(settings = settings, modifier = horizontal, viewModel = wallpaperViewModel) }
        item {
            AccountSettingsGroup(
                account = account,
                onOpenAuth = onOpenAuth,
                onSyncNow = onSyncNow,
                onSignOut = onSignOut,
                modifier = horizontal,
            )
        }
        item { HealthConnectCard(modifier = horizontal) }
        item { FuelAiCard(wellness = wellness, onUpdateWellness = onUpdateWellness, modifier = horizontal) }
        item { BackupCard(modifier = horizontal) }
        item { LivePillCard(wellness = wellness, onUpdateWellness = onUpdateWellness, modifier = horizontal) }
        updateViewModel?.let { vm -> item { UpdateSettingsCard(viewModel = vm, modifier = horizontal) } }
        item {
            GroupedList(title = stringResource(R.string.settings_section_privacy), modifier = horizontal) {
                SettingRow(
                    title = stringResource(R.string.settings_permissions_row),
                    subtitle = stringResource(R.string.settings_permissions_subtitle),
                    icon = EqIcons.Lock,
                    onClick = { showPermissions = true },
                    modifier = Modifier.testTag("settings_permissions"),
                )
            }
        }
        item {
            GroupedList(title = stringResource(R.string.settings_section_about), modifier = horizontal) {
                SettingRow(
                    title = stringResource(R.string.settings_about_row),
                    subtitle = stringResource(R.string.about_version_subtitle, BuildConfig.VERSION_NAME),
                    icon = EqIcons.Info,
                    onClick = { showAbout = true },
                    modifier = Modifier.testTag("settings_about"),
                )
            }
        }
        if (devToolsEnabled) {
            item { DesignLabGroup(onOpenDesignLab = onOpenDesignLab, modifier = horizontal) }
        }
    }
    if (showPermissions) {
        PermissionsDialog(onDismiss = { showPermissions = false })
    }
    if (showCycle) {
        CycleTrackingDialog(onDismiss = { showCycle = false })
    }
    if (showAbout) {
        EqDialog(
            visible = true,
            onDismiss = { showAbout = false },
            title = stringResource(R.string.settings_about_row),
            text = stringResource(R.string.about_dialog_body),
            dismissLabel = stringResource(R.string.health_rationale_close),
        )
    }
}

@Composable
private fun AppearanceGroup(
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
    onSelectIconLook: (IconLook) -> Unit,
    modifier: Modifier = Modifier,
    profileSex: com.equilux.core.domain.nutrition.Sex? = null,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val summary = "${settings.themePack.name.lowercase().replaceFirstChar { it.uppercase() }} · " +
        "${settings.themeMode.name.lowercase().replaceFirstChar { it.uppercase() }} · " +
        settings.surfaceStyle.name
            .lowercase()
            .replaceFirstChar { it.uppercase() }
    GroupedList(title = stringResource(R.string.settings_appearance), modifier = modifier) {
        SettingRow(
            title = stringResource(R.string.settings_appearance_customize),
            subtitle = summary,
            icon = EqIcons.Palette,
            onClick = { expanded = !expanded },
            modifier = Modifier.testTag("settings_appearance_toggle"),
        )
        if (expanded) {
            EqDivider()
            SettingsAppearanceContent(
                settings = settings,
                onUpdateSettings = onUpdateSettings,
                onSelectIconLook = onSelectIconLook,
                profileSex = profileSex,
            )
        }
    }
}

@Composable
private fun DesignLabGroup(
    onOpenDesignLab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GroupedList(
        title = stringResource(R.string.settings_design_lab),
        modifier = modifier,
    ) {
        SettingRow(
            title = stringResource(R.string.settings_design_lab),
            subtitle = stringResource(R.string.settings_design_lab_subtitle),
            icon = EqIcons.Palette,
            onClick = onOpenDesignLab,
            modifier = Modifier.testTag("settings_design_lab"),
        )
    }
}
