package com.xingheyuzhuan.shiguangschedule.ui.schedule

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.xingheyuzhuan.shiguangschedule.Destination
import com.xingheyuzhuan.shiguangschedule.data.db.main.CourseTable
import com.xingheyuzhuan.shiguangschedule.data.model.schedule_style.ScheduleModeProto
import com.xingheyuzhuan.shiguangschedule.navigation.AddEditCourseChannel
import com.xingheyuzhuan.shiguangschedule.navigation.PresetCourseData
import com.xingheyuzhuan.shiguangschedule.ui.components.CourseTablePickerDialog
import com.xingheyuzhuan.shiguangschedule.ui.components.LocalScaffoldPadding
import com.xingheyuzhuan.shiguangschedule.ui.components.NavigationBarController
import com.xingheyuzhuan.shiguangschedule.ui.schedule.components.CourseDetailBottomSheet
import com.xingheyuzhuan.shiguangschedule.ui.schedule.components.FloatingCourseBar
import com.xingheyuzhuan.shiguangschedule.ui.schedule.components.ScheduleGrid
import com.xingheyuzhuan.shiguangschedule.ui.schedule.components.ScheduleGridActions
import com.xingheyuzhuan.shiguangschedule.ui.schedule.components.ScheduleGridStyleComposed
import com.xingheyuzhuan.shiguangschedule.ui.schedule.components.ScheduleGridViewState
import com.xingheyuzhuan.shiguangschedule.ui.schedule.components.WeekSelectorBottomSheet
import com.xingheyuzhuan.shiguangschedule.ui.schedule.components.rememberScheduleGridState
import com.xingheyuzhuan.shiguangschedule.ui.schedule.model.MergedCourseBlock
import com.xingheyuzhuan.shiguangschedule.ui.schedule.model.WeeklyScheduleUiState
import com.xingheyuzhuan.shiguangschedule.ui.schedule.util.startOfWeek
import com.xingheyuzhuan.shiguangschedule.ui.theme.LocalIsDarkTheme
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.action_select_table
import shiguangschedule.shared.generated.resources.arrow_drop_down_24px
import shiguangschedule.shared.generated.resources.calendar_today_24px
import shiguangschedule.shared.generated.resources.format_week_display
import shiguangschedule.shared.generated.resources.ic_t_schedule_icon
import shiguangschedule.shared.generated.resources.snackbar_add_course_within_semester
import shiguangschedule.shared.generated.resources.swap_horiz_24px
import shiguangschedule.shared.generated.resources.title_current_week
import shiguangschedule.shared.generated.resources.title_semester_not_set
import shiguangschedule.shared.generated.resources.title_vacation
import shiguangschedule.shared.generated.resources.title_vacation_until_start
import shiguangschedule.shared.generated.resources.widget_title_today
import kotlin.time.Clock

private const val INFINITE_PAGER_CENTER = Int.MAX_VALUE / 2

@Composable
fun WeeklyScheduleScreen(
    onNavigate: (Destination) -> Unit,
    onBack: () -> Unit,
    isActiveTab: Boolean = true,
    viewModel: WeeklyScheduleViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val isDataReady = uiState.isLoaded

    Crossfade(
        targetState = isDataReady,
        animationSpec = tween(durationMillis = 300),
        modifier = Modifier.fillMaxSize()
    ) { ready ->
        if (!ready) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(Res.drawable.ic_t_schedule_icon),
                        contentDescription = null,
                        modifier = Modifier.size(96.dp)
                    )
                }
            }
        } else {
            WeeklyScheduleContentLoaded(
                uiState = uiState,
                viewModel = viewModel,
                isActiveTab = isActiveTab,
                onNavigate = onNavigate,
            )
        }
    }
}

@Composable
private fun WeeklyScheduleContentLoaded(
    uiState: WeeklyScheduleUiState,
    viewModel: WeeklyScheduleViewModel,
    isActiveTab: Boolean,
    onNavigate: (Destination) -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    LaunchedEffect(isDark) {
        viewModel.updateDarkTheme(isDark)
    }
    val today = remember {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    }

    val coroutineScope = rememberCoroutineScope()
    val snackbarMsg = stringResource(Res.string.snackbar_add_course_within_semester)

    val pagerState = rememberPagerState(
        initialPage = INFINITE_PAGER_CENTER,
        pageCount = { Int.MAX_VALUE }
    )

    LaunchedEffect(pagerState, uiState.firstDayOfWeek) {
        val safeFirstDay = uiState.firstDayOfWeek.takeIf { it in 1..7 } ?: 1
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { pageIndex ->
                val offsetWeeks = (pageIndex - INFINITE_PAGER_CENTER).toLong()
                val firstDay = DayOfWeek(safeFirstDay)
                val thisMonday = today.startOfWeek(firstDay)
                val targetMonday = thisMonday.plus(offsetWeeks * 7, DateTimeUnit.DAY)
                viewModel.updatePagerDate(targetMonday)
            }
    }

    var showWeekSelector by remember { mutableStateOf(false) }
    var showTableSwitcher by remember { mutableStateOf(false) }
    var isGridHolding by remember { mutableStateOf(false) }
    var selectedBlockForDetail by remember { mutableStateOf<MergedCourseBlock?>(null) }

    val composedStyle by remember(uiState.style) {
        derivedStateOf { with(ScheduleGridStyleComposed) { uiState.style.toComposedStyle() } }
    }

    val floatingCourse = uiState.floatingCourse

    val floatingDuration by remember(floatingCourse, composedStyle.scheduleMode) {
        derivedStateOf {
            if (floatingCourse != null) {
                val start = floatingCourse.course.startSection?.toFloat() ?: 1f
                val end = floatingCourse.course.endSection?.toFloat() ?: 1f

                if (composedStyle.scheduleMode == ScheduleModeProto.TIME_24H_MODE) {
                    (end - start).coerceAtLeast(1.0f)
                } else {
                    (end - start + 1f).coerceAtLeast(1.0f)
                }
            } else {
                1.0f
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val appBarState = rememberTopAppBarState()
    var availableHeightPx by remember { mutableIntStateOf(0) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        state = appBarState,
        canScroll = { availableHeightPx > 0 },
        snapAnimationSpec = spring(dampingRatio = 0.8f, stiffness = 400f),
    )
    LaunchedEffect(availableHeightPx) {
        appBarState.heightOffset = 0f
        appBarState.contentOffset = 0f
    }
    val gridScrollState = rememberScrollState()

    val customTextColor = composedStyle.pageTextColor ?: MiuixTheme.colorScheme.onBackground
    val customSubTextColor = customTextColor.copy(alpha = 0.7f)

    val (displayTitle, titleTextColor) = when {
        !uiState.isSemesterSet || uiState.semesterStartDate == null -> {
            stringResource(Res.string.title_semester_not_set) to MaterialTheme.colorScheme.error
        }
        uiState.daysUntilStart > 0 -> {
            stringResource(Res.string.title_vacation_until_start, uiState.daysUntilStart.toString()) to customTextColor
        }
        uiState.weekIndexInPager != null && uiState.weekIndexInPager in 1..uiState.totalWeeks -> {
            stringResource(Res.string.title_current_week, uiState.weekIndexInPager.toString()) to customTextColor
        }
        else -> {
            stringResource(Res.string.title_vacation) to customTextColor
        }
    }

    val systemNavigationBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val navigationBarClearance = LocalScaffoldPadding.current.calculateBottomPadding()
    val dynamicBottomOffset = systemNavigationBarInset + navigationBarClearance

    val floatingVisible = floatingCourse != null
    DisposableEffect(floatingVisible, isActiveTab) {
        if (isActiveTab) {
            NavigationBarController.requestHidden(floatingVisible)
        } else {
            NavigationBarController.requestHidden(false)
        }
        onDispose { NavigationBarController.requestHidden(false) }
    }

    val scheduleSurfaceColor = MiuixTheme.colorScheme.surface
    val scheduleBackdrop = rememberLayerBackdrop {
        drawRect(scheduleSurfaceColor)
        drawContent()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { availableHeightPx = it.height }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(scheduleBackdrop)
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = scheduleSurfaceColor) {}

            uiState.wallpaperPath?.let { path ->
                AsyncImage(
                    model = path,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (composedStyle.backgroundBlurRadius > 0.dp) {
                                Modifier.blur(
                                    radius = composedStyle.backgroundBlurRadius,
                                    edgeTreatment = BlurredEdgeTreatment.Rectangle,
                                )
                            } else Modifier
                        ),
                    contentScale = ContentScale.Crop
                )
            }
        }

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
            ),
            topBar = {
                CenterAlignedTopAppBar(
                    navigationIcon = {
                        AnimatedVisibility(
                            visible = pagerState.currentPage != INFINITE_PAGER_CENTER,
                            enter = fadeIn() + scaleIn(initialScale = 0.85f),
                            exit = fadeOut() + scaleOut(targetScale = 0.85f),
                        ) {
                            GlassIconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        val distance = INFINITE_PAGER_CENTER - pagerState.currentPage
                                        if (kotlin.math.abs(distance) > 3) {
                                            val preJump = INFINITE_PAGER_CENTER - if (distance > 0) 2 else -2
                                            pagerState.scrollToPage(preJump)
                                        }
                                        pagerState.animateScrollToPage(INFINITE_PAGER_CENTER)
                                    }
                                },
                                backdrop = scheduleBackdrop,
                                modifier = Modifier.padding(start = 10.dp),
                            ) {
                                Icon(
                                    imageVector = vectorResource(Res.drawable.calendar_today_24px),
                                    contentDescription = stringResource(Res.string.widget_title_today),
                                    tint = customTextColor,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .glassPanel(
                                    backdrop = scheduleBackdrop,
                                    shape = GlassShape(20.dp),
                                    material = GlassTopAppBarDefaults.buttonMaterial(),
                                    stroke = GlassTopAppBarDefaults.buttonStroke(),
                                    shadow = GlassShadows.Regular,
                                    shading = false,
                                )
                                .clip(CircleShape)
                                .clickable {
                                    if (!uiState.isSemesterSet || uiState.semesterStartDate == null) {
                                        onNavigate(Destination.Settings)
                                    } else {
                                        showWeekSelector = true
                                    }
                                }
                                .padding(start = 18.dp, end = 12.dp)
                        ) {
                            Text(
                                text = displayTitle,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = titleTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = vectorResource(Res.drawable.arrow_drop_down_24px),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = customSubTextColor
                            )
                        }
                    },
                    actions = {
                        GlassIconButton(
                            onClick = { showTableSwitcher = true },
                            backdrop = scheduleBackdrop,
                            modifier = Modifier.padding(end = 10.dp),
                        ) {
                            Icon(
                                imageVector = vectorResource(Res.drawable.swap_horiz_24px),
                                contentDescription = stringResource(Res.string.action_select_table),
                                tint = customTextColor,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent,
                    ),
                    scrollBehavior = scrollBehavior
                )
            },
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .padding(bottom = dynamicBottomOffset + 8.dp)
                ) { data ->
                    val pillShape = RoundedCornerShape(24.dp)
                    Row(
                        modifier = Modifier
                            .shadow(elevation = 6.dp, shape = pillShape, clip = false)
                            .clip(pillShape)
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                            .border(
                                width = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                shape = pillShape
                            )
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = data.visuals.message,
                            color = MiuixTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        data.visuals.actionLabel?.let { actionLabel ->
                            Text(
                                text = actionLabel,
                                color = MiuixTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { data.performAction() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        ) { scaffoldInnerPadding ->
            val currentUiState by rememberUpdatedState(uiState)
            val currentStyle by rememberUpdatedState(composedStyle)
            val currentFloatingDuration by rememberUpdatedState(floatingDuration)
            var lastAddNavigateAtMs by remember { mutableLongStateOf(0L) }

            val gridActions = remember(viewModel, onNavigate, snackbarMsg, coroutineScope, snackbarHostState) {
                object : ScheduleGridActions {
                    override fun onCourseBlockClicked(block: MergedCourseBlock) {
                        selectedBlockForDetail = block
                    }

                    override fun onGridCellClicked(day: Int, section: Int) {
                        val activeUiState = currentUiState
                        val activeStyle = currentStyle
                        if (activeUiState.floatingCourse != null) {
                            val targetWeek = activeUiState.weekIndexInPager ?: activeUiState.currentWeekNumber
                            if (targetWeek == null || targetWeek !in 1..activeUiState.totalWeeks) {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(snackbarMsg)
                                }
                                return
                            }
                            val startSec = if (activeStyle.scheduleMode == ScheduleModeProto.TIME_24H_MODE) {
                                section.toFloat().coerceIn(0f, (24f - currentFloatingDuration).coerceAtLeast(0f))
                            } else {
                                val maxStart = (activeUiState.timeSlots.size - currentFloatingDuration + 1f).coerceAtLeast(1f)
                                section.toFloat().coerceIn(1f, maxStart)
                            }
                            val endSec = if (activeStyle.scheduleMode == ScheduleModeProto.TIME_24H_MODE) {
                                (startSec + currentFloatingDuration).coerceAtMost(24f)
                            } else {
                                (startSec + currentFloatingDuration - 1f).coerceAtMost(activeUiState.timeSlots.size.toFloat())
                            }

                            coroutineScope.launch {
                                viewModel.updateCourseTimeByFloatingGesture(
                                    targetWeek = targetWeek,
                                    targetDay = day,
                                    startSection = startSec,
                                    endSection = endSec
                                )
                            }
                        } else {
                            val currentWeek = activeUiState.weekIndexInPager ?: 0
                            val isCurrentPageValid = currentWeek in 1..activeUiState.totalWeeks

                            if (isCurrentPageValid) {
                                val nowMs = Clock.System.now().toEpochMilliseconds()
                                if (nowMs - lastAddNavigateAtMs < 450L) return
                                lastAddNavigateAtMs = nowMs
                                coroutineScope.launch {
                                    val currentWeekSet = setOf(currentWeek)
                                    val presetData = if (activeStyle.scheduleMode == ScheduleModeProto.TIME_24H_MODE) {
                                        val startHour = section.coerceIn(0, 23)
                                        val endHour = (startHour + 1) % 24

                                        val startTimeStr = "${startHour.toString().padStart(2, '0')}:00"
                                        val endTimeStr = "${endHour.toString().padStart(2, '0')}:00"

                                        PresetCourseData(
                                            day = day,
                                            isCustomTime = true,
                                            customStartTime = startTimeStr,
                                            customEndTime = endTimeStr,
                                            presetWeeks = currentWeekSet
                                        )
                                    } else {
                                        PresetCourseData(
                                            day = day,
                                            startSection = section,
                                            endSection = section,
                                            isCustomTime = false,
                                            presetWeeks = currentWeekSet
                                        )
                                    }

                                    AddEditCourseChannel.sendEvent(presetData)
                                    onNavigate(Destination.AddEditCourse())
                                }
                            } else {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(snackbarMsg)
                                }
                            }
                        }
                    }

                    override fun onTimeSlotClicked() {
                        onNavigate(Destination.TimeScheduleManagement)
                    }

                    override fun onHoldStateChanged(isHolding: Boolean) {
                        isGridHolding = isHolding
                    }

                    override fun onCourseMovedWithinGrid(
                        block: MergedCourseBlock,
                        newDay: Int,
                        newStartSection: Float,
                        newEndSection: Float
                    ) {
                        val activeUiState = currentUiState
                        val currentWeek = activeUiState.weekIndexInPager ?: 0
                        if (currentWeek in 1..activeUiState.totalWeeks) {
                            block.courses.firstOrNull()?.course?.id?.let { courseId ->
                                coroutineScope.launch {
                                    viewModel.updateCourseTimeByGesture(
                                        courseId = courseId,
                                        targetDay = newDay,
                                        startSection = newStartSection,
                                        endSection = newEndSection
                                    )
                                }
                            }
                        } else {
                            coroutineScope.launch { snackbarHostState.showSnackbar(snackbarMsg) }
                        }
                    }

                    override fun onCourseTimeAdjusted(
                        block: MergedCourseBlock,
                        newStart: Float,
                        newEnd: Float
                    ) {
                        val activeUiState = currentUiState
                        val currentWeek = activeUiState.weekIndexInPager ?: 0
                        if (currentWeek in 1..activeUiState.totalWeeks) {
                            block.courses.firstOrNull()?.course?.id?.let { courseId ->
                                coroutineScope.launch {
                                    viewModel.updateCourseTimeByGesture(
                                        courseId = courseId,
                                        targetDay = block.day,
                                        startSection = newStart,
                                        endSection = newEnd
                                    )
                                }
                            }
                        } else {
                            coroutineScope.launch { snackbarHostState.showSnackbar(snackbarMsg) }
                        }
                    }

                    override fun onInitiateFloatingMode(block: MergedCourseBlock) {
                        val activeUiState = currentUiState
                        val targetCourseWrapper = block.courses.firstOrNull()
                        val currentWeek = activeUiState.weekIndexInPager ?: activeUiState.currentWeekNumber
                        if (targetCourseWrapper != null && currentWeek != null) {
                            viewModel.enterFloatingMode(
                                course = targetCourseWrapper,
                                sourceWeek = currentWeek
                            )
                        }
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .padding(
                        start = scaffoldInnerPadding.calculateStartPadding(LayoutDirection.Ltr),
                        end = scaffoldInnerPadding.calculateEndPadding(LayoutDirection.Ltr)
                    )
                    .fillMaxSize(),
                beyondViewportPageCount = 1,
                userScrollEnabled = !isGridHolding
            ) { pageIndex ->

                val pageMondayDate = remember(pageIndex, uiState.firstDayOfWeek) {
                    val offsetWeeks = (pageIndex - INFINITE_PAGER_CENTER).toLong()
                    val firstDay = DayOfWeek(uiState.firstDayOfWeek.takeIf { it in 1..7 } ?: 1)
                    today.startOfWeek(firstDay).plus(offsetWeeks * 7, DateTimeUnit.DAY)
                }

                val pageYearString = remember(pageMondayDate) {
                    pageMondayDate.year.toString()
                }

                val pageDateStrings = remember(pageMondayDate) {
                    (0..6).map { i ->
                        val d = pageMondayDate.plus(i.toLong(), DateTimeUnit.DAY)
                        val month = d.month.number.toString().padStart(2, '0')
                        val day = d.day.toString().padStart(2, '0')
                        "$month-$day"
                    }
                }

                val pageTodayIndex = remember(pageMondayDate, today) {
                    (today.toEpochDays() - pageMondayDate.toEpochDays()).toInt().takeIf { it in 0..6 } ?: -1
                }

                val pageCourses = remember(uiState.courseCache, pageMondayDate) {
                    uiState.courseCache[pageMondayDate.toString()] ?: emptyList()
                }
                val gridState = rememberScheduleGridState(gridScrollState = gridScrollState)

                val pageWeekIndex = remember(pageMondayDate, uiState.semesterStartDate, uiState.firstDayOfWeek) {
                    val startDate = uiState.semesterStartDate ?: return@remember null
                    val alignedStart = startDate.startOfWeek(DayOfWeek(uiState.firstDayOfWeek.takeIf { it in 1..7 } ?: 1))
                    ((pageMondayDate.toEpochDays() - alignedStart.toEpochDays()) / 7).toInt() + 1
                }
                val totalWeeks = uiState.totalWeeks
                val weekStr = if (pageWeekIndex != null && pageWeekIndex in 1..totalWeeks) {
                    stringResource(Res.string.format_week_display, pageWeekIndex)
                } else {
                    null
                }
                val effectiveCurrentSectionIndex = if (pageTodayIndex >= 0) uiState.currentSectionIndex else -1

                val gridViewState = remember(
                    pageDateStrings,
                    pageYearString,
                    weekStr,
                    uiState.timeSlots,
                    pageCourses,
                    uiState.showWeekends,
                    pageTodayIndex,
                    uiState.firstDayOfWeek,
                    effectiveCurrentSectionIndex
                ) {
                    ScheduleGridViewState(
                        dates = pageDateStrings,
                        currentYear = pageYearString,
                        currentWeek = weekStr,
                        timeSlots = uiState.timeSlots,
                        mergedCourses = pageCourses,
                        showWeekends = uiState.showWeekends,
                        todayIndex = pageTodayIndex,
                        firstDayOfWeek = uiState.firstDayOfWeek,
                        currentSectionIndex = effectiveCurrentSectionIndex
                    )
                }

                ScheduleGrid(
                    state = gridState,
                    viewState = gridViewState,
                    actions = gridActions,
                    style = composedStyle,
                    topContentPadding = scaffoldInnerPadding.calculateTopPadding(),
                    bottomContentPadding = systemNavigationBarInset + navigationBarClearance,
                    backdrop = scheduleBackdrop,
                )
            }
        }

        FloatingCourseBar(
            floatingCourse = floatingCourse,
            onCancelClick = { viewModel.exitFloatingMode() },
            backdrop = scheduleBackdrop,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    bottom = 24.dp + systemNavigationBarInset + navigationBarClearance
                )
        )
    }

    // 周次选择弹窗
    if (showWeekSelector) {
        WeekSelectorBottomSheet(
            totalWeeks = uiState.totalWeeks,
            currentWeek = uiState.currentWeekNumber,
            selectedWeek = uiState.weekIndexInPager ?: uiState.currentWeekNumber,
            onWeekSelected = { week ->
                val currentWeekAtPage = uiState.weekIndexInPager ?: 1
                val offset = week - currentWeekAtPage
                val targetPage = (pagerState.currentPage + offset).coerceIn(0, Int.MAX_VALUE - 1)
                val distance = targetPage - pagerState.currentPage
                coroutineScope.launch {
                    if (kotlin.math.abs(distance) > 3) {
                        val preJump = (targetPage - if (distance > 0) 2 else -2).coerceIn(0, Int.MAX_VALUE - 1)
                        pagerState.scrollToPage(preJump)
                    }
                    pagerState.animateScrollToPage(targetPage)
                }
                showWeekSelector = false
            },
            onDismissRequest = { showWeekSelector = false }
        )
    }

    // 课表切换弹窗
    if (showTableSwitcher) {
        CourseTablePickerDialog(
            title = stringResource(Res.string.action_select_table),
            onDismissRequest = { showTableSwitcher = false },
            onTableSelected = { table: CourseTable ->
                viewModel.switchCourseTable(table.id)
                showTableSwitcher = false
            }
        )
    }

    // 课程详情弹窗
    if (selectedBlockForDetail != null) {
        CourseDetailBottomSheet(
            block = selectedBlockForDetail!!,
            onDismissRequest = { selectedBlockForDetail = null },
            onEditClick = { courseId ->
                if (selectedBlockForDetail != null) {
                    selectedBlockForDetail = null
                    onNavigate(Destination.AddEditCourse(courseId = courseId))
                }
            }
        )
    }
}