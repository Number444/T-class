package com.xingheyuzhuan.shiguangschedule.widget.list_vertical

import android.content.Context
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.xingheyuzhuan.shiguangschedule.R
import com.xingheyuzhuan.shiguangschedule.widget.WidgetCourseProto
import com.xingheyuzhuan.shiguangschedule.widget.WidgetSnapshot
import com.xingheyuzhuan.shiguangschedule.widget.common.SoftGlassWidgetStyleHelper

object ListVerticalCourseItemRenderer {

    fun createCourseItemView(
        context: Context,
        snapshot: WidgetSnapshot,
        course: WidgetCourseProto
    ): RemoteViews {
        val itemRv = RemoteViews(context.packageName, R.layout.widget_item_course_list_node)

        // 1. 应用动态主题与缩放
        applyWidgetStyle(itemRv, snapshot)

        // 2. 设置课程名称
        itemRv.setTextViewText(R.id.tv_course_name, course.name)
        itemRv.setTextViewText(R.id.tv_course_name_dark, course.name)

        // 3. 设置时间
        val startTimeText = course.start_time.trim().take(5)
        val endTimeText = course.end_time.trim().take(5)

        if (startTimeText.isEmpty() && endTimeText.isEmpty()) {
            itemRv.setViewVisibility(R.id.container_time_vertical, View.GONE)
            itemRv.setViewVisibility(R.id.container_time_vertical_dark, View.GONE)
        } else {
            itemRv.setViewVisibility(R.id.container_time_vertical, View.VISIBLE)
            itemRv.setViewVisibility(R.id.container_time_vertical_dark, View.VISIBLE)

            itemRv.setTextViewText(R.id.tv_course_start_time, startTimeText)
            itemRv.setTextViewText(R.id.tv_course_start_time_dark, startTimeText)
            itemRv.setViewVisibility(R.id.tv_course_start_time, if (startTimeText.isEmpty()) View.GONE else View.VISIBLE)
            itemRv.setViewVisibility(R.id.tv_course_start_time_dark, if (startTimeText.isEmpty()) View.GONE else View.VISIBLE)

            itemRv.setTextViewText(R.id.tv_course_end_time, endTimeText)
            itemRv.setTextViewText(R.id.tv_course_end_time_dark, endTimeText)
            itemRv.setViewVisibility(R.id.tv_course_end_time, if (endTimeText.isEmpty()) View.GONE else View.VISIBLE)
            itemRv.setViewVisibility(R.id.tv_course_end_time_dark, if (endTimeText.isEmpty()) View.GONE else View.VISIBLE)
        }

        // 4. 地点隐藏控制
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

        // 5. 教师隐藏控制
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

        // 6. 指示条着色
        val colorPair = snapshot.style?.course_color_maps?.getOrNull(course.color_int)
        val (isDarkForLightId, isDarkForDarkId) = SoftGlassWidgetStyleHelper.resolveDualTreeDarkFlags(
            snapshot.style?.widget_style?.theme_mode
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

    private fun applyWidgetStyle(rv: RemoteViews, snapshot: WidgetSnapshot) {
        val widgetStyle = snapshot.style?.widget_style
        val fontScale: Float = widgetStyle?.font_scale ?: 1.0f
        val seedColorLong = widgetStyle?.seed_color
        val (isDarkForLightId, isDarkForDarkId) = SoftGlassWidgetStyleHelper.resolveDualTreeDarkFlags(
            widgetStyle?.theme_mode
        )

        applyStyleForGroup(
            rv, isDarkForLightId, seedColorLong, fontScale,
            R.id.item_root_course,
            R.id.tv_course_name, R.id.tv_course_start_time, R.id.tv_course_end_time, R.id.tv_course_position, R.id.tv_course_teacher
        )

        applyStyleForGroup(
            rv, isDarkForDarkId, seedColorLong, fontScale,
            R.id.item_root_course_dark,
            R.id.tv_course_name_dark, R.id.tv_course_start_time_dark, R.id.tv_course_end_time_dark, R.id.tv_course_position_dark, R.id.tv_course_teacher_dark
        )
    }

    private fun applyStyleForGroup(
        rv: RemoteViews, isDarkMode: Boolean, seedColorLong: Long?, fontScale: Float,
        itemRootId: Int,
        courseNameId: Int, startTimeId: Int, endTimeId: Int, coursePositionId: Int, courseTeacherId: Int
    ) {
        SoftGlassWidgetStyleHelper.applyCoursePillBackground(rv, itemRootId, isDarkMode)
        val palette = SoftGlassWidgetStyleHelper.resolvePalette(isDarkMode, seedColorLong)

        rv.setTextColor(courseNameId, palette.primaryTextColor)
        rv.setTextColor(startTimeId, palette.primaryTextColor)
        rv.setTextColor(endTimeId, palette.secondaryTextColor)
        rv.setTextColor(coursePositionId, palette.secondaryTextColor)
        rv.setTextColor(courseTeacherId, palette.hintTextColor)

        val baseNameSize = 13f
        val baseTimeSize = 10.5f
        val basePositionSize = 10f
        val baseTeacherSize = 9f
        val scale = (if (fontScale > 0f) fontScale else 1.0f).coerceIn(0.8f, 1.4f)

        rv.setTextViewTextSize(courseNameId, TypedValue.COMPLEX_UNIT_DIP, baseNameSize * scale)
        rv.setTextViewTextSize(startTimeId, TypedValue.COMPLEX_UNIT_DIP, baseTimeSize * scale)
        rv.setTextViewTextSize(endTimeId, TypedValue.COMPLEX_UNIT_DIP, baseTimeSize * scale)
        rv.setTextViewTextSize(coursePositionId, TypedValue.COMPLEX_UNIT_DIP, basePositionSize * scale)
        rv.setTextViewTextSize(courseTeacherId, TypedValue.COMPLEX_UNIT_DIP, baseTeacherSize * scale)
    }
}