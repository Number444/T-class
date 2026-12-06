package com.xingheyuzhuan.shiguangschedule.ui.settings.conversion

import com.xingheyuzhuan.shiguangschedule.data.model.CourseImportExport

/**
 * AI 识图 JSON 导入的解析预览结果。
 */
data class AiImportPreview(
    val model: CourseImportExport.CourseTableImportModel,
    val courseCount: Int,
    val hasTimeSlots: Boolean,
    val timeSlotCount: Int,
    val hasConfig: Boolean,
    val sampleCourseNames: List<String>,
)

/**
 * AI 识图课程导入解析器：
 * - 提供针对本软件 [CourseImportExport.CourseTableImportModel] 调优的提示词模板
 * - 容错清洗 AI 回复中的 Markdown 代码块围栏与前后解释文字
 * - 校验字段合法性并给出可读中文错误原因
 */
object AiCourseImportParser {

    val DEFAULT_PROMPT: String = """
请仔细识别我发送的课表截图，并将所有课程整理为严格合法的 JSON（不要输出任何多余解释、注释或 Markdown 之外的文字）。

JSON 结构要求如下：
{
  "courses": [
    {
      "name": "课程名称（必填）",
      "teacher": "授课教师（无则留空字符串）",
      "position": "上课地点/教室（无则留空字符串）",
      "day": 1,
      "startSection": 1,
      "endSection": 2,
      "weeks": [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16]
    }
  ],
  "timeSlots": [
    { "number": 1, "startTime": "08:00", "endTime": "08:45" }
  ],
  "config": {
    "semesterStartDate": "2026-09-07",
    "semesterTotalWeeks": 20,
    "firstDayOfWeek": 1
  }
}

规则说明：
1. day 为星期几的整数：1=周一，2=周二，...，7=周日。
2. startSection 和 endSection 为开始/结束节次（从 1 开始的整数，且 startSection <= endSection）。
3. weeks 必须展开为具体周次整数数组（例如 "1-8周(双)" 展开为 [2, 4, 6, 8]；若图上未标注周次，请默认填 [1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16]）。
4. 同一门课若在不同星期或不同节次上课，请拆成多条记录。
5. timeSlots（每节课具体起止时间，格式 HH:mm）仅在截图左侧清晰标出节次时间时填写，否则省略 timeSlots 字段。
6. config 仅在截图中明确看到开学日期或总周数时填写，否则省略 config 字段。
7. 仅输出纯 JSON 对象，确保可被标准 JSON 解析器直接解析。
    """.trimIndent()

    private val timeRegex = Regex("^(0[0-9]|1[0-9]|2[0-3]):[0-5][0-9]$")

    /**
     * 从 AI 回复文本中提取最外层 JSON 对象并校验，返回可读中文错误或 [AiImportPreview]。
     */
    fun parse(rawInput: String): Result<AiImportPreview> {
        val cleaned = extractJsonObject(rawInput)
            ?: return Result.failure(IllegalArgumentException("未在内容中找到有效的 JSON 对象（需要以 { 开头、} 结尾）"))

        val model = try {
            CourseImportExport.json.decodeFromString<CourseImportExport.CourseTableImportModel>(cleaned)
        } catch (e: Exception) {
            val detail = e.message?.lineSequence()?.firstOrNull()?.take(120) ?: "JSON 语法错误"
            return Result.failure(IllegalArgumentException("JSON 解析失败：$detail"))
        }

        if (model.courses.isEmpty()) {
            return Result.failure(IllegalArgumentException("courses 列表为空，未识别到任何课程"))
        }

        model.courses.forEachIndexed { idx, course ->
            val label = "第 ${idx + 1} 门课${if (course.name.isNotBlank()) "「${course.name}」" else ""}"
            if (course.name.isBlank()) {
                return Result.failure(IllegalArgumentException("$label 缺少课程名称 (name)"))
            }
            if (course.day !in 1..7) {
                return Result.failure(IllegalArgumentException("$label 的星期 day=${course.day} 不合法，应为 1~7"))
            }
            if (course.weeks.isEmpty() || course.weeks.any { it <= 0 }) {
                return Result.failure(IllegalArgumentException("$label 缺少有效的上课周次 (weeks)"))
            }
            if (course.isCustomTime) {
                val s = course.customStartTime
                val e = course.customEndTime
                if (s.isNullOrBlank() || e.isNullOrBlank() || !timeRegex.matches(s) || !timeRegex.matches(e) || s >= e) {
                    return Result.failure(IllegalArgumentException("$label 的自定义时间格式不合法（需为 HH:mm 且开始早于结束）"))
                }
            } else {
                val start = course.startSection
                val end = course.endSection
                if (start == null || end == null || start <= 0 || end < start) {
                    return Result.failure(IllegalArgumentException("$label 的节次不合法（startSection=$start, endSection=$end）"))
                }
            }
        }

        val slots = model.timeSlots.orEmpty()
        if (slots.isNotEmpty()) {
            val sorted = slots.sortedBy { it.number }
            sorted.forEachIndexed { i, slot ->
                if (slot.number != i + 1) {
                    return Result.failure(IllegalArgumentException("timeSlots 节次编号需从 1 连续递增（发现 number=${slot.number}）"))
                }
                if (!timeRegex.matches(slot.startTime) || !timeRegex.matches(slot.endTime) || slot.startTime >= slot.endTime) {
                    return Result.failure(IllegalArgumentException("timeSlots 第 ${slot.number} 节时间格式不合法（${slot.startTime}-${slot.endTime}）"))
                }
            }
        }

        val uniqueNames = model.courses.map { it.name.trim() }.distinct().take(6)
        return Result.success(
            AiImportPreview(
                model = model,
                courseCount = model.courses.size,
                hasTimeSlots = slots.isNotEmpty(),
                timeSlotCount = slots.size,
                hasConfig = model.config != null,
                sampleCourseNames = uniqueNames,
            )
        )
    }

    /**
     * 剥离 Markdown 代码块围栏与前后多余文字，提取最外层 `{ ... }`。
     */
    private fun extractJsonObject(raw: String): String? {
        var text = raw.trim()
        if (text.isEmpty()) return null

        // 剥离 ```json ... ``` 或 ``` ... ``` 围栏
        val fenceRegex = Regex("```(?:json|JSON)?\\s*([\\s\\S]*?)```")
        val fencedMatch = fenceRegex.find(text)
        if (fencedMatch != null) {
            text = fencedMatch.groupValues[1].trim()
        }

        val firstBrace = text.indexOf('{')
        val lastBrace = text.lastIndexOf('}')
        if (firstBrace == -1 || lastBrace <= firstBrace) return null
        return text.substring(firstBrace, lastBrace + 1).trim()
    }
}
