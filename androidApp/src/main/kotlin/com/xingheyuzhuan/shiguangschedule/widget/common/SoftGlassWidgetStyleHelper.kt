package com.xingheyuzhuan.shiguangschedule.widget.common

import android.content.res.ColorStateList
import android.os.Build
import android.widget.RemoteViews
import androidx.annotation.ColorInt
import androidx.annotation.FloatRange
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.xingheyuzhuan.shiguangschedule.R
import com.xingheyuzhuan.shiguangschedule.tool.createMaterialKolorScheme

/**
 * HyperOS 4 柔光玻璃小组件统一样式助手（所有 4 个原生小组件共享单一真源）
 */
object SoftGlassWidgetStyleHelper {

    /**
     * 默认满滑块（alpha=1.0）时的柔光玻璃底层不透明度：25%（通透薄玻璃，让壁纸色彩自然透出）
     */
    const val DEFAULT_GLASS_MAX_ALPHA = 0.25f

    data class SoftGlassPalette(
        @ColorInt val baseBgColor: Int,
        @ColorInt val primaryTextColor: Int,
        @ColorInt val secondaryTextColor: Int,
        @ColorInt val hintTextColor: Int
    )

    fun resolvePalette(isDarkMode: Boolean, seedColorLong: Long?): SoftGlassPalette {
        if (seedColorLong == null) {
            return if (isDarkMode) {
                SoftGlassPalette(
                    baseBgColor = 0xFF141821.toInt(),
                    primaryTextColor = 0xFFF7F9FC.toInt(),
                    secondaryTextColor = 0xFFD4DAE4.toInt(),
                    hintTextColor = 0xFFA5AEBC.toInt()
                )
            } else {
                SoftGlassPalette(
                    baseBgColor = 0xFFF4F7FB.toInt(),
                    primaryTextColor = 0xFF121620.toInt(),
                    secondaryTextColor = 0xFF3E4756.toInt(),
                    hintTextColor = 0xFF5F697A.toInt()
                )
            }
        }

        val scheme = createMaterialKolorScheme(darkTheme = isDarkMode, seedColor = Color(seedColorLong))
        val contentColor = scheme.onPrimaryContainer.toArgb()
        return SoftGlassPalette(
            baseBgColor = scheme.primaryContainer.toArgb(),
            primaryTextColor = contentColor,
            secondaryTextColor = contentColor,
            hintTextColor = contentColor
        )
    }

    /**
     * 应用双层柔光玻璃背景：底层 25% 可着色磨砂底 + 表层 135° 漫反射高光与倒角亮边
     */
    fun applySoftGlassBackground(
        rv: RemoteViews,
        bgViewId: Int,
        overlayViewId: Int,
        @ColorInt baseColor: Int,
        isDarkMode: Boolean,
        @FloatRange(from = 0.0, to = 1.0) alphaPercent: Float
    ) {
        val effectiveBgAlpha = (alphaPercent * DEFAULT_GLASS_MAX_ALPHA).coerceIn(0f, 1f)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            rv.setColorStateList(bgViewId, "setImageTintList", ColorStateList.valueOf(baseColor))
        } else {
            rv.setInt(bgViewId, "setColorFilter", baseColor)
        }
        rv.setInt(bgViewId, "setImageAlpha", (effectiveBgAlpha * 255).toInt().coerceIn(0, 255))

        val overlayRes = if (isDarkMode) {
            R.drawable.widget_soft_glass_overlay_dark
        } else {
            R.drawable.widget_soft_glass_overlay_light
        }
        val overlayAlphaInt = ((alphaPercent / 0.20f).coerceIn(0f, 1f) * 255).toInt()
        rv.setImageViewResource(overlayViewId, overlayRes)
        rv.setInt(overlayViewId, "setImageAlpha", overlayAlphaInt)
    }

    fun applyCoursePillBackground(rv: RemoteViews, viewId: Int, isDarkMode: Boolean) {
        val pillRes = if (isDarkMode) {
            R.drawable.widget_course_pill_bg_dark
        } else {
            R.drawable.widget_course_pill_bg_light
        }
        rv.setInt(viewId, "setBackgroundResource", pillRes)
    }

    fun applyBadgePillBackground(rv: RemoteViews, viewId: Int, isDarkMode: Boolean) {
        val badgeRes = if (isDarkMode) {
            R.drawable.widget_badge_pill_dark
        } else {
            R.drawable.widget_badge_pill_light
        }
        rv.setInt(viewId, "setBackgroundResource", badgeRes)
    }
}
