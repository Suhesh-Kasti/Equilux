package com.equilux.app.feature.balance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.equilux.app.R
import com.equilux.core.design.components.EqTopBar
import com.equilux.core.design.components.EstimateBadge
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun BalanceScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BalanceViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val horizontal = Modifier.padding(horizontal = EqSpacing.page)
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("balance_screen"),
        contentPadding = PaddingValues(bottom = EqSpacing.section + navBottom),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
    ) {
        item { EqTopBar(title = stringResource(R.string.balance_title), onBack = onBack) }
        item { BalanceEnergyCard(state, horizontal) }
        item { BalanceBodyCard(state, horizontal) }
        item { BalanceRecapCard(state, horizontal) }
        item { BalanceStreakCard(state, horizontal) }
        item { BalanceInsightsCard(state, horizontal) }
    }
}

@Composable
private fun BalanceEnergyCard(
    state: BalanceUiState,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val report = state.report
    Column(
        modifier = modifier.fillMaxWidth().eqPanelSurface(shape = RoundedCornerShape(26.dp)).padding(EqSpacing.m),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.balance_energy_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            EstimateBadge()
        }
        if (report == null) {
            Text(
                stringResource(R.string.balance_need_profile),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        } else {
            val balance = report.balanceKcal.roundToInt()
            Text(
                text = when {
                    balance > 20 -> stringResource(R.string.balance_surplus_value, balance)
                    balance < -20 -> stringResource(R.string.balance_deficit_value, -balance)
                    else -> stringResource(R.string.balance_even_value)
                },
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.ink,
                modifier = Modifier.testTag("balance_deficit_surplus"),
            )
            Text(
                text = stringResource(R.string.balance_balance_value, balance),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
            Text(
                text = stringResource(
                    R.string.balance_energy_breakdown,
                    report.totalBurnKcal.roundToInt(),
                    report.intakeKcal.roundToInt(),
                    report.stepBurnKcal.roundToInt(),
                    report.gymBurnKcal.roundToInt(),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
            Text(
                text = stringResource(
                    R.string.balance_baseline_line,
                    report.baselineBurnKcal.roundToInt(),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        }
    }
}

@Composable
private fun BalanceBodyCard(
    state: BalanceUiState,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val report = state.report
    val weight = state.profile?.weightKg ?: 0.0
    Column(
        modifier = modifier.fillMaxWidth().eqPanelSurface(shape = RoundedCornerShape(26.dp)).padding(EqSpacing.m),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.balance_body_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            EstimateBadge()
        }
        if (report == null) {
            Text(
                stringResource(R.string.balance_need_profile),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        } else {
            Text(
                text = stringResource(
                    R.string.balance_body_estimate,
                    report.fatChangeG.roundToInt(),
                    report.leanChangeG.roundToInt(),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink,
            )
            Text(
                text = stringResource(
                    R.string.balance_weight_trend,
                    weight,
                    report.fatChangeG * 7 / 1000.0,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
            Text(
                text = stringResource(R.string.balance_method_note),
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText,
            )
        }
    }
}

@Composable
private fun BalanceRecapCard(
    state: BalanceUiState,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val recap = state.recap
    Column(
        modifier = modifier
            .fillMaxWidth()
            .eqPanelSurface(
                shape = RoundedCornerShape(26.dp),
            ).padding(EqSpacing.m)
            .testTag("balance_recap_card"),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        Text(
            text = stringResource(R.string.balance_recap_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
        )
        if (recap == null) {
            Text(
                stringResource(R.string.balance_need_profile),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        } else {
            Text(recap.headline, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
            Text(
                text = stringResource(
                    R.string.balance_recap_stats,
                    recap.totalSteps,
                    recap.daysWithSteps,
                    recap.workouts,
                    recap.averageCaloriesKcal,
                    String.format(Locale.US, "%.1f", recap.averageSleepHours),
                    String.format(Locale.US, "%.1f", recap.averageWaterMl / 1000f),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        }
    }
}

@Composable
private fun BalanceStreakCard(
    state: BalanceUiState,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    Column(
        modifier = modifier.fillMaxWidth().eqPanelSurface(shape = RoundedCornerShape(26.dp)).padding(EqSpacing.m),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        Text(
            text = stringResource(R.string.balance_streak_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
        )
        Text(
            text = stringResource(
                R.string.balance_streak_line,
                state.streak.currentStepsStreak,
                state.streak.bestStepsStreak,
                state.streak.loggingStreak,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.ink,
        )
        Text(
            text = when (state.reaction) {
                "proud" -> stringResource(R.string.balance_companion_proud)
                "happy" -> stringResource(R.string.balance_companion_happy)
                else -> stringResource(R.string.balance_companion_calm)
            },
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
        state.sticker?.let { sticker ->
            Text(
                text = stringResource(R.string.balance_sticker_earned, sticker.replace('_', ' ')),
                style = MaterialTheme.typography.labelLarge,
                color = colors.accent,
            )
        }
    }
}

@Composable
private fun BalanceInsightsCard(
    state: BalanceUiState,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    Column(
        modifier = modifier.fillMaxWidth().eqPanelSurface(shape = RoundedCornerShape(26.dp)).padding(EqSpacing.m),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        Text(
            text = stringResource(R.string.balance_insights_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
        )
        if (state.insights.isEmpty()) {
            Text(
                stringResource(R.string.balance_need_profile),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        } else {
            state.insights.forEach { insight ->
                Text(
                    text = insight,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.ink,
                )
            }
        }
    }
}
