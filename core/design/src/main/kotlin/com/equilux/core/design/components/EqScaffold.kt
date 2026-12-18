package com.equilux.core.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import com.equilux.core.design.platform.rememberDeviceCapabilities
import com.equilux.core.design.surface.LocalEffectiveSurfaceStyle
import com.equilux.core.design.surface.LocalEqBackdrop
import com.equilux.core.design.surface.LocalSurfaceDecision
import com.equilux.core.design.surface.LocalSurfaceStyle
import com.equilux.core.design.surface.resolveSurfaceStyle
import com.equilux.core.design.theme.EqSurfaceStyle
import com.equilux.core.design.tokens.LocalEqColors
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

@Composable
fun EqScaffold(
    modifier: Modifier = Modifier,
    bottomBar: @Composable BoxScope.() -> Unit = {},
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val requested = LocalSurfaceStyle.current
    val capabilities = rememberDeviceCapabilities()
    val decision = remember(requested, capabilities) { resolveSurfaceStyle(requested, capabilities) }
    val colors = LocalEqColors.current
    val background = colors.background
    val onDraw: ContentDrawScope.() -> Unit = remember(background) {
        {
            drawRect(background)
            drawContent()
        }
    }
    val backdrop = rememberLayerBackdrop(onDraw = onDraw)
    val glass = decision.style != EqSurfaceStyle.MATERIAL

    CompositionLocalProvider(
        LocalEffectiveSurfaceStyle provides decision.style,
        LocalSurfaceDecision provides decision,
        LocalEqBackdrop provides if (glass) backdrop else null,
    ) {
        Box(modifier = modifier.fillMaxSize().background(background)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (glass) Modifier.layerBackdrop(backdrop) else Modifier),
            ) {
                AmbientBackground(modifier = Modifier.matchParentSize())
            }
            Box(modifier = Modifier.fillMaxSize()) {
                content()
            }
            bottomBar()
            overlay()
        }
    }
}
