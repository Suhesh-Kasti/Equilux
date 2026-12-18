package com.equilux.app.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.theme.EqThemePack
import com.equilux.core.design.tokens.EqRadii
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.preferences.ThemePack

@Composable
internal fun ThemePackGrid(
    selectedPack: ThemePack,
    dynamicColor: Boolean,
    customSeedArgb: Long,
    onSelect: (ThemePack, Boolean) -> Unit,
) {
    val colors = LocalEqColors.current
    Column(verticalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
        ThemePack.entries.chunked(4).forEach { rowPacks ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
            ) {
                rowPacks.forEach { pack ->
                    val selected = if (dynamicColor) pack == ThemePack.DYNAMIC else pack == selectedPack
                    val swatch = when {
                        pack == ThemePack.CUSTOM -> Color(customSeedArgb)
                        pack == ThemePack.DYNAMIC -> colors.accent
                        else -> Color(EqThemePack.valueOf(pack.name).seedArgb)
                    }
                    ThemePackCell(
                        pack = pack,
                        swatch = swatch,
                        selected = selected,
                        onClick = { onSelect(pack, pack == ThemePack.DYNAMIC) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(4 - rowPacks.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ThemePackCell(
    pack: ThemePack,
    swatch: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(EqRadii.m))
            .semantics { this.selected = selected }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(vertical = EqSpacing.xxs)
            .testTag("settings_pack_${pack.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xxs),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(swatch)
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) colors.ink else colors.hairline,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = EqIcons.Check,
                    contentDescription = stringResource(R.string.common_selected),
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Text(
            text = stringResource(pack.labelRes()),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.ink else colors.secondaryText,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
