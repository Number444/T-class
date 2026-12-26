package com.xingheyuzhuan.shiguangschedule.widget.tiny

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.widget.RemoteViewsCompat
import com.xingheyuzhuan.shiguangschedule.R
import com.xingheyuzhuan.shiguangschedule.widget.WidgetSnapshot
import com.xingheyuzhuan.shiguangschedule.widget.common.SoftGlassWidgetStyleHelper
import java.time.LocalDate
import java.time.LocalTime

/**
 * 迷你原生小组件渲染器
 */
object TinyNativeRenderer {

    /**
     * 渲染并返回小组件的 RemoteViews 视图
     */
    fun render(
        context: Context,
        snapshot: WidgetSnapshot,
        appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    ): RemoteViews {
        val mainRv = RemoteViews(context.packageName, R.layout.widget_tiny_native)

        // 1. 绑定根布局点击事件（点击跳转主界面）
        val pendingIntent = SoftGlassWidgetStyleHelper.createLaunchAppPendingIntent(context)
        mainRv.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
        mainRv.setOnClickPendingIntent(R.id.widget_root_dark, pendingIntent)

        // 2. 应用小组件主题样式与字体缩放
        applyWidgetStyle(mainRv, snapshot)

        // 3. 解析快照数据并按开始时间排序过滤今日剩余课程
        val currentWeek = if (snapshot.current_week <= 0) null else snapshot.current_week
        val today = LocalDate.now()
        val todayStr = today.toString()
        val tomorrowStr = today.plusDays(1).toString()
        val now = LocalTime.now()

        val todayActiveCourses = snapshot.courses.filter {
            (it.date == todayStr || it.date.isBlank()) && !it.is_skipped
        }
        val remainingCourses = todayActiveCourses
            .filter { SoftGlassWidgetStyleHelper.isCourseNotEnded(it.end_time, now) }
            .sortedBy { SoftGlassWidgetStyleHelper.parseTimeMinutesOrMax(it.start_time) }

        // 4. 根据当前周数与剩余课程分发视图状态
        if (currentWeek != null && remainingCourses.isNotEmpty()) {
            mainRv.setViewVisibility(R.id.stack_view, View.VISIBLE)
            mainRv.setViewVisibility(R.id.container_status, View.GONE)
            mainRv.setViewVisibility(R.id.stack_view_dark, View.VISIBLE)
            mainRv.setViewVisibility(R.id.container_status_dark, View.GONE)

            val totalRemainingCount = remainingCourses.size
            val displayCourses = remainingCourses.take(20)
            val builder = RemoteViewsCompat.RemoteCollectionItems.Builder()
            val seenIds = HashSet<Long>(displayCourses.size)

            displayCourses.forEachIndexed { index, course ->
                val remainingCount = totalRemainingCount - index
                val cardRv = TinyCourseCardRenderer.buildCourseCard(context, snapshot, course, remainingCount)
                cardRv.setOnClickFillInIntent(R.id.inner_content_card, Intent())
                cardRv.setOnClickFillInIntent(R.id.inner_content_card_dark, Intent())
                builder.addItem(SoftGlassWidgetStyleHelper.buildUniqueCourseItemId(course, seenIds), cardRv)
            }

            builder.setHasStableIds(true)
            val collectionItems = builder.build()

            RemoteViewsCompat.setRemoteAdapter(context, mainRv, appWidgetId, R.id.stack_view, collectionItems)
            RemoteViewsCompat.setRemoteAdapter(context, mainRv, appWidgetId, R.id.stack_view_dark, collectionItems)

            mainRv.setEmptyView(R.id.stack_view, R.id.container_status)
            mainRv.setEmptyView(R.id.stack_view_dark, R.id.container_status_dark)

            val pendingIntentTemplate = SoftGlassWidgetStyleHelper.createItemClickTemplatePendingIntent(context, appWidgetId)
            mainRv.setPendingIntentTemplate(R.id.stack_view, pendingIntentTemplate)
            mainRv.setPendingIntentTemplate(R.id.stack_view_dark, pendingIntentTemplate)

        } else {
            mainRv.setViewVisibility(R.id.stack_view, View.GONE)
            mainRv.setViewVisibility(R.id.container_status, View.VISIBLE)
            mainRv.setViewVisibility(R.id.stack_view_dark, View.GONE)
            mainRv.setViewVisibility(R.id.container_status_dark, View.VISIBLE)

            val daysUntilStart = snapshot.days_until_term_start
            val hasTomorrowCourses = snapshot.courses.any { it.date == tomorrowStr && !it.is_skipped }
            val title: String
            val message: String?

            if (currentWeek == null && daysUntilStart > 0) {
                title = context.getString(R.string.title_vacation)
                message = context.getString(R.string.widget_days_until_term_start, daysUntilStart)
            } else if (currentWeek == null) {
                title = context.getString(R.string.title_vacation)
                message = context.getString(R.string.widget_vacation_expecting)
            } else if (todayActiveCourses.isEmpty()) {
                title = context.getString(R.string.text_no_courses_today)
                message = if (!hasTomorrowCourses) context.getString(R.string.widget_no_courses_tomorrow) else null
            } else {
                title = context.getString(R.string.widget_today_courses_finished)
                message = if (!hasTomorrowCourses) context.getString(R.string.widget_no_courses_tomorrow) else null
            }

            mainRv.setTextViewText(R.id.tv_status_title, title)
            mainRv.setTextViewText(R.id.tv_status_title_dark, title)

            if (!message.isNullOrBlank()) {
                mainRv.setTextViewText(R.id.tv_status_msg, message)
                mainRv.setViewVisibility(R.id.tv_status_msg, View.VISIBLE)
                mainRv.setTextViewText(R.id.tv_status_msg_dark, message)
                mainRv.setViewVisibility(R.id.tv_status_msg_dark, View.VISIBLE)
            } else {
                mainRv.setViewVisibility(R.id.tv_status_msg, View.GONE)
                mainRv.setViewVisibility(R.id.tv_status_msg_dark, View.GONE)
            }
        }

        return mainRv
    }

    /**
     * 解析主题配置并应用于亮色/暗色状态视图
     */
    private fun applyWidgetStyle(rv: RemoteViews, snapshot: WidgetSnapshot) {
        val widgetStyle = snapshot.style?.widget_style
        val alphaPercent: Float = widgetStyle?.background_alpha ?: 1.0f
        val fontScale: Float = widgetStyle?.font_scale ?: 1.0f
        val seedColorLong = widgetStyle?.seed_color
        val (isDarkForLightId, isDarkForDarkId) = SoftGlassWidgetStyleHelper.resolveDualTreeDarkFlags(
            widgetStyle?.theme_mode
        )

        applyStatusGroupStyle(
            rv = rv,
            isDarkMode = isDarkForLightId,
            seedColorLong = seedColorLong,
            alphaPercent = alphaPercent,
            fontScale = fontScale,
            statusBgImgId = R.id.status_bg_image,
            statusOverlayId = R.id.status_glass_overlay,
            titleId = R.id.tv_status_title,
            msgId = R.id.tv_status_msg
        )

        applyStatusGroupStyle(
            rv = rv,
            isDarkMode = isDarkForDarkId,
            seedColorLong = seedColorLong,
            alphaPercent = alphaPercent,
            fontScale = fontScale,
            statusBgImgId = R.id.status_bg_image_dark,
            statusOverlayId = R.id.status_glass_overlay_dark,
            titleId = R.id.tv_status_title_dark,
            msgId = R.id.tv_status_msg_dark
        )
    }

    /**
     * 设置状态视图组的背景色、文字颜色与字体缩放
     */
    private fun applyStatusGroupStyle(
        rv: RemoteViews,
        isDarkMode: Boolean,
        seedColorLong: Long?,
        alphaPercent: Float,
        fontScale: Float,
        statusBgImgId: Int,
        statusOverlayId: Int,
        titleId: Int,
        msgId: Int
    ) {
        val palette = SoftGlassWidgetStyleHelper.resolvePalette(isDarkMode, seedColorLong)

        SoftGlassWidgetStyleHelper.applySoftGlassBackground(
            rv = rv,
            bgViewId = statusBgImgId,
            overlayViewId = statusOverlayId,
            baseColor = palette.baseBgColor,
            isDarkMode = isDarkMode,
            alphaPercent = alphaPercent
        )
        rv.setTextColor(titleId, palette.primaryTextColor)
        rv.setTextColor(msgId, palette.secondaryTextColor)

        val scale = (if (fontScale > 0f) fontScale else 1.0f).coerceIn(0.85f, 1.25f)

        rv.setTextViewTextSize(titleId, TypedValue.COMPLEX_UNIT_DIP, 15f * scale)
        rv.setTextViewTextSize(msgId, TypedValue.COMPLEX_UNIT_DIP, 11f * scale)
    }
}