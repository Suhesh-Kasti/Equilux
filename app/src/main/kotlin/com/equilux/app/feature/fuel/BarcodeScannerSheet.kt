package com.equilux.app.feature.fuel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.data.food.FoodProduct
import com.equilux.core.data.food.OpenFoodFactsClient
import com.equilux.core.design.components.EqBottomSheet
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.ids.Ids
import com.equilux.core.domain.wellness.MealEntry
import com.equilux.core.domain.wellness.OpenFoodFactsMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun BarcodeScannerSheet(
    onDismiss: () -> Unit,
    onSaveMeal: (MealEntry) -> Unit,
    initialCode: String? = null,
    onLaunchScanner: (() -> Unit)? = null,
) {
    val client = remember { OpenFoodFactsClient() }
    val scope = rememberCoroutineScope()
    var code by rememberSaveable { mutableStateOf("") }
    var product by remember { mutableStateOf<FoodProduct?>(null) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var portionGrams by rememberSaveable { mutableIntStateOf(100) }

    fun launchLookup(target: String) {
        loading = true
        failed = false
        scope.launch {
            val item = withContext(Dispatchers.IO) { client.lookup(target).getOrNull() }
            loading = false
            if (item != null) {
                product = item
                portionGrams = item.servingGrams.roundToInt().coerceAtLeast(10)
            } else {
                failed = true
            }
        }
    }
    LaunchedEffect(initialCode) {
        if (!initialCode.isNullOrBlank()) {
            code = initialCode
            product = null
            launchLookup(initialCode)
        }
    }
    val launchLookupAction: () -> Unit = { launchLookup(code) }
    EqBottomSheet(visible = true, onDismiss = onDismiss, title = stringResource(R.string.barcode_scan_title)) {
        BarcodeSheetBody(
            product = product,
            code = code,
            loading = loading,
            failed = failed,
            portionGrams = portionGrams,
            onCodeChange = { value ->
                code = value.filter(Char::isDigit).take(14)
                failed = false
            },
            onLookup = launchLookupAction,
            onScan = onLaunchScanner,
            onPortionChange = { portionGrams = it },
            onRetry = {
                product = null
                if (onLaunchScanner != null) {
                    onLaunchScanner()
                } else {
                    code = ""
                    failed = false
                }
            },
            onSave = { found ->
                onSaveMeal(mealFromProduct(found, portionGrams))
                onDismiss()
            },
        )
    }
}

private fun mealFromProduct(
    product: FoodProduct,
    portionGrams: Int,
): MealEntry {
    val scaled = OpenFoodFactsMapper.scale(product.nutrition, portionGrams.toDouble())
    return MealEntry(
        id = Ids.newId(),
        localDate = LocalDate.now().toString(),
        mealType = "snack",
        title = product.name.take(80),
        kcal = (scaled.kcalPer100g ?: 0.0).roundToInt(),
        proteinG = scaled.proteinG ?: 0.0,
        carbsG = scaled.carbsG ?: 0.0,
        fatG = scaled.fatG ?: 0.0,
        source = "barcode",
    )
}

@Composable
private fun BarcodeSheetBody(
    product: FoodProduct?,
    code: String,
    loading: Boolean,
    failed: Boolean,
    portionGrams: Int,
    onCodeChange: (String) -> Unit,
    onLookup: () -> Unit,
    onScan: (() -> Unit)?,
    onPortionChange: (Int) -> Unit,
    onRetry: () -> Unit,
    onSave: (FoodProduct) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
        if (product == null) {
            BarcodeLookupSection(
                code = code,
                loading = loading,
                failed = failed,
                onCodeChange = onCodeChange,
                onLookup = onLookup,
                onScan = onScan,
            )
        } else {
            BarcodeProductReview(
                product = product,
                portionGrams = portionGrams,
                onPortionChange = onPortionChange,
                onRetry = onRetry,
                onSave = { onSave(product) },
            )
        }
    }
}

@Composable
private fun BarcodeLookupSection(
    code: String,
    loading: Boolean,
    failed: Boolean,
    onCodeChange: (String) -> Unit,
    onLookup: () -> Unit,
    onScan: (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = code,
        onValueChange = onCodeChange,
        label = { Text(stringResource(R.string.barcode_enter_label)) },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("barcode_input"),
    )
    if (failed) {
        Text(
            text = stringResource(R.string.barcode_lookup_failed),
            style = MaterialTheme.typography.bodySmall,
            color = LocalEqColors.current.data.warning.deep,
        )
    }
    if (onScan != null) {
        PillChip(
            text = stringResource(R.string.barcode_scan_again),
            onClick = onScan,
            modifier = Modifier.testTag("barcode_scan_again"),
        )
    }
    PrimaryPillButton(
        text = stringResource(if (loading) R.string.barcode_looking_up_short else R.string.barcode_lookup_action),
        enabled = !loading && code.length >= 8,
        onClick = onLookup,
        modifier = Modifier.fillMaxWidth().testTag("barcode_lookup_button"),
    )
}

@Composable
private fun BarcodeProductReview(
    product: FoodProduct,
    portionGrams: Int,
    onPortionChange: (Int) -> Unit,
    onRetry: () -> Unit,
    onSave: () -> Unit,
) {
    val colors = LocalEqColors.current
    val scaled = OpenFoodFactsMapper.scale(product.nutrition, portionGrams.toDouble())
    Text(product.name, style = MaterialTheme.typography.titleLarge, color = colors.ink)
    product.brand.takeIf { it.isNotBlank() }?.let {
        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
    }
    Text(
        text = stringResource(R.string.onboarding_kcal_value, (scaled.kcalPer100g ?: 0.0).roundToInt()),
        style = MaterialTheme.typography.headlineMedium,
        color = colors.accent,
    )
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
        PillChip("- 10 g", onClick = { onPortionChange((portionGrams - 10).coerceAtLeast(10)) })
        Text(
            text = stringResource(R.string.barcode_portion, portionGrams),
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
        )
        PillChip("+ 10 g", onClick = { onPortionChange((portionGrams + 10).coerceAtMost(1000)) })
    }
    PrimaryPillButton(
        text = stringResource(R.string.barcode_save_meal),
        onClick = onSave,
        modifier = Modifier.fillMaxWidth().testTag("barcode_save_meal"),
    )
    PillChip(
        text = stringResource(R.string.barcode_scan_another),
        onClick = onRetry,
        modifier = Modifier.testTag("barcode_scan_another"),
    )
}
