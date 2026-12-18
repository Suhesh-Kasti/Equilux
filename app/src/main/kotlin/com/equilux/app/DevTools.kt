package com.equilux.app

internal val devToolsEnabled: Boolean
    get() = BuildConfig.DEBUG || BuildConfig.BUILD_TYPE == "dev"
