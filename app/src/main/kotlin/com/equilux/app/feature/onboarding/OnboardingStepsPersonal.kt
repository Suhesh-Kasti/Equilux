package com.equilux.app.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.app.feature.account.WelcomeAppearance
import com.equilux.core.design.components.WheelPicker
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.nutrition.Sex
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle

@Composable
internal fun StepName(
    state: OnboardingUiState,
    appearance: WelcomeAppearance,
    onNameChange: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
    ) {
        MiniCompanion(
            style = appearance.companionStyle,
            showBeard = appearance.companionBeard,
            modifier = Modifier.testTag("onboarding_companion"),
            size = 132,
        )
        OnboardingHeadline(
            title = stringResource(R.string.onboarding_name_title),
            subtitle = stringResource(R.string.onboarding_name_subtitle),
        )
        OnboardingTextField(
            value = state.name,
            onValueChange = onNameChange,
            placeholder = stringResource(R.string.onboarding_name_placeholder),
            testTag = "onboarding_name",
            modifier = Modifier.padding(top = EqSpacing.s),
        )
        Text(
            text = stringResource(R.string.onboarding_name_label),
            style = MaterialTheme.typography.labelSmall,
            color = LocalEqColors.current.secondaryText,
        )
    }
}

@Composable
internal fun StepBirthday(
    state: OnboardingUiState,
    age: Int,
    onBirthDateChange: (Int, Int, Int) -> Unit,
) {
    val colors = LocalEqColors.current
    val locale = LocalConfiguration.current.locales[0]
    val monthLabels = remember(locale) {
        Month.entries.map { month -> month.getDisplayName(TextStyle.SHORT, locale) }
    }
    val maxYear = OnboardingViewModel.maxBirthYear()
    val yearLabels = remember(maxYear) {
        (maxYear downTo OnboardingViewModel.MIN_YEAR).map { it.toString() }
    }
    val daysInMonth = remember(state.birthYear, state.birthMonth) {
        YearMonth.of(state.birthYear, state.birthMonth).lengthOfMonth()
    }
    val dayLabels = remember(daysInMonth) { (1..daysInMonth).map { it.toString() } }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
    ) {
        OnboardingHeadline(
            title = stringResource(R.string.onboarding_birthday_title),
            subtitle = stringResource(R.string.onboarding_birthday_subtitle),
        )
        BirthdayWheelCard(
            state = state,
            dayLabels = dayLabels,
            monthLabels = monthLabels,
            yearLabels = yearLabels,
            onBirthDateChange = onBirthDateChange,
        )
        Box(
            modifier = Modifier
                .onboardingPanel(shape = RoundedCornerShape(50), tint = colors.accentContainer)
                .padding(horizontal = EqSpacing.m, vertical = EqSpacing.xs),
        ) {
            Text(
                text = stringResource(R.string.onboarding_years_strong, age),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onAccentContainer,
            )
        }
    }
}

@Composable
private fun BirthdayWheelCard(
    state: OnboardingUiState,
    dayLabels: List<String>,
    monthLabels: List<String>,
    yearLabels: List<String>,
    onBirthDateChange: (Int, Int, Int) -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onboardingPanel(shape = shape)
            .padding(horizontal = EqSpacing.s, vertical = EqSpacing.m),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            WheelLabel(stringResource(R.string.onboarding_day), Modifier.weight(1f))
            WheelLabel(stringResource(R.string.onboarding_month), Modifier.weight(1f))
            WheelLabel(stringResource(R.string.onboarding_year), Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            WheelPicker(
                items = dayLabels,
                selectedIndex = (state.birthDay - 1).coerceIn(0, dayLabels.lastIndex),
                onSelectedChange = { index -> onBirthDateChange(index + 1, state.birthMonth, state.birthYear) },
                modifier = Modifier.weight(1f).testTag("onboarding_day_wheel"),
                visibleCount = 3,
            )
            WheelPicker(
                items = monthLabels,
                selectedIndex = (state.birthMonth - 1).coerceIn(0, monthLabels.lastIndex),
                onSelectedChange = { index -> onBirthDateChange(state.birthDay, index + 1, state.birthYear) },
                modifier = Modifier.weight(1f).testTag("onboarding_month_wheel"),
                visibleCount = 3,
            )
            val yearIndex = yearLabels.indexOf(state.birthYear.toString()).coerceAtLeast(0)
            WheelPicker(
                items = yearLabels,
                selectedIndex = yearIndex,
                onSelectedChange = { index ->
                    val year = yearLabels.getOrElse(index) { state.birthYear.toString() }.toIntOrNull()
                        ?: state.birthYear
                    onBirthDateChange(state.birthDay, state.birthMonth, year)
                },
                modifier = Modifier.weight(1f).testTag("onboarding_year_wheel"),
                visibleCount = 3,
            )
        }
    }
}

@Composable
private fun WheelLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = LocalEqColors.current.secondaryText,
        modifier = modifier,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}

@Composable
internal fun StepBody(
    state: OnboardingUiState,
    onSexChange: (Sex) -> Unit,
    onHeightChange: (Int) -> Unit,
    onWeightChange: (Int) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
    ) {
        OnboardingHeadline(
            title = stringResource(R.string.onboarding_body_title),
            subtitle = stringResource(R.string.onboarding_body_subtitle),
        )
        ChoiceChipsRow(
            labels = listOf(
                stringResource(R.string.onboarding_sex_male),
                stringResource(R.string.onboarding_sex_female),
                stringResource(R.string.onboarding_sex_unspecified),
            ),
            selectedIndex = state.sex.ordinal,
            onSelect = { index -> onSexChange(Sex.entries[index]) },
            tagPrefix = "onboarding_sex",
            modifier = Modifier.testTag("onboarding_sex_control"),
        )
        Spacer(modifier = Modifier.height(EqSpacing.xxs))
        BigStepperCard(
            label = stringResource(R.string.onboarding_height),
            value = state.heightCm.toString(),
            unit = "cm",
            onMinus = { onHeightChange(-1) },
            onPlus = { onHeightChange(1) },
            testTagPrefix = "onboarding_height",
        )
        BigStepperCard(
            label = stringResource(R.string.onboarding_weight),
            value = state.weightKg.toString(),
            unit = "kg",
            onMinus = { onWeightChange(-1) },
            onPlus = { onWeightChange(1) },
            testTagPrefix = "onboarding_weight",
        )
    }
}
