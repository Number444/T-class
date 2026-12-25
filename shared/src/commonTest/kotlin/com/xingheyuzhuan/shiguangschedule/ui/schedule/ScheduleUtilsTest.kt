package com.xingheyuzhuan.shiguangschedule.ui.schedule

import com.xingheyuzhuan.shiguangschedule.data.db.main.Course
import com.xingheyuzhuan.shiguangschedule.data.db.main.CourseWeek
import com.xingheyuzhuan.shiguangschedule.data.db.main.CourseWithWeeks
import com.xingheyuzhuan.shiguangschedule.data.db.main.TimeSlot
import com.xingheyuzhuan.shiguangschedule.data.model.schedule_style.ScheduleModeProto
import com.xingheyuzhuan.shiguangschedule.ui.schedule.components.mapDayToDisplayIndex
import com.xingheyuzhuan.shiguangschedule.ui.schedule.components.mapDisplayIndexToDay
import com.xingheyuzhuan.shiguangschedule.ui.schedule.components.rearrangeDays
import com.xingheyuzhuan.shiguangschedule.ui.schedule.util.CourseMergeUtils
import com.xingheyuzhuan.shiguangschedule.ui.schedule.util.calculateCurrentSectionIndex
import com.xingheyuzhuan.shiguangschedule.ui.schedule.util.formatToHHmm
import com.xingheyuzhuan.shiguangschedule.ui.schedule.util.startOfWeek
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScheduleUtilsTest {

    private val defaultSlots = listOf(
        TimeSlot(timeTableId = "t1", number = 1, startTime = "08:00", endTime = "08:50"),
        TimeSlot(timeTableId = "t1", number = 2, startTime = "09:00", endTime = "09:50"),
        TimeSlot(timeTableId = "t1", number = 3, startTime = "10:10", endTime = "11:00"),
        TimeSlot(timeTableId = "t1", number = 4, startTime = "11:10", endTime = "12:00"),
    )

    private fun makeCourseWithWeeks(
        id: String,
        name: String = "Course $id",
        day: Int = 1,
        startSection: Int? = 1,
        endSection: Int? = 2,
        isCustomTime: Boolean = false,
        customStartTime: String? = null,
        customEndTime: String? = null,
        weeks: List<Int> = listOf(1, 2)
    ): CourseWithWeeks {
        return CourseWithWeeks(
            course = Course(
                id = id,
                courseTableId = "table1",
                name = name,
                teacher = "Teacher",
                position = "Room 101",
                day = day,
                startSection = startSection,
                endSection = endSection,
                isCustomTime = isCustomTime,
                customStartTime = customStartTime,
                customEndTime = customEndTime,
                colorInt = 0,
            ),
            weeks = weeks.map { CourseWeek(courseId = id, weekNumber = it) }
        )
    }

    private fun assertFloatEquals(expected: Float, actual: Float, tolerance: Float = 0.001f) {
        assertTrue(
            abs(expected - actual) <= tolerance,
            "Expected $expected ± $tolerance, but was $actual"
        )
    }

    // --- ScheduleDateTimeUtils Tests ---

    @Test
    fun startOfWeek_handlesMondayAndSundayFirstDays() {
        // 2026-03-04 is Wednesday
        val wednesday = LocalDate(2026, 3, 4)
        assertEquals(LocalDate(2026, 3, 2), wednesday.startOfWeek(DayOfWeek.MONDAY))
        assertEquals(LocalDate(2026, 3, 1), wednesday.startOfWeek(DayOfWeek.SUNDAY))

        // Boundary: date already equals firstDayOfWeek
        val monday = LocalDate(2026, 3, 2)
        assertEquals(monday, monday.startOfWeek(DayOfWeek.MONDAY))

        // Cross-year boundary: 2026-01-01 is Thursday
        val newYearDay = LocalDate(2026, 1, 1)
        assertEquals(LocalDate(2025, 12, 29), newYearDay.startOfWeek(DayOfWeek.MONDAY))
        assertEquals(LocalDate(2025, 12, 28), newYearDay.startOfWeek(DayOfWeek.SUNDAY))

        // Leap year boundary: 2024-02-29 is Thursday
        val leapDay = LocalDate(2024, 2, 29)
        assertEquals(LocalDate(2024, 2, 26), leapDay.startOfWeek(DayOfWeek.MONDAY))
    }

    @Test
    fun formatToHHmm_padsSingleDigits() {
        assertEquals("00:05", LocalTime(0, 5).formatToHHmm())
        assertEquals("08:00", LocalTime(8, 0).formatToHHmm())
        assertEquals("23:59", LocalTime(23, 59).formatToHHmm())
    }

    @Test
    fun calculateCurrentSectionIndex_emptySlotsReturnsMinusOne() {
        assertEquals(-1, calculateCurrentSectionIndex(emptyList()))
    }

    // --- CourseMergeUtils.timeToGridScale Tests ---

    @Test
    fun timeToGridScale_24hModeMapsMinutesAccurately() {
        assertFloatEquals(1.0f, CourseMergeUtils.timeToGridScale(LocalTime(0, 0), emptyList(), ScheduleModeProto.TIME_24H_MODE))
        assertFloatEquals(9.25f, CourseMergeUtils.timeToGridScale(LocalTime(8, 15), emptyList(), ScheduleModeProto.TIME_24H_MODE))
        assertFloatEquals(24.5f, CourseMergeUtils.timeToGridScale(LocalTime(23, 30), emptyList(), ScheduleModeProto.TIME_24H_MODE))
    }

    @Test
    fun timeToGridScale_sectionModeHandlesBoundsBreaksAndMidpoints() {
        assertFloatEquals(1.0f, CourseMergeUtils.timeToGridScale(LocalTime(8, 0), emptyList(), ScheduleModeProto.SECTION_MODE))
        // Before first slot
        assertFloatEquals(1.0f, CourseMergeUtils.timeToGridScale(LocalTime(7, 30), defaultSlots, ScheduleModeProto.SECTION_MODE))
        // Midpoint of slot 1 (08:00-08:50 -> 08:25)
        assertFloatEquals(1.5f, CourseMergeUtils.timeToGridScale(LocalTime(8, 25), defaultSlots, ScheduleModeProto.SECTION_MODE))
        // Break between slot 1 and slot 2 -> snaps to start of slot 2 (2.0f)
        assertFloatEquals(2.0f, CourseMergeUtils.timeToGridScale(LocalTime(8, 55), defaultSlots, ScheduleModeProto.SECTION_MODE))
        // After last slot
        assertFloatEquals(5.0f, CourseMergeUtils.timeToGridScale(LocalTime(14, 0), defaultSlots, ScheduleModeProto.SECTION_MODE))
    }

    // --- CourseMergeUtils.gridScaleToTime Tests ---

    @Test
    fun gridScaleToTime_24hModeRoundsAndClampsCorrectly() {
        assertEquals(LocalTime(0, 0), CourseMergeUtils.gridScaleToTime(-1.0f, emptyList(), ScheduleModeProto.TIME_24H_MODE))
        assertEquals(LocalTime(0, 0), CourseMergeUtils.gridScaleToTime(0.0f, emptyList(), ScheduleModeProto.TIME_24H_MODE))
        assertEquals(LocalTime(8, 15), CourseMergeUtils.gridScaleToTime(8.25f, emptyList(), ScheduleModeProto.TIME_24H_MODE))
        assertEquals(LocalTime(14, 45), CourseMergeUtils.gridScaleToTime(14.75f, emptyList(), ScheduleModeProto.TIME_24H_MODE))
        assertEquals(LocalTime(23, 59), CourseMergeUtils.gridScaleToTime(24.0f, emptyList(), ScheduleModeProto.TIME_24H_MODE))
    }

    @Test
    fun gridScaleToTime_sectionModeMapsSlotAndFallback() {
        assertEquals(LocalTime(8, 0), CourseMergeUtils.gridScaleToTime(0.0f, emptyList(), ScheduleModeProto.SECTION_MODE))
        assertEquals(LocalTime(8, 0), CourseMergeUtils.gridScaleToTime(0.0f, defaultSlots, ScheduleModeProto.SECTION_MODE))
        assertEquals(LocalTime(8, 25), CourseMergeUtils.gridScaleToTime(0.5f, defaultSlots, ScheduleModeProto.SECTION_MODE))
        assertEquals(LocalTime(12, 0), CourseMergeUtils.gridScaleToTime(10.0f, defaultSlots, ScheduleModeProto.SECTION_MODE))
    }

    // --- CourseMergeUtils.mergeCourses Tests ---

    @Test
    fun mergeCourses_emptySlotsInSectionModeReturnsEmpty() {
        val courses = listOf(makeCourseWithWeeks("c1"))
        val result = CourseMergeUtils.mergeCourses(courses, emptyList(), currentWeek = 1, ScheduleModeProto.SECTION_MODE)
        assertTrue(result.isEmpty())
    }

    @Test
    fun mergeCourses_24hModeWorksWithEmptySlotsForCustomTimeCourses() {
        val courses = listOf(
            makeCourseWithWeeks(
                id = "c1",
                isCustomTime = true,
                customStartTime = "08:30",
                customEndTime = "10:00",
                weeks = listOf(3)
            )
        )
        val result = CourseMergeUtils.mergeCourses(courses, emptyList(), currentWeek = 3, ScheduleModeProto.TIME_24H_MODE)
        assertEquals(1, result.size)
        val block = result.first()
        assertFloatEquals(8.5f, block.startSection)
        assertFloatEquals(10.0f, block.endSection)
        assertFalse(block.isVisualDemoted)
        assertTrue(block.needsProportionalRendering)
    }

    @Test
    fun mergeCourses_demotesNonCurrentWeekAndPreservesCurrentWeek() {
        val active = makeCourseWithWeeks("active", day = 1, startSection = 1, endSection = 2, weeks = listOf(2))
        val inactive = makeCourseWithWeeks("inactive", day = 2, startSection = 3, endSection = 4, weeks = listOf(5))

        val result = CourseMergeUtils.mergeCourses(
            listOf(active, inactive),
            defaultSlots,
            currentWeek = 2,
            ScheduleModeProto.SECTION_MODE
        )

        assertEquals(2, result.size)
        val activeBlock = result.first { it.courses.first().course.id == "active" }
        val inactiveBlock = result.first { it.courses.first().course.id == "inactive" }
        assertFalse(activeBlock.isVisualDemoted)
        assertTrue(inactiveBlock.isVisualDemoted)
    }

    @Test
    fun mergeCourses_clustersOverlappingCoursesAndReusesSubColumns() {
        // A: 1..4 (0f..4f), B: 1..2 (0f..2f), C: 3..4 (2f..4f) on same day
        val a = makeCourseWithWeeks("a", day = 3, startSection = 1, endSection = 4, weeks = listOf(1))
        val b = makeCourseWithWeeks("b", day = 3, startSection = 1, endSection = 2, weeks = listOf(1))
        val c = makeCourseWithWeeks("c", day = 3, startSection = 3, endSection = 4, weeks = listOf(1))
        // D: separate day -> single column
        val d = makeCourseWithWeeks("d", day = 4, startSection = 1, endSection = 2, weeks = listOf(1))

        val result = CourseMergeUtils.mergeCourses(listOf(a, b, c, d), defaultSlots, currentWeek = 1)
        assertEquals(4, result.size)

        val blockA = result.first { it.courses.first().course.id == "a" }
        val blockB = result.first { it.courses.first().course.id == "b" }
        val blockC = result.first { it.courses.first().course.id == "c" }
        val blockD = result.first { it.courses.first().course.id == "d" }

        // A, B, C form one cluster with 2 sub-columns (C reuses B's column)
        assertEquals(listOf(0f to 2f), blockA.nonActiveRanges)
        assertEquals(listOf(1f to 2f), blockB.nonActiveRanges)
        assertEquals(listOf(1f to 2f), blockC.nonActiveRanges)
        assertEquals(3, blockA.clusterCourses.size)

        // D is isolated
        assertEquals(listOf(0f to 1f), blockD.nonActiveRanges)
        assertEquals(1, blockD.clusterCourses.size)
    }

    @Test
    fun mergeCourses_skipsInvalidCustomTimeGracefully() {
        val invalid = makeCourseWithWeeks(
            id = "bad",
            isCustomTime = true,
            customStartTime = "invalid",
            customEndTime = "10:00",
            weeks = listOf(1)
        )
        val valid = makeCourseWithWeeks("good", day = 1, startSection = 1, endSection = 2, weeks = listOf(1))

        val result = CourseMergeUtils.mergeCourses(listOf(invalid, valid), defaultSlots, currentWeek = 1)
        assertEquals(1, result.size)
        assertEquals("good", result.first().courses.first().course.id)
    }

    // --- Day Mapping Helpers Tests ---

    @Test
    fun dayMappingHelpers_roundTripForMondayAndSundayStart() {
        val days = listOf("一", "二", "三", "四", "五", "六", "日")
        assertEquals(listOf("日", "一", "二", "三", "四", "五", "六"), rearrangeDays(days, firstDayOfWeek = 7))
        assertEquals(days, rearrangeDays(days, firstDayOfWeek = 1))

        // Sunday-first: Sunday (7) -> index 0, Friday (5) -> index 5 (hidden when showWeekends = false)
        assertEquals(0, mapDayToDisplayIndex(courseDay = 7, firstDayOfWeek = 7, showWeekends = false))
        assertEquals(-1, mapDayToDisplayIndex(courseDay = 5, firstDayOfWeek = 7, showWeekends = false))
        assertEquals(5, mapDayToDisplayIndex(courseDay = 5, firstDayOfWeek = 7, showWeekends = true))

        // Round-trip index <-> day
        for (firstDay in 1..7) {
            for (idx in 0..6) {
                val day = mapDisplayIndexToDay(idx, firstDay)
                assertEquals(idx, mapDayToDisplayIndex(day, firstDay, showWeekends = true))
            }
        }
    }
}
