package com.xingheyuzhuan.shiguangschedule.ui.settings.conversion

import com.xingheyuzhuan.shiguangschedule.data.model.CourseImportExport
import kotlinx.datetime.LocalDate

/**
 * AI 识图 JSON 导入的解析预览结果。
 */
data class AiImportPreview(
    val model: CourseImportExport.CourseTableImportModel,
    val courseCount: Int,
    val uniqueCourseCount: Int = 0,
    val hasTimeSlots: Boolean,
    val timeSlotCount: Int,
    val hasConfig: Boolean,
    val sampleCourseNames: List<String>,
    val warnings: List<String> = emptyList(),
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

    private val timeRegex = Regex("^([01]?[0-9]|2[0-3]):[0-5][0-9]$")

    /**
     * 从 AI 回复文本中提取最外层 JSON 对象并校验，返回可读中文错误或 [AiImportPreview]。
     */
    fun parse(rawInput: String): Result<AiImportPreview> {
        if (rawInput.isBlank()) {
            return Result.failure(IllegalArgumentException("请先粘贴 AI 返回的 JSON 内容"))
        }

        val extracted = extractJsonObject(rawInput)
            ?: return Result.failure(IllegalArgumentException("未在内容中找到有效的 JSON 对象（需要包含 { ... } 或课程数组 [ ... ]）"))

        val cleaned = sanitizeJsonLenient(extracted)

        val rawModel = try {
            CourseImportExport.json.decodeFromString<CourseImportExport.CourseTableImportModel>(cleaned)
        } catch (e: Exception) {
            return Result.failure(IllegalArgumentException(formatSerializationError(e)))
        }

        if (rawModel.courses.isEmpty()) {
            return Result.failure(IllegalArgumentException("courses 列表为空，未识别到任何课程"))
        }

        val warnings = mutableListOf<String>()
        val normalizedCourses = mutableListOf<CourseImportExport.ImportCourseJsonModel>()

        rawModel.courses.forEachIndexed { idx, course ->
            val trimmedName = course.name.trim()
            val label = "第 ${idx + 1} 条课程${if (trimmedName.isNotEmpty()) "「$trimmedName」" else ""}"
            if (trimmedName.isEmpty()) {
                return Result.failure(IllegalArgumentException("$label 缺少课程名称 (name)"))
            }
            if (course.day !in 1..7) {
                return Result.failure(IllegalArgumentException("$label 的星期 day=${course.day} 不合法，应为 1~7（1=周一…7=周日）"))
            }

            val cleanWeeks = course.weeks.filter { it > 0 }.distinct().sorted()
            if (cleanWeeks.isEmpty() || course.weeks.any { it <= 0 }) {
                return Result.failure(IllegalArgumentException("$label 缺少有效的上课周次 (weeks 需为正整数数组，例如 [1, 2, 3])"))
            }
            if (cleanWeeks.any { it > 30 }) {
                warnings += "$label 包含超过 30 周的周次（第 ${cleanWeeks.max()} 周），请确认是否超过学期总周数"
            }

            if (course.isCustomTime) {
                val normStart = normalizeTimeString(course.customStartTime)
                val normEnd = normalizeTimeString(course.customEndTime)
                if (normStart == null || normEnd == null || normStart >= normEnd) {
                    return Result.failure(IllegalArgumentException("$label 的自定义时间格式不合法（需为 HH:mm 且开始早于结束）"))
                }
                normalizedCourses += course.copy(
                    name = trimmedName,
                    teacher = course.teacher.trim(),
                    position = course.position.trim(),
                    weeks = cleanWeeks,
                    customStartTime = normStart,
                    customEndTime = normEnd,
                    remark = course.remark?.trim()?.takeIf { it.isNotEmpty() },
                )
            } else {
                val start = course.startSection
                val end = course.endSection
                if (start == null || end == null || start <= 0 || end < start) {
                    return Result.failure(IllegalArgumentException("$label 的节次不合法（startSection=$start, endSection=$end，需满足 1 <= 开始节次 <= 结束节次）"))
                }
                normalizedCourses += course.copy(
                    name = trimmedName,
                    teacher = course.teacher.trim(),
                    position = course.position.trim(),
                    weeks = cleanWeeks,
                    remark = course.remark?.trim()?.takeIf { it.isNotEmpty() },
                )
            }
        }

        val rawSlots = rawModel.timeSlots.orEmpty()
        val normalizedSlots = if (rawSlots.isNotEmpty()) {
            val sorted = rawSlots.sortedBy { it.number }
            sorted.mapIndexed { i, slot ->
                if (slot.number != i + 1) {
                    return Result.failure(IllegalArgumentException("timeSlots 节次编号需从 1 连续递增（期望 ${i + 1}，实际 number=${slot.number}）"))
                }
                val normStart = normalizeTimeString(slot.startTime)
                val normEnd = normalizeTimeString(slot.endTime)
                if (normStart == null || normEnd == null || normStart >= normEnd) {
                    return Result.failure(IllegalArgumentException("timeSlots 第 ${slot.number} 节时间格式不合法（${slot.startTime}-${slot.endTime}，需为 HH:mm 且开始早于结束）"))
                }
                slot.copy(
                    startTime = normStart,
                    endTime = normEnd,
                    alias = slot.alias?.trim()?.takeIf { it.isNotEmpty() },
                )
            }
        } else {
            emptyList()
        }

        val validatedConfig = rawModel.config?.let { cfg ->
            val startDateStr = cfg.semesterStartDate?.trim()?.takeIf { it.isNotEmpty() }
            if (startDateStr != null) {
                try {
                    LocalDate.parse(startDateStr)
                } catch (_: Exception) {
                    return Result.failure(IllegalArgumentException("config.semesterStartDate 日期格式不合法（$startDateStr），需为 YYYY-MM-DD 格式"))
                }
            }
            if (cfg.semesterTotalWeeks !in 1..30) {
                return Result.failure(IllegalArgumentException("config.semesterTotalWeeks=${cfg.semesterTotalWeeks} 超出合理范围（1~30 周）"))
            }
            if (cfg.firstDayOfWeek !in 1..7) {
                return Result.failure(IllegalArgumentException("config.firstDayOfWeek=${cfg.firstDayOfWeek} 不合法，应为 1~7"))
            }
            cfg.copy(semesterStartDate = startDateStr)
        }

        val normalizedModel = rawModel.copy(
            courses = normalizedCourses,
            timeSlots = normalizedSlots.ifEmpty { rawModel.timeSlots },
            config = validatedConfig,
        )

        if (normalizedSlots.isNotEmpty()) {
            val maxSlot = normalizedSlots.size
            val overflowCourses = normalizedCourses.filter { !it.isCustomTime && (it.endSection ?: 0) > maxSlot }
            if (overflowCourses.isNotEmpty()) {
                warnings += "有 ${overflowCourses.size} 条课程的结束节次超过当前 timeSlots 总节数（$maxSlot 节）"
            }
        }

        val uniqueNamesAll = normalizedCourses.map { it.name }.distinct()
        return Result.success(
            AiImportPreview(
                model = normalizedModel,
                courseCount = normalizedCourses.size,
                uniqueCourseCount = uniqueNamesAll.size,
                hasTimeSlots = normalizedSlots.isNotEmpty(),
                timeSlotCount = normalizedSlots.size,
                hasConfig = validatedConfig != null,
                sampleCourseNames = uniqueNamesAll.take(6),
                warnings = warnings.distinct().take(3),
            )
        )
    }

    /**
     * 规范化 HH:mm 时间字符串（兼容单数字小时如 "8:00" -> "08:00"）。
     */
    private fun normalizeTimeString(raw: String?): String? {
        val trimmed = raw?.trim() ?: return null
        if (!timeRegex.matches(trimmed)) return null
        val colonIdx = trimmed.indexOf(':')
        if (colonIdx <= 0) return null
        val hour = trimmed.substring(0, colonIdx).padStart(2, '0')
        val minute = trimmed.substring(colonIdx + 1)
        return "$hour:$minute"
    }

    /**
     * 剥离 Markdown 代码块围栏、零宽字符与前后多余文字，提取最外层 `{ ... }`（兼容裸 `[...]` 课程数组）。
     */
    private fun extractJsonObject(raw: String): String? {
        var text = raw
            .replace("\uFEFF", "")
            .replace("\u200B", "")
            .replace("\u200C", "")
            .replace("\u200D", "")
            .replace('\u00A0', ' ')
            .trim()
        if (text.isEmpty()) return null

        // 若包含一个或多个 ```json / ``` 代码块，优先选取含 "courses" 或包含课程对象的内容块
        val fenceRegex = Regex("```(?:json|JSON)?\\s*([\\s\\S]*?)```")
        val fencedMatches = fenceRegex.findAll(text).map { it.groupValues[1].trim() }.filter { it.isNotEmpty() }.toList()
        if (fencedMatches.isNotEmpty()) {
            text = fencedMatches.firstOrNull { it.contains("\"courses\"") }
                ?: fencedMatches.firstOrNull { it.trimStart().startsWith("[") && it.contains("\"name\"") }
                ?: fencedMatches.maxByOrNull { it.length }
                ?: text
        } else {
            // 容错未闭合的代码块开头 ```json
            text = text.removePrefix("```json").removePrefix("```JSON").removePrefix("```").trim()
        }

        val candidates = findTopLevelJsonCandidates(text)
        if (candidates.isNotEmpty()) {
            // 优先匹配包含 "courses" 的顶层对象
            val objectCandidates = candidates.filter { it.startsWith("{") }
            val coursesObj = objectCandidates.firstOrNull { it.contains("\"courses\"") }
            if (coursesObj != null) return coursesObj

            // 若无含 "courses" 的对象，再检查顶层数组（如裸 [{ "name": ... }]）
            val arrayCandidate = candidates.lastOrNull { cand ->
                cand.startsWith("[") && cand.drop(1).trimStart().startsWith("{")
            }
            if (arrayCandidate != null) {
                return """{"courses":$arrayCandidate}"""
            }

            if (objectCandidates.isNotEmpty()) {
                return objectCandidates.maxByOrNull { it.length }
            }
        }

        // 回退：扫描不完整/未闭合噪声中的最外层 { ... }
        val firstBrace = text.indexOf('{')
        val lastBrace = text.lastIndexOf('}')
        if (firstBrace != -1 && lastBrace > firstBrace) {
            return text.substring(firstBrace, lastBrace + 1).trim()
        }
        return null
    }

    /**
     * 在文本中扫描平衡的顶层 `{...}` 或 `[...]` 片段，跳过字符串内部引号与转义符，
     * 避免前导 `[1]` 或说明性 `{示例}` 干扰提取真实 JSON。
     */
    private fun findTopLevelJsonCandidates(text: String): List<String> {
        val results = mutableListOf<String>()
        var i = 0
        while (i < text.length) {
            val startChar = text[i]
            if (startChar == '{' || startChar == '[') {
                val closeChar = if (startChar == '{') '}' else ']'
                var depth = 0
                var inString = false
                var escaped = false
                var j = i
                var matchedEnd = -1
                while (j < text.length) {
                    val ch = text[j]
                    if (inString) {
                        if (escaped) {
                            escaped = false
                        } else if (ch == '\\') {
                            escaped = true
                        } else if (ch == '"') {
                            inString = false
                        }
                    } else {
                        when (ch) {
                            '"' -> inString = true
                            startChar -> depth++
                            closeChar -> {
                                depth--
                                if (depth == 0) {
                                    matchedEnd = j
                                    break
                                }
                            }
                        }
                    }
                    j++
                }
                if (matchedEnd != -1) {
                    results += text.substring(i, matchedEnd + 1).trim()
                    i = matchedEnd + 1
                    continue
                }
            }
            i++
        }
        return results
    }

    /**
     * 容错清洗字符串外层的 `//`、`/* ... */` 注释与 `}` / `]` 前的尾随逗号。
     */
    private fun sanitizeJsonLenient(jsonText: String): String {
        val sb = StringBuilder(jsonText.length)
        var inString = false
        var escaped = false
        var i = 0
        while (i < jsonText.length) {
            val ch = jsonText[i]
            if (inString) {
                sb.append(ch)
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
                i++
            } else {
                if (ch == '"') {
                    inString = true
                    sb.append(ch)
                    i++
                } else if (ch == '/' && i + 1 < jsonText.length && jsonText[i + 1] == '/') {
                    // 跳过单行注释至换行符
                    while (i < jsonText.length && jsonText[i] != '\n') {
                        i++
                    }
                } else if (ch == '/' && i + 1 < jsonText.length && jsonText[i + 1] == '*') {
                    // 跳过块注释 /* ... */
                    i += 2
                    while (i + 1 < jsonText.length && !(jsonText[i] == '*' && jsonText[i + 1] == '/')) {
                        i++
                    }
                    i = (i + 2).coerceAtMost(jsonText.length)
                } else {
                    sb.append(ch)
                    i++
                }
            }
        }
        return removeTrailingCommas(sb.toString())
    }

    private fun removeTrailingCommas(input: String): String {
        val sb = StringBuilder(input.length)
        var inString = false
        var escaped = false
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (inString) {
                sb.append(ch)
                if (escaped) escaped = false
                else if (ch == '\\') escaped = true
                else if (ch == '"') inString = false
                i++
                continue
            }
            if (ch == '"') {
                inString = true
                sb.append(ch)
                i++
                continue
            }
            if (ch == ',') {
                var j = i + 1
                while (j < input.length && input[j].isWhitespace()) j++
                if (j < input.length && (input[j] == '}' || input[j] == ']')) {
                    i++
                    continue
                }
            }
            sb.append(ch)
            i++
        }
        return sb.toString()
    }

    private fun formatSerializationError(e: Exception): String {
        val rawMsg = e.message.orEmpty()
        val firstLine = rawMsg.lineSequence().firstOrNull()?.take(140).orEmpty()
        return when {
            rawMsg.contains("Field 'courses' is required", ignoreCase = true) ->
                "JSON 缺少必填字段 \"courses\"（课程列表）"
            rawMsg.contains("Field 'name' is required", ignoreCase = true) ->
                "存在课程缺少必填字段 \"name\"（课程名称）"
            rawMsg.contains("Field 'day' is required", ignoreCase = true) ->
                "存在课程缺少必填字段 \"day\"（星期 1~7）"
            rawMsg.contains("weeks", ignoreCase = true) && (
                rawMsg.contains("Unexpected JSON token", ignoreCase = true) ||
                    rawMsg.contains("Expected start of the array", ignoreCase = true)
                ) ->
                "\"weeks\" 字段格式错误：必须为整数数组（如 [1, 2, 3]），不能是字符串或单个数字"
            rawMsg.contains("Expected start of the array", ignoreCase = true) ->
                "数组字段格式错误（如 courses / weeks / timeSlots 应为 [ ... ]）"
            rawMsg.contains("Expected numeric literal", ignoreCase = true) ||
                rawMsg.contains("Failed to parse int", ignoreCase = true) ->
                "数字字段格式错误（day、startSection、endSection、weeks 等需为整数，不要带引号或文字）：$firstLine"
            firstLine.isNotBlank() ->
                "JSON 解析失败：$firstLine"
            else ->
                "JSON 语法错误，请确认内容完整且未被 AI 截断"
        }
    }
}
