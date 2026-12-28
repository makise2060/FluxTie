package com.huanchengfly.tieba.post.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoSavePolicyTest {
    @Test
    fun acceptsOnlyDirectHttpVideoUrls() {
        assertEquals(
            VideoSaveUrlCheck.OK,
            VideoSavePolicy.checkUrl("https://tiebac.baidu.com/a/b/clip.mp4?sign=abc"),
        )
        assertEquals(
            VideoSaveUrlCheck.OK,
            VideoSavePolicy.checkUrl("http://example.test/video.MP4#t=1"),
        )
        assertEquals(VideoSaveUrlCheck.INVALID, VideoSavePolicy.checkUrl(null))
        assertEquals(VideoSaveUrlCheck.INVALID, VideoSavePolicy.checkUrl(""))
        assertEquals(VideoSaveUrlCheck.INVALID, VideoSavePolicy.checkUrl("ftp://example.test/a.mp4"))
        assertEquals(VideoSaveUrlCheck.INVALID, VideoSavePolicy.checkUrl("file:///sdcard/a.mp4"))
        assertEquals(VideoSaveUrlCheck.INVALID, VideoSavePolicy.checkUrl("/relative/a.mp4"))
        assertEquals(VideoSaveUrlCheck.INVALID, VideoSavePolicy.checkUrl("https://"))
        assertEquals(VideoSaveUrlCheck.INVALID, VideoSavePolicy.checkUrl("not a url"))
        assertEquals(VideoSaveUrlCheck.INVALID, VideoSavePolicy.checkUrl("javascript:alert(1)"))
    }

    @Test
    fun rejectsStreamingManifestUrls() {
        assertEquals(
            VideoSaveUrlCheck.STREAMING,
            VideoSavePolicy.checkUrl("https://example.test/live/index.m3u8?token=1"),
        )
        assertEquals(
            VideoSaveUrlCheck.STREAMING,
            VideoSavePolicy.checkUrl("https://example.test/dash/manifest.MPD"),
        )
        assertTrue(
            VideoSavePolicy.isStreamContentType("application/vnd.apple.mpegURL"),
        )
        assertTrue(
            VideoSavePolicy.isStreamContentType("application/dash+xml; charset=utf-8"),
        )
    }

    @Test
    fun validatesResponseContentTypeInsteadOfTrustingUrlExtension() {
        assertEquals(
            VideoSaveContentCheck.Ok("mp4", "video/mp4"),
            VideoSavePolicy.checkResponse("https://example.test/clip.mp4", "video/mp4"),
        )
        assertEquals(
            VideoSaveContentCheck.Ok("mp4", "video/mp4"),
            VideoSavePolicy.checkResponse("https://example.test/clip.mp4", "video/mp4; codecs=\"avc1\""),
        )
        assertEquals(
            VideoSaveContentCheck.Ok("webm", "video/webm"),
            VideoSavePolicy.checkResponse("https://example.test/clip.mp4", "Video/WebM; charset=utf-8"),
        )
        assertEquals(
            VideoSaveContentCheck.Ok("mov", "video/quicktime"),
            VideoSavePolicy.checkResponse("https://example.test/clip", "video/quicktime"),
        )
        assertEquals(
            VideoSaveContentCheck.Ok("mp4", "video/mp4"),
            VideoSavePolicy.checkResponse("https://example.test/clip.mp4", "application/octet-stream"),
        )
        assertEquals(
            VideoSaveContentCheck.NotVideo,
            VideoSavePolicy.checkResponse("https://example.test/get?file=1", "application/octet-stream"),
        )
        assertEquals(
            VideoSaveContentCheck.NotVideo,
            VideoSavePolicy.checkResponse("https://example.test/clip.mp4", "text/html; charset=utf-8"),
        )
        assertEquals(
            VideoSaveContentCheck.NotVideo,
            VideoSavePolicy.checkResponse("https://example.test/clip.mp4", "application/json"),
        )
        assertEquals(
            VideoSaveContentCheck.NotVideo,
            VideoSavePolicy.checkResponse("https://example.test/clip.mp4", "text/plain"),
        )
        assertEquals(
            VideoSaveContentCheck.Streaming,
            VideoSavePolicy.checkResponse("https://example.test/clip.mp4", "application/vnd.apple.mpegurl"),
        )
        assertEquals(
            VideoSaveContentCheck.Streaming,
            VideoSavePolicy.checkResponse("https://example.test/live.m3u8", "video/mp4"),
        )
        assertEquals(
            VideoSaveContentCheck.Ok("mp4", "video/mp4"),
            VideoSavePolicy.checkResponse("https://example.test/clip.mp4", null),
        )
        assertEquals(
            VideoSaveContentCheck.NotVideo,
            VideoSavePolicy.checkResponse("https://example.test/clip", null),
        )
    }

    @Test
    fun derivesSafeFileNameFromPathWithoutQueryOrTraversal() {
        assertEquals(
            "clip.mp4",
            VideoSavePolicy.buildFileName(
                url = "https://tiebac.baidu.com/path/clip.mp4?sign=secret-token",
                extension = "mp4",
                timestamp = 0L,
            ),
        )
        assertEquals(
            "clip.webm",
            VideoSavePolicy.buildFileName(
                url = "https://example.test/clip.mp4",
                extension = "webm",
                timestamp = 0L,
            ),
        )
        assertEquals(
            "视频.mp4",
            VideoSavePolicy.buildFileName(
                url = "https://example.test/%E8%A7%86%E9%A2%91.mp4",
                extension = "mp4",
                timestamp = 0L,
            ),
        )
        assertEquals(
            "CLIP.mov",
            VideoSavePolicy.buildFileName(
                url = "https://example.test/CLIP.MOV",
                extension = "mov",
                timestamp = 0L,
            ),
        )

        val traversal = VideoSavePolicy.buildFileName(
            url = "https://example.test/%2E%2E%2F%2E%2E%2Fsecret.mp4",
            extension = "mp4",
            timestamp = 0L,
        )
        assertFalse(traversal.contains('/'))
        assertFalse(traversal.contains('\\'))
        assertFalse(traversal.startsWith("."))
        assertTrue(traversal.endsWith(".mp4"))

        val special = VideoSavePolicy.buildFileName(
            url = "https://example.test/a%3Fb%3Ac%2Ad%22e%3Cf%3Eg%7Ch.mp4",
            extension = "mp4",
            timestamp = 0L,
        )
        assertFalse(special.contains('?') || special.contains(':') || special.contains('*'))
        assertFalse(special.contains('"') || special.contains('<') || special.contains('>'))
        assertFalse(special.contains('|'))
    }

    @Test
    fun fallsBackToTimestampNameForUnsafeOrMissingPath() {
        val regex = Regex("^video_\\d{8}_\\d{6}\\.mp4$")
        assertTrue(VideoSavePolicy.buildFileName("https://example.test/", "mp4", 0L).matches(regex))
        assertTrue(VideoSavePolicy.buildFileName(null, "mp4", 0L).matches(regex))
        assertTrue(VideoSavePolicy.buildFileName("https://example.test/..", "mp4", 0L).matches(regex))
        assertTrue(VideoSavePolicy.buildFileName("https://example.test/%00%2F", "mp4", 0L).matches(regex))

        val longName = "a".repeat(200) + ".mp4"
        val built = VideoSavePolicy.buildFileName("https://example.test/$longName", "mp4", 0L)
        assertTrue(built.length <= 80 + 1 + 4)
        assertTrue(built.endsWith(".mp4"))
    }

    @Test
    fun uniqueFileNameAppendsIndexBeforeExtension() {
        val taken = mutableSetOf("clip.mp4", "clip_1.mp4")
        assertEquals(
            "clip_2.mp4",
            VideoSavePolicy.uniqueFileName("clip.mp4") { it in taken },
        )
        assertEquals(
            "other.mp4",
            VideoSavePolicy.uniqueFileName("other.mp4") { it in taken },
        )
        assertEquals(
            "clip_1",
            VideoSavePolicy.uniqueFileName("clip") { it == "clip" },
        )
    }

    @Test
    fun downloadValidationRejectsEmptyAndTruncatedBody() {
        assertEquals(VideoSaveDownloadCheck.OK, VideoSavePolicy.validateDownload(100L, 100L))
        assertEquals(VideoSaveDownloadCheck.OK, VideoSavePolicy.validateDownload(-1L, 10L))
        assertEquals(VideoSaveDownloadCheck.OK, VideoSavePolicy.validateDownload(100L, 120L))
        assertEquals(VideoSaveDownloadCheck.INCOMPLETE, VideoSavePolicy.validateDownload(100L, 99L))
        assertEquals(VideoSaveDownloadCheck.EMPTY, VideoSavePolicy.validateDownload(100L, 0L))
        assertEquals(VideoSaveDownloadCheck.EMPTY, VideoSavePolicy.validateDownload(0L, 0L))
        assertEquals(VideoSaveDownloadCheck.EMPTY, VideoSavePolicy.validateDownload(-1L, 0L))
    }

    @Test
    fun progressIsNullWhenLengthUnknownAndClampedWhenOverrun() {
        assertNull(VideoSavePolicy.progressPercent(0L, -1L))
        assertNull(VideoSavePolicy.progressPercent(10L, 0L))
        assertEquals(0, VideoSavePolicy.progressPercent(0L, 100L))
        assertEquals(50, VideoSavePolicy.progressPercent(50L, 100L))
        assertEquals(100, VideoSavePolicy.progressPercent(150L, 100L))
        assertEquals(0, VideoSavePolicy.progressPercent(-5L, 100L))
    }

    @Test
    fun formatsByteCountsForDialog() {
        assertEquals("0 B", VideoSavePolicy.formatByteCount(0L))
        assertEquals("1023 B", VideoSavePolicy.formatByteCount(1023L))
        assertEquals("1.0 KB", VideoSavePolicy.formatByteCount(1024L))
        assertEquals("1.5 KB", VideoSavePolicy.formatByteCount(1536L))
        assertEquals("1.0 MB", VideoSavePolicy.formatByteCount(1024L * 1024L))
        assertEquals("1.0 GB", VideoSavePolicy.formatByteCount(1024L * 1024L * 1024L))
    }

    @Test
    fun sanitizeHeadersDropsCredentialHeaders() {
        val sanitized = VideoSavePolicy.sanitizeHeaders(
            mapOf(
                "Cookie" to "BDUSS=secret",
                "authorization" to "Bearer token",
                "Proxy-Authorization" to "Basic x",
                "Set-Cookie" to "a=b",
                "User-Agent" to "FluxTie",
            )
        )
        assertEquals(mapOf("User-Agent" to "FluxTie"), sanitized)
        assertEquals(emptyMap<String, String>(), VideoSavePolicy.sanitizeHeaders(emptyMap()))
    }

    @Test
    fun permanentFailuresAreNotRetryable() {
        assertFalse(VideoSavePolicy.isRetryable(VideoSaveFailure.UNSUPPORTED_URL))
        assertFalse(VideoSavePolicy.isRetryable(VideoSaveFailure.UNSUPPORTED_STREAM))
        assertFalse(VideoSavePolicy.isRetryable(VideoSaveFailure.UNSUPPORTED_CONTENT))
        assertTrue(VideoSavePolicy.isRetryable(VideoSaveFailure.NETWORK))
        assertTrue(VideoSavePolicy.isRetryable(VideoSaveFailure.HTTP))
        assertTrue(VideoSavePolicy.isRetryable(VideoSaveFailure.EMPTY))
        assertTrue(VideoSavePolicy.isRetryable(VideoSaveFailure.INCOMPLETE))
        assertTrue(VideoSavePolicy.isRetryable(VideoSaveFailure.STORAGE))
        assertTrue(VideoSavePolicy.isRetryable(VideoSaveFailure.PERMISSION_DENIED))
        assertTrue(VideoSavePolicy.isRetryable(VideoSaveFailure.UNKNOWN))
    }

    @Test
    fun sanitizeFileStemRejectsDangerousNames() {
        assertNull(VideoSavePolicy.sanitizeFileStem(null))
        assertNull(VideoSavePolicy.sanitizeFileStem("  "))
        assertNull(VideoSavePolicy.sanitizeFileStem(".."))
        assertNull(VideoSavePolicy.sanitizeFileStem("___"))
        assertEquals("a_b", VideoSavePolicy.sanitizeFileStem("a/b"))
        assertEquals("_secret", VideoSavePolicy.sanitizeFileStem("../secret"))
    }
}
