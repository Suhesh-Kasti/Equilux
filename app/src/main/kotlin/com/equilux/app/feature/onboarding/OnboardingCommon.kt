package com.equilux.app.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.EqIcon
import com.equilux.core.design.components.pressScale
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.scene.Companion
import com.equilux.core.design.scene.EqCompanionStyle
import com.equilux.core.design.scene.LumiMood
import com.equilux.core.design.scene.rememberLayerSceneState
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.preferences.CompanionStyle

@Composable
internal fun Modifier.onboardingPanel(
    shape: androidx.compose.ui.graphics.Shape,
    tint: Color? = null,
): Modifier {
    val colors = LocalEqColors.current
    val fill = tint ?: colors.card.copy(alpha = if (colors.isDark) 0.78f else 0.90f)
    return clip(shape)
        .background(fill, shape)
        .border(1.dp, colors.hairline.copy(alpha = 0.55f), shape)
}

@Composable
internal fun OnboardingHeadline(
    title: String,
    subtitle: String?,
) {
    val colors = LocalEqColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.secondaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = EqSpacing.s),
            )
        }
    }
}

@Composable
internal fun MiniCompanion(
    style: CompanionStyle,
    modifier: Modifier = Modifier,
    size: Int = 116,
    showBeard: Boolean = true,
) {
    Box(
        modifier = modifier
            .size(size.dp)
            .onboardingPanel(shape = CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Companion(
            modifier = Modifier.size((size - 22).dp),
            state = rememberLayerSceneState(),
            style = EqCompanionStyle.valueOf(style.name),
            mood = LumiMood.HAPPY,
            bakhriHasBeard = showBeard,
        )
    }
}

@Composable
internal fun OnboardingTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.headlineSmall.copy(
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            color = colors.ink,
        ),
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.secondaryText.copy(alpha = 0.65f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
        modifier = modifier.fillMaxWidth().testTag(testTag),
        shape = RoundedCornerShape(22.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.accent,
            unfocusedBorderColor = colors.hairline,
            focusedContainerColor = colors.card.copy(alpha = 0.55f),
            unfocusedContainerColor = colors.card.copy(alpha = 0.45f),
            cursorColor = colors.accent,
        ),
    )
}

@Composable
internal fun BigStepperCard(
    label: String,
    value: String,
    unit: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .onboardingPanel(shape = shape)
            .padding(horizontal = EqSpacing.m, vertical = EqSpacing.m),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            StepperButton(
                icon = EqIcons.Remove,
                contentDescription = stringResource(R.string.onboarding_decrease),
                onClick = onMinus,
                testTag = "${testTagPrefix}_minus",
            )
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                    modifier = Modifier.testTag("${testTagPrefix}_value"),
                )
                Text(
                    text = unit,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.secondaryText,
                    modifier = Modifier.padding(bottom = 5.dp),
                )
            }
            StepperButton(
                icon = EqIcons.Add,
                contentDescription = stringResource(R.string.onboarding_increase),
                onClick = onPlus,
                testTag = "${testTagPrefix}_plus",
            )
        }
    }
}

@Composable
internal fun StepperButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(48.dp)
            .pressScale(interaction, pressedScale = 0.92f)
            .onboardingPanel(shape = CircleShape, tint = colors.accentContainer)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ).testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        EqIcon(icon = icon, contentDescription = contentDescription, tint = colors.accent, size = 22.dp)
    }
}

@Composable
internal fun GoalChoiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(22.dp)
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction, pressedScale = 0.985f)
            .onboardingPanel(
                shape = shape,
                tint = if (selected) colors.accentContainer else null,
            ).clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            ).testTag(testTag)
            .padding(horizontal = EqSpacing.m, vertical = EqSpacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .onboardingPanel(shape = CircleShape, tint = colors.surfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            EqIcon(icon = icon, contentDescription = null, tint = colors.accent, size = 20.dp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink,
            )
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        }
        if (selected) {
            EqIcon(icon = EqIcons.CheckCircle, contentDescription = null, tint = colors.accent, size = 22.dp)
        }
    }
}

@Composable
internal fun ChoiceChipsRow(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
        labels.chunked(2).forEachIndexed { rowIndex, rowLabels ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
            ) {
                rowLabels.forEachIndexed { columnIndex, label ->
                    val index = rowIndex * 2 + columnIndex
                    com.equilux.core.design.components.PillChip(
                        text = label,
                        selected = index == selectedIndex,
                        onClick = { onSelect(index) },
                        modifier = Modifier.weight(1f).testTag("${tagPrefix}_$index"),
                    )
                }
            }
        }
    }
}
