package com.xingheyuzhuan.shiguangschedule.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xingheyuzhuan.shiguangschedule.Destination
import com.xingheyuzhuan.shiguangschedule.data.model.ScheduleGridStyle
import com.xingheyuzhuan.shiguangschedule.ui.components.LocalScaffoldPadding
import com.xingheyuzhuan.shiguangschedule.ui.schedule.components.CourseDetailBottomSheet
import com.xingheyuzhuan.shiguangschedule.ui.schedule.model.MergedCourseBlock
import com.xingheyuzhuan.shiguangschedule.ui.theme.LocalIsDarkTheme
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.action_go_to_settings
import shiguangschedule.shared.generated.resources.calendar_today_24px
import shiguangschedule.shared.generated.resources.chevron_right_24px
import shiguangschedule.shared.generated.resources.course_position_prefix
import shiguangschedule.shared.generated.resources.course_teacher_prefix
import shiguangschedule.shared.generated.resources.date_format_year_month_day
import shiguangschedule.shared.generated.resources.label_credit
import shiguangschedule.shared.generated.resources.label_remark
import shiguangschedule.shared.generated.resources.status_not_set
import shiguangschedule.shared.generated.resources.status_semester_ended
import shiguangschedule.shared.generated.resources.text_no_courses_today
import shiguangschedule.shared.generated.resources.title_current_week
import shiguangschedule.shared.generated.resources.title_semester_not_set
import shiguangschedule.shared.generated.resources.title_today_schedule
import shiguangschedule.shared.generated.resources.title_vacation
import shiguangschedule.shared.generated.resources.title_vacation_until_start
import shiguangschedule.shared.generated.resources.week_days_full_names
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.time.Clock

private const val DEFAULT_TIME_ZERO = "00:00"
private const val EMPTY_TIME_PLACEHOLDER = "--:--"
private const val DEFAULT_DAYS_ZERO = "0"
private const val DEFAULT_OVERDUE_DAYS = 1

@Composable
fun TodayScheduleScreen(
    onNavigate: (Destination) -> Unit,
    onBack: () -> Unit,
    viewModel: TodayScheduleViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val gridStyle by viewModel.gridStyle.collectAsStateWithLifecycle()
    val isDark = LocalIsDarkTheme.current
    val scrollBehavior = MiuixScrollBehavior()
    val surfaceColor = MiuixTheme.colorScheme.surface
    val backdrop = rememberLayerBackdrop {
        drawRect(surfaceColor)
        drawContent()
    }
    var selectedBlockForDetail by remember { mutableStateOf<MergedCourseBlock?>(null) }

    MiuixScaffold(
        containerColor = surfaceColor,
        topBar = {
            GlassTopAppBar(
                title = stringResource(Res.string.title_today_schedule),
                expandable = true,
                progressiveBlur = true,
                backdrop = backdrop,
                scrollBehavior = scrollBehavior,
            )
        }
    ) { innerPadding ->
        when (val state = uiState) {
            is TodayUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = MiuixTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp),
                        strokeWidth = 3.dp
                    )
                }
            }
            is TodayUiState.Success -> {
                TodayContent(
                    state = state,
                    gridStyle = gridStyle,
                    isDark = isDark,
                    innerPadding = innerPadding,
                    modifier = Modifier
                        .layerBackdrop(backdrop)
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    onCourseClick = { model ->
                        val cw = model.courseWithWeeks
                        if (cw != null) {
                            selectedBlockForDetail = MergedCourseBlock(
                                day = cw.course.day,
                                startSection = (cw.course.startSection ?: 1).toFloat(),
                                endSection = (cw.course.endSection ?: 1).toFloat(),
                                courses = listOf(cw),
                                clusterCourses = listOf(cw)
                            )
                        } else {
                            onNavigate(Destination.AddEditCourse(courseId = model.course.id))
                        }
                    },
                    onNavigateToSettings = { onNavigate(Destination.Settings) }
                )
            }
        }
    }

    selectedBlockForDetail?.let { block ->
        CourseDetailBottomSheet(
            block = block,
            onDismissRequest = { selectedBlockForDetail = null },
            onEditClick = { courseId ->
                selectedBlockForDetail = null
                onNavigate(Destination.AddEditCourse(courseId = courseId))
            }
        )
    }
}

@Composable
fun TodayContent(
    state: TodayUiState.Success,
    gridStyle: ScheduleGridStyle,
    isDark: Boolean,
    innerPadding: PaddingValues = PaddingValues(),
    modifier: Modifier = Modifier,
    onCourseClick: ((CourseDisplayModel) -> Unit)? = null,
    onNavigateToSettings: (() -> Unit)? = null
) {
    val currentTime = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).time }

    val targetScrollIndex = remember(state.courses, currentTime) {
        val firstActiveIndex = state.courses.indexOfFirst { model ->
            try {
                LocalTime.parse(model.endTime ?: DEFAULT_TIME_ZERO) >= currentTime
            } catch (e: Exception) {
                true
            }
        }

        if (firstActiveIndex == -1) {
            (state.courses.size - 1).coerceAtLeast(0)
        } else {
            firstActiveIndex
        }
    }

    val scrollState = rememberLazyListState(
        initialFirstVisibleItemIndex = targetScrollIndex
    )

    val layoutDirection = LocalLayoutDirection.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = 16.dp + innerPadding.calculateStartPadding(layoutDirection),
                end = 16.dp + innerPadding.calculateEndPadding(layoutDirection),
                top = innerPadding.calculateTopPadding()
            )
    ) {
        val weekDays = stringArrayResource(Res.array.week_days_full_names)

        val year = state.today.year.toString()
        val month = state.today.month.number.toString()
        val day = state.today.day.toString()

        val formattedDate = stringResource(Res.string.date_format_year_month_day, year, month, day)

        val dateStr = remember(state.today, weekDays, formattedDate) {
            val weekDayName = weekDays.getOrNull(state.today.dayOfWeek.isoDayNumber - 1).orEmpty()
            "$formattedDate $weekDayName"
        }

        val overdueDays = remember(state.today, state.startDate, state.firstDayOfWeek, state.totalWeeks) {
            if (state.startDate != null) {
                val targetDayOfWeek = DayOfWeek(state.firstDayOfWeek)
                val daysShift = (state.startDate.dayOfWeek.ordinal - targetDayOfWeek.ordinal + 7) % 7
                val firstWeekStart = LocalDate.fromEpochDays(state.startDate.toEpochDays() - daysShift)
                val semesterEndDate = LocalDate.fromEpochDays(
                    firstWeekStart.toEpochDays() + (state.totalWeeks * 7) - 1
                )
                semesterEndDate.daysUntil(state.today).coerceAtLeast(DEFAULT_OVERDUE_DAYS)
            } else {
                DEFAULT_OVERDUE_DAYS
            }
        }

        val subTitle = when (state.status) {
            TodayStatus.NoSemesterConfig -> stringResource(Res.string.status_not_set)
            TodayStatus.Vacation -> {
                val days = if (state.startDate != null) {
                    state.today.daysUntil(state.startDate).toString()
                } else DEFAULT_DAYS_ZERO
                stringResource(Res.string.title_vacation_until_start, days)
            }
            TodayStatus.SemesterEnded -> stringResource(Res.string.status_semester_ended, overdueDays)
            TodayStatus.Normal -> stringResource(Res.string.title_current_week, state.weekIndex.toString())
        }

        val badgeContainerColor = when (state.status) {
            TodayStatus.Normal -> MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)
            TodayStatus.NoSemesterConfig, TodayStatus.SemesterEnded -> MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
            TodayStatus.Vacation -> MiuixTheme.colorScheme.surfaceContainerHigh
        }
        val badgeTextColor = when (state.status) {
            TodayStatus.Normal -> MiuixTheme.colorScheme.primary
            TodayStatus.NoSemesterConfig, TodayStatus.SemesterEnded -> MaterialTheme.colorScheme.error
            TodayStatus.Vacation -> MiuixTheme.colorScheme.onSurfaceVariantSummary
        }
        val headerStartInset = (GlassTopAppBarDefaults.HorizontalPadding - 16.dp).coerceAtLeast(0.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = headerStartInset, top = 10.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = dateStr,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeContainerColor)
                    .then(
                        if (state.status == TodayStatus.NoSemesterConfig && onNavigateToSettings != null) {
                            Modifier.clickable(onClick = onNavigateToSettings)
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = subTitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeTextColor
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val scaffoldPadding = LocalScaffoldPadding.current
        val bottomClearance = scaffoldPadding.calculateBottomPadding() +
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp

        if (state.courses.isEmpty()) {
            EmptyStateView(
                status = state.status,
                subTitle = subTitle,
                bottomPadding = bottomClearance,
                onNavigateToSettings = onNavigateToSettings
            )
        } else {
            LazyColumn(
                state = scrollState,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(top = 4.dp, bottom = bottomClearance),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                itemsIndexed(
                    items = state.courses,
                    key = { _, model -> model.course.id }
                ) { index, model ->
                    CourseTimelineItem(
                        model = model,
                        gridStyle = gridStyle,
                        isDark = isDark,
                        currentTime = currentTime,
                        isFirst = index == 0,
                        isLast = index == state.courses.lastIndex,
                        onClick = onCourseClick?.let { callback -> { callback(model) } }
                    )
                }
            }
        }
    }
}

@Composable
fun CourseTimelineItem(
    model: CourseDisplayModel,
    gridStyle: ScheduleGridStyle,
    isDark: Boolean,
    currentTime: LocalTime = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).time },
    isFirst: Boolean = false,
    isLast: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val (isFinished, isOngoing) = remember(model.startTime, model.endTime, currentTime) {
        val parsedStart = try {
            model.startTime?.let { LocalTime.parse(it) }
        } catch (e: Exception) {
            null
        }
        val parsedEnd = try {
            model.endTime?.let { LocalTime.parse(it) }
        } catch (e: Exception) {
            null
        }
        val finished = parsedEnd != null && parsedEnd < currentTime
        val ongoing = parsedStart != null && parsedEnd != null && currentTime in parsedStart..parsedEnd
        finished to ongoing
    }

    val colorPair = gridStyle.courseColorMaps.getOrElse(model.course.colorInt) {
        ScheduleGridStyle.DEFAULT_COLOR_MAPS[0]
    }
    val themeColor = if (isDark) colorPair.dark else colorPair.light
    val cardShape = RoundedCornerShape(18.dp)
    val railColor = MiuixTheme.colorScheme.dividerLine
    val dotColor = when {
        isOngoing -> MiuixTheme.colorScheme.primary
        isFinished -> MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.35f)
        else -> MiuixTheme.colorScheme.primary.copy(alpha = 0.45f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .graphicsLayer(alpha = if (isFinished) 0.55f else 1f)
    ) {
        Column(
            modifier = Modifier
                .width(56.dp)
                .padding(top = 6.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = model.startTime ?: EMPTY_TIME_PLACEHOLDER,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    textDecoration = if (isFinished) TextDecoration.LineThrough else null
                ),
                fontWeight = FontWeight.Bold,
                color = if (isOngoing) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onBackground
            )
            Text(
                text = model.endTime ?: EMPTY_TIME_PLACEHOLDER,
                style = MaterialTheme.typography.labelSmall,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }

        Column(
            modifier = Modifier
                .width(22.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(1.5.dp)
                    .height(12.dp)
                    .background(if (isFirst) androidx.compose.ui.graphics.Color.Transparent else railColor)
            )
            Box(
                modifier = Modifier
                    .size(if (isOngoing) 11.dp else 8.dp)
                    .clip(CircleShape)
                    .background(if (isOngoing) dotColor.copy(alpha = 0.22f) else dotColor),
                contentAlignment = Alignment.Center
            ) {
                if (isOngoing) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(1.5.dp)
                    .weight(1f)
                    .background(if (isLast) androidx.compose.ui.graphics.Color.Transparent else railColor)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            MiuixCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isOngoing) {
                            Modifier.border(1.5.dp, MiuixTheme.colorScheme.primary, cardShape)
                        } else {
                            Modifier
                        }
                    )
                    .clip(cardShape)
                    .then(
                        if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
                    ),
                cornerRadius = 18.dp,
                colors = MiuixCardDefaults.defaultColors(
                    color = themeColor
                ),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = model.course.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (isFinished) TextDecoration.LineThrough else null
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (model.course.position.isNotBlank()) {
                        Text(
                            text = stringResource(Res.string.course_position_prefix, model.course.position),
                            style = MaterialTheme.typography.bodySmall,
                            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                            modifier = Modifier.padding(top = 1.dp)
                        )
                    }

                    if (model.course.teacher.isNotBlank()) {
                        Text(
                            text = stringResource(Res.string.course_teacher_prefix, model.course.teacher),
                            style = MaterialTheme.typography.bodySmall,
                            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                        )
                    }

                    val credit = model.course.credit
                    if (credit != null && credit > 0f) {
                        val creditValStr = if (credit % 1f == 0f) {
                            credit.toInt().toString()
                        } else {
                            credit.toString()
                        }
                        val creditLabel = stringResource(Res.string.label_credit)
                        Text(
                            text = "$creditLabel: $creditValStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                        )
                    }
                }
            }
            model.course.remark?.takeIf { it.isNotBlank() }?.let { remark ->
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(Res.string.label_remark),
                            style = MaterialTheme.typography.labelSmall,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = remark,
                            style = MaterialTheme.typography.bodySmall,
                            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStateView(
    status: TodayStatus,
    subTitle: String,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onNavigateToSettings: (() -> Unit)?
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = bottomPadding),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = vectorResource(Res.drawable.calendar_today_24px),
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            val titleText = when (status) {
                TodayStatus.NoSemesterConfig -> stringResource(Res.string.title_semester_not_set)
                TodayStatus.Vacation -> stringResource(Res.string.title_vacation)
                else -> stringResource(Res.string.text_no_courses_today)
            }
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onBackground
            )
            if (status == TodayStatus.NoSemesterConfig && onNavigateToSettings != null) {
                Row(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MiuixTheme.colorScheme.primary)
                        .clickable(onClick = onNavigateToSettings)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.action_go_to_settings),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onPrimary
                    )
                    Icon(
                        imageVector = vectorResource(Res.drawable.chevron_right_24px),
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else if (status == TodayStatus.Vacation || status == TodayStatus.SemesterEnded) {
                Text(
                    text = subTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        }
    }
}