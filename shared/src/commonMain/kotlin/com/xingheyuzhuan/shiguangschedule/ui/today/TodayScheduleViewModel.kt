package com.xingheyuzhuan.shiguangschedule.ui.today

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xingheyuzhuan.shiguangschedule.data.db.main.Course
import com.xingheyuzhuan.shiguangschedule.data.db.main.CourseTableConfig
import com.xingheyuzhuan.shiguangschedule.data.db.main.CourseWithWeeks
import com.xingheyuzhuan.shiguangschedule.data.db.main.TimeSlot
import com.xingheyuzhuan.shiguangschedule.data.model.Holiday
import com.xingheyuzhuan.shiguangschedule.data.model.ScheduleGridStyle
import com.xingheyuzhuan.shiguangschedule.data.repository.AppSettingsRepository
import com.xingheyuzhuan.shiguangschedule.data.repository.CourseTableRepository
import com.xingheyuzhuan.shiguangschedule.data.repository.StyleSettingsRepository
import com.xingheyuzhuan.shiguangschedule.data.repository.TimeScheduleRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime
import org.koin.core.annotation.KoinViewModel
import kotlin.time.Clock

@KoinViewModel
class TodayScheduleViewModel(
    private val appSettingsRepository: AppSettingsRepository,
    private val courseTableRepository: CourseTableRepository,
    private val styleSettingsRepository: StyleSettingsRepository,
    private val timeScheduleRepository: TimeScheduleRepository
) : ViewModel() {

    companion object {
        private const val DEFAULT_SEMESTER_TOTAL_WEEKS = 20
        internal const val MAX_TIME_SORT_KEY = "99:99"
        internal const val DEFAULT_TIME_ZERO = "00:00"
        internal const val DEFAULT_OVERDUE_DAYS = 1
    }

    private fun currentLocalDate(): LocalDate =
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

    private val currentDateFlow = MutableStateFlow(currentLocalDate())

    /** 刷新当前系统日期（用于跨午夜或后台恢复时自动同步今日课表）。 */
    fun refreshDate() {
        val latest = currentLocalDate()
        if (currentDateFlow.value != latest) {
            currentDateFlow.value = latest
        }
    }

    val gridStyle: StateFlow<ScheduleGridStyle> = styleSettingsRepository.styleFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ScheduleGridStyle())

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<TodayUiState> = combine(
        appSettingsRepository.getAppSettings(),
        currentDateFlow
    ) { settings, today -> settings to today }
        .flatMapLatest { (settings, today) ->
            val tableId = settings.currentCourseTableId
            val dayOfWeek = today.dayOfWeek.isoDayNumber

            combine(
                appSettingsRepository.calculateCurrentWeekFromDb(),
                appSettingsRepository.getCourseTableConfigFlow(tableId),
                timeScheduleRepository.observeEffectiveTimeSlots(tableId, today)
            ) { weekIndex: Int?, config: CourseTableConfig?, timeSlots: List<TimeSlot> ->

                val startDate = config?.semesterStartDate?.let {
                    try { LocalDate.parse(it) } catch (e: Exception) { null }
                }

                val totalWeeks = (config?.semesterTotalWeeks ?: DEFAULT_SEMESTER_TOTAL_WEEKS).coerceAtLeast(1)
                val firstDayOfWeek = (config?.firstDayOfWeek ?: DayOfWeek.MONDAY.isoDayNumber).coerceIn(1, 7)

                // 判定今天是否处于生效的假期中
                val activeHoliday = findActiveHoliday(settings.holidays, today)

                val status = resolveTodayStatus(
                    startDate = startDate,
                    today = today,
                    weekIndex = weekIndex,
                )

                // 记录状态与精准计算所需的物理配置
                DataSnapshot(
                    status = status,
                    weekIndex = weekIndex,
                    timeSlots = timeSlots,
                    startDate = startDate,
                    totalWeeks = totalWeeks,
                    firstDayOfWeek = firstDayOfWeek,
                    isSkippedDay = activeHoliday != null,
                    holidayName = if (status == TodayStatus.Normal) activeHoliday?.name?.takeIf { it.isNotBlank() } else null
                )
            }.flatMapLatest { snapshot ->
                // 只有 Normal 状态且不是跳过日期时才查询数据库
                if (snapshot.status == TodayStatus.Normal && snapshot.weekIndex != null && !snapshot.isSkippedDay) {
                    courseTableRepository.getCoursesForDay(tableId, snapshot.weekIndex, dayOfWeek).map { courses ->
                        createSuccessState(courses, snapshot, today)
                    }
                } else {
                    // 如果是跳过日期或非正常学期状态，直接返回空课程列表
                    flowOf(createSuccessState(emptyList(), snapshot, today))
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TodayUiState.Loading)

    /**
     * 内部辅助快照类
     */
    private data class DataSnapshot(
        val status: TodayStatus,
        val weekIndex: Int?,
        val timeSlots: List<TimeSlot>,
        val startDate: LocalDate?,
        val totalWeeks: Int,
        val firstDayOfWeek: Int,
        val isSkippedDay: Boolean,
        val holidayName: String?
    )

    private fun createSuccessState(
        courses: List<CourseWithWeeks>,
        snapshot: DataSnapshot,
        today: LocalDate
    ): TodayUiState.Success {
        val displayModels = buildCourseDisplayModels(
            courses = courses,
            timeSlots = snapshot.timeSlots
        )

        return TodayUiState.Success(
            courses = displayModels,
            weekIndex = snapshot.weekIndex ?: 0,
            today = today,
            status = snapshot.status,
            startDate = snapshot.startDate,
            totalWeeks = snapshot.totalWeeks,
            firstDayOfWeek = snapshot.firstDayOfWeek,
            holidayName = snapshot.holidayName
        )
    }
}

internal fun findActiveHoliday(
    holidays: List<Holiday>,
    today: LocalDate
): Holiday? = holidays.firstOrNull { holiday ->
    holiday.isHoliday && holiday.dates.contains(today)
}

internal fun resolveTodayStatus(
    startDate: LocalDate?,
    today: LocalDate,
    weekIndex: Int?
): TodayStatus = when {
    startDate == null -> TodayStatus.NoSemesterConfig
    today < startDate -> TodayStatus.Vacation
    weekIndex == null -> TodayStatus.SemesterEnded
    else -> TodayStatus.Normal
}

internal fun calculateOverdueDays(
    today: LocalDate,
    startDate: LocalDate?,
    firstDayOfWeek: Int,
    totalWeeks: Int
): Int {
    if (startDate == null) return TodayScheduleViewModel.DEFAULT_OVERDUE_DAYS
    val targetDayOfWeek = DayOfWeek(firstDayOfWeek.coerceIn(1, 7))
    val daysShift = (startDate.dayOfWeek.ordinal - targetDayOfWeek.ordinal + 7) % 7
    val firstWeekStart = LocalDate.fromEpochDays(startDate.toEpochDays() - daysShift)
    val safeTotalWeeks = totalWeeks.coerceAtLeast(1)
    val semesterEndDate = LocalDate.fromEpochDays(
        firstWeekStart.toEpochDays() + (safeTotalWeeks * 7) - 1
    )
    return semesterEndDate.daysUntil(today).coerceAtLeast(TodayScheduleViewModel.DEFAULT_OVERDUE_DAYS)
}

internal fun buildCourseDisplayModels(
    courses: List<CourseWithWeeks>,
    timeSlots: List<TimeSlot>
): List<CourseDisplayModel> {
    val slotMap = timeSlots.associateBy { it.number }
    return courses.map { item ->
        val startSlot = slotMap[item.course.startSection]
        val endSlot = slotMap[item.course.endSection]
        CourseDisplayModel(
            course = item.course,
            startTime = item.course.customStartTime ?: startSlot?.startTime,
            endTime = item.course.customEndTime ?: endSlot?.endTime,
            courseWithWeeks = item
        )
    }.sortedWith(
        compareBy<CourseDisplayModel> { it.startTime ?: TodayScheduleViewModel.MAX_TIME_SORT_KEY }
            .thenBy { it.endTime ?: TodayScheduleViewModel.MAX_TIME_SORT_KEY }
    )
}

internal fun findTargetScrollIndex(
    courses: List<CourseDisplayModel>,
    currentTime: LocalTime
): Int {
    if (courses.isEmpty()) return 0
    val firstActiveIndex = courses.indexOfFirst { model ->
        try {
            LocalTime.parse(model.endTime ?: TodayScheduleViewModel.DEFAULT_TIME_ZERO) > currentTime
        } catch (_: Exception) {
            true
        }
    }
    return if (firstActiveIndex == -1) {
        (courses.size - 1).coerceAtLeast(0)
    } else {
        firstActiveIndex
    }
}

internal fun evaluateCourseTimeState(
    startTime: String?,
    endTime: String?,
    currentTime: LocalTime
): Pair<Boolean, Boolean> {
    val parsedStart = try {
        startTime?.let { LocalTime.parse(it) }
    } catch (_: Exception) {
        null
    }
    val parsedEnd = try {
        endTime?.let { LocalTime.parse(it) }
    } catch (_: Exception) {
        null
    }
    val finished = parsedEnd != null && currentTime >= parsedEnd
    val ongoing = parsedStart != null && parsedEnd != null &&
        parsedStart < parsedEnd &&
        currentTime >= parsedStart && currentTime < parsedEnd
    return finished to ongoing
}

@Immutable
data class CourseDisplayModel(
    val course: Course,
    val startTime: String?,
    val endTime: String?,
    val courseWithWeeks: CourseWithWeeks? = null
)

enum class TodayStatus { Normal, NoSemesterConfig, SemesterEnded, Vacation }

@Immutable
sealed class TodayUiState {
    @Immutable
    data object Loading : TodayUiState()
    @Immutable
    data class Success(
        val courses: List<CourseDisplayModel>,
        val weekIndex: Int,
        val today: LocalDate,
        val status: TodayStatus,
        val startDate: LocalDate?,
        val totalWeeks: Int,
        val firstDayOfWeek: Int,
        val holidayName: String? = null
    ) : TodayUiState()
}