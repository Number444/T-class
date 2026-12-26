package com.xingheyuzhuan.shiguangschedule.ui.settings.conversion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xingheyuzhuan.shiguangschedule.ui.components.CourseTablePickerDialog
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassDialog
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixSubPageScaffold
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixTextField
import com.xingheyuzhuan.shiguangschedule.ui.components.ToastManager
import org.koin.compose.viewmodel.koinViewModel
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Suppress("DEPRECATION")
@Composable
fun AiCourseImportScreen(
    onBack: () -> Unit,
    viewModel: AiCourseImportViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val clipboardManager = LocalClipboardManager.current

    var showPromptDetail by remember { mutableStateOf(false) }
    var showTablePicker by remember { mutableStateOf(false) }
    var showNewTableDialog by remember { mutableStateOf(false) }
    var newTableName by remember { mutableStateOf("") }

    LaunchedEffect(uiState.resultMessage) {
        val msg = uiState.resultMessage
        if (!msg.isNullOrBlank()) {
            val isSuccess = uiState.isImportSuccess
            ToastManager.show(msg)
            viewModel.consumeResultMessage()
            if (isSuccess) {
                onBack()
            }
        }
    }

    MiuixSubPageScaffold(
        title = "AI 识图导入",
        onBack = onBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (uiState.isImporting) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MiuixTheme.colorScheme.primary,
                    trackColor = MiuixTheme.colorScheme.surfaceContainerHigh,
                )
            }

            // Step 1：复制提示词
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "第一步 · 复制提示词发给 AI",
                    style = MaterialTheme.typography.labelMedium,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(start = 12.dp, bottom = 6.dp),
                )
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    colors = MiuixCardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "复制下方专用提示词，与你的教务课表截图一起发给任意多模态 AI（豆包 / DeepSeek / ChatGPT / Gemini 等），再把 AI 回复的内容复制到下一步。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            GlassDialogButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(AiCourseImportParser.DEFAULT_PROMPT))
                                    ToastManager.show("提示词已复制到剪贴板")
                                },
                                role = GlassDialogButtonRole.Primary,
                                modifier = Modifier.weight(1f),
                            ) {
                                MiuixText(
                                    text = "一键复制提示词",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            GlassDialogButton(
                                onClick = { showPromptDetail = !showPromptDetail },
                                role = GlassDialogButtonRole.Normal,
                                modifier = Modifier.weight(1f),
                            ) {
                                MiuixText(
                                    text = if (showPromptDetail) "收起原文" else "查看提示词",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        AnimatedVisibility(visible = showPromptDetail) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MiuixTheme.colorScheme.surface)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = AiCourseImportParser.DEFAULT_PROMPT,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }
                }
            }

            // Step 2：粘贴 AI 返回内容
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "第二步 · 粘贴 AI 返回的内容",
                    style = MaterialTheme.typography.labelMedium,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(start = 12.dp, bottom = 6.dp),
                )
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    colors = MiuixCardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MiuixTextField(
                            value = uiState.rawInput,
                            onValueChange = viewModel::updateRawInput,
                            placeholder = "直接粘贴 AI 完整回复即可（自动剥离 ```json 代码块与多余文字）",
                            minLines = 6,
                            maxLines = 12,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            GlassDialogButton(
                                onClick = {
                                    val clip = clipboardManager.getText()?.text
                                    if (clip.isNullOrBlank()) {
                                        ToastManager.show("剪贴板为空")
                                    } else {
                                        viewModel.updateRawInput(clip)
                                        viewModel.parseInput()
                                    }
                                },
                                role = GlassDialogButtonRole.Normal,
                                modifier = Modifier.weight(1f),
                            ) {
                                MiuixText(
                                    text = "粘贴并解析",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            GlassDialogButton(
                                onClick = { viewModel.parseInput() },
                                enabled = uiState.rawInput.isNotBlank(),
                                role = GlassDialogButtonRole.Primary,
                                modifier = Modifier.weight(1f),
                            ) {
                                MiuixText(
                                    text = "解析预览",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (uiState.rawInput.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MiuixTheme.colorScheme.surface)
                                    .clickable { viewModel.clearInput() }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                MiuixText(
                                    text = "清空内容",
                                    fontSize = 13.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }

                        uiState.parseError?.let { err ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFE53935).copy(alpha = 0.10f))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "解析失败",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFE53935),
                                )
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE53935),
                                )
                                Text(
                                    text = "建议：可直接让 AI「只输出完整 JSON，修复以上问题后重新生成」，再点击粘贴并解析。",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }
                }
            }

            // Step 3：解析结果预览与写入
            uiState.preview?.let { preview ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "第三步 · 确认预览并导入",
                        style = MaterialTheme.typography.labelMedium,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(start = 12.dp, bottom = 6.dp),
                    )
                    MiuixCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        colors = MiuixCardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            val courseSummary = if (preview.uniqueCourseCount > 0 && preview.uniqueCourseCount != preview.courseCount) {
                                "解析成功：共 ${preview.uniqueCourseCount} 门课程（${preview.courseCount} 条排课）"
                            } else {
                                "解析成功：共识别 ${preview.courseCount} 条课程记录"
                            }
                            Text(
                                text = courseSummary,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.primary,
                            )

                            val extras = buildList {
                                if (preview.hasTimeSlots) add("含 ${preview.timeSlotCount} 节作息时间")
                                else add("保留原课表作息时间")
                                preview.model.config?.let { cfg ->
                                    if (!cfg.semesterStartDate.isNullOrBlank()) {
                                        add("开学 ${cfg.semesterStartDate}")
                                    } else {
                                        add("含学期配置")
                                    }
                                }
                            }.joinToString(" · ")
                            Text(
                                text = extras,
                                style = MaterialTheme.typography.bodySmall,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )

                            if (preview.sampleCourseNames.isNotEmpty()) {
                                val suffix = if (preview.uniqueCourseCount > preview.sampleCourseNames.size) {
                                    " 等 ${preview.uniqueCourseCount} 门"
                                } else ""
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MiuixTheme.colorScheme.surface)
                                        .padding(12.dp),
                                ) {
                                    Text(
                                        text = "课程预览：${preview.sampleCourseNames.joinToString("、")}$suffix",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MiuixTheme.colorScheme.onSurface,
                                    )
                                }
                            }

                            if (preview.warnings.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFFF9800).copy(alpha = 0.12f))
                                        .padding(10.dp),
                                ) {
                                    Text(
                                        text = "提示：${preview.warnings.joinToString("；")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MiuixTheme.colorScheme.onSurface,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                GlassDialogButton(
                                    onClick = { showTablePicker = true },
                                    enabled = !uiState.isImporting,
                                    role = GlassDialogButtonRole.Normal,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    MiuixText(
                                        text = "覆盖已有课表",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                GlassDialogButton(
                                    onClick = {
                                        newTableName = ""
                                        showNewTableDialog = true
                                    },
                                    enabled = !uiState.isImporting,
                                    role = GlassDialogButtonRole.Primary,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    MiuixText(
                                        text = "新建课表导入",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }

    if (showTablePicker) {
        CourseTablePickerDialog(
            title = "选择要覆盖导入的课表",
            onDismissRequest = { showTablePicker = false },
            onTableSelected = { table ->
                showTablePicker = false
                viewModel.importToExistingTable(table.id)
            }
        )
    }

    if (showNewTableDialog) {
        MiuixGlassDialog(
            onDismissRequest = { showNewTableDialog = false },
            title = "新建课表并导入",
            confirmText = "创建并导入",
            confirmEnabled = newTableName.isNotBlank(),
            onConfirm = {
                val targetName = newTableName.trim()
                if (targetName.isNotEmpty()) {
                    showNewTableDialog = false
                    viewModel.createTableAndImport(targetName)
                }
            },
            dismissText = "取消",
        ) {
            MiuixTextField(
                value = newTableName,
                onValueChange = { newTableName = it },
                label = "新课表名称",
                placeholder = "例如：大三上学期",
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
