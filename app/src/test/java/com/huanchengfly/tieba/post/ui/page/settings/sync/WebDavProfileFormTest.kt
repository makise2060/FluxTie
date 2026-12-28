package com.huanchengfly.tieba.post.ui.page.settings.sync

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebDavProfileFormTest {
    private val saved = WebDavProfile("https://dav.example.test/dav/", "tester", "test-password")

    @Test
    fun blankPasswordOnlyReusesCredentialsForTheSameAccountAndDirectory() {
        val matching = webDavProfileFromForm("  "+saved.address, "tester ", "", true, false, false, saved)
        assertNotNull(matching)
        assertTrue(saved.sameConfigurationAs(matching))
        assertNull(webDavProfileFromForm("https://dav.example.test/other/", "tester", "", true, false, false, saved))
        assertNull(webDavProfileFromForm(saved.address, "other", "", true, false, false, saved))
        assertNull(webDavProfileFromForm("http://dav.example.test/dav/", "tester", "test-password", true, false, false, saved))
    }

    @Test
    fun rebuildOfUnchangedDraftDoesNotCancelRestoreButChangedDraftDoes() {
        val draft = webDavProfileFromForm(saved.address, saved.userName, "", true, false, false, saved)
        assertTrue(saved.sameConfigurationAs(draft))
        assertFalse(saved.sameConfigurationAs(webDavProfileFromForm(saved.address, "tester", "another", true, false, false, saved)))
        assertFalse(saved.sameConfigurationAs(webDavProfileFromForm(saved.address, "tester", "", false, false, false, saved)))
        assertFalse(saved.sameConfigurationAs(null))
    }
}
