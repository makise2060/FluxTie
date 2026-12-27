package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.huanchengfly.tieba.post.utils.IconSpec
import com.huanchengfly.tieba.post.utils.LauncherIcons
import kotlin.math.roundToInt

/**
 * FluxTie 品牌图标渲染组件：直接复用原生 Android Adaptive Icon 矢量图层
 * （viewport 150×150，居中 [25..125] 为 100×100 可见区），通过 1.5× 满铺裁切，
 * 保证应用内展示（设置页、关于页）与系统桌面图标 100% 像素级一致。
 */
@Composable
fun FluxTieBrandIconCanvas(
    spec: IconSpec = IconSpec(),
    isDark: Boolean = spec.isDark,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
) {
    val context = LocalContext.current
    val effectiveSpec = remember(isDark) { IconSpec(isDark = isDark) }
    val layerRes = remember(effectiveSpec) { LauncherIcons.getLayerRes(effectiveSpec) }
    val bgDrawable = remember(layerRes.bgDrawableRes) {
        ContextCompat.getDrawable(context, layerRes.bgDrawableRes)?.mutate()
    }
    val fgDrawable = remember(layerRes.fgDrawableRes) {
        ContextCompat.getDrawable(context, layerRes.fgDrawableRes)?.mutate()
    }

    Canvas(
        modifier = modifier.clip(shape)
    ) {
        // 150 / 100 = 1.5f：将 [25..125] 安全区恰好满铺到画布，避免圆角/超椭圆裁切露白边
        val fullW = size.width * 1.5f
        val fullH = size.height * 1.5f
        val left = ((size.width - fullW) * 0.5f).roundToInt()
        val top = ((size.height - fullH) * 0.5f).roundToInt()
        val right = (left + fullW).roundToInt()
        val bottom = (top + fullH).roundToInt()

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            bgDrawable?.let {
                it.setBounds(left, top, right, bottom)
                it.draw(native)
            }
            fgDrawable?.let {
                it.setBounds(left, top, right, bottom)
                it.draw(native)
            }
        }
    }
}
