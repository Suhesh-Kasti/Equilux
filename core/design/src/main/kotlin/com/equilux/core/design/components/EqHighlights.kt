package com.equilux.core.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.equilux.core.design.R
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqColorPair
import com.equilux.core.design.tokens.EqRadii
import com.equilux.core.design.tokens.EqSizes
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors

@Composable
fun EstimateBadge(
    modifier: Modifier = Modifier,
    text: String? = null,
) {
    val colors = LocalEqColors.current
    val label = text ?: stringResource(R.string.design_estimate)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(colors.chip)
            .padding(horizontal = EqSpacing.xs, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = EqIcons.Info,
            contentDescription = null,
            tint = colors.secondaryText,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.secondaryText,
        )
    }
}

@Composable
fun SyncChip(
    state: SyncState,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val data = colors.data
    val labelRes = when (state) {
        SyncState.SYNCED -> R.string.design_sync_synced
        SyncState.SYNCING -> R.string.design_sync_syncing
        SyncState.OFFLINE -> R.string.design_sync_offline
        SyncState.NEEDS_SIGN_IN -> R.string.design_sync_needs_sign_in
    }
    val icon = when (state) {
        SyncState.SYNCED -> EqIcons.CloudDone
        SyncState.SYNCING -> EqIcons.Refresh
        SyncState.OFFLINE -> EqIcons.CloudOff
        SyncState.NEEDS_SIGN_IN -> EqIcons.Lock
    }
    val pair = when (state) {
        SyncState.SYNCED -> data.positive
        SyncState.SYNCING -> EqColorPair(colors.accentContainer, colors.accent)
        SyncState.OFFLINE -> data.warning
        SyncState.NEEDS_SIGN_IN -> data.sleep
    }
    val label = stringResource(labelRes)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(pair.fill)
            .padding(horizontal = EqSpacing.s, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xxs),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = pair.deep,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = pair.deep,
        )
    }
}

@Composable
fun InsightCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(EqRadii.l)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .eqPanelSurface(shape = shape)
            .clip(shape)
            .padding(EqSpacing.m),
        verticalArrangement = Arrangement.Top,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(EqRadii.s))
                    .background(colors.accentContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = EqIcons.AutoAwesome,
                    contentDescription = null,
                    tint = colors.onAccentContainer,
                    modifier = Modifier.size(EqSizes.iconMedium),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(EqSpacing.s))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondaryText,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(EqSpacing.s))
            PillChip(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = LocalEqColors.current
    Column(
        modifier = modifier.padding(EqSpacing.section),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colors.accentContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.onAccentContainer,
                modifier = Modifier.size(EqSizes.iconHero),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondaryText,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(EqSpacing.xxs))
            PrimaryPillButton(
                text = actionLabel,
                onClick = onAction,
                modifier = Modifier.width(220.dp),
            )
        }
    }
}

@Composable
fun StickerBadge(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    unlocked: Boolean = true,
    pair: EqColorPair = LocalEqColors.current.data.positive,
) {
    val colors = LocalEqColors.current
    val alpha = if (unlocked) 1f else 0.4f
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .rotate(-6f)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(pair.fill, pair.deep.copy(alpha = 0.28f))))
                .border(2.dp, pair.deep.copy(alpha = alpha), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (unlocked) icon else EqIcons.Lock,
                contentDescription = null,
                tint = pair.deep.copy(alpha = alpha),
                modifier = Modifier.size(28.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (unlocked) colors.ink else colors.secondaryText,
            textAlign = TextAlign.Center,
        )
    }
}
