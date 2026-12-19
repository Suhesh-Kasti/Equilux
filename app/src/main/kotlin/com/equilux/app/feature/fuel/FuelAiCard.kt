package com.equilux.app.feature.fuel

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.EqBottomSheet
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.wellness.AiSettings
import com.equilux.core.domain.wellness.LlmValidator
import com.equilux.core.domain.wellness.WellnessSnapshot
import kotlinx.coroutines.launch
import java.net.URI
import java.time.LocalDate

@Composable
fun FuelAiCard(
    wellness: WellnessSnapshot,
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val settings = wellness.aiSettings
    var open by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .eqPanelSurface(
                shape = RoundedCornerShape(24.dp),
            ).padding(EqSpacing.m)
            .testTag("fuel_ai_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(R.string.fuel_ai_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink,
            )
            Text(
                stringResource(
                    R.string.fuel_ai_subtitle,
                    settings.protocol,
                    settings.model.ifBlank { "model" },
                    settings.dailyCap,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        }
        PillChip(text = stringResource(R.string.fuel_ai_edit), onClick = {
            open = true
        }, modifier = Modifier.testTag("fuel_ai_edit"))
    }
    if (open) {
        AiSettingsSheet(
            initial = settings,
            onDismiss = { open = false },
            onSave = { next ->
                val today = LocalDate.now().toString()
                onUpdateWellness?.invoke { snapshot ->
                    val used = if (snapshot.aiSettings.usedDate == today) snapshot.aiSettings.usedToday else 0
                    snapshot.copy(aiSettings = next.copy(usedToday = used, usedDate = today))
                }
                open = false
            },
        )
    }
}

@Composable
private fun AiSettingsSheet(
    initial: AiSettings,
    onDismiss: () -> Unit,
    onSave: (AiSettings) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var protocol by rememberSaveable { mutableStateOf(initial.protocol) }
    var baseUrl by rememberSaveable { mutableStateOf(initial.baseUrl) }
    var model by rememberSaveable { mutableStateOf(initial.model) }
    var capText by rememberSaveable { mutableStateOf(initial.dailyCap.toString()) }
    var apiKey by rememberSaveable { mutableStateOf("") }
    var preset by rememberSaveable { mutableStateOf(presetFor(initial)) }
    var status by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var consent by rememberSaveable { mutableStateOf(initial.consentAccepted) }
    var models by remember { mutableStateOf<List<String>>(emptyList()) }
    var loadingModels by remember { mutableStateOf(false) }
    var keys by remember { mutableStateOf<List<String>>(emptyList()) }
    val colors = LocalEqColors.current
    LaunchedEffect(Unit) {
        keys = AiController.listApiKeys(context)
        status = when {
            keys.isNotEmpty() -> "${keys.size} API key(s) saved securely"
            preset == "local" -> "Local AI needs no API key"
            else -> "Add an API key to start"
        }
    }
    val suggested = remember(preset) { suggestedModels(preset) }
    val current = initial.copy(
        protocol = protocol,
        baseUrl = baseUrl.trim().trimEnd('/'),
        model = LlmValidator.normalizeModelId(model),
        dailyCap = (capText.toIntOrNull() ?: 20).coerceIn(1, 100),
    )
    EqBottomSheet(visible = true, onDismiss = onDismiss, title = stringResource(R.string.fuel_ai_edit)) {
        Column(verticalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
            ProviderPresets(
                selected = preset,
                onSelect = { key ->
                    preset = key
                    val defaults = presetDefaults(key)
                    protocol = defaults.protocol
                    baseUrl = defaults.baseUrl
                    model = defaults.model
                    models = emptyList()
                    status = ""
                },
            )
            if (preset == "gemini") {
                Text(
                    stringResource(R.string.fuel_ai_gemini_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
            } else if (preset == "local") {
                Text(
                    stringResource(R.string.fuel_ai_local_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
            }
            AiConsentModelsSection(
                consent = consent,
                onConsentChange = { consent = !consent },
                suggested = suggested,
                models = models,
                selectedModel = model,
                onSelectModel = { model = it },
            )
            AiEndpointFields(
                baseUrl = baseUrl,
                onBaseUrl = {
                    baseUrl = it
                    models = emptyList()
                },
                model = model,
                onModel = { model = it },
                apiKey = apiKey,
                onApiKey = { apiKey = it },
                capText = capText,
                onCapText = { capText = it.filter(Char::isDigit).take(3) },
            )
            AiKeysSection(
                keys = keys,
                newKeyPresent = apiKey.isNotBlank(),
                onAdd = {
                    if (apiKey.isBlank()) {
                        status = "Paste an API key above, then tap + Add key."
                    } else {
                        scope.launch {
                            val added = AiController.addApiKey(context, apiKey)
                            if (added) {
                                apiKey = ""
                                keys = AiController.listApiKeys(context)
                                status = "${keys.size} API key(s) saved securely"
                            } else {
                                status = "Could not add key (duplicate or limit of 12 reached)."
                            }
                        }
                    }
                },
                onRemove = { index ->
                    scope.launch {
                        AiController.removeApiKey(context, index)
                        keys = AiController.listApiKeys(context)
                        status = "API key removed"
                    }
                },
            )
            if (status.isNotBlank()) {
                Text(status, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
            }
            AiConnectionActions(
                protocol = protocol,
                baseUrl = baseUrl,
                current = current,
                apiKey = apiKey,
                busy = busy,
                onBusyChange = { busy = it },
                loadingModels = loadingModels,
                onLoadingModelsChange = { loadingModels = it },
                model = model,
                onModelChange = { model = it },
                onModelsLoaded = { models = it },
                preferredModels = suggested,
                onStatusChange = { status = it },
            )
            AiSaveButton(
                protocol = protocol,
                baseUrl = baseUrl,
                preset = preset,
                consent = consent,
                savedCount = keys.size,
                newKey = apiKey,
                current = current,
                onStatusChange = { status = it },
                onKeySaved = {
                    keys = it
                    apiKey = ""
                },
                onSave = onSave,
                addKey = { key -> AiController.addApiKey(context, key) },
                listKeys = { AiController.listApiKeys(context) },
            )
        }
    }
}

@Composable
private fun AiSaveButton(
    protocol: String,
    baseUrl: String,
    preset: String,
    consent: Boolean,
    savedCount: Int,
    newKey: String,
    current: AiSettings,
    onStatusChange: (String) -> Unit,
    onKeySaved: (List<String>) -> Unit,
    onSave: (AiSettings) -> Unit,
    addKey: suspend (String) -> Boolean,
    listKeys: suspend () -> List<String>,
) {
    val scope = rememberCoroutineScope()
    PrimaryPillButton(
        text = stringResource(R.string.fuel_ai_save),
        onClick = {
            val allowedLocal = LlmValidator.isLocalEndpoint(baseUrl)
            val endpoint = LlmValidator.validateEndpoint(protocol, baseUrl, allowInsecureLocal = allowedLocal)
            when {
                endpoint.isFailure -> {
                    onStatusChange(endpoint.exceptionOrNull()?.message ?: "Invalid AI settings")
                }

                !consent -> {
                    onStatusChange("Confirm that nutrition values are estimates first.")
                }

                preset != "local" && savedCount == 0 && newKey.isBlank() -> {
                    onStatusChange("Add at least one API key first.")
                }

                else -> {
                    val next = current.copy(protocol = endpoint.getOrThrow().protocol, consentAccepted = true)
                    if (newKey.isNotBlank()) {
                        val keyToSave = newKey
                        scope.launch {
                            addKey(keyToSave)
                            onKeySaved(listKeys())
                            onSave(next)
                        }
                    } else {
                        onSave(next)
                    }
                }
            }
        },
        modifier = Modifier.fillMaxWidth().testTag("fuel_ai_save"),
    )
}

@Composable
private fun AiEndpointFields(
    baseUrl: String,
    onBaseUrl: (String) -> Unit,
    model: String,
    onModel: (String) -> Unit,
    apiKey: String,
    onApiKey: (String) -> Unit,
    capText: String,
    onCapText: (String) -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    OutlinedTextField(
        value = baseUrl,
        onValueChange = onBaseUrl,
        label = { Text(stringResource(R.string.fuel_ai_url)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
    )
    OutlinedTextField(
        value = model,
        onValueChange = onModel,
        label = { Text(stringResource(R.string.fuel_ai_model)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
    )
    OutlinedTextField(
        value = apiKey,
        onValueChange = onApiKey,
        label = { Text(stringResource(R.string.fuel_ai_api_key)) },
        placeholder = { Text(stringResource(R.string.fuel_ai_api_key_hint)) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        modifier = Modifier.fillMaxWidth().testTag("fuel_ai_key"),
        shape = shape,
    )
    OutlinedTextField(
        value = capText,
        onValueChange = onCapText,
        label = { Text(stringResource(R.string.fuel_ai_cap)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
    )
}

@Composable
private fun AiKeysSection(
    keys: List<String>,
    newKeyPresent: Boolean,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit,
) {
    val colors = LocalEqColors.current
    if (keys.isNotEmpty()) {
        Text(
            text = stringResource(R.string.fuel_ai_keys_title, keys.size),
            style = MaterialTheme.typography.labelMedium,
            color = colors.secondaryText,
        )
        keys.forEachIndexed { index, key ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
            ) {
                Text(
                    text = "Key ${index + 1}  ${AiKeyStore.masked(key)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.ink,
                    modifier = Modifier.weight(1f).testTag("fuel_ai_key_$index"),
                )
                PillChip(
                    text = stringResource(R.string.fuel_ai_remove_key),
                    onClick = { onRemove(index) },
                    modifier = Modifier.testTag("fuel_ai_key_remove_$index"),
                )
            }
        }
    }
    PillChip(
        text = stringResource(R.string.fuel_ai_add_key),
        selected = newKeyPresent,
        onClick = onAdd,
        modifier = Modifier.testTag("fuel_ai_add_key"),
    )
    if (keys.size > 1) {
        Text(
            text = stringResource(R.string.fuel_ai_keys_help),
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun AiConsentModelsSection(
    consent: Boolean,
    onConsentChange: () -> Unit,
    suggested: List<String>,
    models: List<String>,
    selectedModel: String,
    onSelectModel: (String) -> Unit,
) {
    PillChip(
        text = stringResource(R.string.fuel_ai_consent),
        selected = consent,
        onClick = onConsentChange,
        modifier = Modifier.testTag("fuel_ai_consent"),
    )
    if (suggested.isNotEmpty()) {
        Text(
            text = stringResource(R.string.fuel_ai_suggested),
            style = MaterialTheme.typography.labelMedium,
            color = LocalEqColors.current.secondaryText,
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        ) {
            suggested.forEach { option ->
                PillChip(
                    text = option,
                    selected = selectedModel == option,
                    onClick = { onSelectModel(option) },
                    modifier = Modifier.testTag("fuel_ai_suggested_$option"),
                )
            }
        }
    }
    if (models.isNotEmpty()) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        ) {
            models.take(20).forEach { option ->
                PillChip(text = option, selected = selectedModel == option, onClick = { onSelectModel(option) })
            }
        }
    }
}

@Composable
private fun AiConnectionActions(
    protocol: String,
    baseUrl: String,
    current: AiSettings,
    apiKey: String,
    busy: Boolean,
    onBusyChange: (Boolean) -> Unit,
    loadingModels: Boolean,
    onLoadingModelsChange: (Boolean) -> Unit,
    model: String,
    onModelChange: (String) -> Unit,
    onModelsLoaded: (List<String>) -> Unit,
    preferredModels: List<String>,
    onStatusChange: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun validEndpoint(): Boolean {
        val allowedLocal = LlmValidator.isLocalEndpoint(baseUrl)
        return LlmValidator.validateEndpoint(protocol, baseUrl, allowInsecureLocal = allowedLocal).isSuccess
    }
    Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
        PillChip(
            text = stringResource(if (loadingModels) R.string.fuel_ai_loading_models else R.string.fuel_ai_load_models),
            onClick = {
                if (!loadingModels) {
                    onLoadingModelsChange(true)
                    onStatusChange("")
                    scope.launch {
                        val result = if (!validEndpoint()) {
                            Result.failure(IllegalArgumentException("Invalid URL"))
                        } else {
                            AiController.fetchModels(context, current, apiKey.ifBlank { null })
                        }
                        val filtered = filterModelsForProvider(result.getOrNull().orEmpty(), protocol, baseUrl)
                        if (filtered.isEmpty()) {
                            onStatusChange(
                                result.exceptionOrNull()?.message ?: "No chat models returned. Enter a model name.",
                            )
                        } else {
                            onModelsLoaded(filtered)
                            val next = if (model.isBlank() || model !in filtered) {
                                preferredModels.firstOrNull { it in filtered } ?: filtered.first()
                            } else {
                                model
                            }
                            if (next != model) onModelChange(next)
                            onStatusChange("${filtered.size} chat models found")
                        }
                        onLoadingModelsChange(false)
                    }
                }
            },
            modifier = Modifier.testTag("fuel_ai_models"),
        )
        PillChip(
            text = stringResource(if (busy) R.string.fuel_ai_testing else R.string.fuel_ai_test),
            onClick = {
                if (!busy) {
                    when {
                        !validEndpoint() -> {
                            onStatusChange("Check the base URL for this provider.")
                        }

                        current.model.isBlank() -> {
                            onStatusChange("Add or choose a model first.")
                        }

                        else -> {
                            onBusyChange(true)
                            onStatusChange("")
                            scope.launch {
                                val result = AiController.testConnection(context, current, apiKey.ifBlank { null })
                                onStatusChange(
                                    if (result.isSuccess) {
                                        "Connection works with ${current.model}"
                                    } else {
                                        result.exceptionOrNull()?.message ?: "Connection failed"
                                    },
                                )
                                onBusyChange(false)
                            }
                        }
                    }
                }
            },
            modifier = Modifier.testTag("fuel_ai_test"),
        )
    }
}

@Composable
private fun ProviderPresets(
    selected: String,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
        Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
            PillChip(
                text = stringResource(R.string.fuel_ai_preset_gemini),
                selected = selected == "gemini",
                onClick = { onSelect("gemini") },
                modifier = Modifier.testTag("fuel_ai_preset_gemini"),
            )
            PillChip(
                text = stringResource(R.string.fuel_ai_preset_openai),
                selected = selected == "openai",
                onClick = { onSelect("openai") },
                modifier = Modifier.testTag("fuel_ai_preset_openai"),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
            PillChip(
                text = stringResource(R.string.fuel_ai_preset_anthropic),
                selected = selected == "anthropic",
                onClick = { onSelect("anthropic") },
                modifier = Modifier.testTag("fuel_ai_preset_anthropic"),
            )
            PillChip(
                text = stringResource(R.string.fuel_ai_preset_local),
                selected = selected == "local",
                onClick = { onSelect("local") },
                modifier = Modifier.testTag("fuel_ai_preset_local"),
            )
        }
    }
}

private fun presetFor(settings: AiSettings): String =
    when {
        LlmValidator.isLocalEndpoint(settings.baseUrl) -> "local"
        settings.baseUrl.contains("generativelanguage.googleapis.com") -> "gemini"
        settings.protocol == "anthropic" -> "anthropic"
        else -> "openai"
    }

private data class PresetDefaults(
    val protocol: String,
    val baseUrl: String,
    val model: String,
)

private fun presetDefaults(key: String): PresetDefaults =
    when (key) {
        "gemini" -> PresetDefaults(
            "openai",
            "https://generativelanguage.googleapis.com/v1beta/openai",
            "gemini-4-hydrogen",
        )

        "anthropic" -> PresetDefaults("anthropic", "https://api.anthropic.com", "claude-haiku-5-5")

        "local" -> PresetDefaults("openai", "http://127.0.0.1:11434/v1", "llama3.2")

        else -> PresetDefaults("openai", "https://api.openai.com/v1", "gpt-6-luna")
    }

private fun suggestedModels(preset: String): List<String> =
    when (preset) {
        "gemini" -> listOf(
            "gemini-4-hydrogen",
            "gemini-4-carbon",
            "gemini-4-neon",
            "gemini-3.8-flash",
            "gemini-3.5-flash-lite",
        )

        "openai" -> listOf("gpt-6-luna", "gpt-6.1-terra", "gpt-6.2-sol", "gpt-6.3-astra")

        "anthropic" -> listOf("claude-haiku-5-5", "claude-sonnet-5-5", "claude-opus-5-5")

        else -> emptyList()
    }

private fun filterModelsForProvider(
    models: List<String>,
    protocol: String,
    baseUrl: String,
): List<String> {
    val host = runCatching { URI(baseUrl.trim()).host?.lowercase() }.getOrNull().orEmpty()
    return when {
        host.contains("generativelanguage.googleapis.com") -> {
            models.filter { it.startsWith("gemini") || it.startsWith("gemma") }
        }

        protocol == "anthropic" && host.contains("anthropic.com") -> {
            models.filter { it.startsWith("claude") }
        }

        host == "api.openai.com" -> {
            models.filter { it.startsWith("gpt") || it.startsWith("chatgpt") }
        }

        else -> {
            models
        }
    }
}
