package com.xingheyuzhuan.shiguangschedule.ui.settings

import com.xingheyuzhuan.shiguangschedule.data.db.main.TimeSlot
import com.xingheyuzhuan.shiguangschedule.data.db.main.TimeTableComboRule
import com.xingheyuzhuan.shiguangschedule.ui.settings.backup.BackupValidation
import com.xingheyuzhuan.shiguangschedule.ui.settings.time.blankOrInvalid
import com.xingheyuzhuan.shiguangschedule.ui.settings.time.checkHasAnyOverlap
import com.xingheyuzhuan.shiguangschedule.ui.settings.time.checkSingleRuleOverlap
import com.xingheyuzhuan.shiguangschedule.ui.settings.time.components.addMinutes
import com.xingheyuzhuan.shiguangschedule.ui.settings.time.components.calculateInitialTimes
import com.xingheyuzhuan.shiguangschedule.ui.settings.time.components.parseLocalTimeSafely
import com.xingheyuzhuan.shiguangschedule.ui.settings.update.UpdateRepoValidation
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsValidationAndTimeTest {

    @Test
    fun backupValidationValidatesUrlsAndNormalizesWebDavConfig() {
        assertTrue(BackupValidation.isValidWebDavUrl("https://dav.jianguoyun.com/dav/"))
        assertTrue(BackupValidation.isValidWebDavUrl("HTTP://192.168.1.10:5244/dav"))
        assertFalse(BackupValidation.isValidWebDavUrl("   "))
        assertFalse(BackupValidation.isValidWebDavUrl("dav.example.com/dav"))
        assertFalse(BackupValidation.isValidWebDavUrl("https://"))
        assertFalse(BackupValidation.isValidWebDavUrl("https://bad host/dav"))

        assertEquals("ShiguangSchedule", BackupValidation.normalizeRootPath(" / "))
        assertEquals("Backup/MySchedule", BackupValidation.normalizeRootPath(" /Backup/MySchedule/ "))

        val configKeepingCachedPwd = BackupValidation.normalizeWebDavConfig(
            baseUrl = " https://dav.example.com/dav ",
            username = " alice ",
            rawPassword = "",
            cachedPassword = "secret",
            rootPath = " /CustomDir/ ",
        )
        assertEquals("https://dav.example.com/dav", configKeepingCachedPwd.baseUrl)
        assertEquals("alice", configKeepingCachedPwd.username)
        assertEquals("secret", configKeepingCachedPwd.password)
        assertEquals("CustomDir", configKeepingCachedPwd.rootPath)

        val configOverridingPwd = BackupValidation.normalizeWebDavConfig(
            baseUrl = "https://dav.example.com/dav",
            username = "alice",
            rawPassword = " new-pass ",
            cachedPassword = "secret",
            rootPath = "",
        )
        assertEquals("new-pass", configOverridingPwd.password)
        assertEquals("ShiguangSchedule", configOverridingPwd.rootPath)
    }

    @Test
    fun comboScheduleRuleValidationRejectsMalformedDatesAndDetectsOverlaps() {
        assertTrue("".blankOrInvalid())
        assertTrue("2026-02-30".blankOrInvalid())
        assertTrue("not-a-date".blankOrInvalid())
        assertFalse("2026-05-01".blankOrInvalid())

        val ruleA = TimeTableComboRule(
            id = "r1",
            comboId = "c1",
            targetTimeTableId = "t1",
            startDate = "2026-05-01",
            endDate = "2026-06-30",
        )
        val ruleBAdjacent = TimeTableComboRule(
            id = "r2",
            comboId = "c1",
            targetTimeTableId = "t2",
            startDate = "2026-07-01",
            endDate = "2026-09-30",
        )
        assertFalse(checkHasAnyOverlap(listOf(ruleA, ruleBAdjacent)))

        val ruleCOverlappingBoundary = TimeTableComboRule(
            id = "r3",
            comboId = "c1",
            targetTimeTableId = "t3",
            startDate = "2026-06-30",
            endDate = "2026-07-15",
        )
        assertTrue(checkSingleRuleOverlap(0, ruleA, listOf(ruleA, ruleCOverlappingBoundary)))
        assertTrue(checkHasAnyOverlap(listOf(ruleA, ruleCOverlappingBoundary)))

        val ruleWithInvalidDate = ruleA.copy(id = "r4", startDate = "not-a-date", endDate = "2026-06-30")
        assertFalse(checkSingleRuleOverlap(1, ruleWithInvalidDate, listOf(ruleA, ruleWithInvalidDate)))
    }

    @Test
    fun timeSlotCalculationHelpersHandleEmptyExistingSlotsAndMidnightWrap() {
        val emptyInitial = calculateInitialTimes(
            isEditing = false,
            editingTimeSlot = null,
            localTimeSlots = emptyList(),
            breakDur = 10,
            classDur = 45,
        )
        assertEquals("08:00" to "08:45", emptyInitial)

        val existing = listOf(
            TimeSlot(timeTableId = "t1", number = 1, startTime = "08:00", endTime = "08:45"),
            TimeSlot(timeTableId = "t1", number = 2, startTime = "08:55", endTime = "09:40"),
        )
        val nextInitial = calculateInitialTimes(
            isEditing = false,
            editingTimeSlot = null,
            localTimeSlots = existing,
            breakDur = 15,
            classDur = 45,
        )
        assertEquals("09:55" to "10:40", nextInitial)

        val editingInitial = calculateInitialTimes(
            isEditing = true,
            editingTimeSlot = existing.first(),
            localTimeSlots = existing,
            breakDur = 15,
            classDur = 45,
        )
        assertEquals("08:00" to "08:45", editingInitial)

        assertEquals(LocalTime(0, 15), LocalTime(23, 45).addMinutes(30))
        assertEquals(LocalTime(23, 59), parseLocalTimeSafely("bad-time"))
    }

    @Test
    fun updateRepoValidationRejectsMalformedAndWhitespaceUrls() {
        assertTrue(UpdateRepoValidation.isValidRepoUrl("https://github.com/org/repo.git"))
        assertTrue(UpdateRepoValidation.isValidRepoUrl("  SSH://git@example.com/repo.git  "))
        assertTrue(UpdateRepoValidation.isValidRepoUrl("git://example.com/repo.git"))
        assertFalse(UpdateRepoValidation.isValidRepoUrl(""))
        assertFalse(UpdateRepoValidation.isValidRepoUrl("https://"))
        assertFalse(UpdateRepoValidation.isValidRepoUrl("ftp://example.com/repo.git"))
        assertFalse(UpdateRepoValidation.isValidRepoUrl("https://github.com/org/my repo.git"))
    }

    @Test
    fun comboScheduleValidationIgnoresReversedDateRanges() {
        val valid = TimeTableComboRule(
            id = "r1",
            comboId = "c1",
            targetTimeTableId = "t1",
            startDate = "2026-05-01",
            endDate = "2026-06-30",
        )
        val reversed = valid.copy(id = "r2", startDate = "2026-07-01", endDate = "2026-06-01")
        assertFalse(checkHasAnyOverlap(listOf(valid, reversed)))
    }
}
