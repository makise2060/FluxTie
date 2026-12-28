package com.huanchengfly.tieba.post.ui.page.login

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginCookieImportTest {
    @Test
    fun pastedCookieHeaderKeepsValueSeparatorsAndDropsUnrelatedFields() {
        val cookie = requireNotNull(parseLoginCookie("Cookie: STOKEN=fake-token==; Other=ignored; bduss=fake-bduss=="))
        assertEquals("fake-token==", cookie.sToken)
        assertEquals("BDUSS=fake-bduss==; STOKEN=fake-token==", cookie.header())
        assertTrue("fake-bduss" !in cookie.toString())
    }

    @Test
    fun rejectsMissingInvalidAndConflictingFields() {
        assertNull(parseLoginCookie("BDUSS=example"))
        assertNull(parseLoginCookie("BDUSS=other; BDUSS=fake; STOKEN=value"))
        assertNull(parseLoginCookie("BDUSS=space inside; STOKEN=value"))
        assertNull(parseLoginCookie("BDUSS=example; STOKEN="))
    }
}
