package com.huanchengfly.tieba.post.ui.common.theme.compose

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class SurfaceContainersTest {
    @Test fun legacyPalettesReceiveReadableSurfaceContainers() {
        val original = ExtendedColors("legacy", false, primary = Color.Blue, accent = Color.Red)
        val colors = original.withSurfaceContainers()
        assertEquals(Color.Blue.copy(alpha = 0.12f), colors.primaryContainer)
        assertEquals(Color.Blue, colors.onPrimaryContainer)
        assertEquals(Color.Red.copy(alpha = 0.12f), colors.secondaryContainer)
        assertEquals(Color.Red, colors.onSecondaryContainer)
    }

    @Test fun materialKolorContainersAreNotReplaced() {
        val original = ExtendedColors("seed", true, primaryContainer = Color.Yellow, onPrimaryContainer = Color.Black, secondaryContainer = Color.Cyan, onSecondaryContainer = Color.Blue)
        assertEquals(original, original.withSurfaceContainers())
    }
}
