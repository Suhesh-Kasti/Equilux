package com.equilux.app.feature.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.EqDialog
import com.equilux.core.design.components.EqDivider
import com.equilux.core.design.components.GroupedList
import com.equilux.core.design.components.SettingRow
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.data.UserProfile
import com.equilux.core.domain.preferences.ThemeSettings
import kotlin.math.roundToInt

@Composable
fun ProfileSettingsGroup(
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
    modifier: Modifier = Modifier,
    profile: UserProfile? = null,
    onEditProfile: (() -> Unit)? = null,
) {
    var dialogOpen by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf(settings.displayName) }
    val colors = LocalEqColors.current
    val subtitle = settings.displayName.ifBlank { stringResource(R.string.settings_display_name_subtitle) }
    GroupedList(title = stringResource(R.string.settings_section_profile), modifier = modifier) {
        SettingRow(
            title = stringResource(R.string.settings_display_name),
            subtitle = subtitle,
            icon = EqIcons.Person,
            onClick = {
                draft = settings.displayName
                dialogOpen = true
            },
            modifier = Modifier.testTag("settings_display_name"),
        )
        EqDivider()
        SettingRow(
            title = stringResource(R.string.settings_targets_row),
            subtitle = if (profile != null) {
                stringResource(
                    R.string.settings_targets_summary,
                    profile.kcalTarget.roundToInt(),
                    profile.stepGoal,
                )
            } else {
                stringResource(
                    if (onEditProfile !=
                        null
                    ) {
                        R.string.settings_targets_subtitle
                    } else {
                        R.string.settings_later
                    },
                )
            },
            icon = EqIcons.Flag,
            onClick = onEditProfile,
            modifier = Modifier.testTag("settings_targets_row"),
        )
    }
    if (dialogOpen) {
        DisplayNameDialog(
            draft = draft,
            onDraftChange = { draft = it },
            onDismiss = { dialogOpen = false },
            onSave = {
                onUpdateSettings { it.copy(displayName = draft.trim().take(24)) }
                dialogOpen = false
            },
        )
    }
}

@Composable
private fun DisplayNameDialog(
    draft: String,
    onDraftChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    val colors = LocalEqColors.current
    EqDialog(
        visible = true,
        onDismiss = onDismiss,
        title = stringResource(R.string.settings_display_name),
        confirmLabel = stringResource(R.string.settings_name_save),
        onConfirm = onSave,
        dismissLabel = stringResource(R.string.common_cancel),
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = { onDraftChange(it.take(24)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            placeholder = {
                Text(
                    text = stringResource(R.string.settings_display_name_hint),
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
