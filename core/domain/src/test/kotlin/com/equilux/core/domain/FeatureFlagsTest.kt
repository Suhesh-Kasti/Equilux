package com.equilux.core.domain

import org.junit.Assert.assertFalse
import org.junit.Test

class FeatureFlagsTest {
    @Test
    fun unfinishedFeaturesAreOffByDefault() {
        assertFalse(FeatureFlags.DESIGN_LAB)
        assertFalse(FeatureFlags.COMPANION)
        assertFalse(FeatureFlags.MOOD_CHECK_IN)
        assertFalse(FeatureFlags.LIVE_PILL)
        assertFalse(FeatureFlags.SMART_NOTIFICATIONS)
        assertFalse(FeatureFlags.BARCODE_SCANNER)
        assertFalse(FeatureFlags.AI_INSIGHTS)
    }
}
