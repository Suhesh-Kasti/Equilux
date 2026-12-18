package com.equilux.core.design.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.tokens.EqRadii
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors

data class EqIconLook(
    val id: String,
    val label: String,
    val backgroundStart: Color,
    val backgroundEnd: Color,
    val markLight: Color,
    val markDark: Color,
)

object EqIconLooks {
    val all: List<EqIconLook> = listOf(
        EqIconLook("DAYBREAK", "Daybreak", Color(0xFFFFE9D6), Color(0xFFFFC59E), Color(0xFFFFF8F0), Color(0xFF1B1B2F)),
        EqIconLook("TWILIGHT", "Twilight", Color(0xFFDCD6FF), Color(0xFFB3AAFF), Color(0xFFF4F1FF), Color(0xFF23214A)),
        EqIconLook("MINT_DEW", "Mint Dew", Color(0xFFD6F5EA), Color(0xFF9FE3C9), Color(0xFFF4FFFB), Color(0xFF143A31)),
        EqIconLook(
            "ROSE_QUARTZ",
            "Rose Quartz",
            Color(0xFFFFE0EC),
            Color(0xFFFFB9D2),
            Color(0xFFFFF5F9),
            Color(0xFF4A1F33),
        ),
        EqIconLook("BUTTER", "Butter", Color(0xFFFFF2C7), Color(0xFFFFD873), Color(0xFFFFFDF2), Color(0xFF4A3610)),
        EqIconLook("SKY", "Sky", Color(0xFFDDF0FF), Color(0xFFAED8FF), Color(0xFFF5FBFF), Color(0xFF12324F)),
        EqIconLook("MIDNIGHT", "Midnight", Color(0xFF2C2A60), Color(0xFF12122C), Color(0xFFF4F4FA), Color(0xFF7C86FF)),
        EqIconLook("MONO", "Mono", Color(0xFFE7E9EE), Color(0xFFC3C8D1), Color(0xFFF9FAFB), Color(0xFF1F2937)),
    )

    fun byId(id: String): EqIconLook = all.firstOrNull { it.id == id } ?: all.first()
}

@Composable
fun EqIconLookPreview(
    look: EqIconLook,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    size: Dp = 58.dp,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(20.dp)
    val rotation = if (selected) 0f else -6f
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                rotationZ = rotation
                scaleX = if (selected) 1.04f else 1f
                scaleY = if (selected) 1.04f else 1f
            }.shadow(
                elevation = 8.dp,
                shape = shape,
                clip = false,
                ambientColor = look.markDark.copy(alpha = 0.18f),
                spotColor = look.markDark.copy(alpha = 0.22f),
            ).clip(shape)
            .background(Brush.linearGradient(listOf(look.backgroundStart, look.backgroundEnd)))
            .then(if (selected) Modifier.border(2.5.dp, colors.accent, shape) else Modifier),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLookMark(look)
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = EqIcons.Check,
                    contentDescription = null,
                    tint = colors.onAccent,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

@Composable
fun IconLookPicker(
    selectedId: String,
    onSelect: (EqIconLook) -> Unit,
    modifier: Modifier = Modifier,
    looks: List<EqIconLook> = EqIconLooks.all,
    columns: Int = 4,
) {
    val colors = LocalEqColors.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
    ) {
        looks.chunked(columns.coerceAtLeast(1)).forEach { rowLooks ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
            ) {
                rowLooks.forEach { look ->
                    val selected = look.id == selectedId
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(EqRadii.l))
                            .clickable(role = Role.Button) { onSelect(look) }
                            .padding(vertical = EqSpacing.xxs),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
                    ) {
                        EqIconLookPreview(look = look, selected = selected)
                        Text(
                            text = look.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) colors.ink else colors.secondaryText,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }
                repeat((columns - rowLooks.size).coerceAtLeast(0)) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private fun DrawScope.drawLookMark(look: EqIconLook) {
    val r = size.minDimension * 0.30f
    val c = center
    val alphas = listOf(0.95f, 0.76f, 0.58f)
    repeat(3) { index ->
        rotate(degrees = index * 120f, pivot = c) {
            val petal = Path().apply {
                moveTo(c.x, c.y - r)
                cubicTo(c.x + r * 0.58f, c.y - r * 0.56f, c.x + r * 0.50f, c.y - r * 0.10f, c.x, c.y)
                cubicTo(c.x - r * 0.50f, c.y - r * 0.10f, c.x - r * 0.58f, c.y - r * 0.56f, c.x, c.y - r)
                close()
            }
            drawPath(path = petal, color = look.markDark, alpha = alphas[index])
        }
    }
    drawCircle(color = look.markLight, radius = r * 0.28f, center = c)
    drawCircle(color = look.markDark, radius = r * 0.11f, center = c)
}
