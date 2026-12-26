package com.xingheyuzhuan.shiguangschedule.ui.schedule.util

import com.xingheyuzhuan.shiguangschedule.data.db.main.CourseWithWeeks
import com.xingheyuzhuan.shiguangschedule.data.db.main.TimeSlot
import com.xingheyuzhuan.shiguangschedule.data.model.schedule_style.ScheduleModeProto
import com.xingheyuzhuan.shiguangschedule.ui.schedule.model.MergedCourseBlock
import com.xingheyuzhuan.shiguangschedule.ui.schedule.model.NormalizedCourse
import kotlinx.datetime.LocalTime
import kotlin.math.roundToInt

object CourseMergeUtils {

    private data class ParsedSlot(
        val slot: TimeSlot,
        val start: LocalTime,
        val end: LocalTime
    )

    /**
     * 核心统一时间换算器：将任意 [LocalTime] 转化为网格上的 Float 纵坐标
     * @return 距离网格最顶部的浮点偏置量（1.0f 代表第 1 个格子的顶部起点）
     */
    fun timeToGridScale(
        time: LocalTime,
        timeSlots: List<TimeSlot>,
        mode: ScheduleModeProto
    ): Float {
        if (mode == ScheduleModeProto.TIME_24H_MODE) {
            val currentMinutes = time.hour * 60 + time.minute
            return 1.0f + (currentMinutes.toFloat() / 60f)
        }
        val parsedSlots = parseAndSortSlots(timeSlots)
        return timeToGridScaleSectionMode(time, parsedSlots)
    }

    private fun parseAndSortSlots(timeSlots: List<TimeSlot>): List<ParsedSlot> {
        if (timeSlots.isEmpty()) return emptyList()
        return timeSlots
            .sortedBy { it.number }
            .mapNotNull { slot ->
                runCatching {
                    ParsedSlot(
                        slot = slot,
                        start = LocalTime.parse(slot.startTime.trim()),
                        end = LocalTime.parse(slot.endTime.trim())
                    )
                }.getOrNull()
            }
    }

    private fun timeToGridScaleSectionMode(
        time: LocalTime,
        sortedSlots: List<ParsedSlot>
    ): Float {
        if (sortedSlots.isEmpty()) return 1.0f

        val firstSlotStart = sortedSlots.first().start
        val lastSlotEnd = sortedSlots.last().end

        if (time <= firstSlotStart) return 1.0f
        if (time >= lastSlotEnd) return (sortedSlots.size + 1).toFloat()

        val currentSlot = sortedSlots.find { time in it.start..it.end }
        if (currentSlot != null) {
            val duration = (currentSlot.end.toSecondOfDay() - currentSlot.start.toSecondOfDay()) / 60
            val safeDuration = if (duration <= 0) 1 else duration
            val elapsedMinutes = (time.toSecondOfDay() - currentSlot.start.toSecondOfDay()) / 60
            return currentSlot.slot.number.toFloat() + (elapsedMinutes.toFloat() / safeDuration)
        }

        val nextSlot = sortedSlots.find { it.start > time }
        return nextSlot?.slot?.number?.toFloat() ?: (sortedSlots.size + 1).toFloat()
    }

    /**
     * 反向坐标时间换算器
     * 将 Layout 的浮点偏移量 (0f..maxSection) 完美逆向转换为真实的物理 LocalTime
     */
    fun gridScaleToTime(
        gridSection: Float,
        timeSlots: List<TimeSlot>,
        mode: ScheduleModeProto
    ): LocalTime {
        return when (mode) {
            ScheduleModeProto.TIME_24H_MODE -> {
                val totalMinutes = (gridSection * 60f).roundToInt().coerceIn(0, 24 * 60 - 1)
                val hour = totalMinutes / 60
                val minute = totalMinutes % 60
                LocalTime(hour, minute)
            }
            ScheduleModeProto.SECTION_MODE -> {
                val sortedSlots = parseAndSortSlots(timeSlots)
                if (sortedSlots.isEmpty()) return LocalTime(8, 0)

                val targetScale = gridSection + 1.0f
                val integerPart = targetScale.toInt()
                val fraction = targetScale - integerPart

                val matchedSlot = sortedSlots.find { it.slot.number == integerPart }
                if (matchedSlot != null) {
                    val totalDuration = ((matchedSlot.end.toSecondOfDay() - matchedSlot.start.toSecondOfDay()) / 60)
                        .coerceAtLeast(0)
                    val addedMinutes = (fraction * totalDuration).roundToInt()
                    val totalSeconds = matchedSlot.start.toSecondOfDay() + addedMinutes * 60
                    val finalHour = ((totalSeconds / 3600) % 24 + 24) % 24
                    val finalMinute = ((totalSeconds % 3600) / 60 + 60) % 60
                    LocalTime(finalHour, finalMinute)
                } else {
                    if (integerPart < sortedSlots.first().slot.number) {
                        sortedSlots.first().start
                    } else {
                        sortedSlots.last().end
                    }
                }
            }
        }
    }

    /**
     * 无损展平排版调度引擎
     */
    fun mergeCourses(
        courses: List<CourseWithWeeks>,
        timeSlots: List<TimeSlot>,
        currentWeek: Int,
        mode: ScheduleModeProto = ScheduleModeProto.SECTION_MODE
    ): List<MergedCourseBlock> {
        if (timeSlots.isEmpty() && mode == ScheduleModeProto.SECTION_MODE) return emptyList()

        val parsedSlots = if (mode == ScheduleModeProto.SECTION_MODE) parseAndSortSlots(timeSlots) else emptyList()
        if (mode == ScheduleModeProto.SECTION_MODE && parsedSlots.isEmpty()) return emptyList()

        val slotByNumber = if (mode == ScheduleModeProto.SECTION_MODE) {
            parsedSlots.associateBy { it.slot.number }
        } else {
            timeSlots.associateBy { it.number }.mapValues { (_, slot) ->
                runCatching {
                    ParsedSlot(
                        slot = slot,
                        start = LocalTime.parse(slot.startTime.trim()),
                        end = LocalTime.parse(slot.endTime.trim())
                    )
                }.getOrNull()
            }
        }

        val maxSection = if (mode == ScheduleModeProto.TIME_24H_MODE) 24f else parsedSlots.size.toFloat()
        val limit = maxSection + 1.0f
        val minSafeHeight = if (mode == ScheduleModeProto.TIME_24H_MODE) 0.1f else 0.3f

        val normalizedList = courses.mapNotNull { cw ->
            try {
                val c = cw.course

                val (sTime, eTime) = if (c.isCustomTime) {
                    LocalTime.parse((c.customStartTime ?: return@mapNotNull null).trim()) to
                        LocalTime.parse((c.customEndTime ?: return@mapNotNull null).trim())
                } else {
                    val startSlot = slotByNumber[c.startSection ?: return@mapNotNull null] ?: return@mapNotNull null
                    val endSlot = slotByNumber[c.endSection ?: return@mapNotNull null] ?: return@mapNotNull null
                    startSlot.start to endSlot.end
                }

                val s = if (mode == ScheduleModeProto.TIME_24H_MODE) {
                    1.0f + ((sTime.hour * 60 + sTime.minute).toFloat() / 60f)
                } else {
                    timeToGridScaleSectionMode(sTime, parsedSlots)
                }
                val e = if (mode == ScheduleModeProto.TIME_24H_MODE) {
                    1.0f + ((eTime.hour * 60 + eTime.minute).toFloat() / 60f)
                } else {
                    timeToGridScaleSectionMode(eTime, parsedSlots)
                }

                var finalStart = s
                var finalEnd = if (e < s) s + minSafeHeight else e
                if (finalStart >= limit) {
                    finalEnd = limit
                    finalStart = (limit - minSafeHeight).coerceAtLeast(1.0f)
                } else if (finalEnd <= 1.0f) {
                    finalStart = 1.0f
                    finalEnd = (1.0f + minSafeHeight).coerceAtMost(limit)
                }

                if (finalEnd - finalStart < minSafeHeight) {
                    if (finalStart + minSafeHeight <= limit) {
                        finalEnd = finalStart + minSafeHeight
                    } else {
                        finalEnd = limit
                        finalStart = (limit - minSafeHeight).coerceAtLeast(1.0f)
                    }
                }

                val clampedStart = finalStart.coerceIn(1.0f, (limit - minSafeHeight).coerceAtLeast(1.0f))
                val clampedEnd = finalEnd.coerceIn((clampedStart + minSafeHeight).coerceAtMost(limit), limit)

                NormalizedCourse(cw, clampedStart, clampedEnd)
            } catch (_: Exception) {
                null
            }
        }

        val result = mutableListOf<MergedCourseBlock>()

        normalizedList.groupBy { it.raw.course.day }.forEach { (day, dailyCourses) ->
            if (dailyCourses.isEmpty()) return@forEach

            val sorted = dailyCourses.sortedWith(
                compareBy<NormalizedCourse> { it.start }.thenByDescending { it.end - it.start }
            )

            val currentClusters = mutableListOf<MutableList<NormalizedCourse>>()

            for (item in sorted) {
                val targetCluster = currentClusters.find { cluster ->
                    cluster.any { existing ->
                        item.start < existing.end - 0.01f && item.end > existing.start + 0.01f
                    }
                }
                if (targetCluster != null) {
                    targetCluster.add(item)
                } else {
                    currentClusters.add(mutableListOf(item))
                }
            }

            for (cluster in currentClusters) {
                val columnEnds = mutableListOf<Float>()
                val itemToColumnIndex = mutableMapOf<NormalizedCourse, Int>()

                for (item in cluster) {
                    var assignedIndex = -1
                    for (i in columnEnds.indices) {
                        if (columnEnds[i] <= item.start + 0.01f) {
                            assignedIndex = i
                            columnEnds[i] = item.end
                            break
                        }
                    }
                    if (assignedIndex == -1) {
                        columnEnds.add(item.end)
                        assignedIndex = columnEnds.size - 1
                    }
                    itemToColumnIndex[item] = assignedIndex
                }

                val sortedClusterCourses = cluster.sortedWith(
                    compareBy<NormalizedCourse> { it.start }
                        .thenBy { itemToColumnIndex[it] ?: 0 }
                ).map { it.raw }

                val totalSubColumns = columnEnds.size

                for (item in cluster) {
                    val cw = item.raw
                    val isCurrentWeekActive = cw.weeks.any { it.weekNumber == currentWeek }
                    val myColumnIndex = itemToColumnIndex[item] ?: 0

                    result.add(
                        MergedCourseBlock(
                            day = day,
                            startSection = (item.start - 1f).coerceIn(0f, maxSection),
                            endSection = (item.end - 1f).coerceIn(0f, maxSection),
                            courses = listOf(cw),
                            needsProportionalRendering = (mode == ScheduleModeProto.TIME_24H_MODE) || cw.course.isCustomTime,
                            isVisualDemoted = !isCurrentWeekActive,
                            nonActiveRanges = listOf(myColumnIndex.toFloat() to totalSubColumns.toFloat()),
                            clusterCourses = sortedClusterCourses
                        )
                    )
                }
            }
        }
        return result
    }
}