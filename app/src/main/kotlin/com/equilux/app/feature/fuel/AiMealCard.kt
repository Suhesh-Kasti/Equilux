@file:Suppress("LongMethod")

package com.equilux.app.feature.fuel

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.SweepGradient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.graphics.scale
import androidx.exifinterface.media.ExifInterface
import com.equilux.app.R
import com.equilux.core.design.components.EqIcon
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion
import com.equilux.core.domain.wellness.AiSettings
import com.equilux.core.domain.wellness.WellnessSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AiMealCard(
    wellness: WellnessSnapshot,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    var open by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = modifier.fillMaxWidth().eqPanelSurface(shape = RoundedCornerShape(24.dp)).padding(EqSpacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(R.string.ai_meal_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink,
            )
            Text(
                stringResource(R.string.ai_meal_instruction_default),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        }
        PillChip(text = stringResource(R.string.ai_meal_button), onClick = {
            open = true
        }, modifier = Modifier.testTag("ai_meal_open"))
    }
    if (open) {
        AiMealSheet(settings = wellness.aiSettings, onDismiss = { open = false })
    }
}

@Composable
private fun rememberMealCameraLauncher(
    context: android.content.Context,
    onBitmap: (Bitmap) -> Unit,
    onDenied: () -> Unit,
): () -> Unit {
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) onBitmap(bitmap)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) cameraLauncher.launch(null) else onDenied()
    }
    return {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) cameraLauncher.launch(null) else permissionLauncher.launch(Manifest.permission.CAMERA)
    }
}

@Composable
fun AiMealSheet(
    settings: AiSettings,
    onDismiss: () -> Unit,
    autoLaunchCamera: Boolean = false,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalEqColors.current
    var description by rememberSaveable { mutableStateOf("") }
    var imageBytes by remember { mutableStateOf<ByteArray?>(null) }
    var mimeType by remember { mutableStateOf("image/jpeg") }
    var status by rememberSaveable { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var analyzed by remember { mutableStateOf<AnalyzedMeal?>(null) }
    var items by remember { mutableStateOf<List<AnalyzedItem>>(emptyList()) }
    val analyzingLabel = stringResource(R.string.ai_analyzing)
    val launchCamera = rememberMealCameraLauncher(
        context = context,
        onBitmap = { bitmap ->
            imageBytes = downscaleJpeg(bitmap)
            mimeType = "image/jpeg"
            status = "Photo captured"
            failed = false
        },
        onDenied = {
            status = "Allow camera access in Settings > Privacy > Permissions."
            failed = true
        },
    )
    LaunchedEffect(autoLaunchCamera) {
        if (autoLaunchCamera) launchCamera()
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
                }
                val compressed = loaded?.let { withContext(Dispatchers.Default) { downscaleJpegBytes(it) } }
                if (compressed != null || loaded != null) {
                    imageBytes = compressed ?: loaded
                    mimeType = "image/jpeg"
                    status = "Photo selected"
                    failed = false
                } else {
                    status = "Could not read that photo"
                    failed = true
                }
            }
        }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().imePadding().padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.surfaceElevated)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.ai_meal_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.ink,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        EqIcon(
                            icon = EqIcons.Close,
                            contentDescription = stringResource(R.string.common_cancel),
                            tint = colors.secondaryText,
                            size = 22.dp,
                        )
                    }
                }
                val meal = analyzed
                if (meal == null) {
                    MealInputContent(
                        imageBytes = imageBytes,
                        description = description,
                        onDescriptionChange = { description = it.take(400) },
                        status = status,
                        failed = failed,
                        busy = busy,
                        canAnalyze = !busy && (imageBytes != null || description.isNotBlank()),
                        onCamera = { launchCamera() },
                        onPick = {
                            picker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        onAnalyze = {
                            if (busy) return@MealInputContent
                            busy = true
                            status = analyzingLabel
                            failed = false
                            scope.launch {
                                val outcome = runCatching {
                                    AiController.analyzeMeal(
                                        context = context,
                                        imageBytes = imageBytes,
                                        mimeType = mimeType,
                                        foodDescription = description,
                                        settings = settings,
                                    )
                                }
                                val failure = outcome.exceptionOrNull()
                                if (failure is kotlinx.coroutines.CancellationException) throw failure
                                try {
                                    outcome
                                        .onSuccess { result ->
                                            result
                                                .onSuccess { value ->
                                                    analyzed = value
                                                    items = value.items
                                                    status = ""
                                                }.onFailure { error ->
                                                    status = friendlyError(error.message.orEmpty())
                                                    failed = true
                                                }
                                        }.onFailure { error ->
                                            status = friendlyError(error.message.orEmpty())
                                            failed = true
                                        }
                                } finally {
                                    busy = false
                                }
                            }
                        },
                    )
                } else {
                    MealReviewContent(
                        meal = meal,
                        items = items,
                        onItemsChange = { items = it },
                        onDismiss = onDismiss,
                        onSave = {
                            scope.launch {
                                AiController.saveReviewedMeal(context, meal, items)
                                onDismiss()
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun MealInputContent(
    imageBytes: ByteArray?,
    description: String,
    onDescriptionChange: (String) -> Unit,
    status: String,
    failed: Boolean,
    busy: Boolean,
    canAnalyze: Boolean,
    onCamera: () -> Unit,
    onPick: () -> Unit,
    onAnalyze: () -> Unit,
) {
    val colors = LocalEqColors.current
    Text(
        text = "Describe what you ate or add a photo. No prompt writing needed.",
        style = MaterialTheme.typography.bodySmall,
        color = colors.secondaryText,
    )
    if (imageBytes != null) {
        MealImagePreview(imageBytes = imageBytes, analyzing = busy)
    }
    OutlinedTextField(
        value = description,
        onValueChange = onDescriptionChange,
        label = { Text(stringResource(R.string.ai_meal_description_label)) },
        placeholder = { Text(stringResource(R.string.ai_meal_description_hint)) },
        modifier = Modifier.fillMaxWidth().testTag("ai_meal_description"),
        shape = RoundedCornerShape(18.dp),
        minLines = 2,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
        PillChip(
            text = stringResource(R.string.ai_meal_take_photo),
            onClick = onCamera,
            modifier = Modifier.testTag("ai_meal_camera"),
        )
        PillChip(
            text = stringResource(R.string.ai_meal_pick_photo),
            onClick = onPick,
            modifier = Modifier.testTag("ai_meal_pick"),
        )
    }
    if (status.isNotBlank()) {
        Text(
            text = status,
            style = MaterialTheme.typography.bodySmall,
            color = if (failed) colors.data.warning.deep else colors.secondaryText,
        )
    }
    PrimaryPillButton(
        text = stringResource(if (busy) R.string.ai_analyzing else R.string.ai_meal_analyze),
        enabled = canAnalyze,
        onClick = onAnalyze,
        modifier = Modifier.fillMaxWidth().testTag("ai_meal_analyze"),
    )
}

@Composable
private fun MealImagePreview(
    imageBytes: ByteArray,
    analyzing: Boolean,
) {
    val colors = LocalEqColors.current
    val reduced = LocalEqMotion.current.reduced
    val bitmap = remember(imageBytes) {
        runCatching { BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)?.asImageBitmap() }.getOrNull()
    } ?: return
    val transition = rememberInfiniteTransition(label = "aiBorderShine")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (reduced) 0f else 360f,
        animationSpec = infiniteRepeatable(animation = tween(3200, easing = LinearEasing)),
        label = "aiBorderRotation",
    )
    val shineColors = intArrayOf(
        0xFFFFD166.toInt(),
        0xFFFF9EC4.toInt(),
        0xFFB69CFF.toInt(),
        0xFF7FB8FF.toInt(),
        0xFF6FE7D2.toInt(),
        0xFFFFD166.toInt(),
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 140.dp, max = 230.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(colors.chip)
            .testTag("ai_meal_preview"),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            bitmap = bitmap,
            contentDescription = "Selected meal photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp, max = 230.dp),
        )
        if (analyzing) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        val radius = 22.dp.toPx()
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val matrix = Matrix().apply { setRotate(rotation, cx, cy) }
                        val shader = SweepGradient(cx, cy, shineColors, null).apply { setLocalMatrix(matrix) }
                        drawIntoCanvas { canvas ->
                            val native = canvas.nativeCanvas
                            val inset = 2.dp.toPx()
                            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.STROKE
                                strokeWidth = 9.dp.toPx()
                                strokeCap = Paint.Cap.ROUND
                                alpha = 64
                                this.shader = shader
                            }
                            native.drawRoundRect(
                                inset,
                                inset,
                                size.width - inset,
                                size.height - inset,
                                radius,
                                radius,
                                glowPaint,
                            )
                            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.STROKE
                                strokeWidth = 3.dp.toPx()
                                strokeCap = Paint.Cap.ROUND
                                this.shader = shader
                            }
                            native.drawRoundRect(
                                inset,
                                inset,
                                size.width - inset,
                                size.height - inset,
                                radius,
                                radius,
                                borderPaint,
                            )
                        }
                    },
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.ink.copy(alpha = 0.70f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                EqIcon(
                    icon = EqIcons.AutoAwesome,
                    contentDescription = null,
                    tint = Color(0xFFFFD166),
                    size = 15.dp,
                )
                Text(
                    text = stringResource(R.string.ai_meal_analyzing_image),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onAccent,
                    modifier = Modifier.testTag("ai_meal_analyzing"),
                )
            }
        }
    }
}

@Composable
private fun MealReviewContent(
    meal: AnalyzedMeal,
    items: List<AnalyzedItem>,
    onItemsChange: (List<AnalyzedItem>) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    val colors = LocalEqColors.current
    var saving by remember { mutableStateOf(false) }
    val totals = meal.totals(items)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(
                RoundedCornerShape(22.dp),
            ).background(colors.accentContainer)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            meal.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.onAccentContainer,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${meal.mealType.replaceFirstChar { it.uppercase() }} · ${totals.kcal} kcal",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.onAccentContainer,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
            MacroStat("Protein", "${totals.proteinG.roundToInt()} g", Modifier.weight(1f))
            MacroStat("Carbs", "${totals.carbsG.roundToInt()} g", Modifier.weight(1f))
            MacroStat("Fat", "${totals.fatG.roundToInt()} g", Modifier.weight(1f))
            MacroStat("Fiber", "${totals.fiberG.roundToInt()} g", Modifier.weight(1f))
        }
    }
    Text(
        text = "Edit quantities to match what you actually ate",
        style = MaterialTheme.typography.labelMedium,
        color = colors.secondaryText,
    )
    items.forEachIndexed { index, item ->
        QuantityRow(
            item = item,
            onQuantityChange = { newQuantity ->
                val next = items.toMutableList()
                if (index in next.indices) next[index] = item.scaled(newQuantity)
                onItemsChange(next)
            },
        )
    }
    if (totals.micronutrients.isNotEmpty()) {
        Text(
            text = totals.micronutrients.entries.take(6).joinToString(" · ") {
                it.key.replace('_', ' ') + " " + String.format(Locale.US, "%.1f", it.value)
            },
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryText,
        )
    }
    if (meal.insight.isNotBlank()) {
        Column(
            modifier = Modifier.fillMaxWidth().eqPanelSurface(shape = RoundedCornerShape(18.dp)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                "Insight",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.accent,
            )
            Text(meal.insight, style = MaterialTheme.typography.bodySmall, color = colors.ink)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
        PillChip(text = stringResource(R.string.common_cancel), onClick = onDismiss, modifier = Modifier.weight(1f))
        PrimaryPillButton(
            text = stringResource(R.string.ai_meal_save),
            enabled = !saving,
            onClick = {
                if (saving) return@PrimaryPillButton
                saving = true
                onSave()
            },
            modifier = Modifier.weight(1.4f).testTag("ai_meal_save"),
        )
    }
}

@Composable
private fun MacroStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = colors.onAccentContainer,
            maxLines = 1,
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onAccentContainer.copy(alpha = 0.75f),
            maxLines = 1,
        )
    }
}

@Composable
private fun QuantityRow(
    item: AnalyzedItem,
    onQuantityChange: (Double) -> Unit,
) {
    val colors = LocalEqColors.current
    var text by remember(item.quantity) { mutableStateOf(formatQuantity(item.quantity)) }
    val step = if (item.unit.equals("g", true) || item.unit.equals("ml", true)) 25.0 else 1.0
    Column(
        modifier = Modifier.fillMaxWidth().eqPanelSurface(shape = RoundedCornerShape(18.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                item.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${item.kcal.roundToInt()} kcal",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.accent,
            )
        }
        Text(
            "P ${item.proteinG.roundToInt()} g · C ${item.carbsG.roundToInt()} g · " +
                "F ${item.fatG.roundToInt()} g · Fiber ${item.fiberG.roundToInt()} g",
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryText,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        ) {
            PillChip(text = "−", onClick = { onQuantityChange((item.quantity - step).coerceAtLeast(0.0)) })
            OutlinedTextField(
                value = text,
                onValueChange = { value ->
                    val filtered = value.filter { it.isDigit() || it == '.' }.take(6)
                    text = filtered
                    filtered.toDoubleOrNull()?.let(onQuantityChange)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.width(82.dp).testTag("quantity_field"),
                shape = RoundedCornerShape(14.dp),
            )
            Text(
                item.unit,
                style = MaterialTheme.typography.labelMedium,
                color = colors.secondaryText,
                modifier = Modifier.weight(1f),
            )
            PillChip(text = "+", onClick = { onQuantityChange(item.quantity + step) })
        }
    }
}

private fun friendlyError(message: String): String =
    when {
        message.contains("503") || message.contains("busy right now") -> {
            "AI provider is busy right now. Please try again shortly."
        }

        message.contains("rate limit") || message.contains("429") -> {
            "AI rate limit reached. Wait a moment and try again."
        }

        message.contains("API key") || message.contains("401") || message.contains("403") -> {
            "Check your API key in Settings."
        }

        message.contains("timed out", ignoreCase = true) || message.contains("took too long") -> {
            "AI timed out on every available key. Check your connection or add another API key in Settings."
        }

        message.contains("404") || message.contains("endpoint not found") -> {
            "The selected model or endpoint was not found. Open Settings > AI provider and tap Models."
        }

        message.isBlank() -> {
            "Could not analyze the meal. Check your AI settings and connection."
        }

        else -> {
            message
        }
    }

private fun formatQuantity(value: Double): String =
    if (value == value.roundToInt().toDouble()) {
        value.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }

private fun downscaleJpeg(bitmap: Bitmap): ByteArray {
    val maxDim = maxOf(bitmap.width, bitmap.height)
    val scaled = if (maxDim > 1024) {
        val scale = 1024f / maxDim
        bitmap.scale((bitmap.width * scale).toInt().coerceAtLeast(1), (bitmap.height * scale).toInt().coerceAtLeast(1))
    } else {
        bitmap
    }
    val stream = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 82, stream)
    return stream.toByteArray()
}

private fun downscaleJpegBytes(bytes: ByteArray): ByteArray? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sample = 1
    if (bounds.outWidth > 0 && bounds.outHeight > 0) {
        while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) sample *= 2
    }
    val decoded = if (bounds.outWidth > 0 && bounds.outHeight > 0) {
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
    } else {
        null
    }
    val oriented = decoded?.let { applyExifOrientation(it, bytes) }
    return oriented?.let { downscaleJpeg(it) }
}

private fun applyExifOrientation(
    bitmap: Bitmap,
    bytes: ByteArray,
): Bitmap {
    val orientation = runCatching {
        ExifInterface(ByteArrayInputStream(bytes))
            .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90, ExifInterface.ORIENTATION_TRANSPOSE -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180, ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270, ExifInterface.ORIENTATION_TRANSVERSE -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
    }
    return if (matrix.isIdentity) {
        bitmap
    } else {
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
