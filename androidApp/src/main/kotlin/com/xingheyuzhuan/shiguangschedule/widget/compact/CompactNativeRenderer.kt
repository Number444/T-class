package com.xingheyuzhuan.shiguangschedule.widget.compact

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
import com.xingheyuzhuan.shiguangschedule.widget.common.CourseItemRenderer
import com.xingheyuzhuan.shiguangschedule.widget.common.SoftGlassWidgetStyleHelper
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * 紧凑型原生小组件渲染器
 */
object CompactNativeRenderer {

    private val DATE_FORMATTER = DateTimeFormatter.ofPattern("MM.dd")

    /**
     * 渲染并返回紧凑型小组件的 RemoteViews 视图
     */
    fun render(
        context: Context,
        snapshot: WidgetSnapshot,
        appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_today_compact_native)

        // 1. 状态彻底重置（同时重置常规与暗色 View 树）
        resetWidgetState(rv)

        // 2. 设置根布局点击跳转应用主界面（双树绑定）
        val pendingIntent = SoftGlassWidgetStyleHelper.createLaunchAppPendingIntent(context)
        rv.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
        rv.setOnClickPendingIntent(R.id.widget_root_dark, pendingIntent)

        // 3. 应用动态主题样式、透明度与字体缩放
        applyWidgetStyle(rv, snapshot)

        // 4. 数据准备
        val now = LocalTime.now()
        val today = LocalDate.now()
        val tomorrow = today.plusDays(1)
        val allCourses = snapshot.courses
        val currentWeek = if (snapshot.current_week <= 0) null else snapshot.current_week
        val weekDaysArray = context.resources.getStringArray(R.array.week_days_names)
        val dayOfWeekStr = weekDaysArray[today.dayOfWeek.value - 1]

        // 情况 A：假期/未开学处理 (支持开学倒计时显示)
        if (currentWeek == null) {
            rv.setTextViewText(R.id.tv_header_title, dayOfWeekStr)
            rv.setTextViewText(R.id.tv_header_title_dark, dayOfWeekStr)

            val daysUntilStart = snapshot.days_until_term_start
            val title = context.getString(R.string.title_vacation)
            val msg = if (daysUntilStart > 0) {
                context.getString(R.string.widget_days_until_term_start, daysUntilStart)
            } else {
                context.getString(R.string.widget_vacation_expecting)
            }

            showStatus(
                rv,
                title = title,
                msg = msg,
                isFullCover = true
            )
            return rv
        }

        // 核心调度逻辑
        val todayStr = today.toString()
        val tomorrowStr = tomorrow.toString()

        val todayCourses = allCourses.filter { (it.date == todayStr || it.date.isBlank()) && !it.is_skipped }
        val todayRemaining = todayCourses.filter {
            SoftGlassWidgetStyleHelper.isCourseNotEnded(it.end_time, now)
        }.sortedBy { SoftGlassWidgetStyleHelper.parseTimeMinutesOrMax(it.start_time) }

        val tomorrowCourses = allCourses
            .filter { it.date == tomorrowStr && !it.is_skipped }
            .sortedBy { SoftGlassWidgetStyleHelper.parseTimeMinutesOrMax(it.start_time) }

        // 决定渲染路径与目标显示日期
        val displayDate: LocalDate
        val isTomorrowMode: Boolean

        when {
            todayRemaining.isNotEmpty() -> {
                // 状态 1：今日剩余
                displayDate = today
                isTomorrowMode = false
                rv.setTextViewText(R.id.tv_header_title, dayOfWeekStr)
                rv.setTextViewText(R.id.tv_header_title_dark, dayOfWeekStr)
                renderCourseListView(context, rv, appWidgetId, todayRemaining, snapshot, isTomorrow = false)
            }
            tomorrowCourses.isNotEmpty() -> {
                // 状态 2：明日预告（2x2 顶栏使用短标题防止右侧日期周次被挤压截断）
                displayDate = tomorrow
                isTomorrowMode = true
                val tomorrowTitle = context.getString(R.string.widget_title_tomorrow)
                rv.setTextViewText(R.id.tv_header_title, tomorrowTitle)
                rv.setTextViewText(R.id.tv_header_title_dark, tomorrowTitle)
                renderCourseListView(context, rv, appWidgetId, tomorrowCourses, snapshot, isTomorrow = true)
            }
            else -> {
                // 状态 3：今明无课
                displayDate = today
                isTomorrowMode = false
                rv.setTextViewText(R.id.tv_header_title, dayOfWeekStr)
                rv.setTextViewText(R.id.tv_header_title_dark, dayOfWeekStr)

                val hasCoursesToday = todayCourses.isNotEmpty()
                val tip = if (!hasCoursesToday) {
                    context.getString(R.string.text_no_courses_today)
                } else {
                    context.getString(R.string.widget_today_courses_finished)
                }
                val subMsg = context.getString(R.string.widget_no_courses_tomorrow)
                showStatus(rv, tip, subMsg, isFullCover = false)
            }
        }

        // 5. 头部日期与周数渲染（使用快照中的周起始日进行跨周判断）
        val hideDate = snapshot.style?.widget_style?.hide_date ?: false
        renderDateAndWeek(rv, context, displayDate, currentWeek, isTomorrowMode, hideDate, snapshot)

        return rv
    }

    /**
     * 渲染月日日期与周数，实现日期隐藏联动与基于周起始日的跨周自动累加
     */
    private fun renderDateAndWeek(
        rv: RemoteViews,
        context: Context,
        displayDate: LocalDate,
        currentWeek: Int,
        isTomorrowMode: Boolean,
        hideDate: Boolean,
        snapshot: WidgetSnapshot
    ) {
        val displayWeek = SoftGlassWidgetStyleHelper.resolveDisplayWeek(
            currentWeek = currentWeek,
            displayDate = displayDate,
            firstDayOfWeekInt = snapshot.first_day_of_week,
            isTomorrowMode = isTomorrowMode
        )
        val weekStr = context.getString(R.string.status_current_week_format, displayWeek)

        val headerInfoText = if (hideDate) {
            weekStr
        } else {
            "${displayDate.format(DATE_FORMATTER)} $weekStr"
        }

        rv.setViewVisibility(R.id.tv_current_week, View.VISIBLE)
        rv.setTextViewText(R.id.tv_current_week, headerInfoText)
        rv.setViewVisibility(R.id.tv_current_week_dark, View.VISIBLE)
        rv.setTextViewText(R.id.tv_current_week_dark, headerInfoText)
    }

    /**
     * 重置所有 View 的可见性（常规 + 暗色树）
     */
    private fun resetWidgetState(rv: RemoteViews) {
        rv.setViewVisibility(R.id.container_full_status, View.GONE)
        rv.setViewVisibility(R.id.inner_content_card, View.VISIBLE)
        rv.setViewVisibility(R.id.list_view_courses, View.GONE)
        rv.setViewVisibility(R.id.container_status, View.GONE)
        rv.setViewVisibility(R.id.tv_current_week, View.GONE)
        rv.setViewVisibility(R.id.tv_footer, View.GONE)

        rv.setViewVisibility(R.id.container_full_status_dark, View.GONE)
        rv.setViewVisibility(R.id.inner_content_card_dark, View.VISIBLE)
        rv.setViewVisibility(R.id.list_view_courses_dark, View.GONE)
        rv.setViewVisibility(R.id.container_status_dark, View.GONE)
        rv.setViewVisibility(R.id.tv_current_week_dark, View.GONE)
        rv.setViewVisibility(R.id.tv_footer_dark, View.GONE)
    }

    /**
     * 使用 RemoteCollectionItems 渲染 ListView 课程列表
     */
    private fun renderCourseListView(
        context: Context,
        rv: RemoteViews,
        appWidgetId: Int,
        courses: List<WidgetCourseProto>,
        snapshot: WidgetSnapshot,
        isTomorrow: Boolean
    ) {
        rv.setViewVisibility(R.id.list_view_courses, View.VISIBLE)
        rv.setViewVisibility(R.id.container_status, View.GONE)
        rv.setViewVisibility(R.id.list_view_courses_dark, View.VISIBLE)
        rv.setViewVisibility(R.id.container_status_dark, View.GONE)

        val footerRes = if (isTomorrow) R.string.widget_course_total_count else R.string.widget_course_remaining_count
        val footerStr = context.getString(footerRes, courses.size)
        rv.setTextViewText(R.id.tv_footer, footerStr)
        rv.setViewVisibility(R.id.tv_footer, View.VISIBLE)
        rv.setTextViewText(R.id.tv_footer_dark, footerStr)
        rv.setViewVisibility(R.id.tv_footer_dark, View.VISIBLE)

        val builder = RemoteViewsCompat.RemoteCollectionItems.Builder()
        val seenIds = HashSet<Long>(courses.size)
        courses.forEach { course ->
            val itemRv = CourseItemRenderer.createCompactGlassCourseItemView(context, snapshot, course)
            itemRv.setOnClickFillInIntent(R.id.item_root_card, Intent())
            itemRv.setOnClickFillInIntent(R.id.item_root_card_dark, Intent())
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
            rv.setViewVisibility(R.id.inner_content_card, View.GONE)
            rv.setViewVisibility(R.id.container_status, View.GONE)
            rv.setViewVisibility(R.id.container_full_status, View.VISIBLE)
            rv.setTextViewText(R.id.tv_full_status_title, title)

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

            if (!msg.isNullOrBlank()) {
                rv.setTextViewText(R.id.tv_status_msg, msg)
                rv.setViewVisibility(R.id.tv_status_msg, View.VISIBLE)
                rv.setTextViewText(R.id.tv_status_msg_dark, msg)
                rv.setViewVisibility(R.id.tv_status_msg_dark, View.VISIBLE)
            } else {
                rv.setViewVisibility(R.id.tv_status_msg, View.GONE)
                rv.setViewVisibility(R.id.tv_status_msg_dark, View.GONE)
            }
        }
    }

    /**
     * 解析主题配置并分别应用于常规与暗色视图控件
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
            rv = rv,
            isDarkMode = isDarkForLightId,
            seedColorLong = seedColorLong,
            alphaPercent = alphaPercent,
            fontScale = fontScale,
            cardBgId = R.id.card_bg_image,
            cardOverlayId = R.id.card_glass_overlay,
            fullStatusBgId = R.id.full_status_bg_image,
            fullStatusOverlayId = R.id.full_status_glass_overlay,
            headerTitleId = R.id.tv_header_title,
            currentWeekId = R.id.tv_current_week,
            footerId = R.id.tv_footer,
            statusTitleId = R.id.tv_status_title,
            statusMsgId = R.id.tv_status_msg,
            fullStatusTitleId = R.id.tv_full_status_title,
            fullStatusMsgId = R.id.tv_full_status_msg
        )

        applyGroupStyle(
            rv = rv,
            isDarkMode = isDarkForDarkId,
            seedColorLong = seedColorLong,
            alphaPercent = alphaPercent,
            fontScale = fontScale,
            cardBgId = R.id.card_bg_image_dark,
            cardOverlayId = R.id.card_glass_overlay_dark,
            fullStatusBgId = R.id.full_status_bg_image_dark,
            fullStatusOverlayId = R.id.full_status_glass_overlay_dark,
            headerTitleId = R.id.tv_header_title_dark,
            currentWeekId = R.id.tv_current_week_dark,
            footerId = R.id.tv_footer_dark,
            statusTitleId = R.id.tv_status_title_dark,
            statusMsgId = R.id.tv_status_msg_dark,
            fullStatusTitleId = R.id.tv_full_status_title_dark,
            fullStatusMsgId = R.id.tv_full_status_msg_dark
        )
    }

    /**
     * 设置组件组样式、柔光玻璃双层背景及字体缩放比例
     */
    private fun applyGroupStyle(
        rv: RemoteViews,
        isDarkMode: Boolean,
        seedColorLong: Long?,
        alphaPercent: Float,
        fontScale: Float,
        cardBgId: Int,
        cardOverlayId: Int,
        fullStatusBgId: Int,
        fullStatusOverlayId: Int,
        headerTitleId: Int,
        currentWeekId: Int,
        footerId: Int,
        statusTitleId: Int,
        statusMsgId: Int,
        fullStatusTitleId: Int,
        fullStatusMsgId: Int
    ) {
        val palette = SoftGlassWidgetStyleHelper.resolvePalette(isDarkMode, seedColorLong)
        val baseBgColor = palette.baseBgColor
        val primaryTextColor = palette.primaryTextColor
        val secondaryTextColor = palette.secondaryTextColor

        SoftGlassWidgetStyleHelper.applySoftGlassBackground(
            rv = rv,
            bgViewId = cardBgId,
            overlayViewId = cardOverlayId,
            baseColor = baseBgColor,
            isDarkMode = isDarkMode,
            alphaPercent = alphaPercent
        )
        SoftGlassWidgetStyleHelper.applySoftGlassBackground(
            rv = rv,
            bgViewId = fullStatusBgId,
            overlayViewId = fullStatusOverlayId,
            baseColor = baseBgColor,
            isDarkMode = isDarkMode,
            alphaPercent = alphaPercent
        )

        SoftGlassWidgetStyleHelper.applyBadgePillBackground(rv, footerId, isDarkMode)

        rv.setTextColor(headerTitleId, primaryTextColor)
        rv.setTextColor(currentWeekId, secondaryTextColor)
        rv.setTextColor(footerId, secondaryTextColor)
        rv.setTextColor(statusTitleId, primaryTextColor)
        rv.setTextColor(statusMsgId, palette.hintTextColor)
        rv.setTextColor(fullStatusTitleId, primaryTextColor)
        rv.setTextColor(fullStatusMsgId, secondaryTextColor)

        val scale = if (fontScale > 0f) fontScale else 1.0f
        val headerScale = scale.coerceIn(0.85f, 1.05f)
        val statusScale = scale.coerceIn(0.85f, 1.3f)

        rv.setTextViewTextSize(headerTitleId, TypedValue.COMPLEX_UNIT_DIP, 12f * headerScale)
        rv.setTextViewTextSize(currentWeekId, TypedValue.COMPLEX_UNIT_DIP, 10f * headerScale)
        rv.setTextViewTextSize(footerId, TypedValue.COMPLEX_UNIT_DIP, 9f * headerScale)
        rv.setTextViewTextSize(statusTitleId, TypedValue.COMPLEX_UNIT_DIP, 15f * statusScale)
        rv.setTextViewTextSize(statusMsgId, TypedValue.COMPLEX_UNIT_DIP, 11f * statusScale)
        rv.setTextViewTextSize(fullStatusTitleId, TypedValue.COMPLEX_UNIT_DIP, 18f * statusScale)
        rv.setTextViewTextSize(fullStatusMsgId, TypedValue.COMPLEX_UNIT_DIP, 13f * statusScale)
    }
}