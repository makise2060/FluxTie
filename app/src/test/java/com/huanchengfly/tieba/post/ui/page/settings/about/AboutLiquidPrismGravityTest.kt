package com.huanchengfly.tieba.post.ui.page.settings.about

import android.view.Surface
import org.junit.Assert.assertEquals
import org.junit.Test

class AboutLiquidPrismGravityTest {

    @Test
    fun portrait_upright_points_screen_down() {
        // 设备自然方向直立：重力指向 -y_dev (0, -1) -> 屏幕正下方 (0, +1)
        val (sx, sy) = mapDeviceGravityToScreen(0f, -1f, Surface.ROTATION_0)
        assertEquals(0f, sx, 1e-4f)
        assertEquals(1f, sy, 1e-4f)
    }

    @Test
    fun portrait_tilted_right_points_screen_right() {
        // 竖屏向右倾斜：重力指向 +x_dev (+1, 0) -> 屏幕右方 (+1, 0)
        val (sx, sy) = mapDeviceGravityToScreen(1f, 0f, Surface.ROTATION_0)
        assertEquals(1f, sx, 1e-4f)
        assertEquals(0f, sy, 1e-4f)
    }

    @Test
    fun landscape_rot90_upright_points_screen_down() {
        // 设备逆时针旋转 90°（常见左横屏）直立：重力指向 -x_dev (-1, 0) -> 屏幕正下方 (0, +1)
        val (sx, sy) = mapDeviceGravityToScreen(-1f, 0f, Surface.ROTATION_90)
        assertEquals(0f, sx, 1e-4f)
        assertEquals(1f, sy, 1e-4f)
    }

    @Test
    fun landscape_rot90_tilted_right_points_screen_right() {
        // 左横屏右缘下倾：重力指向 -y_dev (0, -1) -> 屏幕右方 (+1, 0)
        val (sx, sy) = mapDeviceGravityToScreen(0f, -1f, Surface.ROTATION_90)
        assertEquals(1f, sx, 1e-4f)
        assertEquals(0f, sy, 1e-4f)
    }

    @Test
    fun upside_down_rot180_upright_points_screen_down() {
        // 倒置 180° 直立：重力指向 +y_dev (0, +1) -> 屏幕正下方 (0, +1)
        val (sx, sy) = mapDeviceGravityToScreen(0f, 1f, Surface.ROTATION_180)
        assertEquals(0f, sx, 1e-4f)
        assertEquals(1f, sy, 1e-4f)
    }

    @Test
    fun landscape_rot270_upright_points_screen_down() {
        // 设备顺时针旋转 90°（右横屏）直立：重力指向 +x_dev (+1, 0) -> 屏幕正下方 (0, +1)
        val (sx, sy) = mapDeviceGravityToScreen(1f, 0f, Surface.ROTATION_270)
        assertEquals(0f, sx, 1e-4f)
        assertEquals(1f, sy, 1e-4f)
    }

    @Test
    fun landscape_rot270_tilted_right_points_screen_right() {
        // 右横屏右缘下倾：重力指向 +y_dev (0, +1) -> 屏幕右方 (+1, 0)
        val (sx, sy) = mapDeviceGravityToScreen(0f, 1f, Surface.ROTATION_270)
        assertEquals(1f, sx, 1e-4f)
        assertEquals(0f, sy, 1e-4f)
    }
}
