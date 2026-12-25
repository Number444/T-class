package com.xingheyuzhuan.shiguangschedule.ui.settings.coursemanagement

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassFab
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xingheyuzhuan.shiguangschedule.Destination
import com.xingheyuzhuan.shiguangschedule.navigation.AddEditCourseChannel
import com.xingheyuzhuan.shiguangschedule.navigation.PresetCourseData
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.a11y_back
import shiguangschedule.shared.generated.resources.a11y_cancel_selection
import shiguangschedule.shared.generated.resources.a11y_delete
import shiguangschedule.shared.generated.resources.a11y_enter_selection_mode
import shiguangschedule.shared.generated.resources.a11y_exit_selection_mode
import shiguangschedule.shared.generated.resources.action_add
import shiguangschedule.shared.generated.resources.action_deselect_all
import shiguangschedule.shared.generated.resources.action_select_all
import shiguangschedule.shared.generated.resources.add_24px
import shiguangschedule.shared.generated.resources.arrow_back_24px
import shiguangschedule.shared.generated.resources.close_24px
import shiguangschedule.shared.generated.resources.delete_24px
import shiguangschedule.shared.generated.resources.done_all_24px
import shiguangschedule.shared.generated.resources.item_course_management
import shiguangschedule.shared.generated.resources.menu_open_24px
import shiguangschedule.shared.generated.resources.text_no_unique_courses_hint
import shiguangschedule.shared.generated.resources.title_selected_items_count

/**
 * 一级页面：展示所有不重复的课程名称列表 (Master View)。
 * 现使用两列网格 (LazyVerticalGrid)。
 */
@Composable
fun CourseNameListScreen(
    onNavigate: (Destination) -> Unit,
    onBack: () -> Unit,
    viewModel: CourseNameListViewModel = koinViewModel()
) {
    val uniqueCourseNames by viewModel.uniqueCourseNames.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    var isSelectionMode by remember { mutableStateOf(false) }
    val selectedCourseNames = remember { mutableStateListOf<String>() }

    val exitSelectionMode: () -> Unit = {
        isSelectionMode = false
        selectedCourseNames.clear()
    }

    MiuixSubPageScaffold(
        title = if (isSelectionMode) {
            stringResource(Res.string.title_selected_items_count, selectedCourseNames.size)
        } else {
            stringResource(Res.string.item_course_management)
        },
        onBack = { if (isSelectionMode) exitSelectionMode() else onBack() },
        navigationIcon = {
            MiuixGlassTopActionButton(
                onClick = {
                    if (isSelectionMode) exitSelectionMode() else onBack()
                },
                modifier = Modifier.padding(start = 8.dp),
            ) {
                val icon = if (isSelectionMode) vectorResource(Res.drawable.close_24px) else vectorResource(Res.drawable.arrow_back_24px)
                val description = if (isSelectionMode) {
                    stringResource(Res.string.a11y_cancel_selection)
                } else {
                    stringResource(Res.string.a11y_back)
                }
                Icon(icon, contentDescription = description, tint = MiuixTheme.colorScheme.onBackground)
            }
        },
        actions = {
            val totalCount = uniqueCourseNames.size
            val selectedCount = selectedCourseNames.size
            val isAllSelected = totalCount > 0 && selectedCount == totalCount

            if (isSelectionMode) {
                MiuixGlassTopActionButton(
                    onClick = {
                        if (isAllSelected) {
                            selectedCourseNames.clear()
                        } else {
                            selectedCourseNames.clear()
                            selectedCourseNames.addAll(uniqueCourseNames.map { it.name })
                        }
                    },
                    enabled = totalCount > 0,
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    val selectAllStringRes = if (isAllSelected) Res.string.action_deselect_all else Res.string.action_select_all
                    Icon(vectorResource(Res.drawable.done_all_24px), contentDescription = stringResource(selectAllStringRes), tint = MiuixTheme.colorScheme.onBackground)
                }

                MiuixGlassTopActionButton(
                    onClick = {
                        if (selectedCourseNames.isNotEmpty()) {
                            coroutineScope.launch {
                                viewModel.deleteSelectedCourses(selectedCourseNames)
                                exitSelectionMode()
                            }
                        }
                    },
                    enabled = selectedCourseNames.isNotEmpty(),
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Icon(vectorResource(Res.drawable.delete_24px), contentDescription = stringResource(Res.string.a11y_delete), tint = MiuixTheme.colorScheme.onBackground)
                }
            }

            MiuixGlassTopActionButton(
                onClick = {
                    if (isSelectionMode) exitSelectionMode() else isSelectionMode = true
                },
                modifier = Modifier.padding(end = 8.dp),
            ) {
                val descriptionRes = if (isSelectionMode) {
                    Res.string.a11y_exit_selection_mode
                } else {
                    Res.string.a11y_enter_selection_mode
                }
                Icon(vectorResource(Res.drawable.menu_open_24px), contentDescription = stringResource(descriptionRes), tint = MiuixTheme.colorScheme.onBackground)
            }
        },
        floatingActionButton = {
            if (!isSelectionMode) {
                MiuixGlassFab(
                    onClick = {
                        coroutineScope.launch {
                            val defaultPresetData = PresetCourseData(
                                startSection = 1,
                                endSection = 2
                            )
                            AddEditCourseChannel.sendEvent(defaultPresetData)
                            onNavigate(Destination.AddEditCourse(courseId = null))
                        }
                    }
                ) {
                    Icon(
                        vectorResource(Res.drawable.add_24px),
                        contentDescription = stringResource(Res.string.action_add),
                    )
                }
            }
        }
    ) { paddingValues ->
        if (uniqueCourseNames.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(Res.string.text_no_unique_courses_hint),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        } else {
            val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            // LazyVerticalGrid 实现两列网格布局
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = navBottom + 88.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uniqueCourseNames, key = { it.name }) { item ->
                    val isSelected = item.name in selectedCourseNames

                    CourseNameCard(
                        name = item.name,
                        instanceCount = item.count,
                        isSelected = isSelected,
                        onCourseClick = { clickedName ->
                            if (isSelectionMode) {
                                if (selectedCourseNames.contains(clickedName)) {
                                    selectedCourseNames.remove(clickedName)
                                } else {
                                    selectedCourseNames.add(clickedName)
                                }
                            } else {
                                onNavigate(Destination.CourseManagementDetail(courseName = clickedName))
                            }
                        },
                        onCourseLongClick = { clickedName ->
                            if (!isSelectionMode) {
                                isSelectionMode = true
                                selectedCourseNames.add(clickedName)
                            }
                        }
                    )
                }
            }
        }
    }
}

/**
 * 课程名称卡片 Composable
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CourseNameCard(
    name: String,
    instanceCount: Int,
    isSelected: Boolean,
    onCourseClick: (String) -> Unit,
    onCourseLongClick: (String) -> Unit
) {
    val cardShape = RoundedCornerShape(16.dp)
    val containerColor = if (isSelected) {
        MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)
    } else {
        MiuixTheme.colorScheme.surfaceContainer
    }

    MiuixCard(
        cornerRadius = 16.dp,
        colors = MiuixCardDefaults.defaultColors(color = containerColor),
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .clip(cardShape)
            .combinedClickable(
                onClick = { onCourseClick(name) },
                onLongClick = { onCourseLongClick(name) }
            )
            .then(
                if (isSelected) {
                    Modifier.border(1.5.dp, MiuixTheme.colorScheme.primary, cardShape)
                } else Modifier
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            // 课程名称和实例数量
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 6.dp, end = 34.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Start
                )
            }

            // 右下角：实例数量角标
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .sizeIn(minWidth = 22.dp, minHeight = 22.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.14f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = instanceCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MiuixTheme.colorScheme.primary,
                )
            }
        }
    }
}