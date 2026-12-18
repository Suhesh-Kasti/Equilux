package com.equilux.app.feature.account

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal class WelcomeScreenState {
    var authOpen by mutableStateOf(false)
    var authMode by mutableStateOf(AuthMode.SIGN_IN)
    var email by mutableStateOf("")
    var password by mutableStateOf("")
    var confirmPassword by mutableStateOf("")
    var lineIndex by mutableIntStateOf(0)
    var forgotOpen by mutableStateOf(false)
    var serverOpen by mutableStateOf(false)

    fun openAuth(
        mode: AuthMode,
        line: Int? = null,
    ) {
        if (line != null) lineIndex = line
        authMode = mode
        authOpen = true
    }
}
