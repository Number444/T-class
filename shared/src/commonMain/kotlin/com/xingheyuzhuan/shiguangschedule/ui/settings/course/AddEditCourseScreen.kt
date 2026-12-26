package com.xingheyuzhuan.shiguangschedule.ui.settings.course

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassDialog
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassTopActionButton
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixSubPageScaffold
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixTextField
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.xingheyuzhuan.shiguangschedule.ui.components.ToastManager
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.a11y_delete
import shiguangschedule.shared.generated.resources.a11y_save
import shiguangschedule.shared.generated.resources.action_add
import shiguangschedule.shared.generated.resources.action_cancel
import shiguangschedule.shared.generated.resources.add_24px
import shiguangschedule.shared.generated.resources.check_24px
import shiguangschedule.shared.generated.resources.common_action_continue_editing
import shiguangschedule.shared.generated.resources.common_action_exit_without_save
import shiguangschedule.shared.generated.resources.common_dialog_msg_unsaved_changes
import shiguangschedule.shared.generated.resources.common_dialog_title_abandon_changes
import shiguangschedule.shared.generated.resources.confirm_delete
import shiguangschedule.shared.generated.resources.credit_error_invalid
import shiguangschedule.shared.generated.resources.delete_24px
import shiguangschedule.shared.generated.resources.label_course_name
import shiguangschedule.shared.generated.resources.label_course_weeks
import shiguangschedule.shared.generated.resources.label_none
import shiguangschedule.shared.generated.resources.title_add_course
import shiguangschedule.shared.generated.resources.title_edit_course
import shiguangschedule.shared.generated.resources.toast_custom_time_empty
import shiguangschedule.shared.generated.resources.toast_delete_success
import shiguangschedule.shared.generated.resources.toast_end_time_must_be_later
import shiguangschedule.shared.generated.resources.toast_name_empty
import shiguangschedule.shared.generated.resources.toast_save_success
import shiguangschedule.shared.generated.resources.toast_time_invalid

@Composable
fun AddEditCourseScreen(
    onBack: () -> Unit,
    courseId: String? = null,
    viewModel: AddEditCourseViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(courseId) {
        viewModel.initWithId(courseId)
    }

    // 状态追踪：记录当前正在操作哪一个方案
    var activeSchemeId by remember { mutableStateOf<String?>(null) }

    // 弹窗控制状态
    var showWeekSelectorDialog by remember { mutableStateOf(false) }
    var showColorSelectorDialog by remember { mutableStateOf(false) }
    var showTimePickerSelector by remember { mutableStateOf(false) }
    var showDayPickerDialog by remember { mutableStateOf(false) }

    // 拦截退出与删除确认弹窗状态
    var showExitConfirmDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    // 提示文本资源
    val saveSuccessText = stringResource(Res.string.toast_save_success)
    val deleteSuccessText = stringResource(Res.string.toast_delete_success)
    val nameEmptyText = stringResource(Res.string.toast_name_empty)
    val toastTimeInvalid = stringResource(Res.string.toast_time_invalid)
    val toastCustomTimeEmpty = stringResource(Res.string.toast_custom_time_empty)
    val toastEndTimeMustBeLater = stringResource(Res.string.toast_end_time_must_be_later)
    val creditInvalidText = stringResource(Res.string.credit_error_invalid)
    val weeksEmptyText = "${stringResource(Res.string.label_course_weeks)}: ${stringResource(Res.string.label_none)}"

    // 统一的退出拦截逻辑
    val handleBackPress = {
        if (viewModel.hasUnsavedChanges()) {
            showExitConfirmDialog = true
        } else {
            onBack()
        }
    }

    val navEventState = rememberNavigationEventState(
        currentInfo = NavigationEventInfo.None
    )

    NavigationBackHandler(
        state = navEventState,
        isBackEnabled = true,
        onBackCompleted = {
            handleBackPress()
        }
    )

    // 处理 ViewModel 事件
    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                UiEvent.SaveSuccess -> {
                    ToastManager.show(saveSuccessText)
                    onBack()
                }
                UiEvent.DeleteSuccess -> {
                    ToastManager.show(deleteSuccessText)
                    onBack()
                }
                UiEvent.Cancel -> onBack()
            }
        }
    }

    MiuixSubPageScaffold(
        title = if (uiState.isEditing) stringResource(Res.string.title_edit_course)
        else stringResource(Res.string.title_add_course),
        onBack = handleBackPress,
        actions = {
            if (uiState.isEditing) {
                MiuixGlassTopActionButton(
                    onClick = { showDeleteConfirmDialog = true },
                    enabled = !uiState.isSaving,
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Icon(
                        vectorResource(Res.drawable.delete_24px),
                        contentDescription = stringResource(Res.string.a11y_delete),
                        tint = Color(0xFFE53935),
                    )
                }
            }
            MiuixGlassTopActionButton(
                onClick = {
                    val firstError = when {
                        uiState.name.isBlank() -> nameEmptyText
                        uiState.schemes.any { s ->
                            s.credit.isNotEmpty() && (s.credit.endsWith(".") || s.credit.toFloatOrNull() == null)
                        } -> creditInvalidText
                        uiState.schemes.any { it.weeks.isEmpty() } -> weeksEmptyText
                        uiState.schemes.any { s ->
                            s.isCustomTime && (s.customStartTime.isBlank() || s.customEndTime.isBlank())
                        } -> toastCustomTimeEmpty
                        uiState.schemes.any { s ->
                            s.isCustomTime && s.customStartTime >= s.customEndTime
                        } -> toastEndTimeMustBeLater
                        uiState.schemes.any { s ->
                            !s.isCustomTime && s.startSection > s.endSection
                        } -> toastTimeInvalid
                        else -> null
                    }
                    if (firstError == null) {
                        viewModel.onSave()
                    } else {
                        ToastManager.show(firstError)
                    }
                },
                enabled = uiState.isDataLoaded && !uiState.isSaving,
                modifier = Modifier.padding(end = 8.dp),
            ) {
                Icon(
                    vectorResource(Res.drawable.check_24px),
                    contentDescription = stringResource(Res.string.a11y_save),
                    tint = MiuixTheme.colorScheme.onBackground,
                )
            }
        }
    ) { innerPadding ->
        if (!uiState.isDataLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MiuixTheme.colorScheme.primary)
            }
            return@MiuixSubPageScaffold
        }

        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = navBottom + 24.dp)
        ) {
            // 课程名称输入
            item {
                Spacer(modifier = Modifier.height(14.dp))
                MiuixTextField(
                    value = uiState.name,
                    onValueChange = viewModel::onNameChange,
                    label = stringResource(Res.string.label_course_name),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    cornerRadius = 14.dp
                )
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MiuixTheme.colorScheme.dividerLine, thickness = 0.5.dp)
                Spacer(modifier = Modifier.height(6.dp))
            }

            // 方案卡片列表
            items(uiState.schemes, key = { it.id }) { scheme ->
                CourseSchemeCard(
                    scheme = scheme,
                    courseColorMaps = uiState.courseColorMaps,
                    timeSlots = uiState.timeSlots,
                    onTeacherChange = { newTeacher ->
                        viewModel.updateScheme(scheme.id) { it.copy(teacher = newTeacher) }
                    },
                    onPositionChange = { newPos ->
                        viewModel.updateScheme(scheme.id) { it.copy(position = newPos) }
                    },
                    onCreditChange = { newCredit ->
                        viewModel.onSchemeCreditChange(scheme.id, newCredit)
                    },
                    onRemarkChange = { newRemark ->
                        viewModel.onSchemeRemarkChange(scheme.id, newRemark)
                    },
                    onColorClick = {
                        activeSchemeId = scheme.id
                        showColorSelectorDialog = true
                    },
                    onTimeClick = {
                        activeSchemeId = scheme.id
                        showTimePickerSelector = true
                    },
                    onWeeksClick = {
                        activeSchemeId = scheme.id
                        showWeekSelectorDialog = true
                    },
                    onDayClick = {
                        activeSchemeId = scheme.id
                        showDayPickerDialog = true
                    },
                    onRemoveClick = { viewModel.removeScheme(scheme.id) },
                    onToggleCustomTime = { isCustom ->
                        viewModel.toggleCustomTime(scheme.id, isCustom)
                    },
                    showRemoveButton = uiState.schemes.size > 1
                )
            }

            // 添加方案按钮
            item {
                val addShape = RoundedCornerShape(16.dp)
                MiuixCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .clip(addShape)
                        .clickable(onClick = viewModel::addScheme),
                    cornerRadius = 16.dp,
                    colors = MiuixCardDefaults.defaultColors(
                        color = MiuixTheme.colorScheme.primary.copy(alpha = 0.12f),
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            vectorResource(Res.drawable.add_24px),
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(Res.string.action_add),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }

    // --- 弹窗逻辑区块 ---
    val activeScheme = uiState.schemes.find { it.id == activeSchemeId }

    if (activeScheme != null) {
        // 周次选择器
        if (showWeekSelectorDialog) {
            val effectiveTotalWeeks = maxOf(
                uiState.semesterTotalWeeks,
                activeScheme.weeks.maxOrNull() ?: 0,
            )
            WeekSelectorBottomSheet(
                totalWeeks = effectiveTotalWeeks,
                selectedWeeks = activeScheme.weeks,
                onDismissRequest = { showWeekSelectorDialog = false },
                onConfirm = { weeks: Set<Int> ->
                    viewModel.updateScheme(activeScheme.id) { it.copy(weeks = weeks) }
                    showWeekSelectorDialog = false
                }
            )
        }

        // 颜色选择器
        if (showColorSelectorDialog) {
            ColorPickerBottomSheet(
                colorMaps = uiState.courseColorMaps,
                selectedIndex = activeScheme.colorIndex,
                showApplyToAllOption = uiState.schemes.size > 1,
                onDismissRequest = { showColorSelectorDialog = false },
                onConfirm = { index: Int, applyToAll: Boolean ->
                    if (applyToAll) {
                        viewModel.updateAllSchemesColor(index)
                    } else {
                        viewModel.updateScheme(activeScheme.id) { it.copy(colorIndex = index) }
                    }
                    showColorSelectorDialog = false
                }
            )
        }

        // 时间/节次选择器
        if (showTimePickerSelector) {
            if (activeScheme.isCustomTime) {
                CustomTimeRangePickerBottomSheet(
                    initialStartTime = activeScheme.customStartTime.ifBlank { "08:00" },
                    initialEndTime = activeScheme.customEndTime.ifBlank { "09:45" },
                    onDismissRequest = { showTimePickerSelector = false },
                    onTimeRangeSelected = { start, end ->
                        viewModel.updateScheme(activeScheme.id) { it.copy(customStartTime = start, customEndTime = end) }
                        showTimePickerSelector = false
                    }
                )
            } else {
                CourseTimePickerBottomSheet(
                    selectedDay = activeScheme.day,
                    onDaySelected = { d -> viewModel.updateScheme(activeScheme.id) { it.copy(day = d) } },
                    startSection = activeScheme.startSection,
                    onStartSectionChange = { s -> viewModel.updateScheme(activeScheme.id) { it.copy(startSection = s) } },
                    endSection = activeScheme.endSection,
                    onEndSectionChange = { e -> viewModel.updateScheme(activeScheme.id) { it.copy(endSection = e) } },
                    timeSlots = uiState.timeSlots,
                    onDismissRequest = { showTimePickerSelector = false }
                )
            }
        }

        // 星期选择器 (用于自定义模式下的简单星期切换)
        if (showDayPickerDialog) {
            DayPickerDialog(
                selectedDay = activeScheme.day,
                onDismissRequest = { showDayPickerDialog = false },
                onDaySelected = { newDay ->
                    viewModel.updateScheme(activeScheme.id) { it.copy(day = newDay) }
                    showDayPickerDialog = false
                }
            )
        }
    }

    // 删除确认弹窗
    if (showDeleteConfirmDialog) {
        MiuixGlassDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = stringResource(Res.string.confirm_delete),
            summary = uiState.name.ifBlank { stringResource(Res.string.title_edit_course) },
            confirmText = stringResource(Res.string.a11y_delete),
            confirmDestructive = true,
            onConfirm = {
                showDeleteConfirmDialog = false
                viewModel.onDelete()
            },
            dismissText = stringResource(Res.string.action_cancel),
        )
    }

    // 退出确认弹窗
    if (showExitConfirmDialog) {
        MiuixGlassDialog(
            onDismissRequest = { showExitConfirmDialog = false },
            title = stringResource(Res.string.common_dialog_title_abandon_changes),
            summary = stringResource(Res.string.common_dialog_msg_unsaved_changes),
            confirmText = stringResource(Res.string.common_action_exit_without_save),
            confirmDestructive = true,
            onConfirm = {
                showExitConfirmDialog = false
                onBack()
            },
            dismissText = stringResource(Res.string.common_action_continue_editing),
        )
    }
}