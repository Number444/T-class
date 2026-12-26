package com.xingheyuzhuan.shiguangschedule.ui.today

import com.xingheyuzhuan.shiguangschedule.data.db.main.Course
import com.xingheyuzhuan.shiguangschedule.data.db.main.CourseWeek
import com.xingheyuzhuan.shiguangschedule.data.db.main.CourseWithWeeks
import com.xingheyuzhuan.shiguangschedule.data.db.main.TimeSlot
import com.xingheyuzhuan.shiguangschedule.data.model.Holiday
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TodayScheduleCalculatorTest {

    private fun makeCourse(
        id: String,
        startSection: Int? = 1,
        endSection: Int? = 2,
        customStartTime: String? = null,
        customEndTime: String? = null
    ): CourseWithWeeks {
        return CourseWithWeeks(
            course = Course(
                id = id,
                courseTableId = "table1",
                name = "Course $id",
                teacher = "Teacher",
                position = "Room A",
                day = 1,
                startSection = startSection,
                endSection = endSection,
                isCustomTime = customStartTime != null,
                customStartTime = customStartTime,
                customEndTime = customEndTime,
                colorInt = 0
            ),
            weeks = listOf(CourseWeek(courseId = id, weekNumber = 1))
        )
    }

    @Test
    fun resolveTodayStatus_handlesAllSemesterStates() {
        val today = LocalDate(2026, 3, 10)
        assertEquals(
            TodayStatus.NoSemesterConfig,
            resolveTodayStatus(startDate = null, today = today, weekIndex = null)
        )
        assertEquals(
            TodayStatus.Vacation,
            resolveTodayStatus(startDate = LocalDate(2026, 3, 15), today = today, weekIndex = null)
        )
        assertEquals(
            TodayStatus.SemesterEnded,
            resolveTodayStatus(startDate = LocalDate(2025, 9, 1), today = today, weekIndex = null)
        )
        assertEquals(
            TodayStatus.Normal,
            resolveTodayStatus(startDate = LocalDate(2026, 3, 2), today = today, weekIndex = 2)
        )
    }

    @Test
    fun calculateOverdueDays_clampsInvalidInputsAndComputesCorrectly() {
        // 2026-03-02 is Monday; 2 weeks -> ends on 2026-03-15 (Sunday)
        val start = LocalDate(2026, 3, 2)
        assertEquals(
            3,
            calculateOverdueDays(
                today = LocalDate(2026, 3, 18),
                startDate = start,
                firstDayOfWeek = 1,
                totalWeeks = 2
            )
        )
        // Out-of-bounds firstDayOfWeek & totalWeeks should clamp safely without throwing
        assertEquals(
            1,
            calculateOverdueDays(
                today = LocalDate(2026, 3, 2),
                startDate = start,
                firstDayOfWeek = 0,
                totalWeeks = 0
            )
        )
        assertEquals(
            1,
            calculateOverdueDays(
                today = LocalDate(2026, 3, 10),
                startDate = null,
                firstDayOfWeek = 1,
                totalWeeks = 20
            )
        )
    }

    @Test
    fun buildCourseDisplayModels_prefersCustomTimeAndSortsAscending() {
        val slots = listOf(
            TimeSlot(timeTableId = "t1", number = 1, startTime = "08:00", endTime = "08:45"),
            TimeSlot(timeTableId = "t1", number = 2, startTime = "08:55", endTime = "09:40"),
            TimeSlot(timeTableId = "t1", number = 3, startTime = "10:00", endTime = "10:45"),
        )
        val late = makeCourse(id = "late", startSection = 3, endSection = 3)
        val customEarly = makeCourse(id = "custom", startSection = null, endSection = null, customStartTime = "07:30", customEndTime = "08:15")
        val morning = makeCourse(id = "morning", startSection = 1, endSection = 2)
        val noTime = makeCourse(id = "none", startSection = 99, endSection = 99)

        val result = buildCourseDisplayModels(listOf(late, noTime, morning, customEarly), slots)
        assertEquals(listOf("custom", "morning", "late", "none"), result.map { it.course.id })
        assertEquals("08:00", result[1].startTime)
        assertEquals("09:40", result[1].endTime)
    }

    @Test
    fun findTargetScrollIndex_selectsFirstUpcomingOrLastItem() {
        val models = listOf(
            CourseDisplayModel(makeCourse("c1").course, "08:00", "09:40"),
            CourseDisplayModel(makeCourse("c2").course, "09:40", "11:40"),
            CourseDisplayModel(makeCourse("c3").course, "14:00", "15:40"),
        )

        assertEquals(0, findTargetScrollIndex(models, LocalTime(7, 30)))
        // 恰好到前一节课结束 / 下一节课开始临界分钟时，自动滚至下一节
        assertEquals(1, findTargetScrollIndex(models, LocalTime(9, 40)))
        assertEquals(1, findTargetScrollIndex(models, LocalTime(10, 30)))
        assertEquals(2, findTargetScrollIndex(models, LocalTime(18, 0)))
        assertEquals(0, findTargetScrollIndex(emptyList(), LocalTime(10, 0)))
    }

    @Test
    fun evaluateCourseTimeState_detectsBoundaryStartEndAndInvalidTimes() {
        // 临界开始分钟：恰好开始 -> 进行中
        assertEquals(false to true, evaluateCourseTimeState("08:00", "09:40", LocalTime(8, 0)))
        assertEquals(false to true, evaluateCourseTimeState("08:00", "09:40", LocalTime(8, 30)))
        // 临界结束分钟：恰好结束 -> 已结束，不与下一节同时进行中
        assertEquals(true to false, evaluateCourseTimeState("08:00", "09:40", LocalTime(9, 40)))
        assertEquals(true to false, evaluateCourseTimeState("08:00", "09:40", LocalTime(10, 0)))
        assertEquals(false to false, evaluateCourseTimeState("08:00", "09:40", LocalTime(7, 50)))
        // 异常倒挂或零时长：不误判为进行中
        assertEquals(true to false, evaluateCourseTimeState("09:40", "08:00", LocalTime(9, 0)))
        assertEquals(false to false, evaluateCourseTimeState("bad", "invalid", LocalTime(9, 0)))
    }

    @Test
    fun findActiveHoliday_distinguishesHolidayOffFromWorkdayMakeup() {
        val holidayDay = LocalDate(2026, 10, 1)
        val makeupWorkday = LocalDate(2026, 10, 10)
        val holidays = listOf(
            Holiday(name = "国庆节", isHoliday = true, dates = setOf(holidayDay)),
            Holiday(name = "国庆调休补班", isHoliday = false, dates = setOf(makeupWorkday)),
        )

        assertEquals("国庆节", findActiveHoliday(holidays, holidayDay)?.name)
        assertNull(findActiveHoliday(holidays, makeupWorkday))
        assertNull(findActiveHoliday(holidays, LocalDate(2026, 10, 15)))
    }
}
