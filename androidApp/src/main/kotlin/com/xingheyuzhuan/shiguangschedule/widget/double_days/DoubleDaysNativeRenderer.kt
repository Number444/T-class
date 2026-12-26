package com.xingheyuzhuan.shiguangschedule.widget.double_days

import android.app.PendingIntent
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
 * 双日并排原生小组件渲染器
 */
object DoubleDaysNativeRenderer {

    private val DATE_FORMATTER = DateTimeFormatter.ofPattern("MM.dd")

    /**
     * 渲染并返回双日小组件的 RemoteViews 视图
     */
    fun render(
        context: Context,
        snapshot: WidgetSnapshot,
        appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_double_days_native)

        // 1. 彻底重置状态（同时重置常规与暗色 View 树）
        resetWidgetState(rv)

        // 2. 根布局点击跳转应用主界面（双树绑定）
        val pendingIntent = SoftGlassWidgetStyleHelper.createLaunchAppPendingIntent(context)
        rv.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
        rv.setOnClickPendingIntent(R.id.widget_root_dark, pendingIntent)

        // 3. 应用动态主题样式、透明度与字体缩放
        applyWidgetStyle(rv, snapshot)

        // 4. 假期/未开学处理（支持开学倒计时）
        val currentWeek = if (snapshot.current_week <= 0) null else snapshot.current_week

        if (currentWeek == null) {
            val daysUntilStart = snapshot.days_until_term_start
            val title = context.getString(R.string.title_vacation)
            val msg = if (daysUntilStart > 0) {
                context.getString(R.string.widget_days_until_term_start, daysUntilStart)
            } else {
                context.getString(R.string.widget_vacation_expecting)
            }

            // 常规树
            rv.setViewVisibility(R.id.inner_content_card, View.GONE)
            rv.setViewVisibility(R.id.container_full_status, View.VISIBLE)
            rv.setTextViewText(R.id.tv_full_status_title, title)
            rv.setTextViewText(R.id.tv_full_status_msg, msg)

            // 暗色树
            rv.setViewVisibility(R.id.inner_content_card_dark, View.GONE)
            rv.setViewVisibility(R.id.container_full_status_dark, View.VISIBLE)
            rv.setTextViewText(R.id.tv_full_status_title_dark, title)
            rv.setTextViewText(R.id.tv_full_status_msg_dark, msg)

            return rv
        }

        // 显示双列卡片内容
        rv.setViewVisibility(R.id.inner_content_card, View.VISIBLE)
        rv.setViewVisibility(R.id.container_full_status, View.GONE)
        rv.setViewVisibility(R.id.inner_content_card_dark, View.VISIBLE)
        rv.setViewVisibility(R.id.container_full_status_dark, View.GONE)

        // 5. 数据准备
        val now = LocalTime.now()
        val today = LocalDate.now()
        val tomorrow = today.plusDays(1)
        val allCourses = snapshot.courses
        val hideDate = snapshot.style?.widget_style?.hide_date ?: false
        val pendingIntentTemplate = SoftGlassWidgetStyleHelper.createItemClickTemplatePendingIntent(context, appWidgetId)

        // 渲染左侧：今日课程
        val todayActiveCourses = allCourses.filter { (it.date == today.toString() || it.date.isBlank()) && !it.is_skipped }
        val remainingToday = todayActiveCourses.filter {
            SoftGlassWidgetStyleHelper.isCourseNotEnded(it.end_time, now)
        }.sortedBy { SoftGlassWidgetStyleHelper.parseTimeMinutesOrMax(it.start_time) }

        val todayEmptyText = if (todayActiveCourses.isEmpty()) {
            context.getString(R.string.text_no_courses_today)
        } else {
            context.getString(R.string.widget_today_courses_finished)
        }

        renderColumn(
            context = context,
            rv = rv,
            appWidgetId = appWidgetId,
            pendingIntentTemplate = pendingIntentTemplate,
            listViewId = R.id.list_view_today,
            listViewDarkId = R.id.list_view_today_dark,
            titleId = R.id.tv_today_date,
            titleDarkId = R.id.tv_today_date_dark,
            footerId = R.id.tv_today_footer,
            footerDarkId = R.id.tv_today_footer_dark,
            emptyContainerId = R.id.empty_today_container,
            emptyContainerDarkId = R.id.empty_today_container_dark,
            emptyTextId = R.id.empty_today,
            emptyTextDarkId = R.id.empty_today_dark,
            emptyText = todayEmptyText,
            date = today,
            displayCourses = remainingToday,
            currentWeek = currentWeek,
            isToday = true,
            hideDate = hideDate,
            snapshot = snapshot
        )

        // 渲染右侧：明日课程
        val effectiveTomorrow = allCourses
            .filter { it.date == tomorrow.toString() && !it.is_skipped }
            .sortedBy { SoftGlassWidgetStyleHelper.parseTimeMinutesOrMax(it.start_time) }

        renderColumn(
            context = context,
            rv = rv,
            appWidgetId = appWidgetId,
            pendingIntentTemplate = pendingIntentTemplate,
            listViewId = R.id.list_view_tomorrow,
            listViewDarkId = R.id.list_view_tomorrow_dark,
            titleId = R.id.tv_tomorrow_date,
            titleDarkId = R.id.tv_tomorrow_date_dark,
            footerId = R.id.tv_tomorrow_footer,
            footerDarkId = R.id.tv_tomorrow_footer_dark,
            emptyContainerId = R.id.empty_tomorrow_container,
            emptyContainerDarkId = R.id.empty_tomorrow_container_dark,
            emptyTextId = R.id.empty_tomorrow,
            emptyTextDarkId = R.id.empty_tomorrow_dark,
            emptyText = context.getString(R.string.widget_no_courses_tomorrow),
            date = tomorrow,
            displayCourses = effectiveTomorrow,
            currentWeek = currentWeek,
            isToday = false,
            hideDate = hideDate,
            snapshot = snapshot
        )

        return rv
    }

    /**
     * 重置小组件内部双树视图的可见性状态
     */
    private fun resetWidgetState(rv: RemoteViews) {
        rv.setViewVisibility(R.id.inner_content_card, View.VISIBLE)
        rv.setViewVisibility(R.id.container_full_status, View.GONE)
        rv.setViewVisibility(R.id.empty_today_container, View.GONE)
        rv.setViewVisibility(R.id.empty_tomorrow_container, View.GONE)

        rv.setViewVisibility(R.id.inner_content_card_dark, View.VISIBLE)
        rv.setViewVisibility(R.id.container_full_status_dark, View.GONE)
        rv.setViewVisibility(R.id.empty_today_container_dark, View.GONE)
        rv.setViewVisibility(R.id.empty_tomorrow_container_dark, View.GONE)
    }

    /**
     * 渲染单侧（今日或明日）课程列
     */
    private fun renderColumn(
        context: Context,
        rv: RemoteViews,
        appWidgetId: Int,
        pendingIntentTemplate: PendingIntent,
        listViewId: Int,
        listViewDarkId: Int,
        titleId: Int,
        titleDarkId: Int,
        footerId: Int,
        footerDarkId: Int,
        emptyContainerId: Int,
        emptyContainerDarkId: Int,
        emptyTextId: Int,
        emptyTextDarkId: Int,
        emptyText: String,
        date: LocalDate,
        displayCourses: List<WidgetCourseProto>,
        currentWeek: Int,
        isToday: Boolean,
        hideDate: Boolean,
        snapshot: WidgetSnapshot
    ) {
        val prefix = if (isToday) {
            context.getString(R.string.widget_title_today)
        } else {
            context.getString(R.string.widget_title_tomorrow)
        }
        val weekDaysArray = context.resources.getStringArray(R.array.week_days_names)
        val dayOfWeekStr = weekDaysArray[date.dayOfWeek.value - 1]

        val displayWeek = SoftGlassWidgetStyleHelper.resolveDisplayWeek(
            currentWeek = currentWeek,
            displayDate = date,
            firstDayOfWeekInt = snapshot.first_day_of_week,
            isTomorrowMode = !isToday
        )
        val weekStr = context.getString(R.string.status_current_week_format, displayWeek)

        // 控制列头长度，防止双列并排时在 4x2 宽度下过早截断
        val titleText = if (hideDate) {
            "$prefix $dayOfWeekStr $weekStr"
        } else {
            "$prefix ${date.format(DATE_FORMATTER)} $weekStr"
        }

        rv.setTextViewText(titleId, titleText)
        rv.setTextViewText(titleDarkId, titleText)

        if (displayCourses.isEmpty()) {
            rv.setViewVisibility(listViewId, View.GONE)
            rv.setViewVisibility(listViewDarkId, View.GONE)
            rv.setViewVisibility(footerId, View.GONE)
            rv.setViewVisibility(footerDarkId, View.GONE)

            rv.setViewVisibility(emptyContainerId, View.VISIBLE)
            rv.setViewVisibility(emptyContainerDarkId, View.VISIBLE)

            rv.setTextViewText(emptyTextId, emptyText)
            rv.setTextViewText(emptyTextDarkId, emptyText)
        } else {
            rv.setViewVisibility(listViewId, View.VISIBLE)
            rv.setViewVisibility(listViewDarkId, View.VISIBLE)
            rv.setViewVisibility(footerId, View.VISIBLE)
            rv.setViewVisibility(footerDarkId, View.VISIBLE)

            rv.setViewVisibility(emptyContainerId, View.GONE)
            rv.setViewVisibility(emptyContainerDarkId, View.GONE)

            val countRes = if (isToday) R.string.widget_course_remaining_count else R.string.widget_course_total_count
            val countStr = context.getString(countRes, displayCourses.size)
            rv.setTextViewText(footerId, countStr)
            rv.setTextViewText(footerDarkId, countStr)

            val builder = RemoteViewsCompat.RemoteCollectionItems.Builder()
            val seenIds = HashSet<Long>(displayCourses.size)
            displayCourses.forEach { course ->
                val itemRv = CourseItemRenderer.createCompactGlassCourseItemView(context, snapshot, course)
                itemRv.setOnClickFillInIntent(R.id.item_root_card, Intent())
                itemRv.setOnClickFillInIntent(R.id.item_root_card_dark, Intent())
                builder.addItem(SoftGlassWidgetStyleHelper.buildUniqueCourseItemId(course, seenIds), itemRv)
            }
            builder.setHasStableIds(true)
            val collectionItems = builder.build()

            RemoteViewsCompat.setRemoteAdapter(context, rv, appWidgetId, listViewId, collectionItems)
            RemoteViewsCompat.setRemoteAdapter(context, rv, appWidgetId, listViewDarkId, collectionItems)

            rv.setPendingIntentTemplate(listViewId, pendingIntentTemplate)
            rv.setPendingIntentTemplate(listViewDarkId, pendingIntentTemplate)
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
            dividerId = R.id.widget_divider,
            todayDateId = R.id.tv_today_date,
            todayFooterId = R.id.tv_today_footer,
            tomorrowDateId = R.id.tv_tomorrow_date,
            tomorrowFooterId = R.id.tv_tomorrow_footer,
            emptyTodayId = R.id.empty_today,
            emptyTomorrowId = R.id.empty_tomorrow,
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
            dividerId = R.id.widget_divider_dark,
            todayDateId = R.id.tv_today_date_dark,
            todayFooterId = R.id.tv_today_footer_dark,
            tomorrowDateId = R.id.tv_tomorrow_date_dark,
            tomorrowFooterId = R.id.tv_tomorrow_footer_dark,
            emptyTodayId = R.id.empty_today_dark,
            emptyTomorrowId = R.id.empty_tomorrow_dark,
            fullStatusTitleId = R.id.tv_full_status_title_dark,
            fullStatusMsgId = R.id.tv_full_status_msg_dark
        )
    }

    /**
     * 设置组件组样式、柔光玻璃双层背景及缩放比例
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
        dividerId: Int,
        todayDateId: Int,
        todayFooterId: Int,
        tomorrowDateId: Int,
        tomorrowFooterId: Int,
        emptyTodayId: Int,
        emptyTomorrowId: Int,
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

        // 中间分隔线随深浅色同步自适应，确保浅色玻璃下清晰可辨
        rv.setInt(dividerId, "setBackgroundColor", primaryTextColor)

        rv.setTextColor(todayDateId, primaryTextColor)
        rv.setTextColor(todayFooterId, secondaryTextColor)
        rv.setTextColor(tomorrowDateId, primaryTextColor)
        rv.setTextColor(tomorrowFooterId, secondaryTextColor)
        rv.setTextColor(emptyTodayId, palette.hintTextColor)
        rv.setTextColor(emptyTomorrowId, palette.hintTextColor)
        rv.setTextColor(fullStatusTitleId, primaryTextColor)
        rv.setTextColor(fullStatusMsgId, secondaryTextColor)

        val effectiveScale = if (fontScale > 0f) fontScale else 1.0f
        val headerScale = effectiveScale.coerceIn(0.85f, 1.15f)
        val bodyScale = effectiveScale.coerceIn(0.85f, 1.3f)

        rv.setTextViewTextSize(todayDateId, TypedValue.COMPLEX_UNIT_DIP, 10f * headerScale)
        rv.setTextViewTextSize(todayFooterId, TypedValue.COMPLEX_UNIT_DIP, 9f * headerScale)
        rv.setTextViewTextSize(tomorrowDateId, TypedValue.COMPLEX_UNIT_DIP, 10f * headerScale)
        rv.setTextViewTextSize(tomorrowFooterId, TypedValue.COMPLEX_UNIT_DIP, 9f * headerScale)
        rv.setTextViewTextSize(emptyTodayId, TypedValue.COMPLEX_UNIT_DIP, 12f * bodyScale)
        rv.setTextViewTextSize(emptyTomorrowId, TypedValue.COMPLEX_UNIT_DIP, 12f * bodyScale)
        rv.setTextViewTextSize(fullStatusTitleId, TypedValue.COMPLEX_UNIT_DIP, 18f * bodyScale)
        rv.setTextViewTextSize(fullStatusMsgId, TypedValue.COMPLEX_UNIT_DIP, 13f * bodyScale)
    }
}