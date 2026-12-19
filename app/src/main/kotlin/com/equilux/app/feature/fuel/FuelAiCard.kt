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
    val colors = LocalEqColors.current
    LaunchedEffect(Unit) {
        if (AiController.hasApiKey(context)) status = "Key saved securely"
    }
    val current = initial.copy(
        protocol = protocol,
        baseUrl = baseUrl.trim().trimEnd('/'),
        model = model.trim(),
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
                },
            )
            if (preset == "gemini") {
                Text(
                    stringResource(R.string.fuel_ai_gemini_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
            }
            AiConsentModelsSection(
                consent = consent,
                onConsentChange = { consent = !consent },
                models = models,
                selectedModel = model,
                onSelectModel = { model = it },
            )
            AiEndpointFields(
                baseUrl = baseUrl,
                onBaseUrl = { baseUrl = it },
                model = model,
                onModel = { model = it },
                apiKey = apiKey,
                onApiKey = { apiKey = it },
                capText = capText,
                onCapText = { capText = it.filter(Char::isDigit).take(3) },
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
                onStatusChange = { status = it },
            )
            PrimaryPillButton(
                text = stringResource(R.string.fuel_ai_save),
                onClick = {
                    val allowedLocal = baseUrl.startsWith("http://localhost") || baseUrl.startsWith("http://127.0.0.1")
                    val endpoint = LlmValidator.validateEndpoint(protocol, baseUrl, allowInsecureLocal = allowedLocal)
                    if (endpoint.isFailure) {
                        status = endpoint.exceptionOrNull()?.message ?: "Invalid AI settings"
                    } else if (!consent) {
                        status = "Confirm that nutrition values are estimates first."
                    } else {
                        val next = current.copy(protocol = endpoint.getOrThrow().protocol, consentAccepted = true)
                        if (apiKey.isNotBlank()) {
                            val keyToSave = apiKey
                            scope.launch {
                                AiController.saveApiKey(context, keyToSave)
                                apiKey = ""
                                onSave(next)
                            }
                        } else {
                            onSave(next)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("fuel_ai_save"),
            )
        }
    }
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
private fun AiConsentModelsSection(
    consent: Boolean,
    onConsentChange: () -> Unit,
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
    if (models.isNotEmpty()) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        ) {
            models.take(12).forEach { option ->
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
    onStatusChange: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun validEndpoint(): Boolean {
        val allowedLocal = baseUrl.startsWith("http://localhost") || baseUrl.startsWith("http://127.0.0.1")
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
                        val list = result.getOrNull().orEmpty()
                        if (list.isEmpty()) {
                            onStatusChange(result.exceptionOrNull()?.message ?: "No models returned")
                        } else {
                            onModelsLoaded(list)
                            if (model.isBlank()) onModelChange(list.first())
                            onStatusChange("${list.size} models found")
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
                    onBusyChange(true)
                    onStatusChange("")
                    scope.launch {
                        val result = if (!validEndpoint()) {
                            Result.failure(IllegalArgumentException("Invalid URL"))
                        } else {
                            AiController.testConnection(context, current, apiKey.ifBlank { null })
                        }
                        onStatusChange(
                            if (result.isSuccess) {
                                "Connection works"
                            } else {
                                result.exceptionOrNull()?.message
                                    ?: "Connection failed"
                            },
                        )
                        onBusyChange(false)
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
    Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
        PillChip(text = stringResource(R.string.fuel_ai_preset_gemini), selected = selected == "gemini", onClick = {
            onSelect("gemini")
        }, modifier = Modifier.testTag("fuel_ai_preset_gemini"))
        PillChip(text = stringResource(R.string.fuel_ai_preset_openai), selected = selected == "openai", onClick = {
            onSelect("openai")
        }, modifier = Modifier.testTag("fuel_ai_preset_openai"))
        PillChip(
            text = stringResource(R.string.fuel_ai_preset_anthropic),
            selected = selected == "anthropic",
            onClick = { onSelect("anthropic") },
            modifier = Modifier.testTag("fuel_ai_preset_anthropic"),
        )
    }
}

private fun presetFor(settings: AiSettings): String =
    when {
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
            "gemini-2.5-flash",
        )

        "anthropic" -> PresetDefaults("anthropic", "https://api.anthropic.com", "claude-3-5-haiku-latest")

        else -> PresetDefaults("openai", "https://api.openai.com/v1", "gpt-4o-mini")
    }
