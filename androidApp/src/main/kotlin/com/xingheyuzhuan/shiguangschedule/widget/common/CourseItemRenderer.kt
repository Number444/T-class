package com.xingheyuzhuan.shiguangschedule.widget.common

import android.content.Context
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.xingheyuzhuan.shiguangschedule.R
import com.xingheyuzhuan.shiguangschedule.tool.createMaterialKolorScheme
import com.xingheyuzhuan.shiguangschedule.widget.WidgetCourseProto
import com.xingheyuzhuan.shiguangschedule.widget.WidgetSnapshot

/**
 * 通用课程列表项渲染器（用于 Compact、DoubleDays 等 ListView 列表项）
 * 完整支持主题样式、字体缩放、隐藏地点、隐藏教师、颜色指示条等配置
 */
object CourseItemRenderer {

    /**
     * 绑定单条课程数据到 widget_item_course_common 布局
     */
    fun createCourseItemView(
        context: Context,
        snapshot: WidgetSnapshot,
        course: WidgetCourseProto
    ): RemoteViews = createCourseItemViewInternal(
        context = context,
        snapshot = snapshot,
        course = course,
        layoutResId = R.layout.widget_item_course_common,
        isSoftGlass = false
    )

    /**
     * 绑定单条课程数据到 HyperOS 4 柔光玻璃悬浮子卡片布局（Compact 切片专用）
     */
    fun createCompactGlassCourseItemView(
        context: Context,
        snapshot: WidgetSnapshot,
        course: WidgetCourseProto
    ): RemoteViews = createCourseItemViewInternal(
        context = context,
        snapshot = snapshot,
        course = course,
        layoutResId = R.layout.widget_item_course_compact_glass,
        isSoftGlass = true
    )

    private fun createCourseItemViewInternal(
        context: Context,
        snapshot: WidgetSnapshot,
        course: WidgetCourseProto,
        layoutResId: Int,
        isSoftGlass: Boolean
    ): RemoteViews {
        val itemRv = RemoteViews(context.packageName, layoutResId)

        // 1. 应用小组件动态主题样式与字体缩放
        applyWidgetStyle(itemRv, snapshot, isSoftGlass)

        // 2. 设置课程名称与时间
        itemRv.setTextViewText(R.id.tv_course_name, course.name)
        itemRv.setTextViewText(R.id.tv_course_name_dark, course.name)

        val timeText = SoftGlassWidgetStyleHelper.formatCourseTimeRange(course.start_time, course.end_time)
        if (timeText.isEmpty()) {
            itemRv.setViewVisibility(R.id.tv_course_time, View.GONE)
            itemRv.setViewVisibility(R.id.tv_course_time_dark, View.GONE)
        } else {
            itemRv.setTextViewText(R.id.tv_course_time, timeText)
            itemRv.setViewVisibility(R.id.tv_course_time, View.VISIBLE)
            itemRv.setTextViewText(R.id.tv_course_time_dark, timeText)
            itemRv.setViewVisibility(R.id.tv_course_time_dark, View.VISIBLE)
        }

        // 3. 设置教室地点（遵循 hide_location 配置）
        val hideLocation = snapshot.style?.widget_style?.hide_location ?: false
        if (hideLocation || course.position.isBlank()) {
            itemRv.setViewVisibility(R.id.tv_course_position, View.GONE)
            itemRv.setViewVisibility(R.id.tv_course_position_dark, View.GONE)
        } else {
            itemRv.setTextViewText(R.id.tv_course_position, course.position)
            itemRv.setViewVisibility(R.id.tv_course_position, View.VISIBLE)
            itemRv.setTextViewText(R.id.tv_course_position_dark, course.position)
            itemRv.setViewVisibility(R.id.tv_course_position_dark, View.VISIBLE)
        }

        // 4. 设置教师姓名（遵循 hide_teacher 配置）
        val hideTeacher = snapshot.style?.widget_style?.hide_teacher ?: false
        if (hideTeacher || course.teacher.isBlank()) {
            itemRv.setViewVisibility(R.id.tv_course_teacher, View.GONE)
            itemRv.setViewVisibility(R.id.tv_course_teacher_dark, View.GONE)
        } else {
            itemRv.setTextViewText(R.id.tv_course_teacher, course.teacher)
            itemRv.setViewVisibility(R.id.tv_course_teacher, View.VISIBLE)
            itemRv.setTextViewText(R.id.tv_course_teacher_dark, course.teacher)
            itemRv.setViewVisibility(R.id.tv_course_teacher_dark, View.VISIBLE)
        }

        // 5. 设置课程左侧指示条颜色
        val widgetStyle = snapshot.style?.widget_style
        val colorPair = snapshot.style?.course_color_maps?.getOrNull(course.color_int)
        val (isDarkForLightId, isDarkForDarkId) = SoftGlassWidgetStyleHelper.resolveDualTreeDarkFlags(
            widgetStyle?.theme_mode
        )

        val targetColorLight = if (colorPair != null) {
            (if (isDarkForLightId) colorPair.dark_color else colorPair.light_color).toInt()
        } else {
            0xFF73CAF8.toInt()
        }
        SoftGlassWidgetStyleHelper.setImageTint(itemRv, R.id.course_indicator, targetColorLight)

        val targetColorDark = if (colorPair != null) {
            (if (isDarkForDarkId) colorPair.dark_color else colorPair.light_color).toInt()
        } else {
            0xFF73CAF8.toInt()
        }
        SoftGlassWidgetStyleHelper.setImageTint(itemRv, R.id.course_indicator_dark, targetColorDark)

        return itemRv
    }

    /**
     * 解析主题配置并分别应用于常规与暗色视图控件
     */
    private fun applyWidgetStyle(rv: RemoteViews, snapshot: WidgetSnapshot, isSoftGlass: Boolean) {
        val widgetStyle = snapshot.style?.widget_style

        val fontScale: Float = widgetStyle?.font_scale ?: 1.0f
        val seedColorLong = widgetStyle?.seed_color
        val (isDarkForLightId, isDarkForDarkId) = SoftGlassWidgetStyleHelper.resolveDualTreeDarkFlags(
            widgetStyle?.theme_mode
        )

        // 应用常规亮色布局文本与字体样式
        applyStyleForGroup(
            rv = rv,
            isDarkMode = isDarkForLightId,
            seedColorLong = seedColorLong,
            fontScale = fontScale,
            isSoftGlass = isSoftGlass,
            rootCardId = R.id.item_root_card,
            courseNameId = R.id.tv_course_name,
            courseTimeId = R.id.tv_course_time,
            coursePositionId = R.id.tv_course_position,
            courseTeacherId = R.id.tv_course_teacher
        )

        // 应用暗色布局文本与字体样式
        applyStyleForGroup(
            rv = rv,
            isDarkMode = isDarkForDarkId,
            seedColorLong = seedColorLong,
            fontScale = fontScale,
            isSoftGlass = isSoftGlass,
            rootCardId = R.id.item_root_card_dark,
            courseNameId = R.id.tv_course_name_dark,
            courseTimeId = R.id.tv_course_time_dark,
            coursePositionId = R.id.tv_course_position_dark,
            courseTeacherId = R.id.tv_course_teacher_dark
        )
    }

    /**
     * 设置样式组的文本颜色与动态字体缩放
     */
    private fun applyStyleForGroup(
        rv: RemoteViews,
        isDarkMode: Boolean,
        seedColorLong: Long?,
        fontScale: Float,
        isSoftGlass: Boolean,
        rootCardId: Int,
        courseNameId: Int,
        courseTimeId: Int,
        coursePositionId: Int,
        courseTeacherId: Int
    ) {
        val primaryTextColor: Int
        val secondaryTextColor: Int
        val hintTextColor: Int

        if (isSoftGlass) {
            SoftGlassWidgetStyleHelper.applyCoursePillBackground(rv, rootCardId, isDarkMode)
            val palette = SoftGlassWidgetStyleHelper.resolvePalette(isDarkMode, seedColorLong)
            primaryTextColor = palette.primaryTextColor
            secondaryTextColor = palette.secondaryTextColor
            hintTextColor = palette.hintTextColor
        } else if (seedColorLong == null) {
            val scheme = createMaterialKolorScheme(darkTheme = isDarkMode)
            primaryTextColor = scheme.onSurface.toArgb()
            secondaryTextColor = scheme.onSurfaceVariant.toArgb()
            hintTextColor = scheme.outline.toArgb()
        } else {
            val palette = SoftGlassWidgetStyleHelper.resolvePalette(isDarkMode, seedColorLong)
            primaryTextColor = palette.primaryTextColor
            secondaryTextColor = palette.secondaryTextColor
            hintTextColor = palette.hintTextColor
        }

        // 设置文本颜色
        rv.setTextColor(courseNameId, primaryTextColor)
        rv.setTextColor(coursePositionId, secondaryTextColor)
        rv.setTextColor(courseTimeId, secondaryTextColor)
        rv.setTextColor(courseTeacherId, hintTextColor)

        // 基础字体大小定义 (dp)
        val baseNameSize = 12f
        val basePositionSize = 10f
        val baseTimeSize = 10f
        val baseTeacherSize = 9f

        val effectiveScale = (if (fontScale > 0f) fontScale else 1.0f).coerceIn(0.8f, 1.35f)

        rv.setTextViewTextSize(courseNameId, TypedValue.COMPLEX_UNIT_DIP, baseNameSize * effectiveScale)
        rv.setTextViewTextSize(coursePositionId, TypedValue.COMPLEX_UNIT_DIP, basePositionSize * effectiveScale)
        rv.setTextViewTextSize(courseTimeId, TypedValue.COMPLEX_UNIT_DIP, baseTimeSize * effectiveScale)
        rv.setTextViewTextSize(courseTeacherId, TypedValue.COMPLEX_UNIT_DIP, baseTeacherSize * effectiveScale)
    }
}