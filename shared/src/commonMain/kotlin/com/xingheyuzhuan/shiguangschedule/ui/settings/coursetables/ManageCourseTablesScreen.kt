package com.xingheyuzhuan.shiguangschedule.ui.settings.coursetables

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xingheyuzhuan.shiguangschedule.data.db.main.CourseTable
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassDialog
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassFab
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixSubPageScaffold
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixTextField
import com.xingheyuzhuan.shiguangschedule.ui.components.ToastManager
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.a11y_add_new_table
import shiguangschedule.shared.generated.resources.a11y_back
import shiguangschedule.shared.generated.resources.a11y_current_table
import shiguangschedule.shared.generated.resources.a11y_delete
import shiguangschedule.shared.generated.resources.a11y_edit
import shiguangschedule.shared.generated.resources.a11y_save
import shiguangschedule.shared.generated.resources.action_add
import shiguangschedule.shared.generated.resources.action_cancel
import shiguangschedule.shared.generated.resources.add_24px
import shiguangschedule.shared.generated.resources.arrow_back_24px
import shiguangschedule.shared.generated.resources.check_circle_24px
import shiguangschedule.shared.generated.resources.confirm_delete
import shiguangschedule.shared.generated.resources.course_table_created_at_prefix
import shiguangschedule.shared.generated.resources.course_table_id_prefix
import shiguangschedule.shared.generated.resources.delete_24px
import shiguangschedule.shared.generated.resources.dialog_text_confirm_delete
import shiguangschedule.shared.generated.resources.dialog_title_add_table
import shiguangschedule.shared.generated.resources.dialog_title_edit_table
import shiguangschedule.shared.generated.resources.edit_24px
import shiguangschedule.shared.generated.resources.label_table_name
import shiguangschedule.shared.generated.resources.text_no_tables_hint
import shiguangschedule.shared.generated.resources.title_manage_course_tables
import shiguangschedule.shared.generated.resources.toast_add_table_success
import shiguangschedule.shared.generated.resources.toast_delete_last_table_failed
import shiguangschedule.shared.generated.resources.toast_delete_table_success
import shiguangschedule.shared.generated.resources.toast_edit_table_success
import shiguangschedule.shared.generated.resources.toast_name_empty
import shiguangschedule.shared.generated.resources.toast_switch_table_success
import kotlin.time.Instant

@Composable
fun ManageCourseTablesScreen(
    onBack: () -> Unit,
    viewModel: ManageCourseTablesViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    // --- 对话框状态管理 ---
    var showAddTableDialog by remember { mutableStateOf(false) }
    var newTableName by remember { mutableStateOf("") }

    var showEditTableDialog by remember { mutableStateOf(false) }
    var editingTableInfo by remember { mutableStateOf<CourseTable?>(null) }
    var editedTableName by remember { mutableStateOf("") }

    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var tableToDelete by remember { mutableStateOf<CourseTable?>(null) }

    // --- 资源字符串 ---
    val titleManageTables = stringResource(Res.string.title_manage_course_tables)
    val a11yBack = stringResource(Res.string.a11y_back)
    val a11yAddNewTable = stringResource(Res.string.a11y_add_new_table)
    val textNoTablesHint = stringResource(Res.string.text_no_tables_hint)
    val dialogTitleAddTable = stringResource(Res.string.dialog_title_add_table)
    val labelTableName = stringResource(Res.string.label_table_name)
    val actionAdd = stringResource(Res.string.action_add)
    val actionCancel = stringResource(Res.string.action_cancel)
    val toastNameEmpty = stringResource(Res.string.toast_name_empty)
    val toastEditSuccess = stringResource(Res.string.toast_edit_table_success)
    val dialogTitleEditTable = stringResource(Res.string.dialog_title_edit_table)
    val a11ySave = stringResource(Res.string.a11y_save)
    val dialogTitleConfirmDelete = stringResource(Res.string.confirm_delete)
    val actionDelete = stringResource(Res.string.a11y_delete)
    val toastDeleteLastFailed = stringResource(Res.string.toast_delete_last_table_failed)

    MiuixSubPageScaffold(
        title = titleManageTables,
        onBack = onBack,
        floatingActionButton = {
            MiuixGlassFab(onClick = { showAddTableDialog = true }) {
                Icon(
                    vectorResource(Res.drawable.add_24px),
                    contentDescription = a11yAddNewTable,
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (uiState.courseTables.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = textNoTablesHint, style = MaterialTheme.typography.bodyLarge)
                }
            } else {
                val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 16.dp, bottom = navBottom + 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.courseTables, key = { it.id }) { tableInfo ->
                        val isSelected = tableInfo.id == uiState.currentActiveTableId
                        val switchSuccessMsg = stringResource(Res.string.toast_switch_table_success, tableInfo.name)

                        CourseTableCard(
                            tableInfo = tableInfo,
                            isSelected = isSelected,
                            onDeleteClick = {
                                tableToDelete = it
                                showDeleteConfirmDialog = true
                            },
                            onEditClick = {
                                editingTableInfo = it
                                editedTableName = it.name
                                showEditTableDialog = true
                            },
                            onCardClick = {
                                viewModel.switchCourseTable(it.id)
                                ToastManager.show(switchSuccessMsg)
                            }
                        )
                    }
                }
            }
        }

        // --- Add Dialog ---
        if (showAddTableDialog) {
            val trimmedNewName = newTableName.trim()
            val addSuccessMsg = stringResource(Res.string.toast_add_table_success, trimmedNewName)
            MiuixGlassDialog(
                onDismissRequest = {
                    showAddTableDialog = false
                    newTableName = ""
                },
                title = dialogTitleAddTable,
                confirmText = actionAdd,
                onConfirm = {
                    if (trimmedNewName.isNotEmpty()) {
                        viewModel.createNewCourseTable(trimmedNewName)
                        ToastManager.show(addSuccessMsg)
                        showAddTableDialog = false
                        newTableName = ""
                    } else {
                        ToastManager.show(toastNameEmpty)
                    }
                },
                dismissText = actionCancel,
                onDismissButtonClick = {
                    showAddTableDialog = false
                    newTableName = ""
                },
            ) {
                MiuixTextField(
                    value = newTableName,
                    onValueChange = { newTableName = it },
                    label = labelTableName,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // --- Edit Dialog ---
        if (showEditTableDialog && editingTableInfo != null) {
            MiuixGlassDialog(
                onDismissRequest = {
                    showEditTableDialog = false
                    editingTableInfo = null
                    editedTableName = ""
                },
                title = dialogTitleEditTable,
                confirmText = a11ySave,
                onConfirm = {
                    val trimmedEditedName = editedTableName.trim()
                    if (trimmedEditedName.isNotEmpty()) {
                        editingTableInfo?.let { tableToEdit ->
                            viewModel.updateCourseTable(tableToEdit.copy(name = trimmedEditedName))
                            ToastManager.show(toastEditSuccess)
                            showEditTableDialog = false
                            editingTableInfo = null
                            editedTableName = ""
                        }
                    } else {
                        ToastManager.show(toastNameEmpty)
                    }
                },
                dismissText = actionCancel,
                onDismissButtonClick = {
                    showEditTableDialog = false
                    editingTableInfo = null
                    editedTableName = ""
                },
            ) {
                MiuixTextField(
                    value = editedTableName,
                    onValueChange = { editedTableName = it },
                    label = labelTableName,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // --- Delete Dialog ---
        if (showDeleteConfirmDialog && tableToDelete != null) {
            val confirmDeleteText = stringResource(Res.string.dialog_text_confirm_delete, tableToDelete?.name ?: "")
            val deleteSuccessMsg = stringResource(Res.string.toast_delete_table_success, tableToDelete?.name ?: "")

            MiuixGlassDialog(
                onDismissRequest = {
                    showDeleteConfirmDialog = false
                    tableToDelete = null
                },
                title = dialogTitleConfirmDelete,
                summary = confirmDeleteText,
                confirmText = actionDelete,
                confirmDestructive = true,
                onConfirm = {
                    if (uiState.courseTables.size > 1) {
                        tableToDelete?.let {
                            viewModel.deleteCourseTable(it)
                            ToastManager.show(deleteSuccessMsg)
                        }
                        showDeleteConfirmDialog = false
                        tableToDelete = null
                    } else {
                        ToastManager.show(toastDeleteLastFailed)
                        showDeleteConfirmDialog = false
                        tableToDelete = null
                    }
                },
                dismissText = actionCancel,
                onDismissButtonClick = {
                    showDeleteConfirmDialog = false
                    tableToDelete = null
                },
            )
        }
    }
}

@Composable
fun CourseTableCard(
    tableInfo: CourseTable,
    isSelected: Boolean,
    onDeleteClick: (CourseTable) -> Unit,
    onEditClick: (CourseTable) -> Unit,
    onCardClick: (CourseTable) -> Unit
) {
    val a11yCurrentTable = stringResource(Res.string.a11y_current_table)
    val a11yEdit = stringResource(Res.string.a11y_edit)
    val a11yDelete = stringResource(Res.string.a11y_delete)

    val formattedId = tableInfo.id.take(8) + "..."
    val formattedDate = formatTimestamp(tableInfo.createdAt)

    val idText = stringResource(Res.string.course_table_id_prefix, formattedId)
    val createdAtText = stringResource(Res.string.course_table_created_at_prefix, formattedDate)

    MiuixCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onCardClick(tableInfo) },
        cornerRadius = 18.dp,
        colors = MiuixCardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = tableInfo.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .background(
                                    color = MiuixTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(6.dp),
                                )
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = a11yCurrentTable,
                                style = MaterialTheme.typography.labelSmall,
                                color = MiuixTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Text(
                    text = idText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = createdAtText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                            shape = RoundedCornerShape(10.dp),
                        )
                        .clickable { onEditClick(tableInfo) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.edit_24px),
                        contentDescription = a11yEdit,
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            color = Color(0xFFE53935).copy(alpha = 0.10f),
                            shape = RoundedCornerShape(10.dp),
                        )
                        .clickable { onDeleteClick(tableInfo) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.delete_24px),
                        contentDescription = a11yDelete,
                        tint = Color(0xFFE53935),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * 跨平台时间戳格式化 (yyyy-MM-dd HH:mm)
 */
private fun formatTimestamp(timestamp: Long): String {
    val localDateTime = Instant.fromEpochMilliseconds(timestamp)
        .toLocalDateTime(TimeZone.currentSystemDefault())

    val year = localDateTime.year
    val month = localDateTime.month.number.toString().padStart(2, '0')
    val day = localDateTime.day.toString().padStart(2, '0')
    val hour = localDateTime.hour.toString().padStart(2, '0')
    val minute = localDateTime.minute.toString().padStart(2, '0')

    return "$year-$month-$day $hour:$minute"
}