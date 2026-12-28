package com.huanchengfly.tieba.post.ui.page.settings.components

import android.content.pm.verify.domain.DomainVerificationUserState
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLinksSettingTest {
    @Test
    fun disabledTakesPrecedenceOverVerifiedAndSelected() {
        assertEquals(TiebaLinkStatus.Disabled, tiebaLinkStatus(false, DomainVerificationUserState.DOMAIN_STATE_VERIFIED))
        assertEquals(TiebaLinkStatus.Disabled, tiebaLinkStatus(false, DomainVerificationUserState.DOMAIN_STATE_SELECTED))
    }

    @Test
    fun distinguishesDomainStatesAndMissingInformation() {
        assertEquals(TiebaLinkStatus.Verified, tiebaLinkStatus(true, DomainVerificationUserState.DOMAIN_STATE_VERIFIED))
        assertEquals(TiebaLinkStatus.Selected, tiebaLinkStatus(true, DomainVerificationUserState.DOMAIN_STATE_SELECTED))
        assertEquals(TiebaLinkStatus.NotSelected, tiebaLinkStatus(true, DomainVerificationUserState.DOMAIN_STATE_NONE))
        assertEquals(TiebaLinkStatus.Unknown, tiebaLinkStatus(true, null))
    }
}
