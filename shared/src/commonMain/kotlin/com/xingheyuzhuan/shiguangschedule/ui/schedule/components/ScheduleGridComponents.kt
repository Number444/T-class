package com.xingheyuzhuan.shiguangschedule.ui.schedule.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.xingheyuzhuan.shiguangschedule.data.db.main.CourseWithWeeks
import com.xingheyuzhuan.shiguangschedule.data.db.main.TimeSlot
import com.xingheyuzhuan.shiguangschedule.ui.schedule.model.MergedCourseBlock
import com.xingheyuzhuan.shiguangschedule.ui.theme.LocalIsDarkTheme
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.time.Clock

/**
 * 课表项统一调度接口
 */
@Immutable
interface ISingleSchedulable {
    val columnIndex: Int
    val subColumnIndex: Int
    val subColumnCount: Int
    val startSection: Float
    val endSection: Float
    val courseWrapper: CourseWithWeeks
    val parentBlock: MergedCourseBlock
}

@Immutable
data class SingleSchedulable(
    override val columnIndex: Int,
    override val subColumnIndex: Int,
    override val subColumnCount: Int,
    override val startSection: Float,
    override val endSection: Float,
    override val courseWrapper: CourseWithWeeks,
    override val parentBlock: MergedCourseBlock
) : ISingleSchedulable

/**
 * 核心设计：移动意图（Move Intent）
 */
@Immutable
data class CourseMoveIntent(
    val parentBlock: MergedCourseBlock,     // 原始被拖拽的块
    val initialDay: Int,                   // 拖拽前是周几 (1..7)
    val initialStartSection: Float,        // 拖拽前的起始节次/时间
    val duration: Float                    // 课程跨越的时间/节次长度 (end - start)
)

/**
 * 1. 数据收拢：外部向课表传递的纯展示数据与基础配置
 */
@Immutable
data class ScheduleGridViewState(
    val dates: List<String>,
    val currentYear: String,
    val currentWeek: String? = null,
    val timeSlots: List<TimeSlot>,
    val mergedCourses: List<MergedCourseBlock>,
    val showWeekends: Boolean,
    val todayIndex: Int,
    val firstDayOfWeek: Int,
    val currentSectionIndex: Int = -1
)

/**
 * 2. 动作收拢：外部业务逻辑响应的交互回调接口
 */
@Stable
interface ScheduleGridActions {
    fun onCourseBlockClicked(block: MergedCourseBlock)
    fun onGridCellClicked(day: Int, section: Int)
    fun onTimeSlotClicked()
    fun onHoldStateChanged(isHolding: Boolean) {}
    fun onCourseMovedWithinGrid(block: MergedCourseBlock, newDay: Int, newStartSection: Float, newEndSection: Float) {}
    fun onCourseTimeAdjusted(block: MergedCourseBlock, newStart: Float, newEnd: Float) {}
    fun onInitiateFloatingMode(block: MergedCourseBlock) {}
}

/**
 * 3. 运行状态收拢：课表内部手势运行时的临时状态管理类
 */
@Stable
class ScheduleGridState(
    val gridScrollState: ScrollState
) {
    var expandedItem by mutableStateOf<ISingleSchedulable?>(null)

    var activeMoveIntent by mutableStateOf<CourseMoveIntent?>(null)
    var bodyDragOffsetX by mutableStateOf(0f)
    var bodyDragOffsetY by mutableStateOf(0f)

    var isTopHandleDragging by mutableStateOf(false)
    var isBottomHandleDragging by mutableStateOf(false)

    var topHandleDragOffsetY by mutableStateOf(0f)
    var bottomHandleDragOffsetY by mutableStateOf(0f)

    var gridWidthPx by mutableStateOf(0f)
    var viewportHeightPx by mutableStateOf(0f)

    val isEditingActive: Boolean
        get() = expandedItem != null && (activeMoveIntent != null || isTopHandleDragging || isBottomHandleDragging)

    fun resetAllStates() {
        expandedItem = null
        activeMoveIntent = null
        isTopHandleDragging = false
        isBottomHandleDragging = false
        topHandleDragOffsetY = 0f
        bottomHandleDragOffsetY = 0f
        bodyDragOffsetX = 0f
        bodyDragOffsetY = 0f
    }
}

/**
 * 方便在 Composable 中创建并记住 ScheduleGridState 实例的快捷函数
 */
@Composable
fun rememberScheduleGridState(
    gridScrollState: ScrollState = rememberScrollState()
): ScheduleGridState {
    return remember(gridScrollState) {
        ScheduleGridState(gridScrollState)
    }
}

/**
 * 课表顶部日期/星期标头组件
 */
@Composable
fun DayHeader(
    style: ScheduleGridStyleComposed,
    displayDays: List<String>,
    dates: List<String>,
    currentYear: String,
    currentWeek: String?,
    todayIndex: Int,
    lineColor: Color,
    textColor: Color,
    subTextColor: Color,
    strokeWidthPx: Float,
    backdrop: Backdrop? = null,
) {
    val isDark = LocalIsDarkTheme.current
    val glassMaterial = GlassTopAppBarDefaults.buttonMaterial()
    val glassStroke = GlassTopAppBarDefaults.buttonStroke()
    val fallbackFill = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.65f)
    val todayOverlayFill = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.075f)
    val todayOverlayStroke = if (isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.85f)

    BoxWithConstraints(Modifier.fillMaxWidth().height(style.dayHeaderHeight)) {
        val shouldShowDate = !style.hideDateUnderDay && maxHeight >= 42.dp
        val cornerWidth = (style.timeColumnWidth - 2.dp).coerceAtLeast(20.dp)
        val cornerHeight = (style.dayHeaderHeight - 6.dp).coerceAtLeast(24.dp)
        val cornerRadius = 12.dp.coerceAtMost(minOf(cornerWidth, cornerHeight) / 2)
        val headerCapsuleRadius = ((style.dayHeaderHeight - 6.dp).coerceAtLeast(20.dp)) / 2
        val todayCircleSize = (style.dayHeaderHeight + 2.dp).coerceAtLeast(32.dp)

        Row(Modifier.fillMaxSize()) {
            // 左上角年份/周次：圆角方形（Squircle）磨砂玻璃底层遮罩，稳稳包住年份与周次
            Box(
                modifier = Modifier
                    .width(style.timeColumnWidth)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = cornerWidth, height = cornerHeight)
                        .then(
                            if (backdrop != null) {
                                Modifier.glassPanel(
                                    backdrop = backdrop,
                                    shape = GlassShape(cornerRadius),
                                    material = glassMaterial,
                                    stroke = glassStroke,
                                    shadow = GlassShadows.Regular,
                                    shading = false,
                                )
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(cornerRadius))
                                    .background(fallbackFill)
                            }
                        )
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = currentYear,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = subTextColor,
                        style = TextStyle.Default
                    )

                    if (!currentWeek.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = currentWeek,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Normal,
                            color = subTextColor,
                            style = TextStyle.Default
                        )
                    }
                }
            }

            // 上方星期/日期栏：底层兄弟 Box 绘自适应横向胶囊，上层 Row 保持 0.0dp 列对齐
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(horizontal = 2.dp, vertical = 3.dp)
                        .then(
                            if (backdrop != null) {
                                Modifier.glassPanel(
                                    backdrop = backdrop,
                                    shape = GlassShape(headerCapsuleRadius),
                                    material = glassMaterial,
                                    stroke = glassStroke,
                                    shadow = GlassShadows.Regular,
                                    shading = false,
                                )
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(headerCapsuleRadius))
                                    .background(fallbackFill)
                            }
                        )
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    displayDays.forEachIndexed { index, day ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (index == todayIndex) {
                                Box(
                                    modifier = Modifier
                                        .requiredSize(todayCircleSize)
                                        .then(
                                            if (backdrop != null) {
                                                Modifier.glassPanel(
                                                    backdrop = backdrop,
                                                    shape = GlassShape(todayCircleSize / 2),
                                                    material = glassMaterial,
                                                    stroke = glassStroke,
                                                    shadow = GlassShadows.Regular,
                                                    shading = false,
                                                )
                                            } else {
                                                Modifier
                                                    .clip(CircleShape)
                                                    .background(todayOverlayFill)
                                                    .border(0.75.dp, todayOverlayStroke, CircleShape)
                                            }
                                        )
                                        .clip(CircleShape)
                                        .background(todayOverlayFill)
                                )
                            }

                            val isToday = index == todayIndex
                            val dayTextColor = if (isToday && style.pageTextColor == null) {
                                MiuixTheme.colorScheme.primary
                            } else {
                                textColor
                            }
                            val daySubTextColor = if (isToday && style.pageTextColor == null) {
                                MiuixTheme.colorScheme.primary.copy(alpha = 0.85f)
                            } else {
                                subTextColor
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .padding(vertical = 1.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = day,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = dayTextColor,
                                    maxLines = 1,
                                    style = TextStyle(
                                        lineHeight = 16.sp
                                    )
                                )

                                if (shouldShowDate && dates.size > index) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = dates[index],
                                        fontSize = 10.sp,
                                        fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                                        color = daySubTextColor,
                                        maxLines = 1,
                                        style = TextStyle(
                                            lineHeight = 12.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 课表左侧时间轴/节次轴组件
 */
@Composable
fun TimeColumn(
    style: ScheduleGridStyleComposed,
    timeSlots: List<TimeSlot>,
    maxGridSections: Int,
    is24HourMode: Boolean,
    onTimeSlotClicked: () -> Unit,
    modifier: Modifier,
    lineColor: Color,
    currentSectionIndex: Int = -1,
    textColor: Color,
    subTextColor: Color,
    strokeWidthPx: Float,
    activeDragHour: Int? = null,
    activeDragMinuteStr: String? = null,
    backdrop: Backdrop? = null,
    dragTimeProvider: (() -> Pair<Int, String>?)? = null,
) {
    val isDark = LocalIsDarkTheme.current
    val glassMaterial = GlassTopAppBarDefaults.buttonMaterial()
    val glassStroke = GlassTopAppBarDefaults.buttonStroke()
    val fallbackFill = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.65f)
    val activeSlotFill = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.065f)
    val capsuleWidth = (style.timeColumnWidth - 4.dp).coerceAtLeast(14.dp)
    val capsuleRadius = 12.dp.coerceAtMost(capsuleWidth / 2)

    val currentHour = remember {
        try {
            Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).hour
        } catch (e: Exception) {
            -1
        }
    }

    Box(modifier.width(style.timeColumnWidth)) {
        // 底层自适应纵向磨砂玻璃圆角长条（收小底端圆角防 20:35 削角，与上层 0.0dp 行对齐）
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 2.dp, vertical = 0.dp)
                .then(
                    if (backdrop != null) {
                        Modifier.glassPanel(
                            backdrop = backdrop,
                            shape = GlassShape(capsuleRadius),
                            material = glassMaterial,
                            stroke = glassStroke,
                            shadow = GlassShadows.Regular,
                            shading = false,
                        )
                    } else {
                        Modifier
                            .clip(RoundedCornerShape(capsuleRadius))
                            .background(fallbackFill)
                    }
                )
        )

        Column(Modifier.fillMaxSize()) {
            for (index in 0 until maxGridSections) {
                val isCurrentHourActive = if (is24HourMode) {
                    currentHour == index && currentSectionIndex != -1
                } else {
                    index + 1 == currentSectionIndex
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(style.sectionHeight)
                        .clickable { onTimeSlotClicked() },
                    contentAlignment = if (is24HourMode) Alignment.TopCenter else Alignment.Center
                ) {
                    if (isCurrentHourActive) {
                        val activeRadius = 14.dp.coerceAtMost(style.timeColumnWidth / 2)
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .requiredWidth(style.timeColumnWidth + 2.dp)
                                .padding(vertical = 1.dp)
                                .then(
                                    if (backdrop != null) {
                                        Modifier.glassPanel(
                                            backdrop = backdrop,
                                            shape = GlassShape(activeRadius),
                                            material = glassMaterial,
                                            stroke = glassStroke,
                                            shadow = GlassShadows.Regular,
                                            shading = false,
                                        )
                                    } else {
                                        Modifier
                                            .clip(RoundedCornerShape(activeRadius))
                                            .background(activeSlotFill)
                                    }
                                )
                                .clip(RoundedCornerShape(activeRadius))
                                .background(activeSlotFill)
                        )
                    }

                    val h = maxHeight
                    if (is24HourMode) {
                        DragTimeCellOverlay(
                            index = index,
                            heightIsCompact = h < 32.dp,
                            activeDragHour = activeDragHour,
                            activeDragMinuteStr = activeDragMinuteStr,
                            dragTimeProvider = dragTimeProvider,
                            modifier = Modifier.matchParentSize()
                        )
                    }

                    val activeTextColor = if (isCurrentHourActive && style.pageTextColor == null) {
                        MiuixTheme.colorScheme.primary
                    } else if (isCurrentHourActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        textColor
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = if (is24HourMode) Arrangement.Top else Arrangement.Center,
                        modifier = Modifier
                            .padding(horizontal = 1.dp)
                            .then(if (is24HourMode) Modifier.offset(y = (-7).dp) else Modifier)
                    ) {
                        if (is24HourMode) {
                            val formatHourStr = "${index.toString().padStart(2, '0')}:00"
                            Text(
                                text = formatHourStr,
                                fontSize = if (h < 32.dp) 11.sp else 12.sp,
                                fontWeight = if (isCurrentHourActive) FontWeight.Bold else FontWeight.Medium,
                                color = activeTextColor
                            )
                        } else {
                            val slot = timeSlots.getOrNull(index)
                            if (slot != null) {
                                Text(
                                    text = slot.alias ?: slot.number.toString(),
                                    fontSize = if (h < 32.dp) 11.sp else 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = activeTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!style.hideSectionTime) {
                                    when {
                                        h >= 52.dp -> {
                                            Spacer(Modifier.height(2.dp))
                                            TimeText(slot.startTime, subTextColor)
                                            TimeText(slot.endTime, subTextColor)
                                        }
                                        h >= 38.dp -> {
                                            Text(text = "${slot.startTime}-${slot.endTime}", fontSize = 8.sp, color = subTextColor, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 课表编辑状态下的拉伸手柄（上下边界调整）
 */
@Composable
fun BoxScope.CourseEditHandles(
    onDragStart: (isTop: Boolean) -> Unit,
    onDragging: (deltaY: Float) -> Unit,
    onDragEnd: () -> Unit
) {
    val handleBoxSize = 32.dp

    Box(
        modifier = Modifier
            .align(Alignment.TopStart)
            .offset(x = (-16).dp, y = (-16).dp)
            .size(handleBoxSize)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { onDragStart(true) },
                    onDragEnd = { onDragEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragging(dragAmount.y)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        EditHandleDot()
    }

    Box(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .offset(x = 16.dp, y = 16.dp)
            .size(handleBoxSize)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { onDragStart(false) },
                    onDragEnd = { onDragEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragging(dragAmount.y)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        EditHandleDot()
    }
}

@Composable
private fun DragTimeCellOverlay(
    index: Int,
    heightIsCompact: Boolean,
    activeDragHour: Int?,
    activeDragMinuteStr: String?,
    dragTimeProvider: (() -> Pair<Int, String>?)?,
    modifier: Modifier = Modifier
) {
    val dragPair = dragTimeProvider?.invoke()
    val hour = dragPair?.first ?: activeDragHour
    val minuteStr = dragPair?.second ?: activeDragMinuteStr
    if (minuteStr != null && index == hour) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(MiuixTheme.colorScheme.primary)
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ":$minuteStr",
                    fontSize = if (heightIsCompact) 10.sp else 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun EditHandleDot() {
    Box(
        modifier = Modifier
            .size(14.dp)
            .shadow(2.dp, CircleShape, clip = false)
            .background(Color.White, CircleShape)
            .padding(2.dp)
            .background(MiuixTheme.colorScheme.primary, CircleShape)
    )
}

@Composable
fun TimeText(text: String, color: Color) {
    Text(text = text, fontSize = 9.sp, color = color, maxLines = 1, style = TextStyle(lineHeight = 1.em))
}

/**
 * 计算扁平化的可调度项列表
 */
fun calculateSingleSchedulables(
    mergedCourses: List<MergedCourseBlock>,
    firstDayOfWeek: Int,
    showWeekends: Boolean
): List<ISingleSchedulable> {
    val list = mutableListOf<ISingleSchedulable>()
    mergedCourses.forEach { block ->
        val displayIdx = mapDayToDisplayIndex(block.day, firstDayOfWeek, showWeekends)
        if (displayIdx != -1) {
            val layoutInfo = block.nonActiveRanges.firstOrNull() ?: (0f to 1f)
            block.courses.firstOrNull()?.let { course ->
                list.add(
                    SingleSchedulable(
                        columnIndex = displayIdx,
                        subColumnIndex = layoutInfo.first.toInt(),
                        subColumnCount = layoutInfo.second.toInt(),
                        startSection = block.startSection,
                        endSection = block.endSection,
                        courseWrapper = course,
                        parentBlock = block.copy(courses = listOf(course))
                    )
                )
            }
        }
    }
    return list
}

fun rearrangeDays(originalDays: List<String>, firstDayOfWeek: Int): List<String> {
    val startIndex = (firstDayOfWeek - 1).coerceIn(0, 6)
    return originalDays.subList(startIndex, originalDays.size) + originalDays.subList(0, startIndex)
}

fun mapDayToDisplayIndex(courseDay: Int, firstDayOfWeek: Int, showWeekends: Boolean): Int {
    val idx = (courseDay - firstDayOfWeek + 7) % 7
    return if (idx >= if (showWeekends) 7 else 5) -1 else idx
}

fun mapDisplayIndexToDay(idx: Int, firstDayOfWeek: Int): Int = (firstDayOfWeek - 1 + idx) % 7 + 1