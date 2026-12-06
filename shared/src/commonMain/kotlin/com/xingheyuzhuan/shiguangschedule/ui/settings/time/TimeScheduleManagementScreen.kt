package com.xingheyuzhuan.shiguangschedule.ui.settings.time

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassDialog
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassTopActionButton
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixSubPageScaffold
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.a11y_add_schedule_scheme
import shiguangschedule.shared.generated.resources.a11y_back
import shiguangschedule.shared.generated.resources.a11y_cancel_selection
import shiguangschedule.shared.generated.resources.a11y_delete
import shiguangschedule.shared.generated.resources.a11y_delete_selected
import shiguangschedule.shared.generated.resources.a11y_edit_schedule
import shiguangschedule.shared.generated.resources.action_add_combo_schedule
import shiguangschedule.shared.generated.resources.action_add_public_schedule
import shiguangschedule.shared.generated.resources.action_cancel
import shiguangschedule.shared.generated.resources.action_copy
import shiguangschedule.shared.generated.resources.add_24px
import shiguangschedule.shared.generated.resources.arrow_back_24px
import shiguangschedule.shared.generated.resources.confirm_delete
import shiguangschedule.shared.generated.resources.content_copy_24px
import shiguangschedule.shared.generated.resources.delete_24px
import shiguangschedule.shared.generated.resources.dialog_msg_confirm_delete_schedules
import shiguangschedule.shared.generated.resources.edit_24px
import shiguangschedule.shared.generated.resources.follow_course_table
import shiguangschedule.shared.generated.resources.schedule_type_combo
import shiguangschedule.shared.generated.resources.schedule_type_exclusive
import shiguangschedule.shared.generated.resources.schedule_type_public
import shiguangschedule.shared.generated.resources.title_exclusive_schedule
import shiguangschedule.shared.generated.resources.title_schedule_management
import shiguangschedule.shared.generated.resources.title_selected_items_count

@Composable
fun TimeScheduleManagementScreen(
    onBack: () -> Unit,
    onEditSingleSchedule: (tableId: String?, isPublic: Boolean, copyFromId: String?) -> Unit,
    onEditComboSchedule: (comboId: String?, copyFromId: String?) -> Unit,
    viewModel: TimeScheduleManagementViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    // 多选模式状态
    var isSelectionMode by remember { mutableStateOf(false) }
    val selectedKeys = remember { mutableStateListOf<String>() }

    var showAddMenu by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    // 当退出多选模式时清空已选
    fun exitSelectionMode() {
        isSelectionMode = false
        selectedKeys.clear()
    }

    MiuixSubPageScaffold(
        title = if (isSelectionMode) {
            stringResource(Res.string.title_selected_items_count, selectedKeys.size)
        } else {
            stringResource(Res.string.title_schedule_management)
        },
        onBack = { if (isSelectionMode) exitSelectionMode() else onBack() },
        actions = {
            if (isSelectionMode) {
                MiuixGlassTopActionButton(
                    enabled = selectedKeys.isNotEmpty(),
                    onClick = { showDeleteConfirmDialog = true },
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.delete_24px),
                        contentDescription = stringResource(Res.string.a11y_delete_selected),
                        tint = if (selectedKeys.isNotEmpty()) MaterialTheme.colorScheme.error
                        else MiuixTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    )
                }
            } else {
                Box(modifier = Modifier.padding(end = 8.dp)) {
                    MiuixGlassTopActionButton(onClick = { showAddMenu = true }) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.add_24px),
                            contentDescription = stringResource(Res.string.a11y_add_schedule_scheme),
                            tint = MiuixTheme.colorScheme.onBackground,
                        )
                    }
                    DropdownMenu(
                        expanded = showAddMenu,
                        onDismissRequest = { showAddMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.action_add_public_schedule)) },
                            onClick = {
                                showAddMenu = false
                                onEditSingleSchedule(null, true, null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.action_add_combo_schedule)) },
                            onClick = {
                                showAddMenu = false
                                onEditComboSchedule(null, null)
                            }
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        if (!uiState.isDataLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@MiuixSubPageScaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = uiState.items,
                key = { "${it.type.name}_${it.id}" }
            ) { item ->
                val itemKey = "${item.type.name}_${item.id}"
                val isItemMultiSelected = selectedKeys.contains(itemKey)

                ScheduleCard(
                    item = item,
                    isSelectionMode = isSelectionMode,
                    isMultiSelected = isItemMultiSelected,
                    onSelect = {
                        if (isSelectionMode) {
                            // 课表专属作息不允许删除/多选
                            if (item.type == ScheduleType.EXCLUSIVE) return@ScheduleCard

                            if (isItemMultiSelected) {
                                selectedKeys.remove(itemKey)
                                if (selectedKeys.isEmpty()) isSelectionMode = false
                            } else {
                                selectedKeys.add(itemKey)
                            }
                        } else {
                            viewModel.bindTimeSchedule(item)
                        }
                    },
                    onLongClick = {
                        // 专属作息不开启多选模式
                        if (item.type != ScheduleType.EXCLUSIVE) {
                            isSelectionMode = true
                            if (!selectedKeys.contains(itemKey)) {
                                selectedKeys.add(itemKey)
                            }
                        }
                    },
                    onEdit = {
                        // 普通编辑模式：传入原本的 id，copyFromId 为 null
                        when (item.type) {
                            ScheduleType.EXCLUSIVE -> onEditSingleSchedule(item.id, false, null)
                            ScheduleType.PUBLIC -> onEditSingleSchedule(item.id, true, null)
                            ScheduleType.COMBO -> onEditComboSchedule(item.id, null)
                        }
                    },
                    onCopy = {
                        // 复制模式（走新增逻辑）：tableId/comboId 传 null，把当前 item.id 作为 copyFromId 传入
                        when (item.type) {
                            ScheduleType.PUBLIC -> onEditSingleSchedule(null, true, item.id)
                            ScheduleType.COMBO -> onEditComboSchedule(null, item.id)
                            ScheduleType.EXCLUSIVE -> {} // 专属作息无复制按钮
                        }
                    }
                )
            }
        }

        // 删除确认弹窗
        if (showDeleteConfirmDialog) {
            MiuixGlassDialog(
                onDismissRequest = { showDeleteConfirmDialog = false },
                title = stringResource(Res.string.confirm_delete),
                summary = stringResource(Res.string.dialog_msg_confirm_delete_schedules, selectedKeys.size),
                confirmText = stringResource(Res.string.a11y_delete),
                confirmDestructive = true,
                onConfirm = {
                    showDeleteConfirmDialog = false
                    viewModel.deleteSchedules(selectedKeys.toSet())
                    exitSelectionMode()
                },
                dismissText = stringResource(Res.string.action_cancel),
            )
        }
    }
}

@Composable
private fun ScheduleCard(
    item: TimeScheduleItemUiModel,
    isSelectionMode: Boolean,
    isMultiSelected: Boolean,
    onSelect: () -> Unit,
    onLongClick: () -> Unit,
    onEdit: () -> Unit,
    onCopy: () -> Unit
) {
    val isExclusive = item.type == ScheduleType.EXCLUSIVE
    val shape = RoundedCornerShape(16.dp)

    MiuixCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isSelectionMode && isExclusive) 0.5f else 1.0f)
            .then(
                if (isSelectionMode && isMultiSelected) {
                    Modifier.border(1.5.dp, MiuixTheme.colorScheme.primary, RoundedCornerShape(18.dp))
                } else Modifier
            )
            .combinedClickable(
                onClick = {
                    if (isSelectionMode && isExclusive) return@combinedClickable
                    onSelect()
                },
                onLongClick = {
                    if (isExclusive) return@combinedClickable
                    onLongClick()
                }
            ),
        cornerRadius = 18.dp,
        colors = MiuixCardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(36.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isSelectionMode) {
                    val toggleableState = when {
                        isExclusive -> ToggleableState.Indeterminate
                        isMultiSelected -> ToggleableState.On
                        else -> ToggleableState.Off
                    }

                    TriStateCheckbox(
                        state = toggleableState,
                        onClick = if (isExclusive) null else { { onSelect() } },
                        enabled = !isExclusive
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .border(
                                width = if (item.isSelected) 6.dp else 1.5.dp,
                                color = if (item.isSelected) MiuixTheme.colorScheme.primary
                                else MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = item.name ?: stringResource(Res.string.title_exclusive_schedule),
                    style = MaterialTheme.typography.titleMedium,
                    color = MiuixTheme.colorScheme.onSurface,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ScheduleTypeTag(type = item.type)

                    Text(
                        text = item.createdAtFormatted ?: stringResource(Res.string.follow_course_table),
                        style = MaterialTheme.typography.bodySmall,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }

            AnimatedVisibility(
                visible = !isSelectionMode && item.isEditable,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!isExclusive) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable(onClick = onCopy),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = vectorResource(Res.drawable.content_copy_24px),
                                contentDescription = stringResource(Res.string.action_copy),
                                tint = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable(onClick = onEdit),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.edit_24px),
                            contentDescription = stringResource(Res.string.a11y_edit_schedule),
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleTypeTag(type: ScheduleType) {
    val (textRes, containerColor, contentColor) = when (type) {
        ScheduleType.EXCLUSIVE -> Triple(
            Res.string.schedule_type_exclusive,
            MiuixTheme.colorScheme.primary.copy(alpha = 0.12f),
            MiuixTheme.colorScheme.primary,
        )
        ScheduleType.PUBLIC -> Triple(
            Res.string.schedule_type_public,
            MiuixTheme.colorScheme.onSurface.copy(alpha = 0.08f),
            MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        ScheduleType.COMBO -> Triple(
            Res.string.schedule_type_combo,
            MiuixTheme.colorScheme.onSurface.copy(alpha = 0.08f),
            MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }

    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = MaterialTheme.shapes.extraSmall
    ) {
        Text(
            text = stringResource(textRes),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}