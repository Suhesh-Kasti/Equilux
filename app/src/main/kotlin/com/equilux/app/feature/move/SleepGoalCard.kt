package com.equilux.app.feature.move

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.EstimateBadge
import com.equilux.core.design.components.VerticalGradientSlider
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import kotlin.math.roundToInt

@Composable
fun SleepGoalCard(
    goalHours: Float,
    onGoalChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    Column(
        modifier = modifier.fillMaxWidth().eqPanelSurface(shape = RoundedCornerShape(28.dp)).padding(EqSpacing.m),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    stringResource(R.string.move_sleep_balance),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink,
                )
                Text(
                    stringResource(R.string.move_sleep_goal_fmt, goalHours),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
            }
            EstimateBadge()
        }
        Spacer(modifier = Modifier.height(EqSpacing.s))
        VerticalGradientSlider(
            value = goalHours,
            onValueChange = { onGoalChange((it * 2f).roundToInt() / 2f) },
            valueRange = 6f..10f,
            valueLabel = stringResource(R.string.hours_value, goalHours.roundToInt()),
            height = 150.dp,
        )
        Text(stringResource(R.string.move_sleep_goal), style = MaterialTheme.typography.labelLarge, color = colors.ink)
    }
}
