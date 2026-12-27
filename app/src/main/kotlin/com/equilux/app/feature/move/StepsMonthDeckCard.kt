package com.equilux.app.feature.move

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.app.feature.settings.ChatLockStore
import com.equilux.app.feature.settings.ChatPinStore
import com.equilux.app.feature.settings.ChatSyncWorker
import com.equilux.app.feature.settings.PrivateChatDialog
import com.equilux.app.feature.settings.PrivateChatNotifier
import com.equilux.core.design.components.CalendarMonth
import com.equilux.core.design.components.DayInfo
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.domain.data.StepDay
import com.equilux.core.domain.wellness.WellnessSnapshot
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun StepsMonthDeckCard(
    stepGoal: Int,
    monthSteps: List<StepDay>,
    wellness: WellnessSnapshot,
    onOpenCalendar: (() -> Unit)? = null,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val today = LocalDate.now()
    val yearMonth = YearMonth.from(today)
    val byDate = monthSteps.associateBy { it.localDate }
    val workoutDates = remember(wellness.workouts) { wellness.workouts.map { it.localDate }.toSet() }
    val sleepDates = remember(wellness.sleep) { wellness.sleep.map { it.localDate }.toSet() }
    val days = (1..yearMonth.lengthOfMonth()).map { day ->
        val date = yearMonth.atDay(day)
        val steps = byDate[date.toString()]?.steps ?: 0
        val goal = stepGoal.coerceAtLeast(1)
        DayInfo(
            day = day,
            progress = (steps.toFloat() / goal).coerceIn(0f, 1f),
            isToday = date == today,
            hasWorkout = date.toString() in workoutDates,
            hasSleep = date.toString() in sleepDates,
        )
    }
    val pinConfigured = ChatPinStore.hasPin(context)
    val pinLength = ChatPinStore.pinLength(context)
    var pinDigits by remember { mutableStateOf(emptyList<Int>()) }
    var chatOpen by remember { mutableStateOf(false) }
    LaunchedEffect(pinDigits) {
        if (pinDigits.isNotEmpty()) {
            delay(7000)
            pinDigits = emptyList()
        }
    }
    val shape = androidx.compose.foundation.shape
        .RoundedCornerShape(28.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .eqPanelSurface(shape = shape)
            .padding(EqSpacing.m),
    ) {
        CalendarMonth(
            title = stringResource(R.string.move_month_title),
            days = days,
            leadingBlanks = yearMonth.atDay(1).dayOfWeek.value - 1,
            dayClickEnabled = pinConfigured,
            onDayClick = { day ->
                if (pinConfigured) {
                    val next = pinDigits + day.day
                    if (next.size >= pinLength) {
                        if (ChatPinStore.verify(context, next)) {
                            ChatLockStore.unlock(context)
                            PrivateChatNotifier.refreshForCurrentLockState(context)
                            ChatSyncWorker.syncNow(context)
                            chatOpen = true
                        }
                        pinDigits = emptyList()
                    } else {
                        pinDigits = next
                    }
                }
            },
        )
        if (onOpenCalendar != null) {
            PillChip(
                text = stringResource(R.string.calendar_open),
                onClick = onOpenCalendar,
                modifier = Modifier.padding(top = EqSpacing.s).testTag("open_history_calendar"),
            )
        }
    }
    if (chatOpen) {
        PrivateChatDialog(onDismiss = { chatOpen = false })
    }
}
