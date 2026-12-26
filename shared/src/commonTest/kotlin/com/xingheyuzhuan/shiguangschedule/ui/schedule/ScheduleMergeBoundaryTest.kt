package com.xingheyuzhuan.shiguangschedule.ui.schedule

import com.xingheyuzhuan.shiguangschedule.data.db.main.Course
import com.xingheyuzhuan.shiguangschedule.data.db.main.CourseWeek
import com.xingheyuzhuan.shiguangschedule.data.db.main.CourseWithWeeks
import com.xingheyuzhuan.shiguangschedule.data.db.main.TimeSlot
import com.xingheyuzhuan.shiguangschedule.data.model.schedule_style.ScheduleModeProto
import com.xingheyuzhuan.shiguangschedule.ui.schedule.components.calculateSingleSchedulables
import com.xingheyuzhuan.shiguangschedule.ui.schedule.util.CourseMergeUtils
import com.xingheyuzhuan.shiguangschedule.ui.schedule.util.calculateCurrentSectionIndex
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ScheduleMergeBoundaryTest {

    private val slots = listOf(
        TimeSlot(timeTableId = "t1", number = 1, startTime = "08:00", endTime = "08:45"),
        TimeSlot(timeTableId = "t1", number = 2, startTime = "08:55", endTime = "09:40"),
        TimeSlot(timeTableId = "t1", number = 3, startTime = "10:00", endTime = "10:45")
    )

    private fun makeCourse(
        id: String,
        day: Int = 1,
        startSection: Int? = 1,
        endSection: Int? = 2,
        isCustomTime: Boolean = false,
        customStartTime: String? = null,
        customEndTime: String? = null,
        weeks: List<Int> = listOf(1)
    ): CourseWithWeeks {
        return CourseWithWeeks(
            course = Course(
                id = id,
                courseTableId = "table1",
                name = "Course $id",
                teacher = "Teacher",
                position = "Room",
                day = day,
                startSection = startSection,
                endSection = endSection,
                isCustomTime = isCustomTime,
                customStartTime = customStartTime,
                customEndTime = customEndTime,
                colorInt = 0
            ),
            weeks = weeks.map { CourseWeek(courseId = id, weekNumber = it) }
        )
    }

    @Test
    fun calculateCurrentSectionIndex_handlesBoundariesAndMalformedSlots() {
        assertEquals(1, calculateCurrentSectionIndex(slots, LocalTime(8, 0)))
        assertEquals(1, calculateCurrentSectionIndex(slots, LocalTime(8, 44)))
        assertEquals(-1, calculateCurrentSectionIndex(slots, LocalTime(8, 45)))
        assertEquals(-1, calculateCurrentSectionIndex(slots, LocalTime(8, 50)))
        assertEquals(2, calculateCurrentSectionIndex(slots, LocalTime(9, 10)))

        val malformedSlots = listOf(
            TimeSlot(timeTableId = "t1", number = 1, startTime = "bad", endTime = "08:45"),
            TimeSlot(timeTableId = "t1", number = 2, startTime = "08:55", endTime = "09:40")
        )
        assertEquals(2, calculateCurrentSectionIndex(malformedSlots, LocalTime(9, 0)))
    }

    @Test
    fun mergeCourses_enforcesPositiveHeightForZeroAndInvertedCustomTimes() {
        val zeroDuration = makeCourse(
            id = "zero",
            isCustomTime = true,
            customStartTime = "09:00",
            customEndTime = "09:00"
        )
        val invertedDuration = makeCourse(
            id = "inverted",
            isCustomTime = true,
            customStartTime = "14:00",
            customEndTime = "12:00"
        )

        val blocks24h = CourseMergeUtils.mergeCourses(
            courses = listOf(zeroDuration, invertedDuration),
            timeSlots = emptyList(),
            currentWeek = 1,
            mode = ScheduleModeProto.TIME_24H_MODE
        )
        assertEquals(2, blocks24h.size)
        blocks24h.forEach { block ->
            assertTrue(block.endSection > block.startSection, "Expected positive height in 24h mode: $block")
        }

        val blocksSection = CourseMergeUtils.mergeCourses(
            courses = listOf(zeroDuration, invertedDuration),
            timeSlots = slots,
            currentWeek = 1,
            mode = ScheduleModeProto.SECTION_MODE
        )
        assertEquals(2, blocksSection.size)
        blocksSection.forEach { block ->
            assertTrue(block.endSection > block.startSection, "Expected positive height in section mode: $block")
        }
    }

    @Test
    fun mergeCourses_handlesMalformedSlotsAndZeroDurationSlotInGridScaleToTime() {
        val badSlots = listOf(
            TimeSlot(timeTableId = "t1", number = 1, startTime = "08:00", endTime = "08:00"),
            TimeSlot(timeTableId = "t1", number = 2, startTime = "not-a-time", endTime = "09:00")
        )
        val resolvedTime = CourseMergeUtils.gridScaleToTime(0.5f, badSlots, ScheduleModeProto.SECTION_MODE)
        assertEquals(LocalTime(8, 0), resolvedTime)

        val allMalformed = listOf(
            TimeSlot(timeTableId = "t1", number = 1, startTime = "xx", endTime = "yy")
        )
        val result = CourseMergeUtils.mergeCourses(
            courses = listOf(makeCourse("c1")),
            timeSlots = allMalformed,
            currentWeek = 1,
            mode = ScheduleModeProto.SECTION_MODE
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun calculateSingleSchedulables_filtersHiddenWeekendsAndPreservesSubColumns() {
        val c1 = makeCourse("c1", day = 1, startSection = 1, endSection = 2)
        val c2 = makeCourse("c2", day = 1, startSection = 1, endSection = 2)
        val weekend = makeCourse("c3", day = 6, startSection = 1, endSection = 2)

        val merged = CourseMergeUtils.mergeCourses(
            courses = listOf(c1, c2, weekend),
            timeSlots = slots,
            currentWeek = 1,
            mode = ScheduleModeProto.SECTION_MODE
        )

        val weekdayOnly = calculateSingleSchedulables(
            mergedCourses = merged,
            firstDayOfWeek = 1,
            showWeekends = false
        )
        assertEquals(2, weekdayOnly.size)
        assertTrue(weekdayOnly.all { it.subColumnCount == 2 })
        assertEquals(setOf(0, 1), weekdayOnly.map { it.subColumnIndex }.toSet())

        val withWeekends = calculateSingleSchedulables(
            mergedCourses = merged,
            firstDayOfWeek = 1,
            showWeekends = true
        )
        assertEquals(3, withWeekends.size)
        assertEquals(5, withWeekends.first { it.courseWrapper.course.id == "c3" }.columnIndex)
    }

    @Test
    fun mergeCourses_handlesMidnightBoundsAndEmptyWeeksGracefully() {
        val midnightStart = makeCourse(
            id = "m1",
            day = 1,
            isCustomTime = true,
            customStartTime = "00:00",
            customEndTime = "00:30",
            weeks = emptyList()
        )
        val lateNight = makeCourse(
            id = "m2",
            day = 1,
            isCustomTime = true,
            customStartTime = "23:55",
            customEndTime = "23:59",
            weeks = listOf(1)
        )
        val paddedSlots = listOf(
            TimeSlot(timeTableId = "t1", number = 1, startTime = " 08:00 ", endTime = " 08:45 ")
        )
        val standardCourse = makeCourse(
            id = "s1",
            day = 2,
            startSection = 1,
            endSection = 1,
            weeks = listOf(1)
        )

        val result = CourseMergeUtils.mergeCourses(
            courses = listOf(midnightStart, lateNight, standardCourse),
            timeSlots = paddedSlots,
            currentWeek = 1,
            mode = ScheduleModeProto.TIME_24H_MODE
        )
        assertEquals(3, result.size)
        val m1Block = result.first { it.courses.first().course.id == "m1" }
        val m2Block = result.first { it.courses.first().course.id == "m2" }
        assertTrue(m1Block.isVisualDemoted)
        assertTrue(m1Block.startSection >= 0f && m1Block.endSection > m1Block.startSection)
        assertTrue(m2Block.endSection <= 24f && m2Block.endSection > m2Block.startSection)
    }
}
