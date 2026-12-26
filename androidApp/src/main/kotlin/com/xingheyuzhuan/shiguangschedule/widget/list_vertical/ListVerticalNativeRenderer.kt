package com.xingheyuzhuan.shiguangschedule.widget.list_vertical

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.widget.RemoteViewsCompat
import com.xingheyuzhuan.shiguangschedule.R
import com.xingheyuzhuan.shiguangschedule.widget.WidgetCourseProto
import com.xingheyuzhuan.shiguangschedule.widget.WidgetSnapshot
import com.xingheyuzhuan.shiguangschedule.widget.common.SoftGlassWidgetStyleHelper
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * 竖向列表原生小组件渲染器
 */
object ListVerticalNativeRenderer {

    private val DATE_FORMATTER = DateTimeFormatter.ofPattern("MM.dd")

    /**
     * 渲染并返回小组件的 RemoteViews 视图
     */
    fun render(
        context: Context,
        snapshot: WidgetSnapshot,
        appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_list_vertical_native)

        resetWidgetState(rv)

        // 1. 绑定根布局点击事件（点击跳转主界面）
        val pendingIntent = SoftGlassWidgetStyleHelper.createLaunchAppPendingIntent(context)
        rv.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
        rv.setOnClickPendingIntent(R.id.widget_root_dark, pendingIntent)

        // 2. 应用小组件主题样式与字体缩放
        applyWidgetStyle(rv, snapshot)

        val now = LocalTime.now()
        val today = LocalDate.now()
        val tomorrow = today.plusDays(1)
        val allCourses = snapshot.courses
        val currentWeek = if (snapshot.current_week <= 0) null else snapshot.current_week

        // 3. 处理未开学/假期状态（支持开学倒计时）
        if (currentWeek == null) {
            val daysUntilStart = snapshot.days_until_term_start
            val title = context.getString(R.string.title_vacation)
            val msg = if (daysUntilStart > 0) {
                context.getString(R.string.widget_days_until_term_start, daysUntilStart)
            } else {
                context.getString(R.string.widget_vacation_expecting)
            }

            showStatus(rv, title = title, msg = msg, isFullCover = true)
            return rv
        }

        val todayStr = today.toString()
        val tomorrowStr = tomorrow.toString()

        val todayCourses = allCourses.filter { (it.date == todayStr || it.date.isBlank()) && !it.is_skipped }
        val todayRemaining = todayCourses
            .filter { SoftGlassWidgetStyleHelper.isCourseNotEnded(it.end_time, now) }
            .sortedBy { SoftGlassWidgetStyleHelper.parseTimeMinutesOrMax(it.start_time) }

        val tomorrowCourses = allCourses
            .filter { it.date == tomorrowStr && !it.is_skipped }
            .sortedBy { SoftGlassWidgetStyleHelper.parseTimeMinutesOrMax(it.start_time) }

        val weekDaysArray = context.resources.getStringArray(R.array.week_days_names)
        val dayOfWeekStr = weekDaysArray[today.dayOfWeek.value - 1]
        val hideDate = snapshot.style?.widget_style?.hide_date ?: false

        // 4. 确定展示日期与是否为明日模式
        val displayDate: LocalDate
        val isTomorrowMode: Boolean

        when {
            todayRemaining.isNotEmpty() -> {
                displayDate = today
                isTomorrowMode = false
            }
            tomorrowCourses.isNotEmpty() -> {
                displayDate = tomorrow
                isTomorrowMode = true
            }
            else -> {
                displayDate = today
                isTomorrowMode = false
            }
        }

        // 5. 跨周自动累加计算（使用快照中的周起始日进行精准跨周判定）
        val displayWeek = SoftGlassWidgetStyleHelper.resolveDisplayWeek(
            currentWeek = currentWeek,
            displayDate = displayDate,
            firstDayOfWeekInt = snapshot.first_day_of_week,
            isTomorrowMode = isTomorrowMode
        )

        val weekText = context.getString(R.string.title_current_week, displayWeek.toString())
        val weekPart = if (hideDate) {
            weekText
        } else {
            "${displayDate.format(DATE_FORMATTER)} $weekText"
        }

        // 6. 根据今日剩余课程或明日预告分发渲染
        when {
            todayRemaining.isNotEmpty() -> {
                val headerTitle = "$weekPart $dayOfWeekStr"
                val countSummary = context.getString(R.string.widget_remaining_courses_format_today, todayRemaining.size)

                rv.setTextViewText(R.id.tv_header_title, headerTitle)
                rv.setTextViewText(R.id.tv_header_title_dark, headerTitle)
                rv.setViewVisibility(R.id.tv_header_count_summary, View.VISIBLE)
                rv.setViewVisibility(R.id.tv_header_count_summary_dark, View.VISIBLE)
                rv.setTextViewText(R.id.tv_header_count_summary, countSummary)
                rv.setTextViewText(R.id.tv_header_count_summary_dark, countSummary)

                renderCourseListView(context, rv, appWidgetId, todayRemaining, snapshot)
            }
            tomorrowCourses.isNotEmpty() -> {
                val previewTitle = context.getString(R.string.widget_tomorrow_course_preview)
                val headerTitle = "$previewTitle $weekPart"
                val countSummary = context.getString(R.string.widget_remaining_courses_format_tomorrow, tomorrowCourses.size)

                rv.setTextViewText(R.id.tv_header_title, headerTitle)
                rv.setTextViewText(R.id.tv_header_title_dark, headerTitle)
                rv.setViewVisibility(R.id.tv_header_count_summary, View.VISIBLE)
                rv.setViewVisibility(R.id.tv_header_count_summary_dark, View.VISIBLE)
                rv.setTextViewText(R.id.tv_header_count_summary, countSummary)
                rv.setTextViewText(R.id.tv_header_count_summary_dark, countSummary)

                renderCourseListView(context, rv, appWidgetId, tomorrowCourses, snapshot)
            }
            else -> {
                val headerTitle = "$weekPart $dayOfWeekStr"

                rv.setTextViewText(R.id.tv_header_title, headerTitle)
                rv.setTextViewText(R.id.tv_header_title_dark, headerTitle)
                rv.setViewVisibility(R.id.tv_header_count_summary, View.GONE)
                rv.setViewVisibility(R.id.tv_header_count_summary_dark, View.GONE)

                val tip = if (todayCourses.isEmpty()) {
                    context.getString(R.string.text_no_courses_today)
                } else {
                    context.getString(R.string.widget_today_courses_finished)
                }
                showStatus(rv, tip, null, isFullCover = false)
            }
        }
        return rv
    }

    /**
     * 重置小组件内部视图的可见性状态
     */
    private fun resetWidgetState(rv: RemoteViews) {
        rv.setViewVisibility(R.id.card_bg_image, View.VISIBLE)
        rv.setViewVisibility(R.id.card_glass_overlay, View.VISIBLE)
        rv.setViewVisibility(R.id.container_full_status, View.GONE)
        rv.setViewVisibility(R.id.inner_content_card, View.VISIBLE)
        rv.setViewVisibility(R.id.list_view_courses, View.GONE)
        rv.setViewVisibility(R.id.container_status, View.GONE)

        rv.setViewVisibility(R.id.card_bg_image_dark, View.VISIBLE)
        rv.setViewVisibility(R.id.card_glass_overlay_dark, View.VISIBLE)
        rv.setViewVisibility(R.id.container_full_status_dark, View.GONE)
        rv.setViewVisibility(R.id.inner_content_card_dark, View.VISIBLE)
        rv.setViewVisibility(R.id.list_view_courses_dark, View.GONE)
        rv.setViewVisibility(R.id.container_status_dark, View.GONE)
    }

    /**
     * 渲染课程列表视图
     */
    private fun renderCourseListView(
        context: Context,
        rv: RemoteViews,
        appWidgetId: Int,
        courses: List<WidgetCourseProto>,
        snapshot: WidgetSnapshot
    ) {
        rv.setViewVisibility(R.id.list_view_courses, View.VISIBLE)
        rv.setViewVisibility(R.id.container_status, View.GONE)
        rv.setViewVisibility(R.id.list_view_courses_dark, View.VISIBLE)
        rv.setViewVisibility(R.id.container_status_dark, View.GONE)

        val builder = RemoteViewsCompat.RemoteCollectionItems.Builder()
        val seenIds = HashSet<Long>(courses.size)
        courses.forEach { course ->
            val itemRv = ListVerticalCourseItemRenderer.createCourseItemView(context, snapshot, course)
            val fillInIntent = Intent().apply { putExtra("course_id", course.id) }
            itemRv.setOnClickFillInIntent(R.id.item_root_course, fillInIntent)
            itemRv.setOnClickFillInIntent(R.id.item_root_course_dark, fillInIntent)
            builder.addItem(SoftGlassWidgetStyleHelper.buildUniqueCourseItemId(course, seenIds), itemRv)
        }
        builder.setHasStableIds(true)
        val collectionItems = builder.build()

        RemoteViewsCompat.setRemoteAdapter(context, rv, appWidgetId, R.id.list_view_courses, collectionItems)
        RemoteViewsCompat.setRemoteAdapter(context, rv, appWidgetId, R.id.list_view_courses_dark, collectionItems)

        val pendingIntentTemplate = SoftGlassWidgetStyleHelper.createItemClickTemplatePendingIntent(context, appWidgetId)
        rv.setPendingIntentTemplate(R.id.list_view_courses, pendingIntentTemplate)
        rv.setPendingIntentTemplate(R.id.list_view_courses_dark, pendingIntentTemplate)
    }

    /**
     * 显示状态提示视图（支持全屏覆盖或卡片内嵌入）
     */
    private fun showStatus(rv: RemoteViews, title: String, msg: String?, isFullCover: Boolean) {
        if (isFullCover) {
            rv.setViewVisibility(R.id.card_bg_image, View.GONE)
            rv.setViewVisibility(R.id.card_glass_overlay, View.GONE)
            rv.setViewVisibility(R.id.inner_content_card, View.GONE)
            rv.setViewVisibility(R.id.container_status, View.GONE)
            rv.setViewVisibility(R.id.container_full_status, View.VISIBLE)
            rv.setTextViewText(R.id.tv_full_status_title, title)

            rv.setViewVisibility(R.id.card_bg_image_dark, View.GONE)
            rv.setViewVisibility(R.id.card_glass_overlay_dark, View.GONE)
            rv.setViewVisibility(R.id.inner_content_card_dark, View.GONE)
            rv.setViewVisibility(R.id.container_status_dark, View.GONE)
            rv.setViewVisibility(R.id.container_full_status_dark, View.VISIBLE)
            rv.setTextViewText(R.id.tv_full_status_title_dark, title)

            if (!msg.isNullOrBlank()) {
                rv.setTextViewText(R.id.tv_full_status_msg, msg)
                rv.setViewVisibility(R.id.tv_full_status_msg, View.VISIBLE)
                rv.setTextViewText(R.id.tv_full_status_msg_dark, msg)
                rv.setViewVisibility(R.id.tv_full_status_msg_dark, View.VISIBLE)
            } else {
                rv.setViewVisibility(R.id.tv_full_status_msg, View.GONE)
                rv.setViewVisibility(R.id.tv_full_status_msg_dark, View.GONE)
            }
        } else {
            rv.setViewVisibility(R.id.inner_content_card, View.VISIBLE)
            rv.setViewVisibility(R.id.list_view_courses, View.GONE)
            rv.setViewVisibility(R.id.container_status, View.VISIBLE)
            rv.setViewVisibility(R.id.container_full_status, View.GONE)
            rv.setTextViewText(R.id.tv_status_title, title)

            rv.setViewVisibility(R.id.inner_content_card_dark, View.VISIBLE)
            rv.setViewVisibility(R.id.list_view_courses_dark, View.GONE)
            rv.setViewVisibility(R.id.container_status_dark, View.VISIBLE)
            rv.setViewVisibility(R.id.container_full_status_dark, View.GONE)
            rv.setTextViewText(R.id.tv_status_title_dark, title)
        }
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

        applyGroupStyle(
            rv, isDarkForLightId, seedColorLong, alphaPercent, fontScale,
            R.id.card_bg_image, R.id.card_glass_overlay, R.id.full_status_bg_image, R.id.full_status_glass_overlay,
            R.id.tv_header_title, R.id.tv_header_count_summary,
            R.id.tv_status_title, R.id.tv_full_status_title, R.id.tv_full_status_msg
        )

        applyGroupStyle(
            rv, isDarkForDarkId, seedColorLong, alphaPercent, fontScale,
            R.id.card_bg_image_dark, R.id.card_glass_overlay_dark, R.id.full_status_bg_image_dark, R.id.full_status_glass_overlay_dark,
            R.id.tv_header_title_dark, R.id.tv_header_count_summary_dark,
            R.id.tv_status_title_dark, R.id.tv_full_status_title_dark, R.id.tv_full_status_msg_dark
        )
    }

    /**
     * 设置状态视图组的柔光玻璃背景、文字颜色与字体缩放
     */
    private fun applyGroupStyle(
        rv: RemoteViews, isDarkMode: Boolean, seedColorLong: Long?, alphaPercent: Float, fontScale: Float,
        cardBgId: Int, cardOverlayId: Int, fullStatusBgId: Int, fullStatusOverlayId: Int,
        headerTitleId: Int, headerCountSummaryId: Int,
        statusTitleId: Int, fullStatusTitleId: Int, fullStatusMsgId: Int
    ) {
        val palette = SoftGlassWidgetStyleHelper.resolvePalette(isDarkMode, seedColorLong)

        SoftGlassWidgetStyleHelper.applySoftGlassBackground(
            rv = rv,
            bgViewId = cardBgId,
            overlayViewId = cardOverlayId,
            baseColor = palette.baseBgColor,
            isDarkMode = isDarkMode,
            alphaPercent = alphaPercent
        )
        SoftGlassWidgetStyleHelper.applySoftGlassBackground(
            rv = rv,
            bgViewId = fullStatusBgId,
            overlayViewId = fullStatusOverlayId,
            baseColor = palette.baseBgColor,
            isDarkMode = isDarkMode,
            alphaPercent = alphaPercent
        )

        rv.setTextColor(headerTitleId, palette.primaryTextColor)
        rv.setTextColor(headerCountSummaryId, palette.secondaryTextColor)
        rv.setTextColor(statusTitleId, palette.secondaryTextColor)
        rv.setTextColor(fullStatusTitleId, palette.primaryTextColor)
        rv.setTextColor(fullStatusMsgId, palette.secondaryTextColor)

        val scale = if (fontScale > 0f) fontScale else 1.0f
        val headerScale = scale.coerceIn(0.85f, 1.15f)
        val statusScale = scale.coerceIn(0.85f, 1.3f)

        rv.setTextViewTextSize(headerTitleId, TypedValue.COMPLEX_UNIT_DIP, 11f * headerScale)
        rv.setTextViewTextSize(headerCountSummaryId, TypedValue.COMPLEX_UNIT_DIP, 10f * headerScale)
        rv.setTextViewTextSize(statusTitleId, TypedValue.COMPLEX_UNIT_DIP, 13f * statusScale)
        rv.setTextViewTextSize(fullStatusTitleId, TypedValue.COMPLEX_UNIT_DIP, 18f * statusScale)
        rv.setTextViewTextSize(fullStatusMsgId, TypedValue.COMPLEX_UNIT_DIP, 13f * statusScale)
    }
}