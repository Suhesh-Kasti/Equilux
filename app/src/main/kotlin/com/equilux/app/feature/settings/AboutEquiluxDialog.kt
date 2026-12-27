package com.equilux.app.feature.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.equilux.app.R
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.surface.eqGlassSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors

@Composable
fun AboutEquiluxDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val colors = LocalEqColors.current
    var setupOpen by rememberSaveable { mutableStateOf(false) }
    var length by rememberSaveable { mutableStateOf(ChatPinStore.pinLength(context)) }
    var digitsRaw by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable {
        mutableStateOf(
            if (ChatPinStore.hasPin(context)) "Private chat PIN is set" else "",
        )
    }
    val digits = digitsRaw.split(",").filter { it.isNotBlank() }.mapNotNull { it.toIntOrNull() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .eqGlassSurface(shape = RoundedCornerShape(30.dp), elevated = true)
                    .clip(RoundedCornerShape(30.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
            ) {
                Text(
                    text = stringResource(R.string.settings_about_row),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                )
                Text(
                    text = stringResource(R.string.about_dialog_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(colors.accent, colors.accent.copy(alpha = 0.7f))))
                        .clickable { setupOpen = !setupOpen }
                        .testTag("about_logo_pin_setup"),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_fg_daybreak),
                        contentDescription = stringResource(R.string.about_logo_pin_hint),
                        modifier = Modifier.size(92.dp),
                        contentScale = ContentScale.Crop,
                    )
                }
                Text(
                    text = stringResource(R.string.about_logo_pin_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                )
                if (setupOpen) {
                    Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
                        PillChip(text = "4 digits", selected = length == 4, onClick = {
                            length = 4
                            digitsRaw = ""
                        })
                        PillChip(text = "6 digits", selected = length == 6, onClick = {
                            length = 6
                            digitsRaw = ""
                        })
                    }
                    Text(
                        text = "PIN: " + "•".repeat(digits.size) + "○".repeat((length - digits.size).coerceAtLeast(0)),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.accent,
                        modifier = Modifier.testTag("about_pin_progress"),
                    )
                    for (rowDays in (1..28).chunked(7)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            rowDays.forEach { day ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(colors.chip)
                                        .border(1.dp, colors.hairline, CircleShape)
                                        .clickable {
                                            if (digits.size < length) {
                                                digitsRaw = (digits + day).joinToString(",")
                                            }
                                        }.padding(vertical = 6.dp)
                                        .testTag("pin_digit_$day"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        day.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.ink,
                                    )
                                }
                            }
                        }
                    }
                    PrimaryPillButton(
                        text = stringResource(R.string.about_pin_save),
                        enabled = digits.size == length,
                        onClick = {
                            if (ChatPinStore.setPin(context, digits)) {
                                status = "Private chat PIN saved"
                                digitsRaw = ""
                                setupOpen = false
                            } else {
                                status = "Could not save PIN"
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("about_pin_save"),
                    )
                    if (ChatPinStore.hasPin(context)) {
                        PillChip(
                            text = stringResource(R.string.about_pin_clear),
                            onClick = {
                                ChatPinStore.clear(context)
                                digitsRaw = ""
                                status = "Private chat PIN removed"
                            },
                        )
                    }
                }
                if (status.isNotBlank()) {
                    Text(status, style = MaterialTheme.typography.labelSmall, color = colors.accent)
                }
                PillChip(text = stringResource(R.string.health_rationale_close), onClick = onDismiss)
            }
        }
    }
}
