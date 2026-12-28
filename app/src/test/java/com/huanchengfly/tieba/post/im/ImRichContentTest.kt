package com.huanchengfly.tieba.post.im

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImRichContentTest {
    @Test
    fun prefersTrustedPictureAndKeepsCaptionOutOfRawJson() {
        val message = requireNotNull(ImRichMessages.decode(102, """{"big_src":"https://bdimg.com.example.test/image","src":"https://imgsa.baidu.com/image","text":"配图说明"}"""))
        assertEquals(ImRichKind.Image, message.kind)
        assertEquals("https://imgsa.baidu.com/image", message.items.single().image)
        assertEquals("配图说明", message.searchable)
    }

    @Test
    fun cardsKeepTextButRejectUnsafeLinksAndMedia() {
        val cards = requireNotNull(ImRichMessages.decode(7, """[{"title":"通知","url":"javascript:alert(0)","src":"file:///data/private"},{"text":{"text":"正文"},"jump_url":"https://tieba.baidu.com/p/17"}]"""))
        assertEquals(2, cards.items.size)
        assertEquals("通知\n正文", cards.searchable)
        assertNull(cards.items.first().link)
        assertNull(cards.items.first().image)
        assertEquals("https://tieba.baidu.com/p/17", cards.items.last().link)
    }

    @Test
    fun acceptsTrustedVoiceAndDoesNotTreatReceiptsAsMedia() {
        val voice = requireNotNull(ImRichMessages.decode(3, """{"voice_url":"https://tiebapic.baidu.com/v.mp3","during_time":"7"}"""))
        assertEquals(7, voice.duration)
        assertEquals("https://tiebapic.baidu.com/v.mp3", voice.audio)
        assertNull(ImRichMessages.decode(22, ""))
        assertTrue(ImRichMessages.decode(2, "字".repeat(ImRichMessages.MAX_PAYLOAD_CHARS + 1))?.items.orEmpty().isEmpty())
    }
}
