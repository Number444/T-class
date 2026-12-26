package com.xingheyuzhuan.shiguangschedule.widget.common

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Build
import android.widget.RemoteViews
import androidx.annotation.ColorInt
import androidx.annotation.FloatRange
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.xingheyuzhuan.shiguangschedule.MainActivity
import com.xingheyuzhuan.shiguangschedule.R
import com.xingheyuzhuan.shiguangschedule.data.model.schedule_style.WidgetThemeModeProto
import com.xingheyuzhuan.shiguangschedule.tool.createMaterialKolorScheme
import com.xingheyuzhuan.shiguangschedule.widget.WidgetCourseProto
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.ConcurrentHashMap

/**
 * HyperOS 4 柔光玻璃小组件统一样式助手（所有 4 个原生小组件共享单一真源）
 */
object SoftGlassWidgetStyleHelper {

    /**
     * 默认满滑块（alpha=1.0）时的柔光玻璃底层不透明度：25%（通透薄玻璃，让壁纸色彩自然透出）
     */
    const val DEFAULT_GLASS_MAX_ALPHA = 0.25f

    private val LIGHT_DEFAULT_PALETTE = SoftGlassPalette(
        baseBgColor = 0xFFF4F7FB.toInt(),
        primaryTextColor = 0xFF121620.toInt(),
        secondaryTextColor = 0xFF3E4756.toInt(),
        hintTextColor = 0xFF5F697A.toInt()
    )

    private val DARK_DEFAULT_PALETTE = SoftGlassPalette(
        baseBgColor = 0xFF141821.toInt(),
        primaryTextColor = 0xFFF7F9FC.toInt(),
        secondaryTextColor = 0xFFD4DAE4.toInt(),
        hintTextColor = 0xFFA5AEBC.toInt()
    )

    // 缓存自定义种子色调色板，避免渲染课程列表时重复生成 MaterialKolor 配色方案
    private val customPaletteCache = ConcurrentHashMap<Pair<Boolean, Long>, SoftGlassPalette>()

    data class SoftGlassPalette(
        @ColorInt val baseBgColor: Int,
        @ColorInt val primaryTextColor: Int,
        @ColorInt val secondaryTextColor: Int,
        @ColorInt val hintTextColor: Int
    )

    fun resolvePalette(isDarkMode: Boolean, seedColorLong: Long?): SoftGlassPalette {
        if (seedColorLong == null) {
            return if (isDarkMode) DARK_DEFAULT_PALETTE else LIGHT_DEFAULT_PALETTE
        }

        val key = isDarkMode to seedColorLong
        customPaletteCache[key]?.let { return it }

        val scheme = createMaterialKolorScheme(darkTheme = isDarkMode, seedColor = Color(seedColorLong))
        val contentColor = scheme.onPrimaryContainer.toArgb()
        val palette = SoftGlassPalette(
            baseBgColor = scheme.primaryContainer.toArgb(),
            primaryTextColor = contentColor,
            secondaryTextColor = ColorUtils.setAlphaComponent(contentColor, 204),
            hintTextColor = ColorUtils.setAlphaComponent(contentColor, 166)
        )
        if (customPaletteCache.size >= 16) {
            customPaletteCache.clear()
        }
        customPaletteCache[key] = palette
        return palette
    }

    /**
     * 计算背景色上具备高可读性的前景色（用于彩色气泡角标等）
     */
    @ColorInt
    fun resolveContrastTextColor(@ColorInt bgColorInt: Int): Int {
        return if (ColorUtils.calculateLuminance(bgColorInt) > 0.45) {
            0xFF121620.toInt()
        } else {
            0xFFF7F9FC.toInt()
        }
    }

    /**
     * 解析亮色 ID 树与暗色 ID 树各自的深色状态标志
     */
    fun resolveDualTreeDarkFlags(themeMode: WidgetThemeModeProto?): Pair<Boolean, Boolean> {
        val isDarkForLightId = themeMode == WidgetThemeModeProto.WIDGET_THEME_DARK
        val isDarkForDarkId = themeMode != WidgetThemeModeProto.WIDGET_THEME_LIGHT
        return isDarkForLightId to isDarkForDarkId
    }

    /**
     * 统一设置 ImageView 着色（兼容 API 31 以下与以上）
     */
    fun setImageTint(rv: RemoteViews, viewId: Int, @ColorInt colorInt: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            rv.setColorStateList(viewId, "setImageTintList", ColorStateList.valueOf(colorInt))
        } else {
            rv.setInt(viewId, "setColorFilter", colorInt)
        }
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
        setImageTint(rv, bgViewId, baseColor)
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

    fun buildStableCourseItemId(course: WidgetCourseProto): Long {
        val raw = if (course.id.isNotBlank()) {
            course.id
        } else {
            "${course.name}_${course.start_time}_${course.end_time}"
        }
        return raw.hashCode().toLong() and 0x7FFFFFFFFL
    }

    /**
     * 为 RemoteCollectionItems 生成不重复的稳定 ID（防止重复 ID 导致系统列表视图错乱）
     */
    fun buildUniqueCourseItemId(course: WidgetCourseProto, seenIds: MutableSet<Long>): Long {
        var id = buildStableCourseItemId(course)
        while (!seenIds.add(id)) {
            id = (id + 1L) and 0x7FFFFFFFFL
        }
        return id
    }

    fun createLaunchAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun createItemClickTemplatePendingIntent(context: Context, appWidgetId: Int): PendingIntent {
        val clickIntentTemplate = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            appWidgetId,
            clickIntentTemplate,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }

    fun resolveDisplayWeek(
        currentWeek: Int,
        displayDate: LocalDate,
        firstDayOfWeekInt: Int,
        isTomorrowMode: Boolean
    ): Int {
        val safeFirstDay = if (firstDayOfWeekInt in 1..7) firstDayOfWeekInt else 1
        val firstDayOfWeek = DayOfWeek.of(safeFirstDay)
        return if (isTomorrowMode && displayDate.dayOfWeek == firstDayOfWeek) {
            currentWeek + 1
        } else {
            currentWeek
        }
    }

    fun isCourseNotEnded(endTime: String, now: LocalTime): Boolean {
        if (endTime.isBlank()) return true
        return try {
            LocalTime.parse(endTime.trim()) > now
        } catch (_: Exception) {
            true
        }
    }

    /**
     * 将 "HH:mm" 或 "H:mm" 解析为当天分钟数用于稳定排序；无法解析时排在末尾。
     */
    fun parseTimeMinutesOrMax(timeStr: String): Int {
        val parts = timeStr.trim().split(":")
        if (parts.size < 2) return Int.MAX_VALUE
        val hour = parts[0].trim().toIntOrNull() ?: return Int.MAX_VALUE
        val minute = parts[1].trim().take(2).toIntOrNull() ?: return Int.MAX_VALUE
        if (hour !in 0..23 || minute !in 0..59) return Int.MAX_VALUE
        return hour * 60 + minute
    }

    fun formatCourseTimeRange(startTime: String, endTime: String, separator: String = "-"): String {
        val start = startTime.trim().take(5)
        val end = endTime.trim().take(5)
        return when {
            start.isNotEmpty() && end.isNotEmpty() -> "$start$separator$end"
            start.isNotEmpty() -> start
            end.isNotEmpty() -> end
            else -> ""
        }
    }
}
