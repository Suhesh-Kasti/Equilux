package com.equilux.app.feature.settings

import com.equilux.app.R
import com.equilux.core.domain.preferences.ThemePack

internal fun ThemePack.labelRes(): Int =
    when (this) {
        ThemePack.CLOUD -> R.string.pack_cloud
        ThemePack.PEACH -> R.string.pack_peach
        ThemePack.MINT -> R.string.pack_mint
        ThemePack.BUTTER -> R.string.pack_butter
        ThemePack.SKY -> R.string.pack_sky
        ThemePack.ROSE -> R.string.pack_rose
        ThemePack.MIDNIGHT -> R.string.pack_midnight
        ThemePack.MONO -> R.string.pack_mono
        ThemePack.DYNAMIC -> R.string.pack_dynamic
        ThemePack.CUSTOM -> R.string.pack_custom
    }
