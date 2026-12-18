package com.equilux.app.feature.designlab

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.app.feature.settings.labelRes
import com.equilux.core.design.components.AccentPicker
import com.equilux.core.design.components.EqCard
import com.equilux.core.design.components.EqDialog
import com.equilux.core.design.components.EqDivider
import com.equilux.core.design.components.EqTopBar
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.SegmentedControl
import com.equilux.core.design.components.SettingRow
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.preferences.SurfaceStyle
import com.equilux.core.domain.preferences.ThemeMode
import com.equilux.core.domain.preferences.ThemePack
import com.equilux.core.domain.preferences.ThemeSettings

@Composable
fun DesignLabScreen(
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var fontScalePreview by rememberSaveable { mutableStateOf(false) }
    var showDialog by rememberSaveable { mutableStateOf(false) }
    Box(modifier = modifier.fillMaxSize()) {
        DesignLabList(
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            onBack = onBack,
            fontScalePreview = fontScalePreview,
            onFontScalePreviewChange = { fontScalePreview = it },
            onOpenDialog = { showDialog = true },
        )
        EqDialog(
            visible = showDialog,
            onDismiss = { showDialog = false },
            title = stringResource(R.string.design_lab_dialog_title),
            text = stringResource(R.string.design_lab_dialog_text),
            confirmLabel = stringResource(R.string.common_confirm),
            onConfirm = { showDialog = false },
            dismissLabel = stringResource(R.string.common_cancel),
        )
    }
}

@Composable
private fun DesignLabList(
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
    onBack: () -> Unit,
    fontScalePreview: Boolean,
    onFontScalePreviewChange: (Boolean) -> Unit,
    onOpenDialog: () -> Unit,
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val horizontal = Modifier.padding(horizontal = EqSpacing.page)
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("design_lab_screen"),
        contentPadding = PaddingValues(bottom = navBottom + EqSpacing.section),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
    ) {
        item {
            EqTopBar(
                title = stringResource(R.string.design_lab_title),
                onBack = onBack,
                modifier = Modifier.testTag("design_lab_top_bar"),
            )
        }
        item {
            ControlsCard(
                settings = settings,
                onUpdateSettings = onUpdateSettings,
                fontScalePreview = fontScalePreview,
                onFontScalePreviewChange = onFontScalePreviewChange,
                modifier = horizontal,
            )
        }
        item { SectionTitle(stringResource(R.string.design_lab_packs), horizontal) }
        item {
            ThemePackRow(
                settings = settings,
                onUpdateSettings = onUpdateSettings,
                modifier = horizontal.testTag("design_lab_packs"),
            )
        }
        if (!settings.dynamicColor && settings.themePack == ThemePack.CUSTOM) {
            item {
                AccentPicker(
                    selectedArgb = settings.customSeedArgb,
                    onColorSelected = { argb -> onUpdateSettings { it.copy(customSeedArgb = argb) } },
                    modifier = horizontal.testTag("design_lab_accent_picker"),
                )
            }
        }
        item { SectionTitle(stringResource(R.string.design_lab_components), horizontal) }
        item { CardsShowcase(horizontal) }
        item { ProgressShowcase(horizontal) }
        item { ControlsShowcase(horizontal) }
        item { SectionTitle(stringResource(R.string.design_lab_inputs), horizontal) }
        item { CalendarShowcase(horizontal) }
        item { InputsShowcase(horizontal) }
        item { SheetDialogShowcase(onOpenDialog = onOpenDialog, modifier = horizontal) }
        if (fontScalePreview) {
            item { FontScalePreviewCard(horizontal.testTag("design_lab_font_scale_preview")) }
        }
        item { SectionTitle(stringResource(R.string.design_lab_scenes), horizontal) }
        item { ScenesShowcase(modifier = horizontal, companionName = settings.companionName) }
        item { SectionTitle(stringResource(R.string.design_lab_icons), horizontal) }
        item { IconsShowcase(horizontal) }
    }
}

@Composable
private fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        color = LocalEqColors.current.ink,
        modifier = modifier,
    )
}

@Composable
private fun ControlsCard(
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
    fontScalePreview: Boolean,
    onFontScalePreviewChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    EqCard(modifier = modifier.fillMaxWidth()) {
        SurfaceAndModeControls(settings = settings, onUpdateSettings = onUpdateSettings)
        EqDivider()
        PreviewSwitches(
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            fontScalePreview = fontScalePreview,
            onFontScalePreviewChange = onFontScalePreviewChange,
        )
    }
}

@Composable
private fun SurfaceAndModeControls(
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
) {
    SegmentedControl(
        options = listOf(
            stringResource(R.string.surface_material),
            stringResource(R.string.surface_frosted),
            stringResource(R.string.surface_liquid),
        ),
        selectedIndex = settings.surfaceStyle.ordinal,
        onSelect = { index ->
            onUpdateSettings { it.copy(surfaceStyle = SurfaceStyle.entries[index]) }
        },
        modifier = Modifier.testTag("design_lab_surface_style"),
    )
    Spacer(modifier = Modifier.height(EqSpacing.s))
    SegmentedControl(
        options = listOf(
            stringResource(R.string.theme_system),
            stringResource(R.string.theme_light),
            stringResource(R.string.theme_dark),
        ),
        selectedIndex = settings.themeMode.ordinal,
        onSelect = { index ->
            onUpdateSettings { it.copy(themeMode = ThemeMode.entries[index]) }
        },
        modifier = Modifier.testTag("design_lab_theme_mode"),
    )
    Spacer(modifier = Modifier.height(EqSpacing.s))
}

@Composable
private fun PreviewSwitches(
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
    fontScalePreview: Boolean,
    onFontScalePreviewChange: (Boolean) -> Unit,
) {
    LabSwitchRow(
        titleRes = R.string.settings_calm,
        subtitleRes = R.string.settings_calm_subtitle,
        icon = EqIcons.Animation,
        checked = settings.calmMode,
        testTag = "design_lab_calm_switch",
        onCheckedChange = { checked -> onUpdateSettings { it.copy(calmMode = checked) } },
    )
    EqDivider()
    LabSwitchRow(
        titleRes = R.string.settings_pure_black,
        subtitleRes = R.string.settings_pure_black_subtitle,
        icon = EqIcons.DarkMode,
        checked = settings.pureBlack,
        testTag = "design_lab_pure_black_switch",
        onCheckedChange = { checked -> onUpdateSettings { it.copy(pureBlack = checked) } },
    )
    EqDivider()
    LabSwitchRow(
        titleRes = R.string.design_lab_font_scale,
        subtitleRes = null,
        icon = EqIcons.Search,
        checked = fontScalePreview,
        testTag = "design_lab_font_scale_switch",
        onCheckedChange = onFontScalePreviewChange,
    )
    EqDivider()
    LabSwitchRow(
        titleRes = R.string.settings_companion,
        subtitleRes = R.string.settings_companion_subtitle,
        icon = EqIcons.Favorite,
        checked = settings.companionEnabled,
        testTag = "design_lab_companion_switch",
        onCheckedChange = { checked -> onUpdateSettings { it.copy(companionEnabled = checked) } },
    )
}

@Composable
private fun LabSwitchRow(
    titleRes: Int,
    subtitleRes: Int?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
private fun ThemePackRow(
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        ThemePack.entries.forEach { pack ->
            val selected = if (settings.dynamicColor) {
                pack == ThemePack.DYNAMIC
            } else {
                pack == settings.themePack
            }
            PillChip(
                text = stringResource(pack.labelRes()),
                selected = selected,
                onClick = {
                    onUpdateSettings {
                        it.copy(themePack = pack, dynamicColor = pack == ThemePack.DYNAMIC)
                    }
                },
                modifier = Modifier.testTag("design_lab_pack_${pack.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun FontScalePreviewCard(modifier: Modifier = Modifier) {
    val colors = LocalEqColors.current
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density = density.density, fontScale = 2f),
    ) {
        EqCard(modifier = modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.settings_font_preview),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.ink,
            )
            Spacer(modifier = Modifier.height(EqSpacing.xs))
            Text(
                text = stringResource(R.string.today_insight_body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.secondaryText,
            )
        }
    }
}
