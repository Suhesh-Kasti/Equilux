package com.equilux.core.domain.account

import kotlinx.coroutines.flow.Flow

interface OnboardingRepository {
    val welcomeDismissed: Flow<Boolean>

    val onboardingDone: Flow<Boolean>

    suspend fun setWelcomeDismissed(dismissed: Boolean)

    suspend fun setOnboardingDone(done: Boolean)
}
