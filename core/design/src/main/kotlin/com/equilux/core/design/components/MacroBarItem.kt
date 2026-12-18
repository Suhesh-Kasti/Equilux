package com.equilux.core.design.components

import com.equilux.core.design.tokens.EqColorPair

data class MacroBarItem(
    val label: String,
    val valueText: String,
    val fraction: Float,
    val pair: EqColorPair,
)
