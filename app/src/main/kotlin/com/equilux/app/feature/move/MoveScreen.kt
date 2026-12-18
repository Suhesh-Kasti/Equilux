package com.equilux.app.feature.move

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.equilux.app.R
import com.equilux.core.design.components.EqTopBar
import com.equilux.core.design.components.SegmentedControl
import com.equilux.core.design.tokens.EqSizes
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.domain.data.StepDay
import com.equilux.core.domain.wellness.WellnessSnapshot

@Composable
fun MoveScreen(
    modifier: Modifier = Modifier,
    stepGoal: Int = 8000,
    todaySteps: Int = 0,
    weekSteps: List<StepDay> = emptyList(),
    monthSteps: List<StepDay> = emptyList(),
    wellness: WellnessSnapshot = WellnessSnapshot(),
    onOpenCalendar: (() -> Unit)? = null,
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)? = null,
) {
    var segment by rememberSaveable { mutableIntStateOf(0) }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val horizontal = Modifier.padding(horizontal = EqSpacing.page)
    val options = listOf(
        stringResource(R.string.move_segment_steps),
        stringResource(R.string.move_segment_sleep),
    )
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("move_screen"),
        contentPadding = PaddingValues(bottom = EqSizes.bottomBarClearance + navBottom),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
    ) {
        item { EqTopBar(title = stringResource(R.string.move_title)) }
        item {
            SegmentedControl(
                options = options,
                selectedIndex = segment,
                onSelect = { segment = it },
                modifier = horizontal.testTag("move_segment_control"),
                glass = true,
            )
        }
        if (segment == 0) {
            item {
                MoveStepsContent(
                    modifier = horizontal,
                    stepGoal = stepGoal,
                    todaySteps = todaySteps,
                    weekSteps = weekSteps,
                    monthSteps = monthSteps,
                    wellness = wellness,
                    onOpenCalendar = onOpenCalendar,
                )
            }
        } else {
            item { MoveSleepContent(wellness = wellness, modifier = horizontal) }
            item { SleepLogCard(wellness = wellness, onUpdateWellness = onUpdateWellness, modifier = horizontal) }
            item { SleepTimerCard(wellness = wellness, onUpdateWellness = onUpdateWellness, modifier = horizontal) }
            item { MoodCard(wellness = wellness, onUpdateWellness = onUpdateWellness, modifier = horizontal) }
            item {
                SleepGoalCard(
                    goalHours = wellness.sleepGoalHours,
                    onGoalChange = { hours ->
                        onUpdateWellness?.invoke { it.copy(sleepGoalHours = hours) }
                    },
                    modifier = horizontal,
                )
            }
        }
    }
}
