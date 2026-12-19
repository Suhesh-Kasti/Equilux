package com.equilux.app.feature.move

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.wellness.MoodEntry
import com.equilux.core.domain.wellness.WellnessSnapshot
import java.time.LocalDate

@Composable
fun MoodCard(
    wellness: WellnessSnapshot,
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val today = LocalDate.now().toString()
    val current = wellness.moods.lastOrNull { it.localDate == today }
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .eqPanelSurface(shape = shape)
            .padding(EqSpacing.m)
            .testTag("mood_card"),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Text(
            text = stringResource(R.string.mood_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        ) {
            listOf(
                R.string.mood_low,
                R.string.mood_okay,
                R.string.mood_good,
                R.string.mood_great,
            ).forEachIndexed { index, label ->
                val interaction = remember { MutableInteractionSource() }
                val selected = current?.mood == index + 1
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1.12f else 1f,
                    animationSpec = tween(220),
                    label = "moodFaceScale",
                )
                Column(
                    modifier = Modifier.weight(1f).clickable(
                        interactionSource = interaction,
                        indication = null,
                    ) {
                        val entry = MoodEntry(localDate = today, mood = index + 1, energy = index + 1)
                        onUpdateWellness?.invoke { snapshot ->
                            snapshot.copy(moods = snapshot.moods.filterNot { it.localDate == today } + entry)
                        }
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier.size(42.dp).graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.size(36.dp)) {
                            val faceColor = if (selected) colors.accent else colors.ink
                            drawCircle(
                                faceColor,
                                radius = size.minDimension * 0.46f,
                                style = Stroke(width = 2.dp.toPx()),
                            )
                            val eyeY = size.height * 0.42f
                            drawCircle(
                                faceColor,
                                radius = 1.8.dp.toPx(),
                                center = androidx.compose.ui.geometry
                                    .Offset(size.width * 0.36f, eyeY),
                            )
                            drawCircle(
                                faceColor,
                                radius = 1.8.dp.toPx(),
                                center = androidx.compose.ui.geometry
                                    .Offset(size.width * 0.64f, eyeY),
                            )
                            // y grows downward: positive control offset makes a smile, negative a frown.
                            val smileLift = when (index) {
                                0 -> -0.14f
                                1 -> -0.02f
                                2 -> 0.10f
                                else -> 0.20f
                            }
                            val mouth = androidx.compose.ui.graphics.Path().apply {
                                moveTo(size.width * 0.34f, size.height * 0.62f)
                                quadraticTo(
                                    size.width * 0.5f,
                                    size.height * (0.62f + smileLift),
                                    size.width * 0.66f,
                                    size.height * 0.62f,
                                )
                            }
                            drawPath(mouth, color = faceColor, style = Stroke(width = 2.dp.toPx()))
                        }
                    }
                    Text(
                        text = stringResource(label),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) colors.accent else colors.secondaryText,
                    )
                }
            }
        }
    }
}
