package com.equilux.app.system

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.equilux.core.domain.preferences.IconLook

object LauncherIconManager {
    fun aliasClass(look: IconLook): String =
        when (look) {
            IconLook.DAYBREAK -> "com.equilux.app.IconAliasDaybreak"
            IconLook.TWILIGHT -> "com.equilux.app.IconAliasTwilight"
            IconLook.MINT_DEW -> "com.equilux.app.IconAliasMintDew"
            IconLook.ROSE_QUARTZ -> "com.equilux.app.IconAliasRoseQuartz"
            IconLook.BUTTER -> "com.equilux.app.IconAliasButter"
            IconLook.SKY -> "com.equilux.app.IconAliasSky"
            IconLook.MIDNIGHT -> "com.equilux.app.IconAliasMidnight"
            IconLook.MONO -> "com.equilux.app.IconAliasMono"
        }

    fun apply(
        context: Context,
        selected: IconLook,
    ) {
        val manager = context.packageManager
        val packageName = context.packageName
        val flags = PackageManager.DONT_KILL_APP
        val target = ComponentName(packageName, aliasClass(selected))
        runCatching {
            manager.setComponentEnabledSetting(
                target,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                flags,
            )
        }
        IconLook.entries.filter { it != selected }.forEach { look ->
            runCatching {
                manager.setComponentEnabledSetting(
                    ComponentName(packageName, aliasClass(look)),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    flags,
                )
            }
        }
    }
}
