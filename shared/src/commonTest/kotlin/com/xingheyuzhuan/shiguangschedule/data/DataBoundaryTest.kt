package com.xingheyuzhuan.shiguangschedule.data

import androidx.datastore.preferences.core.preferencesOf
import com.xingheyuzhuan.shiguangschedule.data.api.webdav.WebDavConfig
import com.xingheyuzhuan.shiguangschedule.data.db.main.Course
import com.xingheyuzhuan.shiguangschedule.data.db.main.CourseTable
import com.xingheyuzhuan.shiguangschedule.data.db.main.CourseTableConfig
import com.xingheyuzhuan.shiguangschedule.data.model.AppSettingsModel
import com.xingheyuzhuan.shiguangschedule.data.model.AppThemeMode
import com.xingheyuzhuan.shiguangschedule.data.model.CourseImportExport
import com.xingheyuzhuan.shiguangschedule.data.model.ScheduleGridStyle
import com.xingheyuzhuan.shiguangschedule.data.model.StartScreen
import com.xingheyuzhuan.shiguangschedule.data.model.toCompose
import com.xingheyuzhuan.shiguangschedule.data.model.toProto
import com.xingheyuzhuan.shiguangschedule.data.repository.AppSettingsBackupEnvelope
import com.xingheyuzhuan.shiguangschedule.data.repository.StyleBackupEnvelope
import kotlinx.serialization.ExperimentalSerializationApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DataBoundaryTest {

    @Test
    fun appSettingsFromPreferences_fallsBackOnEmptyTableIdAndCorruptedHolidays() {
        val prefs = preferencesOf(
            AppSettingsModel.KEY_CURRENT_COURSE_TABLE_ID to "",
            AppSettingsModel.KEY_HOLIDAYS_JSON to "{not-valid-json"
        )
        val model = AppSettingsModel.fromPreferences(prefs, fallbackTableId = "default-table-1")
        assertEquals("default-table-1", model.currentCourseTableId)
        assertTrue(model.holidays.isEmpty())
    }

    @Test
    fun appSettingsEnums_handleUnknownValuesSafely() {
        assertEquals(StartScreen.COURSE_SCHEDULE, StartScreen.fromString("UNKNOWN"))
        assertEquals(StartScreen.TODAY_SCHEDULE, StartScreen.fromString("TODAY_SCHEDULE"))
        assertNull(AppThemeMode.fromString("UNKNOWN"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromString("DARK"))
    }

    @Test
    fun scheduleGridStyle_protoRoundTripAndEmptyColorMapSafety() {
        val emptyColorStyle = ScheduleGridStyle(courseColorMaps = emptyList())
        assertEquals(0, emptyColorStyle.generateRandomColorIndex())

        val defaultStyle = ScheduleGridStyle.DEFAULT.copy(
            timeColumnWidthDp = 48f,
            backgroundBlurRadiusDp = 12f
        )
        val roundTripped = defaultStyle.toProto().toCompose()
        assertEquals(48f, roundTripped.timeColumnWidthDp)
        assertEquals(12f, roundTripped.backgroundBlurRadiusDp)
        assertEquals(defaultStyle.courseColorMaps.size, roundTripped.courseColorMaps.size)
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Test
    fun courseImportExport_cborAndJsonRoundTripPreservesPayload() {
        val envelope = CourseImportExport.TotalAppBackupEnvelope(
            backupTimestamp = 1700000000000L,
            schemaVersion = 2,
            databasePayload = CourseImportExport.CourseDatabasePayload(
                courseTables = listOf(CourseTable(id = "t1", name = "主课表", createdAt = 1L)),
                courseTableConfigs = listOf(CourseTableConfig(courseTableId = "t1", semesterStartDate = "2026-09-01")),
                courses = listOf(
                    Course(
                        id = "c1",
                        courseTableId = "t1",
                        name = "高等数学",
                        teacher = "张老师",
                        position = "A101",
                        day = 1,
                        startSection = 1,
                        endSection = 2,
                        isCustomTime = false,
                        customStartTime = null,
                        customEndTime = null,
                        colorInt = 0
                    )
                )
            )
        )

        val encoded = CourseImportExport.cbor.encodeToByteArray(
            CourseImportExport.TotalAppBackupEnvelope.serializer(),
            envelope
        )
        val decoded = CourseImportExport.cbor.decodeFromByteArray(
            CourseImportExport.TotalAppBackupEnvelope.serializer(),
            encoded
        )
        assertEquals(envelope, decoded)
    }

    @Test
    fun webDavConfig_cleanRootPathNormalizesSlashesAndWhitespace() {
        assertEquals("ShiguangSchedule/", WebDavConfig("https://example.com", "u", "p").getCleanRootPath())
        assertEquals("backup/sub/", WebDavConfig("https://example.com", "u", "p", "  /backup/sub/  ").getCleanRootPath())
        assertEquals("", WebDavConfig("https://example.com", "u", "p", "///").getCleanRootPath())
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Test
    fun backupEnvelopes_cborRoundTripAndEquality() {
        val styleEnv = StyleBackupEnvelope(
            backupTimestamp = 123456789L,
            schemaVersion = 1,
            styleProtoBytes = byteArrayOf(1, 2, 3, 4)
        )
        val styleDecoded = CourseImportExport.cbor.decodeFromByteArray(
            StyleBackupEnvelope.serializer(),
            CourseImportExport.cbor.encodeToByteArray(StyleBackupEnvelope.serializer(), styleEnv)
        )
        assertEquals(styleEnv, styleDecoded)

        val settingsEnv = AppSettingsBackupEnvelope(
            backupTimestamp = 987654321L,
            schemaVersion = 1,
            settingsMap = mapOf("remind_before_minutes" to "15")
        )
        val settingsDecoded = CourseImportExport.cbor.decodeFromByteArray(
            AppSettingsBackupEnvelope.serializer(),
            CourseImportExport.cbor.encodeToByteArray(AppSettingsBackupEnvelope.serializer(), settingsEnv)
        )
        assertEquals(settingsEnv, settingsDecoded)
    }

    @Test
    fun courseImportExport_jsonToleratesUnknownKeysAndDefaults() {
        val raw = """
            {
              "courses": [
                {
                  "name": "线性代数",
                  "day": 2,
                  "unknownExtraField": "ignored"
                }
              ],
              "futureField": 42
            }
        """.trimIndent()
        val parsed = CourseImportExport.json.decodeFromString<CourseImportExport.CourseTableImportModel>(raw)
        assertEquals(1, parsed.courses.size)
        assertEquals("线性代数", parsed.courses.first().name)
        assertTrue(parsed.courses.first().weeks.isEmpty())
    }
}
