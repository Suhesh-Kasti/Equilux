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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.app.devToolsEnabled
import com.equilux.app.feature.account.AccountSummary
import com.equilux.app.feature.fuel.FuelAiCard
import com.equilux.app.feature.move.HealthConnectCard
import com.equilux.app.update.UpdateSettingsCard
import com.equilux.app.update.UpdateViewModel
import com.equilux.core.design.components.EqDivider
import com.equilux.core.design.components.EqTopBar
import com.equilux.core.design.components.GroupedList
import com.equilux.core.design.components.SettingRow
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.domain.data.UserProfile
import com.equilux.core.domain.preferences.IconLook
import com.equilux.core.domain.preferences.ThemeSettings
import com.equilux.core.domain.wellness.WellnessSnapshot

private data class PlaceholderRow(
    val titleRes: Int,
    val icon: ImageVector,
)

private data class PlaceholderGroup(
    val titleRes: Int,
    val rows: List<PlaceholderRow>,
)

private val PlaceholderGroups = listOf(
    PlaceholderGroup(
        R.string.settings_section_privacy,
        listOf(PlaceholderRow(R.string.settings_app_lock_row, EqIcons.Lock)),
    ),
    PlaceholderGroup(
        R.string.settings_section_about,
        listOf(PlaceholderRow(R.string.settings_about_row, EqIcons.Info)),
    ),
)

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
        items(PlaceholderGroups.size) { index ->
            val group = PlaceholderGroups[index]
            PlaceholderSection(
                titleRes = group.titleRes,
                rows = group.rows,
                modifier = horizontal,
            )
        }
        if (devToolsEnabled) {
            item { DesignLabGroup(onOpenDesignLab = onOpenDesignLab, modifier = horizontal) }
        }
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
    GroupedList(
        title = stringResource(R.string.settings_appearance),
        modifier = modifier,
    ) {
        SettingsAppearanceContent(
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            onSelectIconLook = onSelectIconLook,
            profileSex = profileSex,
        )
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

@Composable
private fun PlaceholderSection(
    titleRes: Int,
    rows: List<PlaceholderRow>,
    modifier: Modifier = Modifier,
) {
    val later = stringResource(R.string.settings_later)
    GroupedList(title = stringResource(titleRes), modifier = modifier) {
        rows.forEachIndexed { index, row ->
            SettingRow(
                title = stringResource(row.titleRes),
                subtitle = later,
                icon = row.icon,
            )
            if (index < rows.lastIndex) EqDivider()
        }
    }
}
