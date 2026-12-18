package com.equilux.app.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.app.feature.companion.companionIdentity
import com.equilux.core.design.components.EqDialog
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.SettingRow
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.scene.Companion
import com.equilux.core.design.scene.EqCompanionStyle
import com.equilux.core.design.scene.LumiMood
import com.equilux.core.design.scene.rememberLayerSceneState
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.nutrition.Sex
import com.equilux.core.domain.preferences.CompanionStyle
import com.equilux.core.domain.preferences.ThemeSettings

@Composable
internal fun CompanionNameSetting(
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
    profileSex: Sex? = null,
) {
    var dialogOpen by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf(settings.companionName) }
    val identity = companionIdentity(settings.companionStyle, profileSex, settings.companionName)
    val companionName = identity.displayName
    val editable = settings.companionStyle != CompanionStyle.BAKHRI
    SettingRow(
        title = stringResource(R.string.settings_companion_name),
        subtitle = companionName,
        icon = EqIcons.Favorite,
        onClick = {
            if (editable) {
                draft = companionName
                dialogOpen = true
            }
        },
        modifier = Modifier.testTag("settings_companion_name"),
    )
    if (dialogOpen && editable) {
        CompanionNameDialog(
            draft = draft,
            onDraftChange = { draft = it },
            onDismiss = { dialogOpen = false },
            onSave = {
                onUpdateSettings {
                    it.copy(
                        companionName = draft.trim().take(18).ifBlank { ThemeSettings.DEFAULT_COMPANION_NAME },
                    )
                }
                dialogOpen = false
            },
        )
    }
}

@Composable
private fun CompanionNameDialog(
    draft: String,
    onDraftChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    val colors = LocalEqColors.current
    EqDialog(
        visible = true,
        onDismiss = onDismiss,
        title = stringResource(R.string.settings_companion_name),
        confirmLabel = stringResource(R.string.settings_name_save),
        onConfirm = onSave,
        dismissLabel = stringResource(R.string.common_cancel),
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = { onDraftChange(it.take(18)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            placeholder = {
                Text(
                    text = stringResource(R.string.settings_companion_name_hint),
                    color = colors.secondaryText,
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.hairline,
                focusedTextColor = colors.ink,
                unfocusedTextColor = colors.ink,
                cursorColor = colors.accent,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
            ),
        )
    }
}

@Composable
internal fun CompanionStylePicker(
    selected: CompanionStyle,
    onSelect: (CompanionStyle) -> Unit,
    modifier: Modifier = Modifier,
    profileSex: Sex? = null,
) {
    val identity = companionIdentity(selected, profileSex, "")
    val colors = LocalEqColors.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.accentContainer.copy(alpha = if (colors.isDark) 0.40f else 0.65f),
                            colors.surfaceElevated.copy(alpha = 0.70f),
                        ),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Companion(
                modifier = Modifier.size(108.dp).testTag("settings_companion_preview"),
                state = rememberLayerSceneState(),
                style = EqCompanionStyle.valueOf(selected.name),
                mood = LumiMood.HAPPY,
                bakhriHasBeard = identity.showBeard,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        ) {
            CompanionStyle.entries.forEach { style ->
                PillChip(
                    text = if (style ==
                        CompanionStyle.BAKHRI
                    ) {
                        companionIdentity(style, profileSex, "").displayName
                    } else {
                        stringResource(style.labelRes())
                    },
                    selected = style == selected,
                    onClick = { onSelect(style) },
                    modifier = Modifier.testTag("settings_companion_style_${style.name.lowercase()}"),
                )
            }
        }
    }
}

private fun CompanionStyle.labelRes(): Int =
    when (this) {
        CompanionStyle.BLOB -> R.string.companion_blob
        CompanionStyle.CLOUD -> R.string.companion_cloud
        CompanionStyle.MOON -> R.string.companion_moon
        CompanionStyle.SPROUT -> R.string.companion_sprout
        CompanionStyle.STAR -> R.string.companion_star
        CompanionStyle.BUNNY -> R.string.companion_bunny
        CompanionStyle.DEWDROP -> R.string.companion_dewdrop
        CompanionStyle.BAKHRI -> R.string.companion_bakhri
    }
