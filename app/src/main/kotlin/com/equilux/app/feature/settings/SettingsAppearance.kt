package com.equilux.app.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.equilux.app.R
import com.equilux.core.design.components.AccentPicker
import com.equilux.core.design.components.EqDivider
import com.equilux.core.design.components.FontPreviewRow
import com.equilux.core.design.components.IconLookPicker
import com.equilux.core.design.components.SegmentedControl
import com.equilux.core.design.components.SettingRow
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.surface.LocalSurfaceDecision
import com.equilux.core.design.surface.SurfaceDowngradeReason
import com.equilux.core.design.theme.EqFont
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.nutrition.Sex
import com.equilux.core.domain.preferences.FontChoice
import com.equilux.core.domain.preferences.IconLook
import com.equilux.core.domain.preferences.MotionPreference
import com.equilux.core.domain.preferences.SurfaceStyle
import com.equilux.core.domain.preferences.ThemeMode
import com.equilux.core.domain.preferences.ThemePack
import com.equilux.core.domain.preferences.ThemeSettings

@Composable
fun SettingsAppearanceContent(
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
    onSelectIconLook: (IconLook) -> Unit,
    modifier: Modifier = Modifier,
    profileSex: Sex? = null,
) {
    val colors = LocalEqColors.current
    val companionSex = profileSex
    val decision = LocalSurfaceDecision.current
    val reason = decision.reason
    Column(modifier = modifier.fillMaxWidth()) {
        ThemeModeBlock(settings = settings, onUpdateSettings = onUpdateSettings)
        EqDivider()
        ThemePackBlock(settings = settings, onUpdateSettings = onUpdateSettings)
        if (!settings.dynamicColor && settings.themePack == ThemePack.CUSTOM) {
            EqDivider()
            AccentPicker(
                selectedArgb = settings.customSeedArgb,
                onColorSelected = { argb ->
                    onUpdateSettings { it.copy(customSeedArgb = argb) }
                },
                modifier = Modifier
                    .padding(EqSpacing.m)
                    .testTag("settings_accent_picker"),
            )
        }
        EqDivider()
        SurfaceStyleBlock(settings = settings, onUpdateSettings = onUpdateSettings)
        if (reason != null) {
            Text(
                text = downgradeText(reason),
                style = MaterialTheme.typography.bodySmall,
                color = colors.data.warning.deep,
                modifier = Modifier.padding(horizontal = EqSpacing.m).padding(bottom = EqSpacing.s),
            )
        }
        EqDivider()
        FontBlock(settings = settings, onUpdateSettings = onUpdateSettings)
        EqDivider()
        IconBlock(settings = settings, onSelectIconLook = onSelectIconLook)
        EqDivider()
        TogglesBlock(settings = settings, onUpdateSettings = onUpdateSettings, profileSex = companionSex)
    }
}

@Composable
private fun ThemeModeBlock(
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
) {
    val options = listOf(
        stringResource(R.string.theme_system),
        stringResource(R.string.theme_light),
        stringResource(R.string.theme_dark),
    )
    SettingsBlock(stringResource(R.string.settings_theme)) {
        SegmentedControl(
            options = options,
            selectedIndex = settings.themeMode.ordinal,
            onSelect = { index ->
                onUpdateSettings { it.copy(themeMode = ThemeMode.entries[index]) }
            },
            modifier = Modifier.testTag("settings_theme_mode"),
        )
    }
}

@Composable
private fun ThemePackBlock(
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
) {
    SettingsBlock(stringResource(R.string.settings_theme_pack)) {
        ThemePackGrid(
            selectedPack = settings.themePack,
            dynamicColor = settings.dynamicColor,
            customSeedArgb = settings.customSeedArgb,
            onSelect = { pack, dynamic ->
                onUpdateSettings {
                    it.copy(
                        themePack = pack,
                        dynamicColor = dynamic,
                    )
                }
            },
        )
    }
}

@Composable
private fun SurfaceStyleBlock(
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
) {
    val options = listOf(
        stringResource(R.string.surface_material),
        stringResource(R.string.surface_frosted),
        stringResource(R.string.surface_liquid),
    )
    SettingsBlock(stringResource(R.string.settings_surface_style)) {
        SegmentedControl(
            options = options,
            selectedIndex = settings.surfaceStyle.ordinal,
            onSelect = { index ->
                onUpdateSettings { it.copy(surfaceStyle = SurfaceStyle.entries[index]) }
            },
            modifier = Modifier.testTag("settings_surface_style"),
        )
    }
}

@Composable
private fun FontBlock(
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
) {
    val preview = stringResource(R.string.settings_font_preview)
    SettingsBlock(stringResource(R.string.settings_font)) {
        Column {
            FontChoice.entries.forEachIndexed { index, choice ->
                FontPreviewRow(
                    font = EqFont.valueOf(choice.name),
                    selected = settings.fontChoice == choice,
                    onClick = { onUpdateSettings { it.copy(fontChoice = choice) } },
                    sampleText = preview,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_font_${choice.name.lowercase()}"),
                )
                if (index < FontChoice.entries.lastIndex) EqDivider()
            }
        }
    }
}

@Composable
private fun IconBlock(
    settings: ThemeSettings,
    onSelectIconLook: (IconLook) -> Unit,
) {
    val colors = LocalEqColors.current
    SettingsBlock(stringResource(R.string.settings_icon_look)) {
        IconLookPicker(
            selectedId = settings.iconLook.name,
            onSelect = { look -> onSelectIconLook(IconLook.valueOf(look.id)) },
            modifier = Modifier.testTag("settings_icon_look"),
        )
        Spacer(modifier = Modifier.height(EqSpacing.xs))
        Text(
            text = stringResource(R.string.settings_icon_look_hint),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun TogglesBlock(
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
    profileSex: Sex? = null,
) {
    SwitchRow(
        titleRes = R.string.settings_calm,
        subtitleRes = R.string.settings_calm_subtitle,
        icon = EqIcons.Animation,
        checked = settings.calmMode,
        testTag = "settings_calm_switch",
        onCheckedChange = { checked -> onUpdateSettings { it.copy(calmMode = checked) } },
    )
    EqDivider()
    SwitchRow(
        titleRes = R.string.settings_pure_black,
        subtitleRes = R.string.settings_pure_black_subtitle,
        icon = EqIcons.DarkMode,
        checked = settings.pureBlack,
        testTag = "settings_pure_black_switch",
        onCheckedChange = { checked -> onUpdateSettings { it.copy(pureBlack = checked) } },
    )
    EqDivider()
    MotionBlock(settings = settings, onUpdateSettings = onUpdateSettings)
    EqDivider()
    CompanionBlock(settings = settings, onUpdateSettings = onUpdateSettings, profileSex = profileSex)
}

@Composable
private fun SwitchRow(
    titleRes: Int,
    subtitleRes: Int?,
    icon: ImageVector,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    SettingRow(
        title = stringResource(titleRes),
        subtitle = subtitleRes?.let { stringResource(it) },
        icon = icon,
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag),
            )
        },
    )
}

@Composable
private fun MotionBlock(
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
) {
    SettingsBlock(stringResource(R.string.settings_motion)) {
        SegmentedControl(
            options = listOf(stringResource(R.string.motion_full), stringResource(R.string.motion_reduced)),
            selectedIndex = settings.motion.ordinal,
            onSelect = { index ->
                onUpdateSettings { it.copy(motion = MotionPreference.entries[index]) }
            },
            modifier = Modifier.testTag("settings_motion"),
        )
    }
}

@Composable
private fun CompanionBlock(
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
    profileSex: Sex?,
) {
    SwitchRow(
        titleRes = R.string.settings_companion,
        subtitleRes = R.string.settings_companion_subtitle,
        icon = EqIcons.Favorite,
        checked = settings.companionEnabled,
        testTag = "settings_companion_switch",
        onCheckedChange = { checked -> onUpdateSettings { it.copy(companionEnabled = checked) } },
    )
    EqDivider()
    CompanionNameSetting(settings = settings, onUpdateSettings = onUpdateSettings, profileSex = profileSex)
    if (settings.companionEnabled) {
        EqDivider()
        SettingsBlock(stringResource(R.string.settings_companion_style)) {
            CompanionStylePicker(
                selected = settings.companionStyle,
                onSelect = { style -> onUpdateSettings { it.copy(companionStyle = style) } },
                profileSex = profileSex,
            )
        }
    }
}

@Composable
private fun SettingsBlock(
    label: String,
    content: @Composable () -> Unit,
) {
    val colors = LocalEqColors.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = EqSpacing.m, vertical = EqSpacing.s),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
        content()
    }
}

@Composable
private fun downgradeText(reason: SurfaceDowngradeReason): String =
    when (reason) {
        SurfaceDowngradeReason.BATTERY_SAVER -> stringResource(R.string.settings_surface_downgraded_battery)
        SurfaceDowngradeReason.THERMAL -> stringResource(R.string.settings_surface_downgraded_thermal)
        SurfaceDowngradeReason.LOW_RAM -> stringResource(R.string.settings_surface_downgraded_low_ram)
        SurfaceDowngradeReason.BENCHMARK_FAILED -> stringResource(R.string.settings_surface_downgraded_benchmark)
    }
