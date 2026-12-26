package com.xingheyuzhuan.shiguangschedule.ui.settings.quickactions.delete

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import com.xingheyuzhuan.shiguangschedule.ui.settings.SettingsSnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassBottomSheet
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassDialog
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixSubPageScaffold
import com.xingheyuzhuan.shiguangschedule.ui.components.miuixGlassDatePickerColors
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.xingheyuzhuan.shiguangschedule.data.db.main.CourseWithWeeks
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.a11y_back
import shiguangschedule.shared.generated.resources.action_cancel
import shiguangschedule.shared.generated.resources.action_confirm
import shiguangschedule.shared.generated.resources.action_deselect_all
import shiguangschedule.shared.generated.resources.action_select_all
import shiguangschedule.shared.generated.resources.action_select_date_range
import shiguangschedule.shared.generated.resources.arrow_back_24px
import shiguangschedule.shared.generated.resources.calendar_today_24px
import shiguangschedule.shared.generated.resources.close_24px
import shiguangschedule.shared.generated.resources.confirm_delete
import shiguangschedule.shared.generated.resources.course_time_day_section_details_tweak
import shiguangschedule.shared.generated.resources.course_time_day_time_details_tweak
import shiguangschedule.shared.generated.resources.delete_24px
import shiguangschedule.shared.generated.resources.dialog_delete_confirm_msg
import shiguangschedule.shared.generated.resources.filter_list_24px
import shiguangschedule.shared.generated.resources.hint_affected_count
import shiguangschedule.shared.generated.resources.hint_no_selection
import shiguangschedule.shared.generated.resources.item_quick_delete
import shiguangschedule.shared.generated.resources.label_day_of_week
import shiguangschedule.shared.generated.resources.label_dimension_dates
import shiguangschedule.shared.generated.resources.label_dimension_weeks_days
import shiguangschedule.shared.generated.resources.label_none
import shiguangschedule.shared.generated.resources.label_weeks_format
import shiguangschedule.shared.generated.resources.quick_delete_filter_date_range_hint
import shiguangschedule.shared.generated.resources.quick_delete_filter_weeks_days_hint
import shiguangschedule.shared.generated.resources.quick_delete_label_days_prefix
import shiguangschedule.shared.generated.resources.title_current_week
import shiguangschedule.shared.generated.resources.title_select_weeks
import shiguangschedule.shared.generated.resources.week_days_full_names
import kotlin.time.Instant

/**
 * 将 UiTextRes 转化为 Composable 的字符串
 */
@Composable
fun UiTextRes.asString(): String {
    return stringResource(resource, *args.toTypedArray())
}

/**
 * 快速删除界面：支持按“周次+星期”或“日期范围”筛选并批量清理课程。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickDeleteScreen(
    onBack: () -> Unit,
    viewModel: QuickDeleteViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val weekDays = stringArrayResource(Res.array.week_days_full_names)
    val snackbarHostState = remember { SnackbarHostState() }

    var showFilterSheet by remember { mutableStateOf(false) }
    var showDateRangePicker by remember { mutableStateOf(false) }

    // 控制二次确认弹窗的显示
    var showConfirmDialog by remember { mutableStateOf(false) }

    // 监听 ViewModel 发送的成功或错误消息，并使用 Snackbar 展示
    val successText = uiState.successMessage?.asString()
    val errorText = uiState.errorMessage?.asString()

    LaunchedEffect(successText, errorText) {
        successText?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.resetMessages()
        }
        errorText?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.resetMessages()
        }
    }

    MiuixSubPageScaffold(
        title = stringResource(Res.string.item_quick_delete),
        onBack = onBack,
        snackbarHost = { SettingsSnackbarHost(snackbarHostState) },
        bottomBar = {
            if (uiState.affectedCourses.isNotEmpty()) {
                Surface(
                    color = MiuixTheme.colorScheme.surfaceContainer,
                    shadowElevation = 6.dp,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        GlassDialogButton(
                            onClick = { showConfirmDialog = true },
                            role = GlassDialogButtonRole.Destructive,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            MiuixText(stringResource(Res.string.confirm_delete))
                        }
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 维度一：周次和星期筛选卡片
            item {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(Res.string.label_dimension_weeks_days),
                    style = MaterialTheme.typography.labelMedium,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(start = 12.dp, bottom = 6.dp),
                )
                MiuixCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showFilterSheet = true },
                    cornerRadius = 18.dp,
                    colors = MiuixCardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(vectorResource(Res.drawable.filter_list_24px), null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            if (uiState.selectedWeeks.isEmpty() || uiState.selectedDays.isEmpty()) {
                                Text(
                                    text = stringResource(Res.string.quick_delete_filter_weeks_days_hint),
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            } else {
                                val weeksContent = uiState.selectedWeeks.sorted().joinToString(", ")
                                Text(
                                    text = stringResource(Res.string.label_weeks_format, weeksContent),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MiuixTheme.colorScheme.onSurface,
                                )
                                val daysContent = uiState.selectedDays.sorted()
                                    .mapNotNull { weekDays.getOrNull(it - 1) }
                                    .joinToString("、")
                                Text(
                                    text = stringResource(Res.string.quick_delete_label_days_prefix, daysContent),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                        // 如果有选择内容，显示清除图标
                        if (uiState.selectedWeeks.isNotEmpty() || uiState.selectedDays.isNotEmpty()) {
                            IconButton(onClick = { viewModel.clearWeeksAndDays() }, modifier = Modifier.size(24.dp)) {
                                Icon(vectorResource(Res.drawable.close_24px), null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // 维度二：具体日期范围筛选卡片
            item {
                Text(
                    text = stringResource(Res.string.label_dimension_dates),
                    style = MaterialTheme.typography.labelMedium,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(start = 12.dp, bottom = 6.dp),
                )
                MiuixCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDateRangePicker = true },
                    cornerRadius = 18.dp,
                    colors = MiuixCardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(vectorResource(Res.drawable.calendar_today_24px), null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        val dateText = if (uiState.startDate != null && uiState.endDate != null) {
                            "${uiState.startDate} ~ ${uiState.endDate}"
                        } else {
                            stringResource(Res.string.quick_delete_filter_date_range_hint)
                        }
                        Text(
                            text = dateText,
                            modifier = Modifier.weight(1f),
                            color = if (uiState.startDate != null) MiuixTheme.colorScheme.onSurface
                            else MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                        if (uiState.startDate != null) {
                            IconButton(onClick = { viewModel.clearDateRange() }, modifier = Modifier.size(24.dp)) {
                                Icon(vectorResource(Res.drawable.close_24px), null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // 预览状态提示：显示受影响的记录条数
            item {
                val count = uiState.affectedCourses.size
                Text(
                    text = if (count > 0) stringResource(Res.string.hint_affected_count, count)
                    else stringResource(Res.string.hint_no_selection),
                    color = if (count > 0) MaterialTheme.colorScheme.error else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // 平铺显示所有待删除的课程实例预览
            items(uiState.affectedCourses) { previewItem ->
                DeletePreviewCard(previewItem.courseWithWeeks, previewItem.targetWeek)
            }

            item { Spacer(Modifier.height(100.dp)) }
        }
    }

    // 二次确认对话框
    if (showConfirmDialog) {
        MiuixGlassDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = stringResource(Res.string.confirm_delete),
            summary = stringResource(Res.string.dialog_delete_confirm_msg),
            confirmText = stringResource(Res.string.action_confirm),
            confirmDestructive = true,
            onConfirm = {
                showConfirmDialog = false
                viewModel.executeDelete()
            },
            dismissText = stringResource(Res.string.action_cancel),
        )
    }

    // 底部筛选面板：选择周次（1-20）和星期（1-7）
    if (showFilterSheet) {
        FilterBottomSheet(
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = { showFilterSheet = false }
        )
    }

    // 原生风格的日期范围选择对话框
    if (showDateRangePicker) {
        DateRangePickerModal(
            onDismiss = { showDateRangePicker = false },
            onConfirm = { start, end ->
                viewModel.setDateRange(start, end)
                showDateRangePicker = false
            }
        )
    }
}

/**
 * 底部筛选抽屉，包含周次多选和星期多选。
 */
@Composable
fun FilterBottomSheet(
    uiState: QuickDeleteUiState,
    viewModel: QuickDeleteViewModel,
    onDismiss: () -> Unit
) {
    val weekDays = stringArrayResource(Res.array.week_days_full_names)

    MiuixGlassBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.title_select_weeks),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp)
                .padding(bottom = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {

            // 周次流式布局列表
            FlowRow(
                modifier = Modifier.padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (1..uiState.totalWeeks).forEach { week ->
                    FilterChip(
                        selected = uiState.selectedWeeks.contains(week),
                        onClick = { viewModel.toggleWeek(week) },
                        label = {
                            Box(modifier = Modifier.width(32.dp), contentAlignment = Alignment.Center) {
                                Text(week.toString())
                            }
                        }
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), thickness = 0.5.dp)

            // 星期选择栏，带全选/取消全选
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(Res.string.label_day_of_week), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = {
                    if (uiState.selectedDays.size == 7) viewModel.clearAllDays() else viewModel.selectAllDays()
                }) {
                    Text(if (uiState.selectedDays.size == 7) stringResource(Res.string.action_deselect_all) else stringResource(Res.string.action_select_all))
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (1..7).forEach { day ->
                    FilterChip(
                        selected = uiState.selectedDays.contains(day),
                        onClick = { viewModel.toggleDay(day) },
                        label = {
                            Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                                Text(weekDays[day - 1])
                            }
                        }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            GlassDialogButton(
                onClick = onDismiss,
                role = GlassDialogButtonRole.Primary,
                modifier = Modifier.fillMaxWidth(),
            ) {
                MiuixText(stringResource(Res.string.action_confirm))
            }
        }
    }
}

/**
 * Material 3 风格的日期范围选择器。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateRangePickerModal(
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, LocalDate) -> Unit
) {
    val state = rememberDateRangePickerState()

    MiuixGlassBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.action_select_date_range),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .heightIn(max = 520.dp)
        ) {
            DateRangePicker(
                state = state,
                title = null,
                colors = miuixGlassDatePickerColors(),
                modifier = Modifier.weight(1f),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassDialogButton(
                    onClick = onDismiss,
                    role = GlassDialogButtonRole.Normal,
                    modifier = Modifier.weight(1f),
                ) {
                    MiuixText(stringResource(Res.string.action_cancel))
                }
                GlassDialogButton(
                    onClick = {
                        val start = state.selectedStartDateMillis?.toLocalDate()
                        val end = state.selectedEndDateMillis?.toLocalDate()
                        if (start != null && end != null) {
                            onConfirm(start, end)
                        }
                    },
                    enabled = state.selectedEndDateMillis != null,
                    role = GlassDialogButtonRole.Primary,
                    modifier = Modifier.weight(1f),
                ) {
                    MiuixText(stringResource(Res.string.action_confirm))
                }
            }
        }
    }
}

/**
 * 待删除课程的预览卡片，显示课程名称、具体周次和节次/时间信息。
 */
@Composable
fun DeletePreviewCard(
    courseWithWeeks: CourseWithWeeks,
    targetWeek: Int
) {
    val weekDays = stringArrayResource(Res.array.week_days_full_names)
    val course = courseWithWeeks.course

    val cardShape = RoundedCornerShape(14.dp)
    MiuixCard(
        cornerRadius = 14.dp,
        colors = MiuixCardDefaults.defaultColors(color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)),
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f), cardShape),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = course.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )

                val weekText = stringResource(Res.string.title_current_week, targetWeek.toString())

                val dayString = weekDays.getOrNull(course.day - 1) ?: ""
                val detailsText = if (course.isCustomTime) {
                    stringResource(
                        Res.string.course_time_day_time_details_tweak,
                        dayString,
                        course.customStartTime ?: stringResource(Res.string.label_none),
                        course.customEndTime ?: stringResource(Res.string.label_none)
                    )
                } else {
                    stringResource(
                        Res.string.course_time_day_section_details_tweak,
                        dayString,
                        (course.startSection ?: 0).toString(),
                        (course.endSection ?: 0).toString()
                    )
                }

                Text(
                    text = "$weekText · $detailsText",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Icon(vectorResource(Res.drawable.delete_24px), null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
        }
    }
}

/**
 * 将 DatePicker 的毫秒值转换为 kotlinx.datetime.LocalDate。
 */
private fun Long.toLocalDate(): LocalDate =
    Instant.fromEpochMilliseconds(this)
        .toLocalDateTime(TimeZone.UTC)
        .date