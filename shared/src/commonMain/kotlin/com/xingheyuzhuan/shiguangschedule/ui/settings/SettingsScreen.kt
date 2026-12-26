@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.xingheyuzhuan.shiguangschedule.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import com.xingheyuzhuan.shiguangschedule.ui.components.LocalPageBackdrop
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassDialog
import com.xingheyuzhuan.shiguangschedule.ui.components.miuixGlassDatePickerColors
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.xingheyuzhuan.shiguangschedule.Destination
import com.xingheyuzhuan.shiguangschedule.data.di.TargetPlatform
import com.xingheyuzhuan.shiguangschedule.data.di.isPlatformSupported
import com.xingheyuzhuan.shiguangschedule.ui.components.LocalScaffoldPadding
import com.xingheyuzhuan.shiguangschedule.ui.components.VerticalSelectionMenu
import com.xingheyuzhuan.shiguangschedule.ui.components.settingsgroup.SettingsGroupCard
import com.xingheyuzhuan.shiguangschedule.ui.components.settingsgroup.items.SettingsIcon
import com.xingheyuzhuan.shiguangschedule.ui.components.settingsgroup.items.SettingsRow
import com.xingheyuzhuan.shiguangschedule.ui.components.settingsgroup.items.SettingsSwitchRow
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.qualifier.named
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.action_cancel
import shiguangschedule.shared.generated.resources.action_confirm
import shiguangschedule.shared.generated.resources.action_go_download
import shiguangschedule.shared.generated.resources.action_retry_update
import shiguangschedule.shared.generated.resources.action_view_releases
import shiguangschedule.shared.generated.resources.chevron_right_24px
import shiguangschedule.shared.generated.resources.date_format_year_month_day
import shiguangschedule.shared.generated.resources.day_of_week_monday
import shiguangschedule.shared.generated.resources.day_of_week_sunday
import shiguangschedule.shared.generated.resources.desc_check_app_update_format
import shiguangschedule.shared.generated.resources.desc_checking_app_update
import shiguangschedule.shared.generated.resources.desc_course_conversion
import shiguangschedule.shared.generated.resources.desc_course_management
import shiguangschedule.shared.generated.resources.desc_current_week_manual
import shiguangschedule.shared.generated.resources.desc_first_day_of_week
import shiguangschedule.shared.generated.resources.desc_manage_course_tables
import shiguangschedule.shared.generated.resources.desc_more_options
import shiguangschedule.shared.generated.resources.desc_notification_settings
import shiguangschedule.shared.generated.resources.desc_personalization
import shiguangschedule.shared.generated.resources.desc_quick_actions
import shiguangschedule.shared.generated.resources.desc_schedule_management
import shiguangschedule.shared.generated.resources.desc_set_start_date
import shiguangschedule.shared.generated.resources.desc_show_non_current_week
import shiguangschedule.shared.generated.resources.desc_show_weekends
import shiguangschedule.shared.generated.resources.desc_total_weeks
import shiguangschedule.shared.generated.resources.dialog_update_available_summary
import shiguangschedule.shared.generated.resources.dialog_update_available_title
import shiguangschedule.shared.generated.resources.dialog_update_failed_summary
import shiguangschedule.shared.generated.resources.dialog_update_failed_title
import shiguangschedule.shared.generated.resources.dialog_update_up_to_date_summary
import shiguangschedule.shared.generated.resources.dialog_update_up_to_date_title
import shiguangschedule.shared.generated.resources.expand_all_24px
import shiguangschedule.shared.generated.resources.holiday_management_desc
import shiguangschedule.shared.generated.resources.holiday_management_title
import shiguangschedule.shared.generated.resources.item_check_app_update
import shiguangschedule.shared.generated.resources.item_course_conversion
import shiguangschedule.shared.generated.resources.item_course_management
import shiguangschedule.shared.generated.resources.item_current_week
import shiguangschedule.shared.generated.resources.item_first_day_of_week
import shiguangschedule.shared.generated.resources.item_more_options
import shiguangschedule.shared.generated.resources.item_personalization
import shiguangschedule.shared.generated.resources.item_quick_actions
import shiguangschedule.shared.generated.resources.item_set_start_date
import shiguangschedule.shared.generated.resources.item_show_non_current_week
import shiguangschedule.shared.generated.resources.item_show_weekends
import shiguangschedule.shared.generated.resources.item_total_weeks
import shiguangschedule.shared.generated.resources.more_horiz_24px
import shiguangschedule.shared.generated.resources.section_title_advanced_features
import shiguangschedule.shared.generated.resources.section_title_general_settings
import shiguangschedule.shared.generated.resources.status_current_week_format
import shiguangschedule.shared.generated.resources.status_not_set
import shiguangschedule.shared.generated.resources.status_set_start_date_first
import shiguangschedule.shared.generated.resources.status_total_weeks_format
import shiguangschedule.shared.generated.resources.title_course_notification_settings
import shiguangschedule.shared.generated.resources.title_manage_course_tables
import shiguangschedule.shared.generated.resources.title_schedule_management
import shiguangschedule.shared.generated.resources.title_schedule_settings
import shiguangschedule.shared.generated.resources.title_vacation
import shiguangschedule.shared.generated.resources.update_24px

private val SETTING_PADDING = 16.dp
private val SECTION_SPACING = 16.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigate: (Destination) -> Unit,
    onBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val updateCheckState by viewModel.updateCheckState.collectAsState()
    val appVersionName: String = koinInject(named("AppVersionName"))
    val uriHandler = LocalUriHandler.current

    val scrollBehavior = MiuixScrollBehavior()
    val surfaceColor = MiuixTheme.colorScheme.surface
    val backdrop = rememberLayerBackdrop {
        drawRect(surfaceColor)
        drawContent()
    }

    CompositionLocalProvider(LocalPageBackdrop provides backdrop) {
        MiuixScaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = surfaceColor,
            topBar = {
            GlassTopAppBar(
                title = stringResource(Res.string.title_schedule_settings),
                expandable = true,
                progressiveBlur = true,
                backdrop = backdrop,
                scrollBehavior = scrollBehavior,
            )
        }
    ) { innerPadding ->
        if (!uiState.isReady) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding))
        } else {
            val appSettings = uiState.appSettings
            val courseTableConfig = uiState.courseConfig
            val displayCurrentWeek = uiState.currentWeek

            val showWeekends = courseTableConfig?.showWeekends ?: false
            val semesterStartDateString = courseTableConfig?.semesterStartDate
            val semesterTotalWeeks = courseTableConfig?.semesterTotalWeeks ?: 20
            val firstDayOfWeekInt = courseTableConfig?.firstDayOfWeek ?: DayOfWeek.MONDAY.isoDayNumber

            val semesterStartDate: LocalDate? = remember(semesterStartDateString) {
                semesterStartDateString?.let {
                    try {
                        LocalDate.parse(it)
                    } catch (e: Exception) {
                        null
                    }
                }
            }

            var showDatePickerModal by remember { mutableStateOf(false) }

            val scaffoldPadding = LocalScaffoldPadding.current
            val layoutDirection = LocalLayoutDirection.current

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop)
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .padding(horizontal = SETTING_PADDING),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(SECTION_SPACING),
                contentPadding = PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    bottom = scaffoldPadding.calculateBottomPadding() +
                        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp
                )
            ) {
                item {
                    GeneralSettingsSection(
                        modifier = Modifier.padding(top = 8.dp),
                        showNonCurrentWeek = appSettings.showNonCurrentWeekCourses,
                        onShowNonCurrentWeekChanged = viewModel::onShowNonCurrentWeekChanged,
                        showWeekends = showWeekends,
                        onShowWeekendsChanged = viewModel::onShowWeekendsChanged,
                        semesterStartDate = semesterStartDate,
                        semesterTotalWeeks = semesterTotalWeeks,
                        firstDayOfWeekInt = firstDayOfWeekInt,
                        displayCurrentWeek = displayCurrentWeek,
                        onSemesterStartDateClick = { showDatePickerModal = true },
                        onSemesterTotalWeeksSelected = viewModel::onSemesterTotalWeeksSelected,
                        onCurrentWeekManuallySet = viewModel::onCurrentWeekManuallySet,
                        onFirstDayOfWeekSelected = viewModel::onFirstDayOfWeekSelected,
                        onQuickActionsClick = { onNavigate(Destination.QuickActions) }
                    )
                }
                item {
                    AdvancedSettingsSection(
                        onNavigate = onNavigate,
                        appVersionName = appVersionName,
                        isCheckingUpdate = updateCheckState is AppUpdateCheckState.Checking,
                        onCheckUpdateClick = { viewModel.checkForAppUpdate(appVersionName) },
                    )
                }
            }

            if (showDatePickerModal) {
                val datePickerState = rememberDatePickerState(
                    initialSelectedDateMillis = remember(semesterStartDate) {
                        val targetDate = semesterStartDate ?: run {
                            val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
                            val daysFromMonday = today.dayOfWeek.isoDayNumber - DayOfWeek.MONDAY.isoDayNumber
                            LocalDate.fromEpochDays(today.toEpochDays() - daysFromMonday)
                        }
                        LocalDate(targetDate.year, targetDate.month.number, targetDate.day)
                            .atStartOfDayIn(TimeZone.UTC)
                            .toEpochMilliseconds()
                    }
                )

                MiuixGlassDialog(
                    onDismissRequest = { showDatePickerModal = false },
                    confirmText = stringResource(Res.string.action_confirm),
                    onConfirm = {
                        datePickerState.selectedDateMillis?.let { viewModel.onSemesterStartDateSelected(it) }
                        showDatePickerModal = false
                    },
                    dismissText = stringResource(Res.string.action_cancel),
                    onDismissButtonClick = { showDatePickerModal = false },
                ) {
                    DatePicker(
                        state = datePickerState,
                        showModeToggle = false,
                        colors = miuixGlassDatePickerColors(),
                    )
                }
            }

            when (val updateState = updateCheckState) {
                is AppUpdateCheckState.Available -> {
                    val info = updateState.info
                    MiuixGlassDialog(
                        onDismissRequest = viewModel::dismissUpdateCheckResult,
                        title = stringResource(Res.string.dialog_update_available_title, info.latestVersion),
                        summary = stringResource(
                            Res.string.dialog_update_available_summary,
                            info.currentVersion,
                            info.latestVersion
                        ),
                        confirmText = stringResource(Res.string.action_go_download),
                        onConfirm = {
                            runCatching { uriHandler.openUri(info.releaseUrl) }
                            viewModel.dismissUpdateCheckResult()
                        },
                        dismissText = stringResource(Res.string.action_cancel),
                        onDismissButtonClick = viewModel::dismissUpdateCheckResult,
                        content = if (info.releaseNotes.isNotBlank()) {
                            {
                                Text(
                                    text = info.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 260.dp)
                                        .verticalScroll(rememberScrollState())
                                )
                            }
                        } else null
                    )
                }
                is AppUpdateCheckState.UpToDate -> {
                    val info = updateState.info
                    MiuixGlassDialog(
                        onDismissRequest = viewModel::dismissUpdateCheckResult,
                        title = stringResource(Res.string.dialog_update_up_to_date_title),
                        summary = stringResource(Res.string.dialog_update_up_to_date_summary, info.currentVersion),
                        confirmText = stringResource(Res.string.action_confirm),
                        onConfirm = viewModel::dismissUpdateCheckResult,
                        dismissText = stringResource(Res.string.action_view_releases),
                        onDismissButtonClick = {
                            runCatching { uriHandler.openUri(info.releaseUrl) }
                            viewModel.dismissUpdateCheckResult()
                        },
                    )
                }
                is AppUpdateCheckState.Error -> {
                    MiuixGlassDialog(
                        onDismissRequest = viewModel::dismissUpdateCheckResult,
                        title = stringResource(Res.string.dialog_update_failed_title),
                        summary = stringResource(Res.string.dialog_update_failed_summary, updateState.message),
                        confirmText = stringResource(Res.string.action_retry_update),
                        onConfirm = { viewModel.checkForAppUpdate(appVersionName) },
                        dismissText = stringResource(Res.string.action_cancel),
                        onDismissButtonClick = viewModel::dismissUpdateCheckResult,
                    )
                }
                AppUpdateCheckState.Idle, AppUpdateCheckState.Checking -> Unit
            }

        }
    }
    }
}

/**
 * 通用设置卡片
 */
@Composable
private fun GeneralSettingsSection(
    modifier: Modifier = Modifier,
    showNonCurrentWeek: Boolean,
    onShowNonCurrentWeekChanged: (Boolean) -> Unit,
    showWeekends: Boolean,
    onShowWeekendsChanged: (Boolean) -> Unit,
    semesterStartDate: LocalDate?,
    semesterTotalWeeks: Int,
    firstDayOfWeekInt: Int,
    displayCurrentWeek: Int?,
    onSemesterStartDateClick: () -> Unit,
    onSemesterTotalWeeksSelected: (Int) -> Unit,
    onCurrentWeekManuallySet: (Int?) -> Unit,
    onFirstDayOfWeekSelected: (Int) -> Unit,
    onQuickActionsClick: () -> Unit
) {
    var totalWeeksMenuExpanded by remember { mutableStateOf(false) }
    var manualWeekMenuExpanded by remember { mutableStateOf(false) }
    var firstDayOfWeekMenuExpanded by remember { mutableStateOf(false) }

    val totalWeeksOptions = remember { (1..30).toList() }
    val manualWeekOptions = remember(semesterTotalWeeks) { listOf(null) + (1..semesterTotalWeeks).toList() }
    val firstDayOptions = remember {
        listOf(
            DayOfWeek.MONDAY.isoDayNumber,
            DayOfWeek.SUNDAY.isoDayNumber
        )
    }

    SettingsGroupCard(
        modifier = modifier,
        title = stringResource(Res.string.section_title_general_settings)
    ) {
        item {
            SettingsSwitchRow(
                title = stringResource(Res.string.item_show_non_current_week),
                subtitle = stringResource(Res.string.desc_show_non_current_week),
                checked = showNonCurrentWeek,
                onCheckedChange = onShowNonCurrentWeekChanged
            )
        }

        item {
            SettingsSwitchRow(
                title = stringResource(Res.string.item_show_weekends),
                subtitle = stringResource(Res.string.desc_show_weekends),
                checked = showWeekends,
                onCheckedChange = onShowWeekendsChanged
            )
        }

        item {
            val formattedDate = semesterStartDate?.let {
                stringResource(
                    Res.string.date_format_year_month_day,
                    it.year.toString(),
                    it.month.number.toString(),
                    it.day.toString()
                )
            } ?: stringResource(Res.string.status_not_set)

            SettingsRow(
                title = stringResource(Res.string.item_set_start_date),
                subtitle = stringResource(Res.string.desc_set_start_date),
                onClick = onSemesterStartDateClick,
                trailing = {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
            )
        }

        item {
            SettingsRow(
                title = stringResource(Res.string.item_total_weeks),
                subtitle = stringResource(Res.string.desc_total_weeks),
                onClick = { totalWeeksMenuExpanded = true },
                trailing = {
                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(Res.string.status_total_weeks_format, semesterTotalWeeks),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                            SettingsIcon(imageVector = vectorResource(Res.drawable.expand_all_24px))
                        }
                        VerticalSelectionMenu(
                            expanded = totalWeeksMenuExpanded,
                            values = totalWeeksOptions,
                            selectedValue = semesterTotalWeeks,
                            onDismiss = { totalWeeksMenuExpanded = false },
                            onConfirm = onSemesterTotalWeeksSelected,
                            itemLabel = { weeks -> stringResource(Res.string.status_total_weeks_format, weeks) }
                        )
                    }
                }
            )
        }

        item {
            val weekStatusText = when {
                semesterStartDate == null -> stringResource(Res.string.status_set_start_date_first)
                displayCurrentWeek == null -> stringResource(Res.string.title_vacation)
                else -> stringResource(Res.string.status_current_week_format, displayCurrentWeek)
            }

            SettingsRow(
                title = stringResource(Res.string.item_current_week),
                subtitle = stringResource(Res.string.desc_current_week_manual),
                onClick = { manualWeekMenuExpanded = true },
                trailing = {
                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = weekStatusText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                            SettingsIcon(imageVector = vectorResource(Res.drawable.expand_all_24px))
                        }
                        VerticalSelectionMenu(
                            expanded = manualWeekMenuExpanded,
                            values = manualWeekOptions,
                            selectedValue = displayCurrentWeek,
                            onDismiss = { manualWeekMenuExpanded = false },
                            onConfirm = onCurrentWeekManuallySet,
                            itemLabel = { week ->
                                if (week == null) stringResource(Res.string.title_vacation)
                                else stringResource(Res.string.status_current_week_format, week)
                            }
                        )
                    }
                }
            )
        }

        item {
            val dayText = when (firstDayOfWeekInt) {
                DayOfWeek.MONDAY.isoDayNumber -> stringResource(Res.string.day_of_week_monday)
                DayOfWeek.SUNDAY.isoDayNumber -> stringResource(Res.string.day_of_week_sunday)
                else -> stringResource(Res.string.day_of_week_monday)
            }

            SettingsRow(
                title = stringResource(Res.string.item_first_day_of_week),
                subtitle = stringResource(Res.string.desc_first_day_of_week),
                onClick = { firstDayOfWeekMenuExpanded = true },
                trailing = {
                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = dayText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                            SettingsIcon(imageVector = vectorResource(Res.drawable.expand_all_24px))
                        }
                        VerticalSelectionMenu(
                            expanded = firstDayOfWeekMenuExpanded,
                            values = firstDayOptions,
                            selectedValue = firstDayOfWeekInt,
                            onDismiss = { firstDayOfWeekMenuExpanded = false },
                            onConfirm = onFirstDayOfWeekSelected,
                            itemLabel = { dayInt ->
                                when (dayInt) {
                                    DayOfWeek.SUNDAY.isoDayNumber -> stringResource(Res.string.day_of_week_sunday)
                                    else -> stringResource(Res.string.day_of_week_monday)
                                }
                            }
                        )
                    }
                }
            )
        }

        item {
            SettingsRow(
                title = stringResource(Res.string.item_quick_actions),
                subtitle = stringResource(Res.string.desc_quick_actions),
                onClick = onQuickActionsClick,
                trailing = {
                    SettingsIcon(imageVector = vectorResource(Res.drawable.chevron_right_24px))
                }
            )
        }
    }
}

/**
 * 高级功能卡片
 */
@Composable
private fun AdvancedSettingsSection(
    modifier: Modifier = Modifier,
    onNavigate: (Destination) -> Unit,
    appVersionName: String,
    isCheckingUpdate: Boolean,
    onCheckUpdateClick: () -> Unit,
) {
    SettingsGroupCard(
        modifier = modifier,
        title = stringResource(Res.string.section_title_advanced_features)
    ) {
        item {
            SettingsRow(
                title = stringResource(Res.string.item_course_conversion),
                subtitle = stringResource(Res.string.desc_course_conversion),
                onClick = { onNavigate(Destination.CourseTableConversion) },
                trailing = {
                    SettingsIcon(imageVector = vectorResource(Res.drawable.chevron_right_24px))
                }
            )
        }
        item {
            SettingsRow(
                title = stringResource(Res.string.title_course_notification_settings),
                subtitle = stringResource(Res.string.desc_notification_settings),
                onClick = {
                    val destination = when {
                        isPlatformSupported(TargetPlatform.ANDROID) -> Destination.AndroidNotificationSettings
                        isPlatformSupported(TargetPlatform.IOS) -> Destination.IosNotificationSettings
                        isPlatformSupported(TargetPlatform.desktop) -> Destination.DesktopNotificationSettings
                        else -> return@SettingsRow
                    }
                    onNavigate(destination)
                },
                trailing = {
                    SettingsIcon(imageVector = vectorResource(Res.drawable.chevron_right_24px))
                }
            )
        }
        item {
            SettingsRow(
                title = stringResource(Res.string.title_manage_course_tables),
                subtitle = stringResource(Res.string.desc_manage_course_tables),
                onClick = { onNavigate(Destination.ManageCourseTables) },
                trailing = {
                    SettingsIcon(imageVector = vectorResource(Res.drawable.chevron_right_24px))
                }
            )
        }
        item {
            SettingsRow(
                title = stringResource(Res.string.item_course_management),
                subtitle = stringResource(Res.string.desc_course_management),
                onClick = { onNavigate(Destination.CourseManagementList) },
                trailing = {
                    SettingsIcon(imageVector = vectorResource(Res.drawable.chevron_right_24px))
                }
            )
        }
        item {
            SettingsRow(
                title = stringResource(Res.string.title_schedule_management),
                subtitle = stringResource(Res.string.desc_schedule_management),
                onClick = { onNavigate(Destination.TimeScheduleManagement) },
                trailing = {
                    SettingsIcon(imageVector = vectorResource(Res.drawable.chevron_right_24px))
                }
            )
        }
        item {
            SettingsRow(
                title = stringResource(Res.string.item_personalization),
                subtitle = stringResource(Res.string.desc_personalization),
                onClick = { onNavigate(Destination.StyleSettings) },
                trailing = {
                    SettingsIcon(imageVector = vectorResource(Res.drawable.chevron_right_24px))
                }
            )
        }
        item {
            SettingsRow(
                title = stringResource(Res.string.holiday_management_title),
                subtitle = stringResource(Res.string.holiday_management_desc),
                onClick = { onNavigate(Destination.HolidayManagement) },
                trailing = {
                    SettingsIcon(imageVector = vectorResource(Res.drawable.chevron_right_24px))
                }
            )
        }
        item {
            SettingsRow(
                title = stringResource(Res.string.item_check_app_update),
                subtitle = if (isCheckingUpdate) {
                    stringResource(Res.string.desc_checking_app_update)
                } else {
                    stringResource(Res.string.desc_check_app_update_format, appVersionName)
                },
                enabled = !isCheckingUpdate,
                onClick = onCheckUpdateClick,
                trailing = {
                    SettingsIcon(imageVector = vectorResource(Res.drawable.update_24px))
                }
            )
        }
        item {
            SettingsRow(
                title = stringResource(Res.string.item_more_options),
                subtitle = stringResource(Res.string.desc_more_options),
                onClick = { onNavigate(Destination.MoreOptions) },
                trailing = {
                    SettingsIcon(imageVector = vectorResource(Res.drawable.more_horiz_24px))
                }
            )
        }
    }
}
