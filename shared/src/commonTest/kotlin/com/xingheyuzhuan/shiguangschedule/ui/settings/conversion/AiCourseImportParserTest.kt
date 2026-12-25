package com.xingheyuzhuan.shiguangschedule.ui.settings.conversion

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AiCourseImportParserTest {

    @Test
    fun parseValidFullJsonNormalizesStringsWeeksAndCounts() {
        val raw = """
            {
              "courses": [
                {
                  "name": "  高等数学  ",
                  "teacher": " 张老师 ",
                  "position": " 教A-101 ",
                  "day": 1,
                  "startSection": 1,
                  "endSection": 2,
                  "weeks": [4, 2, 2, 1, 3],
                  "remark": "  带教材  "
                },
                {
                  "name": "高等数学",
                  "teacher": "张老师",
                  "position": "教A-102",
                  "day": 3,
                  "startSection": 3,
                  "endSection": 4,
                  "weeks": [1, 2, 3, 4]
                }
              ],
              "timeSlots": [
                { "number": 2, "startTime": "08:55", "endTime": "09:40" },
                { "number": 1, "startTime": "08:00", "endTime": "08:45", "alias": " 早八 " },
                { "number": 3, "startTime": "10:00", "endTime": "10:45" },
                { "number": 4, "startTime": "10:55", "endTime": "11:40" }
              ],
              "config": {
                "semesterStartDate": "2026-09-07",
                "semesterTotalWeeks": 20,
                "firstDayOfWeek": 1
              }
            }
        """.trimIndent()

        val result = AiCourseImportParser.parse(raw)
        assertTrue(result.isSuccess)
        val preview = result.getOrThrow()
        assertEquals(2, preview.courseCount)
        assertEquals(1, preview.uniqueCourseCount)
        assertEquals(listOf("高等数学"), preview.sampleCourseNames)
        assertTrue(preview.hasTimeSlots)
        assertEquals(4, preview.timeSlotCount)
        assertTrue(preview.hasConfig)
        assertTrue(preview.warnings.isEmpty())

        val firstCourse = preview.model.courses.first()
        assertEquals("高等数学", firstCourse.name)
        assertEquals("张老师", firstCourse.teacher)
        assertEquals("教A-101", firstCourse.position)
        assertEquals("带教材", firstCourse.remark)
        assertEquals(listOf(1, 2, 3, 4), firstCourse.weeks)
        assertEquals("早八", preview.model.timeSlots?.first()?.alias)
    }

    @Test
    fun parseExtractsCorrectBlockFromMultipleMarkdownFences() {
        val raw = """
            先给你一个参考格式说明：
            ```json
            { "example": "not courses" }
            ```

            下面是识别到的完整课表：
            ```JSON
            {
              "courses": [
                {
                  "name": "大学物理",
                  "day": 2,
                  "startSection": 3,
                  "endSection": 4,
                  "weeks": [1, 2, 3]
                }
              ]
            }
            ```
            如有需要可以继续调整。
        """.trimIndent()

        val result = AiCourseImportParser.parse(raw)
        assertTrue(result.isSuccess)
        val preview = result.getOrThrow()
        assertEquals(1, preview.courseCount)
        assertEquals("大学物理", preview.sampleCourseNames.single())
    }

    @Test
    fun parseSupportsBareCourseArrayAndIgnoresLeadingNoiseBrackets() {
        val bareArray = """
            已识别全部课程：
            ```json
            [
              {
                "name": "线性代数",
                "day": 4,
                "startSection": 5,
                "endSection": 6,
                "weeks": [1, 3, 5]
              }
            ]
            ```
        """.trimIndent()

        val bareResult = AiCourseImportParser.parse(bareArray)
        assertTrue(bareResult.isSuccess)
        assertEquals("线性代数", bareResult.getOrThrow().sampleCourseNames.single())

        val noisyPrefix = """
            识别结果 [1]（示例 {foo}）：
            {
              "courses": [
                {
                  "name": "概率论",
                  "day": 5,
                  "startSection": 1,
                  "endSection": 2,
                  "weeks": [1, 2]
                }
              ]
            }
        """.trimIndent()

        val noisyResult = AiCourseImportParser.parse(noisyPrefix)
        assertTrue(noisyResult.isSuccess)
        assertEquals("概率论", noisyResult.getOrThrow().sampleCourseNames.single())
    }

    @Test
    fun parseStripsCommentsTrailingCommasAndBomWhilePreservingStringContents() {
        val raw = "\uFEFF\u200B" + """
            {
              // 课程列表
              "courses": [
                {
                  "name": "计算机网络",
                  "teacher": "李老师",
                  "position": "https://room.edu/a, }", /* 保留字符串内符号 */
                  "day": 2,
                  "startSection": 1,
                  "endSection": 2,
                  "weeks": [1, 2,],
                },
              ],
            }
        """.trimIndent()

        val result = AiCourseImportParser.parse(raw)
        assertTrue(result.isSuccess)
        val course = result.getOrThrow().model.courses.single()
        assertEquals("计算机网络", course.name)
        assertEquals("https://room.edu/a, }", course.position)
        assertEquals(listOf(1, 2), course.weeks)
    }

    @Test
    fun parseNormalizesSingleDigitHourInTimeSlotsAndCustomTimes() {
        val raw = """
            {
              "courses": [
                {
                  "name": "早读研讨",
                  "day": 1,
                  "isCustomTime": true,
                  "customStartTime": "8:05",
                  "customEndTime": "9:30",
                  "weeks": [1, 2]
                }
              ],
              "timeSlots": [
                { "number": 1, "startTime": "8:00", "endTime": "8:45" },
                { "number": 2, "startTime": "8:55", "endTime": "9:40" }
              ]
            }
        """.trimIndent()

        val result = AiCourseImportParser.parse(raw)
        assertTrue(result.isSuccess)
        val preview = result.getOrThrow()
        val course = preview.model.courses.single()
        assertEquals("08:05", course.customStartTime)
        assertEquals("09:30", course.customEndTime)
        assertEquals("08:00", preview.model.timeSlots?.get(0)?.startTime)
        assertEquals("08:45", preview.model.timeSlots?.get(0)?.endTime)
        assertEquals("08:55", preview.model.timeSlots?.get(1)?.startTime)
    }

    @Test
    fun parseValidatesConfigDateAndBounds() {
        val badDate = """
            {
              "courses": [
                { "name": "英语", "day": 1, "startSection": 1, "endSection": 2, "weeks": [1] }
              ],
              "config": {
                "semesterStartDate": "2026-02-30",
                "semesterTotalWeeks": 20,
                "firstDayOfWeek": 1
              }
            }
        """.trimIndent()
        val badDateErr = AiCourseImportParser.parse(badDate).exceptionOrNull()?.message.orEmpty()
        assertTrue(badDateErr.contains("semesterStartDate"), "Actual: $badDateErr")

        val badWeeks = """
            {
              "courses": [
                { "name": "英语", "day": 1, "startSection": 1, "endSection": 2, "weeks": [1] }
              ],
              "config": {
                "semesterTotalWeeks": 35,
                "firstDayOfWeek": 1
              }
            }
        """.trimIndent()
        val badWeeksErr = AiCourseImportParser.parse(badWeeks).exceptionOrNull()?.message.orEmpty()
        assertTrue(badWeeksErr.contains("semesterTotalWeeks"), "Actual: $badWeeksErr")

        val badFirstDay = """
            {
              "courses": [
                { "name": "英语", "day": 1, "startSection": 1, "endSection": 2, "weeks": [1] }
              ],
              "config": {
                "semesterTotalWeeks": 20,
                "firstDayOfWeek": 9
              }
            }
        """.trimIndent()
        val badFirstDayErr = AiCourseImportParser.parse(badFirstDay).exceptionOrNull()?.message.orEmpty()
        assertTrue(badFirstDayErr.contains("firstDayOfWeek"), "Actual: $badFirstDayErr")
    }

    @Test
    fun parseEmitsNonFatalWarningsForOver30WeeksAndOverflowSection() {
        val raw = """
            {
              "courses": [
                {
                  "name": "实验课",
                  "day": 3,
                  "startSection": 1,
                  "endSection": 4,
                  "weeks": [1, 32]
                }
              ],
              "timeSlots": [
                { "number": 1, "startTime": "08:00", "endTime": "08:45" },
                { "number": 2, "startTime": "08:55", "endTime": "09:40" }
              ]
            }
        """.trimIndent()

        val result = AiCourseImportParser.parse(raw)
        assertTrue(result.isSuccess)
        val warnings = result.getOrThrow().warnings
        assertEquals(2, warnings.size)
        assertTrue(warnings.any { it.contains("30 周") })
        assertTrue(warnings.any { it.contains("timeSlots") })
    }

    @Test
    fun parseReturnsClearChineseDiagnosticsForMalformedInputs() {
        val emptyErr = AiCourseImportParser.parse("   ").exceptionOrNull()?.message
        assertNotNull(emptyErr)
        assertTrue(emptyErr.contains("JSON"))

        val noJsonErr = AiCourseImportParser.parse("抱歉，我无法识别这张图片。").exceptionOrNull()?.message.orEmpty()
        assertTrue(noJsonErr.contains("未在内容中找到有效的 JSON"), "Actual: $noJsonErr")

        val missingCourses = """{ "timeSlots": [] }"""
        val missingCoursesErr = AiCourseImportParser.parse(missingCourses).exceptionOrNull()?.message.orEmpty()
        assertTrue(missingCoursesErr.contains("courses"), "Actual: $missingCoursesErr")

        val weeksAsString = """
            {
              "courses": [
                { "name": "体育", "day": 2, "startSection": 1, "endSection": 2, "weeks": "1-16周" }
              ]
            }
        """.trimIndent()
        val weeksErr = AiCourseImportParser.parse(weeksAsString).exceptionOrNull()?.message.orEmpty()
        assertTrue(weeksErr.contains("weeks"), "Actual: $weeksErr")

        val invalidDay = """
            {
              "courses": [
                { "name": "体育", "day": 8, "startSection": 1, "endSection": 2, "weeks": [1, 2] }
              ]
            }
        """.trimIndent()
        val dayErr = AiCourseImportParser.parse(invalidDay).exceptionOrNull()?.message.orEmpty()
        assertTrue(dayErr.contains("1~7"), "Actual: $dayErr")

        val invertedSection = """
            {
              "courses": [
                { "name": "体育", "day": 2, "startSection": 4, "endSection": 2, "weeks": [1, 2] }
              ]
            }
        """.trimIndent()
        val secErr = AiCourseImportParser.parse(invertedSection).exceptionOrNull()?.message.orEmpty()
        assertTrue(secErr.contains("节次不合法"), "Actual: $secErr")

        val nonContiguousSlots = """
            {
              "courses": [
                { "name": "体育", "day": 2, "startSection": 1, "endSection": 2, "weeks": [1] }
              ],
              "timeSlots": [
                { "number": 1, "startTime": "08:00", "endTime": "08:45" },
                { "number": 3, "startTime": "10:00", "endTime": "10:45" }
              ]
            }
        """.trimIndent()
        val slotErr = AiCourseImportParser.parse(nonContiguousSlots).exceptionOrNull()?.message.orEmpty()
        assertTrue(slotErr.contains("连续递增"), "Actual: $slotErr")
        assertFalse(slotErr.contains("Exception"))
    }
}
