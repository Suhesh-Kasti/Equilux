package com.equilux.app.feature.account

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.EqIcon
import com.equilux.core.design.components.pressScale
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqRadii
import com.equilux.core.design.tokens.EqSizes
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors

@Composable
internal fun SecondaryPillButton(
    text: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(50)
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .height(EqSizes.primaryButtonHeight)
            .pressScale(interaction)
            .eqPanelSurface(shape = shape, elevated = false, tint = colors.surfaceElevated)
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ).testTag(testTag)
            .padding(horizontal = EqSpacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = if (enabled) colors.ink else colors.secondaryText,
        )
    }
}

@Composable
internal fun AuthPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    testTag: String,
    enabled: Boolean,
    onDone: () -> Unit,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    val colors = LocalEqColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        label = { Text(label) },
        placeholder = { Text(placeholder, color = colors.secondaryText) },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    imageVector = if (visible) EqIcons.VisibilityOff else EqIcons.Visibility,
                    contentDescription = stringResource(
                        if (visible) R.string.welcome_hide_password else R.string.welcome_show_password,
                    ),
                    tint = colors.secondaryText,
                )
            }
        },
        colors = authFieldColors(),
    )
}

@Composable
internal fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    enabled: Boolean,
    testTag: String,
    leadingIcon: ImageVector? = null,
) {
    val colors = LocalEqColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        label = { Text(label) },
        placeholder = { Text(placeholder, color = colors.secondaryText) },
        leadingIcon = leadingIcon?.let { icon ->
            { EqIcon(icon = icon, contentDescription = null, tint = colors.secondaryText, size = 20.dp) }
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        colors = authFieldColors(),
    )
}

@Composable
private fun authFieldColors() =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = LocalEqColors.current.accent,
        unfocusedBorderColor = LocalEqColors.current.hairline,
        focusedTextColor = LocalEqColors.current.ink,
        unfocusedTextColor = LocalEqColors.current.ink,
        disabledTextColor = LocalEqColors.current.secondaryText,
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        disabledContainerColor = Color.Transparent,
        cursorColor = LocalEqColors.current.accent,
        focusedLabelColor = LocalEqColors.current.accent,
        unfocusedLabelColor = LocalEqColors.current.secondaryText,
    )

@Composable
internal fun FeedbackBanner(
    error: String?,
    notice: String?,
    syncing: Boolean,
    signedIn: Boolean,
) {
    val colors = LocalEqColors.current
    val text = when {
        syncing && signedIn -> stringResource(R.string.welcome_syncing)
        error != null -> error
        notice != null -> notice
        else -> null
    }
    AnimatedVisibility(visible = text != null, enter = fadeIn(), exit = fadeOut()) {
        val isError = error != null
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(EqRadii.m))
                .eqPanelSurface(
                    shape = RoundedCornerShape(EqRadii.m),
                    elevated = false,
                    lens = false,
                    tint = if (isError) colors.data.warning.fill else colors.data.positive.fill,
                ).padding(horizontal = EqSpacing.s, vertical = EqSpacing.xs),
        ) {
            Text(
                text = text.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) colors.data.warning.deep else colors.data.positive.deep,
            )
        }
    }
}

@Composable
internal fun OrDivider() {
    val colors = LocalEqColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = EqSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Box(modifier = Modifier.weight(1f).height(1.dp).background(colors.hairline))
        Text(
            text = stringResource(R.string.welcome_or),
            style = MaterialTheme.typography.labelMedium,
            color = colors.secondaryText,
        )
        Box(modifier = Modifier.weight(1f).height(1.dp).background(colors.hairline))
    }
}

@Composable
internal fun GoogleButton(
    onClick: () -> Unit,
    enabled: Boolean,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(50)
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(EqSizes.primaryButtonHeight)
            .pressScale(interaction)
            .eqPanelSurface(shape = shape, elevated = false, tint = colors.surfaceElevated)
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ).testTag("welcome_google")
            .padding(horizontal = EqSpacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        GoogleGMark()
        Spacer(modifier = Modifier.size(EqSpacing.s))
        Text(
            text = stringResource(R.string.welcome_google_button),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.ink,
        )
    }
}

@Composable
private fun GoogleGMark() {
    Canvas(modifier = Modifier.size(20.dp)) {
        val stroke = 2.8.dp.toPx()
        val topLeft = Offset(stroke / 2f, stroke / 2f)
        val arcSize = androidx.compose.ui.geometry
            .Size(size.width - stroke, size.height - stroke)
        drawArc(Color(0xFFEA4335), -165f, 60f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        drawArc(Color(0xFFFBBC05), -105f, 60f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        drawArc(Color(0xFF34A853), 45f, 60f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        drawArc(Color(0xFF4285F4), -45f, 90f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.5f),
            end = Offset(size.width * 0.94f, size.height * 0.5f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
internal fun accountNoticeText(notice: AccountNotice?): String? =
    when (notice) {
        AccountNotice.RESET_SENT -> stringResource(R.string.welcome_reset_sent)
        AccountNotice.SYNC_DONE -> stringResource(R.string.welcome_sync_done)
        AccountNotice.SERVER_UPDATED -> stringResource(R.string.welcome_server_updated)
        null -> null
    }
