package com.equilux.core.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.equilux.core.design.tokens.EqColorPair
import com.equilux.core.design.tokens.EqRadii
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors

@Composable
fun PastelTile(
    tile: EqTile,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = LocalEqColors.current
    Column(
        modifier = modifier
            .height(96.dp)
            .clip(RoundedCornerShape(EqRadii.l))
            .background(tile.colors.fill)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(EqSpacing.s),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(EqRadii.s))
                .background(tile.colors.deep.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = tile.icon,
                contentDescription = null,
                tint = tile.colors.deep,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = tile.label,
            style = MaterialTheme.typography.labelLarge,
            color = colors.ink,
            maxLines = 1,
        )
    }
}

@Composable
fun TileTray(
    tiles: List<EqTile>,
    onTileClick: (EqTile) -> Unit,
    modifier: Modifier = Modifier,
) {
    EqCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        ) {
            tiles.forEach { tile ->
                PastelTile(
                    tile = tile,
                    modifier = Modifier.weight(1f),
                    onClick = { onTileClick(tile) },
                )
            }
        }
    }
}
