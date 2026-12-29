package com.huanchengfly.tieba.post.ui.page.settings.sync

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WebDavScopeTest {
    @Test fun localSettingsAreIndependentOfTheCurrentBaiduAccount() {
        assertTrue(WebDavScope.canAccessSettings(WebDavScope.LOCAL, null))
        assertTrue(WebDavScope.canAccessSettings(WebDavScope.LOCAL, "101"))
        assertTrue(WebDavScope.canAccessSettings(WebDavScope.LOCAL, "102"))
    }

    @Test fun accountDataStillRequiresTheMatchingAccount() {
        assertTrue(WebDavScope.canAccessSettings("101", "101"))
        assertFalse(WebDavScope.canAccessSettings("101", null))
        assertFalse(WebDavScope.canAccessSettings("101", "102"))
        assertFalse(WebDavScope.canAccessSettings("../local", null))
        assertFalse(WebDavScope.isValid(""))
        assertFalse(WebDavScope.isValid("101/other"))
    }

    @Test fun localBackupsHaveAStableNameAndCannotNameAccountCollections() {
        assertEquals("fluxtie-local-settings-v1.json", webDavFileName(WebDavScope.LOCAL, WebDavCollection.SETTINGS))
        assertNotEquals(webDavFileName("101", WebDavCollection.SETTINGS), webDavFileName(WebDavScope.LOCAL, WebDavCollection.SETTINGS))
        assertTrue(runCatching { webDavFileName(WebDavScope.LOCAL, WebDavCollection.FAVORITES) }.isFailure)
        assertTrue(runCatching { webDavFileName(WebDavScope.LOCAL, WebDavCollection.STICKERS) }.isFailure)
    }

    @Test fun restoringLocalPreferencesWorksWithoutLoginAndKeepsOtherPreferences() {
        val key = booleanPreferencesKey("hideReply")
        val other = booleanPreferencesKey("unrelated_setting")
        val snapshot = WebDavSettingsSnapshot(mapOf("hideReply" to JsonPrimitive(true)), emptyList(), emptyList())
        val target = mutablePreferencesOf(key to false, other to true)
        applyWebDavSettings(target, snapshot, null, WebDavScope.LOCAL)
        assertEquals(true, target[key])
        assertEquals(true, target[other])
        applyWebDavSettings(target, snapshot, "102", WebDavScope.LOCAL)
        assertTrue(runCatching { applyWebDavSettings(target, snapshot, null, "101") }.isFailure)
    }
}
