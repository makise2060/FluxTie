package com.huanchengfly.tieba.post.ui.page.settings.custom

import org.junit.Assert.assertEquals
import org.junit.Test

class FontScalePolicyTest {
    @Test fun positionsStayWithinTheSupportedRange() {
        assertEquals(0, FontScalePolicy.position(0.1f))
        assertEquals(10, FontScalePolicy.position(2f))
        assertEquals(0.8f, FontScalePolicy.scale(-1), 0.0001f)
        assertEquals(1.3f, FontScalePolicy.scale(11), 0.0001f)
    }
    @Test fun everyStepRoundTripsAndTheDefaultIsOneHundredPercent() {
        for (position in 0..10) assertEquals(position, FontScalePolicy.position(FontScalePolicy.scale(position)))
        assertEquals(1f, FontScalePolicy.scale(FontScalePolicy.DEFAULT_POSITION), 0.0001f)
    }
    @Test fun invalidSavedValuesUseTheDefault() {
        assertEquals(4, FontScalePolicy.position(Float.NaN))
        assertEquals(4, FontScalePolicy.position(Float.POSITIVE_INFINITY))
    }
}
