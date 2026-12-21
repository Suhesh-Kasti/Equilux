package com.equilux.app.feature.settings

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.edit
import com.equilux.app.R
import com.equilux.core.design.components.EqTopBar
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.cycle.CycleCalculator
import com.equilux.core.domain.cycle.CyclePrediction
import java.time.LocalDate
import java.time.format.DateTimeParseException

private const val CYCLE_PREFS = "equilux_cycle_local"
private const val KEY_START = "last_period_start"
private const val KEY_CYCLE = "cycle_length"
private const val KEY_PERIOD = "period_length"
private const val KEY_STARTS = "period_starts"

@Composable
fun CycleTrackingDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val colors = LocalEqColors.current
    val prefs = remember { context.getSharedPreferences(CYCLE_PREFS, Context.MODE_PRIVATE) }
    var startText by rememberSaveable {
        mutableStateOf(prefs.getString(KEY_START, null) ?: LocalDate.now().toString())
    }
    var cycleText by rememberSaveable { mutableStateOf(prefs.getInt(KEY_CYCLE, 28).toString()) }
    var periodText by rememberSaveable { mutableStateOf(prefs.getInt(KEY_PERIOD, 5).toString()) }
    var saved by rememberSaveable { mutableStateOf(prefs.contains(KEY_START)) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var prediction by remember { mutableStateOf<CyclePrediction?>(null) }
    var startsRaw by rememberSaveable { mutableStateOf(prefs.getString(KEY_STARTS, "").orEmpty()) }
    val trackedStarts = startsRaw.split(",").filter { it.isNotBlank() }

    fun compute() {
        val start = parseDate(startText)
        val cycleLength = cycleText.toIntOrNull()
        val periodLength = periodText.toIntOrNull()
        if (start == null) {
            error = "Enter the start date as YYYY-MM-DD."
            prediction = null
        } else if (cycleLength == null || periodLength == null) {
            error = "Enter cycle and period length in days."
            prediction = null
        } else {
            val result = CycleCalculator.predict(start, cycleLength, periodLength, LocalDate.now())
            if (result == null) {
                error = "Check the dates and lengths (cycle 20-45 days, period 1-10 days)."
                prediction = null
            } else {
                error = null
                prediction = result
            }
        }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                EqTopBar(
                    title = stringResource(R.string.cycle_title),
                    onBack = onDismiss,
                    modifier = Modifier.testTag("cycle_top_bar"),
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("cycle_screen"),
                    contentPadding = PaddingValues(horizontal = EqSpacing.page, vertical = EqSpacing.s),
                    verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
                ) {
                    item {
                        Text(
                            stringResource(R.string.cycle_privacy_note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.secondaryText,
                        )
                    }
                    item {
                        PrimaryPillButton(
                            text = stringResource(R.string.cycle_start_today),
                            onClick = {
                                val today = LocalDate.now()
                                val cycleLength = cycleText.toIntOrNull() ?: 28
                                val periodLength = periodText.toIntOrNull() ?: 5
                                val result = CycleCalculator.predict(today, cycleLength, periodLength, today)
                                if (result == null) {
                                    error = "Check cycle and period length first."
                                } else {
                                    startText = today.toString()
                                    prediction = result
                                    saved = true
                                    error = null
                                    val dates = (trackedStarts + today.toString()).distinct().takeLast(24)
                                    startsRaw = dates.joinToString(",")
                                    prefs.edit {
                                        putString(KEY_START, today.toString())
                                        putInt(KEY_CYCLE, cycleLength)
                                        putInt(KEY_PERIOD, periodLength)
                                        putString(KEY_STARTS, dates.joinToString(","))
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("cycle_start_today"),
                        )
                    }
                    if (trackedStarts.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(
                                    R.string.cycle_history_line,
                                    trackedStarts.size,
                                    trackedStarts.last(),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                                modifier = Modifier.testTag("cycle_history"),
                            )
                        }
                    }
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .eqPanelSurface(shape = RoundedCornerShape(24.dp))
                                .padding(EqSpacing.m),
                            verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
                        ) {
                            OutlinedTextField(
                                value = startText,
                                onValueChange = { startText = it.take(10) },
                                label = { Text(stringResource(R.string.cycle_start_label)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("cycle_start"),
                                shape = RoundedCornerShape(18.dp),
                            )
                            OutlinedTextField(
                                value = cycleText,
                                onValueChange = { cycleText = it.filter(Char::isDigit).take(2) },
                                label = { Text(stringResource(R.string.cycle_length_label)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth().testTag("cycle_length"),
                                shape = RoundedCornerShape(18.dp),
                            )
                            OutlinedTextField(
                                value = periodText,
                                onValueChange = { periodText = it.filter(Char::isDigit).take(2) },
                                label = { Text(stringResource(R.string.cycle_period_label)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth().testTag("cycle_period"),
                                shape = RoundedCornerShape(18.dp),
                            )
                            PrimaryPillButton(
                                text = stringResource(R.string.cycle_save),
                                onClick = {
                                    compute()
                                    if (error == null) {
                                        prefs.edit {
                                            putString(KEY_START, startText.trim())
                                            putInt(KEY_CYCLE, cycleText.toIntOrNull() ?: 28)
                                            putInt(KEY_PERIOD, periodText.toIntOrNull() ?: 5)
                                        }
                                        saved = true
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("cycle_save"),
                            )
                        }
                    }
                    error?.let { message ->
                        item {
                            Text(message, style = MaterialTheme.typography.bodySmall, color = colors.data.warning.deep)
                        }
                    }
                    prediction?.let { result ->
                        item { PredictionCard(result) }
                    }
                    if (saved && prediction == null && error == null) {
                        item {
                            Text(
                                stringResource(R.string.cycle_saved_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PredictionCard(result: CyclePrediction) {
    val colors = LocalEqColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .eqPanelSurface(shape = RoundedCornerShape(24.dp))
            .padding(EqSpacing.m)
            .testTag("cycle_prediction"),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        Text(
            text = stringResource(R.string.cycle_phase_title, result.phase.label),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.ink,
        )
        Text(
            text = stringResource(R.string.cycle_day_line, result.cycleDay),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.ink,
        )
        Text(
            text = stringResource(
                R.string.cycle_next_line,
                result.nextPeriodDate.toString(),
                result.daysUntilNextPeriod,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.ink,
        )
        Text(
            text = stringResource(
                R.string.cycle_fertile_line,
                result.fertileStart.toString(),
                result.fertileEnd.toString(),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
        Text(
            text = stringResource(R.string.cycle_disclaimer),
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryText,
        )
    }
}

private fun parseDate(text: String): LocalDate? =
    try {
        LocalDate.parse(text.trim())
    } catch (_: DateTimeParseException) {
        null
    }

fun cycleSummary(context: Context): String? {
    val prefs = context.applicationContext.getSharedPreferences(CYCLE_PREFS, Context.MODE_PRIVATE)
    val start = prefs.getString(KEY_START, null)?.let { parseDate(it) }
    val result = start?.let {
        CycleCalculator.predict(it, prefs.getInt(KEY_CYCLE, 28), prefs.getInt(KEY_PERIOD, 5), LocalDate.now())
    }
    return result?.let { "Day ${it.cycleDay} · ${it.phase.label} · next period ${it.nextPeriodDate}" }
}
