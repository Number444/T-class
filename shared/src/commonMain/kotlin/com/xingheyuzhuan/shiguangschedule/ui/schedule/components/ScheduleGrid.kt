package com.xingheyuzhuan.shiguangschedule.ui.schedule.components

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.xingheyuzhuan.shiguangschedule.data.model.schedule_style.ScheduleModeProto
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.blur.Backdrop
import org.jetbrains.compose.resources.stringArrayResource
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.week_days_short_names
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

@Suppress("COMPOSE_APPLIER_CALL_MISMATCH")
@Composable
fun ScheduleGrid(
    state: ScheduleGridState,
    viewState: ScheduleGridViewState,
    actions: ScheduleGridActions,
    style: ScheduleGridStyleComposed,
    modifier: Modifier = Modifier,
    topContentPadding: Dp = 0.dp,
    bottomContentPadding: Dp = 0.dp,
    backdrop: Backdrop? = null,
) {
    val currentActions by rememberUpdatedState(actions)

    Box(modifier.fillMaxSize()) {
        val density = LocalDensity.current

        LaunchedEffect(viewState.mergedCourses, viewState.firstDayOfWeek, viewState.showWeekends) {
            val wasExpanded = state.expandedItem != null
            state.resetAllStates()
            if (wasExpanded) {
                currentActions.onHoldStateChanged(false)
            }
        }

        val pageTextColor = style.pageTextColor ?: MaterialTheme.colorScheme.onSurface
        val pageSubTextColor = pageTextColor.copy(alpha = 0.7f)
        val weekDaysArray = stringArrayResource(Res.array.week_days_short_names)
        val displayDays = remember(weekDaysArray, viewState.firstDayOfWeek, viewState.showWeekends) {
            val reorderedWeekDays = rearrangeDays(weekDaysArray.toList(), viewState.firstDayOfWeek)
            if (viewState.showWeekends) reorderedWeekDays else reorderedWeekDays.take(5)
        }

        val displayDaysCount = displayDays.size
        val is24HourMode = style.scheduleMode == ScheduleModeProto.TIME_24H_MODE
        val maxGridSections = if (is24HourMode) 24 else viewState.timeSlots.size

        val totalGridHeight = style.sectionHeight * maxGridSections
        val gridLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        val strokeWidthPx = 1f

        val singleSchedulables = remember(viewState.mergedCourses, viewState.firstDayOfWeek, viewState.showWeekends) {
            calculateSingleSchedulables(viewState.mergedCourses, viewState.firstDayOfWeek, viewState.showWeekends)
        }
        val sectionHeightPx = with(density) { style.sectionHeight.toPx() }

        val activeDragTimeState = remember(is24HourMode, maxGridSections, sectionHeightPx, state) {
            derivedStateOf {
                val expanded = state.expandedItem
                if (!is24HourMode || expanded == null || maxGridSections <= 0 || sectionHeightPx <= 0f) {
                    null
                } else {
                    val currentTargetSection = when {
                        state.isTopHandleDragging -> {
                            val minGap = 0.25f
                            val deltaSection = state.topHandleDragOffsetY / sectionHeightPx
                            var proposedStart = expanded.startSection + deltaSection
                            proposedStart = (proposedStart / 0.25f).roundToInt() * 0.25f
                            proposedStart.coerceIn(0f, (expanded.endSection - minGap).coerceAtLeast(0f))
                        }
                        state.isBottomHandleDragging -> {
                            val minGap = 0.25f
                            val deltaSection = state.bottomHandleDragOffsetY / sectionHeightPx
                            var proposedEnd = expanded.endSection + deltaSection
                            proposedEnd = (proposedEnd / 0.25f).roundToInt() * 0.25f
                            proposedEnd.coerceIn(
                                (expanded.startSection + minGap).coerceAtMost(maxGridSections.toFloat()),
                                maxGridSections.toFloat()
                            )
                        }
                        state.activeMoveIntent != null -> {
                            val moveIntent = state.activeMoveIntent!!
                            val duration = moveIntent.duration
                            var targetStart = moveIntent.initialStartSection + (state.bodyDragOffsetY / sectionHeightPx)
                            targetStart = (targetStart / 0.25f).roundToInt() * 0.25f
                            targetStart.coerceIn(0f, (maxGridSections - duration).coerceAtLeast(0f))
                        }
                        else -> null
                    }

                    if (currentTargetSection != null) {
                        if (currentTargetSection >= maxGridSections.toFloat()) {
                            (maxGridSections - 1) to "59"
                        } else {
                            val hour = kotlin.math.floor(currentTargetSection).toInt().coerceIn(0, maxGridSections - 1)
                            val minuteFraction = currentTargetSection - kotlin.math.floor(currentTargetSection)
                            val minute = (minuteFraction * 60).roundToInt() % 60
                            hour to minute.toString().padStart(2, '0')
                        }
                    } else {
                        null
                    }
                }
            }
        }
        val dragTimeProvider = remember(activeDragTimeState) { { activeDragTimeState.value } }
        val onTimeSlotClickedCallback = remember(currentActions) { { currentActions.onTimeSlotClicked() } }

        // 自动边缘滚动监测线程
        LaunchedEffect(state.isEditingActive) {
            if (state.isEditingActive) {
                while (true) {
                    val item = state.expandedItem ?: break
                    val threshold = with(density) { 40.dp.toPx() }
                    val scrollSpeed = with(density) { 8.dp.toPx() }

                    var relativeTop: Float? = null
                    var relativeBottom: Float? = null

                    if (state.activeMoveIntent != null) {
                        val currentTopInGrid = item.startSection * sectionHeightPx + state.bodyDragOffsetY
                        val currentBottomInGrid = item.endSection * sectionHeightPx + state.bodyDragOffsetY
                        relativeTop = currentTopInGrid - state.gridScrollState.value
                        relativeBottom = currentBottomInGrid - state.gridScrollState.value
                    } else if (state.isTopHandleDragging) {
                        val currentTopInGrid = item.startSection * sectionHeightPx + state.topHandleDragOffsetY
                        relativeTop = currentTopInGrid - state.gridScrollState.value
                    } else if (state.isBottomHandleDragging) {
                        val currentBottomInGrid = item.endSection * sectionHeightPx + state.bottomHandleDragOffsetY
                        relativeBottom = currentBottomInGrid - state.gridScrollState.value
                    }

                    var scrollAmount = 0f
                    if (relativeTop != null && relativeTop < threshold) {
                        if (state.gridScrollState.value > 0) {
                            scrollAmount = -scrollSpeed
                            if (state.gridScrollState.value + scrollAmount < 0) scrollAmount = -state.gridScrollState.value.toFloat()
                        }
                    } else if (relativeBottom != null && state.viewportHeightPx > 0f && relativeBottom > state.viewportHeightPx - threshold) {
                        val maxScroll = state.gridScrollState.maxValue
                        if (state.gridScrollState.value < maxScroll) {
                            scrollAmount = scrollSpeed
                            if (state.gridScrollState.value + scrollAmount > maxScroll) scrollAmount = (maxScroll - state.gridScrollState.value).toFloat()
                        }
                    }

                    if (scrollAmount != 0f) {
                        state.gridScrollState.scrollBy(scrollAmount)
                        if (state.activeMoveIntent != null) {
                            state.bodyDragOffsetY += scrollAmount
                        } else if (state.isTopHandleDragging) {
                            state.topHandleDragOffsetY += scrollAmount
                        } else if (state.isBottomHandleDragging) {
                            state.bottomHandleDragOffsetY += scrollAmount
                        }
                    }
                    delay(16.milliseconds)
                }
            }
        }

        Column(Modifier.fillMaxSize().padding(top = topContentPadding + 4.dp)) {
            DayHeader(
                style = style,
                displayDays = displayDays,
                dates = viewState.dates,
                currentYear = viewState.currentYear,
                currentWeek = viewState.currentWeek,
                todayIndex = viewState.todayIndex,
                lineColor = gridLineColor,
                textColor = pageTextColor,
                subTextColor = pageSubTextColor,
                strokeWidthPx = strokeWidthPx,
                backdrop = backdrop,
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { state.viewportHeightPx = it.height.toFloat() }
                    .verticalScroll(state = state.gridScrollState, enabled = state.expandedItem == null)
            ) {
                TimeColumn(
                    style = style,
                    timeSlots = viewState.timeSlots,
                    maxGridSections = maxGridSections,
                    is24HourMode = is24HourMode,
                    onTimeSlotClicked = onTimeSlotClickedCallback,
                    modifier = Modifier.height(totalGridHeight),
                    lineColor = gridLineColor,
                    currentSectionIndex = viewState.currentSectionIndex,
                    textColor = pageTextColor,
                    subTextColor = pageSubTextColor,
                    strokeWidthPx = strokeWidthPx,
                    backdrop = backdrop,
                    dragTimeProvider = dragTimeProvider,
                )

                Layout(
                    content = {
                        singleSchedulables.forEach { item ->
                            key(item.courseWrapper.course.id) {
                            val isExpanded = state.expandedItem != null && state.expandedItem?.parentBlock === item.parentBlock

                            Box(
                                modifier = Modifier
                                    .padding(style.courseBlockOuterPadding)
                                    .zIndex(if (isExpanded) 2f else 0f)
                                    .then(
                                        if (!isExpanded) {
                                            Modifier.pointerInput(item) {
                                                detectTapGestures(
                                                    onTap = { currentActions.onCourseBlockClicked(item.parentBlock) },
                                                    onLongPress = {
                                                        state.expandedItem = item
                                                        currentActions.onHoldStateChanged(true)
                                                    }
                                                )
                                            }
                                        } else {
                                            Modifier.pointerInput(item) {
                                                detectTapGestures(onTap = { state.resetAllStates(); currentActions.onHoldStateChanged(false) })
                                            }
                                        }
                                    )
                            ) {
                                CourseBlock(
                                    courseWrapper = item.courseWrapper,
                                    isVisualDemoted = item.parentBlock.isVisualDemoted,
                                    style = style,
                                    timeSlots = viewState.timeSlots,
                                    isFloating = isExpanded,
                                    modifier = if (isExpanded) {
                                        if (!item.parentBlock.isVisualDemoted) {
                                            Modifier.pointerInput(
                                                item,
                                                state.gridWidthPx,
                                                displayDaysCount,
                                                sectionHeightPx,
                                                viewState.firstDayOfWeek,
                                                maxGridSections,
                                                is24HourMode
                                            ) {
                                                detectDragGestures(
                                                    onDragStart = {
                                                        state.activeMoveIntent = CourseMoveIntent(item.parentBlock, item.parentBlock.day, item.startSection, item.endSection - item.startSection)
                                                        state.bodyDragOffsetX = 0f; state.bodyDragOffsetY = 0f
                                                    },
                                                    onDragEnd = {
                                                        val intent = state.activeMoveIntent
                                                        if (intent != null && state.gridWidthPx > 0f && displayDaysCount > 0 && sectionHeightPx > 0f) {
                                                            val cellWidth = state.gridWidthPx / displayDaysCount
                                                            val initialX = item.columnIndex * cellWidth
                                                            val currentAbsoluteX = initialX + state.bodyDragOffsetX
                                                            val blockWidth = cellWidth

                                                            val strictThresholdPx = with(density) { (-6.18).dp.toPx() }

                                                            val touchLeftEdge = currentAbsoluteX <= strictThresholdPx
                                                            val touchRightEdge = (currentAbsoluteX + blockWidth) >= (state.gridWidthPx - strictThresholdPx)

                                                            if (touchLeftEdge || touchRightEdge) {
                                                                currentActions.onInitiateFloatingMode(intent.parentBlock)
                                                                state.resetAllStates()
                                                                currentActions.onHoldStateChanged(false)
                                                            } else {
                                                                val deltaCols = (state.bodyDragOffsetX / cellWidth).roundToInt()
                                                                val targetDisplayIdx = (item.columnIndex + deltaCols).coerceIn(0, displayDaysCount - 1)
                                                                val targetDay = mapDisplayIndexToDay(targetDisplayIdx, viewState.firstDayOfWeek)
                                                                var targetStart = intent.initialStartSection + (state.bodyDragOffsetY / sectionHeightPx)
                                                                targetStart = if (is24HourMode) (targetStart / 0.25f).roundToInt() * 0.25f else targetStart.roundToInt().toFloat()
                                                                targetStart = targetStart.coerceIn(0f, (maxGridSections - intent.duration).coerceAtLeast(0f))
                                                                val targetEnd = targetStart + intent.duration

                                                                val isNoChange = targetDay == intent.parentBlock.day &&
                                                                    targetStart == intent.initialStartSection &&
                                                                    targetEnd == intent.initialStartSection + intent.duration

                                                                if (isNoChange) {
                                                                    state.activeMoveIntent = null
                                                                    state.bodyDragOffsetX = 0f
                                                                    state.bodyDragOffsetY = 0f
                                                                } else {
                                                                    val targetX = targetDisplayIdx * cellWidth
                                                                    state.bodyDragOffsetX = targetX - initialX
                                                                    state.bodyDragOffsetY = (targetStart - intent.initialStartSection) * sectionHeightPx
                                                                    currentActions.onCourseMovedWithinGrid(intent.parentBlock, targetDay, targetStart, targetEnd)
                                                                }
                                                            }
                                                        } else {
                                                            state.activeMoveIntent = null
                                                            state.bodyDragOffsetX = 0f
                                                            state.bodyDragOffsetY = 0f
                                                        }
                                                    },
                                                    onDragCancel = {
                                                        state.resetAllStates()
                                                        currentActions.onHoldStateChanged(false)
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        state.bodyDragOffsetX += dragAmount.x
                                                        state.bodyDragOffsetY += dragAmount.y
                                                    }
                                                )
                                            }
                                        } else {
                                            Modifier
                                        }
                                    } else Modifier
                                )

                                if (isExpanded && state.activeMoveIntent == null && !item.parentBlock.isVisualDemoted) {
                                    CourseEditHandles(
                                        onDragStart = { isTop ->
                                            if (isTop) {
                                                state.isTopHandleDragging = true
                                                state.isBottomHandleDragging = false
                                                state.topHandleDragOffsetY = 0f
                                            } else {
                                                state.isTopHandleDragging = false
                                                state.isBottomHandleDragging = true
                                                state.bottomHandleDragOffsetY = 0f
                                            }
                                        },
                                        onDragging = { deltaY ->
                                            if (sectionHeightPx <= 0f) return@CourseEditHandles
                                            if (state.isTopHandleDragging) {
                                                val minGap = if (is24HourMode) 0.25f else 1f
                                                val minAllowedDragUpY = -item.startSection * sectionHeightPx
                                                val maxAllowedDragY = (((item.endSection - item.startSection) - minGap) * sectionHeightPx)
                                                    .coerceAtLeast(minAllowedDragUpY)

                                                val tentativeOffsetY = (state.topHandleDragOffsetY + deltaY)
                                                    .coerceIn(minAllowedDragUpY, maxAllowedDragY)
                                                state.topHandleDragOffsetY = tentativeOffsetY
                                            } else if (state.isBottomHandleDragging) {
                                                val minGap = if (is24HourMode) 0.25f else 1f
                                                val maxAllowedDragDownY = (maxGridSections - item.endSection) * sectionHeightPx
                                                val maxAllowedDragUpY = (-(((item.endSection - item.startSection) - minGap) * sectionHeightPx))
                                                    .coerceAtMost(maxAllowedDragDownY)

                                                val tentativeOffsetY = (state.bottomHandleDragOffsetY + deltaY)
                                                    .coerceIn(maxAllowedDragUpY, maxAllowedDragDownY)
                                                state.bottomHandleDragOffsetY = tentativeOffsetY
                                            }
                                        },
                                        onDragEnd = {
                                            val currentItem = state.expandedItem
                                            val wasTop = state.isTopHandleDragging
                                            val wasBottom = state.isBottomHandleDragging
                                            state.isTopHandleDragging = false
                                            state.isBottomHandleDragging = false

                                            if (currentItem != null && sectionHeightPx > 0f) {
                                                val minGap = if (is24HourMode) 0.25f else 1f
                                                var finalStart = currentItem.startSection
                                                var finalEnd = currentItem.endSection

                                                if (wasTop) {
                                                    val deltaSection = state.topHandleDragOffsetY / sectionHeightPx
                                                    var proposedStart = currentItem.startSection + deltaSection
                                                    proposedStart = if (is24HourMode) (proposedStart / 0.25f).roundToInt() * 0.25f else proposedStart.roundToInt().toFloat()
                                                    finalStart = proposedStart.coerceIn(0f, (finalEnd - minGap).coerceAtLeast(0f))
                                                } else if (wasBottom) {
                                                    val deltaSection = state.bottomHandleDragOffsetY / sectionHeightPx
                                                    var proposedEnd = currentItem.endSection + deltaSection
                                                    proposedEnd = if (is24HourMode) (proposedEnd / 0.25f).roundToInt() * 0.25f else proposedEnd.roundToInt().toFloat()
                                                    finalEnd = proposedEnd.coerceIn((finalStart + minGap).coerceAtMost(maxGridSections.toFloat()), maxGridSections.toFloat())
                                                }
                                                if (finalStart != currentItem.startSection || finalEnd != currentItem.endSection) {
                                                    if (wasTop) {
                                                        state.topHandleDragOffsetY = (finalStart - currentItem.startSection) * sectionHeightPx
                                                    } else if (wasBottom) {
                                                        state.bottomHandleDragOffsetY = (finalEnd - currentItem.endSection) * sectionHeightPx
                                                    }
                                                    currentActions.onCourseTimeAdjusted(currentItem.parentBlock, finalStart, finalEnd)
                                                } else {
                                                    state.topHandleDragOffsetY = 0f
                                                    state.bottomHandleDragOffsetY = 0f
                                                }
                                            } else {
                                                state.topHandleDragOffsetY = 0f
                                                state.bottomHandleDragOffsetY = 0f
                                            }
                                        },
                                        onDragCancel = {
                                            state.isTopHandleDragging = false
                                            state.isBottomHandleDragging = false
                                            state.topHandleDragOffsetY = 0f
                                            state.bottomHandleDragOffsetY = 0f
                                        }
                                    )
                                }
                            }
                            }
                        }
                    },
                    modifier = Modifier
                        .height(totalGridHeight).weight(1f)
                        .onSizeChanged { state.gridWidthPx = it.width.toFloat() }
                        .drawBehind {
                            if (style.hideGridLines) return@drawBehind
                            val cellWidth = size.width / displayDaysCount
                            for (i in 1..displayDaysCount) {
                                val x = i * cellWidth
                                drawLine(gridLineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = strokeWidthPx)
                            }
                            for (i in 1..maxGridSections) {
                                val y = i * sectionHeightPx
                                drawLine(gridLineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = strokeWidthPx)
                            }
                        }
                        .pointerInput(displayDaysCount, sectionHeightPx, viewState.firstDayOfWeek, maxGridSections, is24HourMode, state.expandedItem) {
                            detectTapGestures { offset ->
                                if (state.expandedItem != null) {
                                    state.resetAllStates()
                                    currentActions.onHoldStateChanged(false)
                                    return@detectTapGestures
                                }
                                if (displayDaysCount <= 0 || maxGridSections <= 0 || sectionHeightPx <= 0f || size.width <= 0) {
                                    return@detectTapGestures
                                }
                                val dayIdx = (offset.x / (size.width / displayDaysCount)).toInt().coerceIn(0, displayDaysCount - 1)
                                val secIdx = (offset.y / sectionHeightPx).toInt().coerceIn(0, maxGridSections - 1)
                                currentActions.onGridCellClicked(
                                    mapDisplayIndexToDay(dayIdx, viewState.firstDayOfWeek),
                                    if (is24HourMode) secIdx else (secIdx + 1)
                                )
                            }
                        }
                ) { measurables, constraints ->
                    if (displayDaysCount <= 0) {
                        return@Layout layout(constraints.maxWidth, constraints.maxHeight) {}
                    }
                    val cellWidthFloat = constraints.maxWidth.toFloat() / displayDaysCount
                    val minGapPx = if (is24HourMode) 0f else with(density) { 30.dp.toPx() }

                    val placeables = measurables.mapIndexed { index, measurable ->
                        val item = singleSchedulables[index]
                        val isExpanded = state.expandedItem != null && state.expandedItem?.parentBlock === item.parentBlock

                        val originalHeightPx = ((item.endSection - item.startSection) * sectionHeightPx).roundToInt()

                        var calculatedHeightPx = originalHeightPx
                        if (isExpanded) {
                            if (state.isTopHandleDragging || state.topHandleDragOffsetY != 0f) {
                                calculatedHeightPx = (originalHeightPx - state.topHandleDragOffsetY.roundToInt()).coerceAtLeast(minGapPx.toInt())
                            } else if (state.isBottomHandleDragging || state.bottomHandleDragOffsetY != 0f) {
                                calculatedHeightPx = (originalHeightPx + state.bottomHandleDragOffsetY.roundToInt()).coerceAtLeast(minGapPx.toInt())
                            }
                        }

                        val colStart = item.columnIndex * cellWidthFloat
                        val colWidth = cellWidthFloat
                        val subCount = if (isExpanded) 1 else item.subColumnCount.coerceAtLeast(1)
                        val subIdx = if (isExpanded) 0 else item.subColumnIndex.coerceIn(0, subCount - 1)
                        val subStartPx = (colStart + subIdx * (colWidth / subCount)).roundToInt()
                        val subEndPx = (colStart + (subIdx + 1) * (colWidth / subCount)).roundToInt()

                        measurable.measure(
                            Constraints.fixed(
                                (subEndPx - subStartPx).coerceAtLeast(1),
                                calculatedHeightPx.coerceAtLeast(1)
                            )
                        )
                    }

                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeables.forEachIndexed { index, placeable ->
                            val item = singleSchedulables[index]
                            val isExpanded = state.expandedItem != null && state.expandedItem?.parentBlock === item.parentBlock
                            val isMoving = state.activeMoveIntent != null && state.activeMoveIntent?.parentBlock === item.parentBlock

                            val colStart = item.columnIndex * cellWidthFloat
                            val subCount = if (isExpanded) 1 else item.subColumnCount.coerceAtLeast(1)
                            val subIdx = if (isExpanded) 0 else item.subColumnIndex.coerceIn(0, subCount - 1)
                            val originalX = (colStart + subIdx * (cellWidthFloat / subCount)).roundToInt()
                            val originalY = (item.startSection * sectionHeightPx).roundToInt()

                            var xPosition = originalX
                            var yPosition = originalY

                            if (isMoving) {
                                val intent = state.activeMoveIntent
                                if (intent != null) {
                                    val intentOriginalX = colStart.roundToInt()
                                    val intentOriginalY = (intent.initialStartSection * sectionHeightPx).roundToInt()
                                    xPosition = (intentOriginalX + state.bodyDragOffsetX).roundToInt()
                                    yPosition = (intentOriginalY + state.bodyDragOffsetY).roundToInt()
                                }
                            } else if (isExpanded) {
                                if (state.isTopHandleDragging || state.topHandleDragOffsetY != 0f) {
                                    val originalHeightPx = ((item.endSection - item.startSection) * sectionHeightPx).roundToInt()
                                    yPosition = if (originalHeightPx - state.topHandleDragOffsetY >= minGapPx) {
                                        (originalY + state.topHandleDragOffsetY).roundToInt()
                                    } else {
                                        (originalY + (originalHeightPx - minGapPx)).roundToInt()
                                    }
                                }
                            }

                            placeable.placeRelative(xPosition, yPosition)
                        }
                    }
                }
                if (bottomContentPadding > 0.dp) {
                    Spacer(Modifier.height(totalGridHeight + bottomContentPadding))
                }
            }
        }
    }
}