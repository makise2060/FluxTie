package com.huanchengfly.tieba.post.ui.common

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.Base64

class AnimatedPostImageTest {
    @Test
    fun gifAnimationRequiresTwoImageFramesAndSkipsPaletteAndCompressedData() {
        val single = Base64.getDecoder().decode("R0lGODdhAgACAIEAAP8AAAAAAAAAAAAAACwAAAAAAgACAAAIBgABCAQQEAA7")
        val animated = Base64.getDecoder().decode("R0lGODlhAgACAIEAAP8AAAAAAAAAAAAAACH/C05FVFNDQVBFMi4wAwEAAAAh+QQACgAAACwAAAAAAgACAAAIBgABCAQQEAAh+QQBCgABACwAAAAAAgACAIEAAP8AAAAAAAAAAAAIBgABCAQQEAA7")
        assertFalse(isAnimatedGif(ByteArrayInputStream(single)))
        assertTrue(isAnimatedGif(ByteArrayInputStream(animated)))
        val paletteMarker = single.copyOf().apply { this[13] = 0x2c }
        assertFalse(isAnimatedGif(ByteArrayInputStream(paletteMarker)))
        assertFalse(isAnimatedGif(ByteArrayInputStream(single.copyOf(20))))
        assertFalse(isAnimatedGif(ByteArrayInputStream("not a gif".toByteArray())))
    }

    @Test
    fun staticPicturesDoNotBecomeAnimatedBecauseTheyHaveDynamicFields() {
        assertFalse(isAnimatedPostImage("0", "jpg", "https://img.example/a.jpg"))
        assertFalse(isAnimatedPostImage("false", "webp", "https://img.example/a.webp"))
        assertFalse(isAnimatedPostImage("https://img.example/a.jpg", ""))
        assertFalse(isAnimatedPostImage("https://img.example/a.webp", "image/webp"))
        assertFalse(isAnimatedPostImage("", "png", "https://img.example/a.png?format=gif"))
    }

    @Test
    fun recognizesExplicitAnimationAndAnimatedImagePaths() {
        assertTrue(isAnimatedPostImage("1", ""))
        assertTrue(isAnimatedPostImage(" true ", ""))
        assertTrue(isAnimatedPostImage("0", " GIF "))
        assertTrue(isAnimatedPostImage("", "image/apng"))
        assertTrue(isAnimatedPostImage("https://img.example/a.GIF?size=large", ""))
        assertTrue(isAnimatedPostImage("", "", "https://img.example/a.apng#image"))
    }
}
