package com.huanchengfly.tieba.post.utils

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PostingRiskTest {
    @Test
    fun asksOnFirstOpenAndAgainOnlyAfterReplacementInstall() {
        val preferences = mutablePreferencesOf()
        assertTrue(preferences.shouldShowPostingRisk(100L))
        preferences.acknowledgePostingRisk(100L, skipUpdates = false)
        assertFalse(preferences.shouldShowPostingRisk(100L))
        assertTrue(preferences.shouldShowPostingRisk(200L))
        preferences.acknowledgePostingRisk(200L, skipUpdates = false)
        assertFalse(preferences.shouldShowPostingRisk(200L))
    }

    @Test
    fun skippingUpdatesPersistsUntilReenabledInSettings() {
        val preferences = mutablePreferencesOf()
        preferences.acknowledgePostingRisk(100L, skipUpdates = true)
        assertFalse(preferences.shouldShowPostingRisk(200L))
        assertFalse(preferences.shouldShowPostingRisk(300L))
        preferences[booleanPreferencesKey(POSTING_RISK_SHOW_ON_UPDATE)] = true
        assertTrue(preferences.shouldShowPostingRisk(300L))
    }

    @Test
    fun restoredPreferenceDoesNotReplaceFirstAcknowledgement() {
        val preferences = mutablePreferencesOf(booleanPreferencesKey(POSTING_RISK_SHOW_ON_UPDATE) to false)
        assertTrue(preferences.shouldShowPostingRisk(100L))
    }
}
