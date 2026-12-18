package com.equilux.app.feature.companion

import com.equilux.core.domain.nutrition.Sex
import com.equilux.core.domain.preferences.CompanionStyle

data class CompanionIdentity(
    val displayName: String,
    val showBeard: Boolean,
)

fun companionIdentity(
    style: CompanionStyle,
    sex: Sex?,
    configuredName: String,
): CompanionIdentity {
    if (style != CompanionStyle.BAKHRI) {
        return CompanionIdentity(configuredName.ifBlank { "Kamini" }, showBeard = true)
    }
    return if (sex == Sex.FEMALE) {
        CompanionIdentity(displayName = "Bakhra", showBeard = true)
    } else {
        CompanionIdentity(displayName = "Bakhri", showBeard = false)
    }
}
