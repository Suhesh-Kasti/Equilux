@file:Suppress("LongMethod", "CyclomaticComplexMethod", "TooManyFunctions")

package com.equilux.app.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.equilux.app.R
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors

@Suppress("MaxLineLength")
@Composable
fun SecretPrivacyDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val colors = LocalEqColors.current
    var unlocked by rememberSaveable { mutableStateOf(!ChatPinStore.hasPin(context)) }
    var gateDigits by remember { mutableStateOf(emptyList<Int>()) }
    var newDigits by remember { mutableStateOf(emptyList<Int>()) }
    var length by rememberSaveable { mutableStateOf(ChatPinStore.pinLength(context)) }
    var timeout by rememberSaveable { mutableStateOf(ChatLockStore.timeoutMinutes(context)) }
    var style by rememberSaveable { mutableStateOf(ChatLockStore.disguiseStyle(context)) }
    var wallpaper by rememberSaveable { mutableStateOf(ChatLockStore.chatWallpaper(context)) }
    var notice by rememberSaveable { mutableStateOf("") }

    fun enterGateDigit(day: Int) {
        if (gateDigits.size >= ChatPinStore.pinLength(context)) return
        val next = gateDigits + day
        if (next.size < ChatPinStore.pinLength(context)) {
            gateDigits = next
            return
        }
        if (ChatPinStore.verify(context, next)) {
            gateDigits = emptyList()
            unlocked = true
            notice = ""
        } else {
            gateDigits = emptyList()
            notice = "Wrong PIN. Enter it again from the start."
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(EqIcons.ArrowBack, contentDescription = "Back", tint = colors.ink)
                    }
                    Text(
                        text = "Privacy settings",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.ink,
                        modifier = Modifier.testTag("secret_menu_title"),
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
                ) {
                    if (!unlocked) {
                        Text(
                            "Enter current chat PIN",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.ink,
                        )
                        PinProgress(gateDigits, ChatPinStore.pinLength(context), "secret_gate_progress")
                        PinGrid(gateDigits, ChatPinStore.pinLength(context), "secret_gate_digit", ::enterGateDigit)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PillChip(
                                text = "Clear",
                                onClick = { gateDigits = emptyList() },
                                modifier = Modifier.testTag("secret_gate_clear"),
                            )
                            PillChip(text = "Close", onClick = onDismiss)
                        }
                    } else {
                        PinSection(
                            context = context,
                            length = length,
                            newDigits = newDigits,
                            onLength = {
                                length = it
                                newDigits = emptyList()
                            },
                            onDigit = { if (newDigits.size < length) newDigits = newDigits + it },
                            onClear = { newDigits = emptyList() },
                            onSaved = { notice = it },
                            onRemove = {
                                ChatPinStore.clear(context)
                                ChatLockStore.lock(context)
                                newDigits = emptyList()
                                notice = "PIN removed. Chat stays locked until a new PIN is set."
                            },
                        )
                        Text(
                            "Chat auto-lock",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.ink,
                        )
                        Text(
                            "Chat stays unlocked for this time after the PIN is entered. Locking the phone locks it immediately.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(1, 2, 5, 10, 15, 20, 30, 60).forEach { minutes ->
                                PillChip(
                                    text = "${minutes}m",
                                    selected = timeout == minutes,
                                    onClick = {
                                        ChatLockStore.setTimeoutMinutes(context, minutes)
                                        timeout = minutes
                                        if (ChatLockStore.isUnlocked(context)) ChatLockStore.unlock(context, minutes)
                                        notice = "Auto-lock set to $minutes minutes."
                                    },
                                    modifier = Modifier.testTag("secret_timeout_$minutes"),
                                )
                            }
                        }
                        Text(
                            "Locked notification style",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.ink,
                        )
                        Text(
                            "Shown instead of the message content when the chat is locked or the phone is locked.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                "random" to "Random wellness",
                                "water" to "Water",
                                "workout" to "Workout",
                                "meal" to "Meal",
                                "pill" to "Pill",
                                "hidden" to "Hidden",
                            ).forEach { (value, label) ->
                                PillChip(
                                    text = label,
                                    selected = style == value,
                                    onClick = {
                                        ChatLockStore.setDisguiseStyle(context, value)
                                        style = value
                                        notice = "Locked notification style updated."
                                    },
                                    modifier = Modifier.testTag("secret_style_$value"),
                                )
                            }
                        }
                        Text(
                            "Chat background",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.ink,
                        )
                        Text(
                            "Used across the chat list and conversations. Theme colours follow the app theme. App wallpaper uses your current Equilux wallpaper when one is set.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                "doodle" to "Doodle",
                                "app" to "App wallpaper",
                                "gradient" to "Gradient",
                                "deep" to "Deep",
                            ).forEach { (value, label) ->
                                PillChip(
                                    text = label,
                                    selected = wallpaper == value,
                                    onClick = {
                                        ChatLockStore.setChatWallpaper(context, value)
                                        wallpaper = value
                                        notice = "Chat background saved."
                                    },
                                    modifier = Modifier.testTag("secret_wallpaper_$value"),
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PillChip(
                                text = "Lock chat now",
                                selected = true,
                                onClick = {
                                    ChatLockStore.lock(context)
                                    PrivateChatNotifier.applyLockToNotification(context)
                                    notice = "Chat locked."
                                },
                                modifier = Modifier.testTag("secret_lock_now"),
                            )
                            PillChip(text = "Close", onClick = onDismiss, modifier = Modifier.testTag("secret_close"))
                        }
                    }
                    if (notice.isNotBlank()) {
                        Text(
                            notice,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent,
                            modifier = Modifier.testTag("secret_notice"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PinSection(
    context: android.content.Context,
    length: Int,
    newDigits: List<Int>,
    onLength: (Int) -> Unit,
    onDigit: (Int) -> Unit,
    onClear: () -> Unit,
    onSaved: (String) -> Unit,
    onRemove: () -> Unit,
) {
    val colors = LocalEqColors.current
    Text(
        "Private chat PIN",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = colors.ink,
    )
    Text(
        if (ChatPinStore.hasPin(context)) {
            "PIN is set. Choose 4 or 6 numbers from 1 to 28 to change it."
        } else {
            "Set a 4 or 6 digit PIN using numbers 1 to 28. Enter it on the This month calendar to open chat."
        },
        style = MaterialTheme.typography.bodySmall,
        color = colors.secondaryText,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PillChip(text = "4 digits", selected = length == 4, onClick = {
            onLength(4)
        }, modifier = Modifier.testTag("secret_len_4"))
        PillChip(text = "6 digits", selected = length == 6, onClick = {
            onLength(6)
        }, modifier = Modifier.testTag("secret_len_6"))
    }
    PinProgress(newDigits, length, "secret_pin_progress")
    PinGrid(newDigits, length, "secret_digit", onDigit)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PillChip(text = "Clear", onClick = onClear, modifier = Modifier.testTag("secret_pin_clear"))
        PillChip(
            text = "Save PIN",
            selected = newDigits.size == length,
            onClick = {
                if (newDigits.size == length && ChatPinStore.setPin(context, newDigits)) {
                    onClear()
                    onSaved("PIN updated.")
                }
            },
            modifier = Modifier.testTag("secret_pin_save"),
        )
        if (ChatPinStore.hasPin(context)) {
            PillChip(text = "Remove PIN", onClick = onRemove, modifier = Modifier.testTag("secret_pin_remove"))
        }
    }
}

@Composable
private fun PinProgress(
    digits: List<Int>,
    length: Int,
    tag: String,
) {
    val colors = LocalEqColors.current
    Text(
        text = "PIN: " + "•".repeat(digits.size) + "○".repeat((length - digits.size).coerceAtLeast(0)),
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = colors.accent,
        modifier = Modifier.testTag(tag),
    )
}

@Composable
private fun PinGrid(
    digits: List<Int>,
    length: Int,
    tagPrefix: String,
    onDigit: (Int) -> Unit,
) {
    val colors = LocalEqColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (rowDays in (1..28).chunked(7)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                rowDays.forEach { day ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(colors.chip)
                            .border(1.dp, colors.hairline, CircleShape)
                            .clickable { if (digits.size < length) onDigit(day) }
                            .padding(vertical = 8.dp)
                            .testTag("${tagPrefix}_$day"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(day.toString(), style = MaterialTheme.typography.labelMedium, color = colors.ink)
                    }
                }
            }
        }
    }
}
