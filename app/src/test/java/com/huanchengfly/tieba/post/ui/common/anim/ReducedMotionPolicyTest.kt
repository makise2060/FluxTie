package com.huanchengfly.tieba.post.ui.common.anim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReducedMotionPolicyTest {
    @Test
    fun normalMode_keepsMotionWhenPreferenceOffAndSystemAnimationsEnabled() {
        assertFalse(
            ReducedMotionPolicy.shouldReduceMotion(
                userEnabled = false,
                systemAnimationsEnabled = true,
            )
        )
    }

    @Test
    fun preferenceOn_reducesMotion() {
        assertTrue(
            ReducedMotionPolicy.shouldReduceMotion(
                userEnabled = true,
                systemAnimationsEnabled = true,
            )
        )
    }

    @Test
    fun systemAnimationsOff_reducesMotionEvenWhenPreferenceOff() {
        assertTrue(
            ReducedMotionPolicy.shouldReduceMotion(
                userEnabled = false,
                systemAnimationsEnabled = false,
            )
        )
    }

    @Test
    fun preferenceOnAndSystemAnimationsOff_reducesMotion() {
        assertTrue(
            ReducedMotionPolicy.shouldReduceMotion(
                userEnabled = true,
                systemAnimationsEnabled = false,
            )
        )
    }

    @Test
    fun reducedDuration_keepsBaseWhenMotionEnabled() {
        assertEquals(
            220,
            ReducedMotionPolicy.reducedDurationMillis(
                baseMillis = 220,
                reducedMotion = false,
            )
        )
    }

    @Test
    fun reducedDuration_isCompressedWhenReducedMotionOn() {
        assertEquals(
            44,
            ReducedMotionPolicy.reducedDurationMillis(
                baseMillis = 220,
                reducedMotion = true,
            )
        )
        assertEquals(
            1,
            ReducedMotionPolicy.reducedDurationMillis(
                baseMillis = 1,
                reducedMotion = true,
            )
        )
    }
}
