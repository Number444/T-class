package com.xingheyuzhuan.shiguangschedule.ui.settings.course

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixTextField
import com.xingheyuzhuan.shiguangschedule.ui.theme.LocalIsDarkTheme
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.xingheyuzhuan.shiguangschedule.data.db.main.TimeSlot
import com.xingheyuzhuan.shiguangschedule.data.model.DualColor
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.a11y_delete
import shiguangschedule.shared.generated.resources.award_star_24px
import shiguangschedule.shared.generated.resources.credit_error_invalid
import shiguangschedule.shared.generated.resources.credit_support_format
import shiguangschedule.shared.generated.resources.delete_24px
import shiguangschedule.shared.generated.resources.label_course_color
import shiguangschedule.shared.generated.resources.label_credit
import shiguangschedule.shared.generated.resources.label_custom_time
import shiguangschedule.shared.generated.resources.label_day_of_week
import shiguangschedule.shared.generated.resources.label_position
import shiguangschedule.shared.generated.resources.label_remark
import shiguangschedule.shared.generated.resources.label_section_range_suffix
import shiguangschedule.shared.generated.resources.label_teacher
import shiguangschedule.shared.generated.resources.location_on_24px
import shiguangschedule.shared.generated.resources.person_24px
import shiguangschedule.shared.generated.resources.sticky_note_2_24px
import shiguangschedule.shared.generated.resources.week_days_full_names

/**
 * 课程方案卡片
 * 负责展示单个课程的时间、地点、老师等具体安排
 */
@Composable
fun CourseSchemeCard(
    scheme: CourseScheme,
    courseColorMaps: List<DualColor>,
    timeSlots: List<TimeSlot>,
    onTeacherChange: (String) -> Unit,
    onPositionChange: (String) -> Unit,
    onCreditChange: (String) -> Unit,
    onRemarkChange: (String) -> Unit,
    onColorClick: () -> Unit,
    onTimeClick: () -> Unit,
    onWeeksClick: () -> Unit,
    onDayClick: () -> Unit,
    onRemoveClick: () -> Unit,
    onToggleCustomTime: (Boolean) -> Unit,
    showRemoveButton: Boolean
) {
    val isDark = LocalIsDarkTheme.current
    val swatchColor = courseColorMaps.getOrNull(scheme.colorIndex)?.let {
        if (isDark) it.dark else it.light
    } ?: MiuixTheme.colorScheme.primary
    val iconTint = MiuixTheme.colorScheme.onSurfaceVariantActions
    val dayNames = stringArrayResource(Res.array.week_days_full_names)
    val isCreditError = scheme.credit.isNotEmpty() && (scheme.credit.endsWith(".") || scheme.credit.toFloatOrNull() == null)

    MiuixCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        cornerRadius = 18.dp,
        colors = MiuixCardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainer
        ),
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {

            // 左侧颜色指示器块
            ColorIndicatorSection(
                colorIndex = scheme.colorIndex,
                colorMaps = courseColorMaps,
                onClick = onColorClick
            )

            // 右侧内容区
            Column(
                modifier = Modifier.padding(16.dp).weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // 顶部控制栏：颜色选择 + 自定义时间开关 + 删除按钮
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onColorClick)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(1.dp, MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.5f), CircleShape)
                        )
                        Text(
                            text = stringResource(Res.string.label_course_color),
                            style = MaterialTheme.typography.labelMedium,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.label_custom_time),
                            style = MaterialTheme.typography.labelMedium,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        MiuixSwitch(
                            checked = scheme.isCustomTime,
                            onCheckedChange = onToggleCustomTime,
                        )
                        if (showRemoveButton) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFFE53935).copy(alpha = 0.10f))
                                    .clickable(onClick = onRemoveClick),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = vectorResource(Res.drawable.delete_24px),
                                    contentDescription = stringResource(Res.string.a11y_delete),
                                    tint = Color(0xFFE53935),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // 教师输入
                MiuixTextField(
                    value = scheme.teacher,
                    onValueChange = onTeacherChange,
                    placeholder = stringResource(Res.string.label_teacher),
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        Icon(
                            vectorResource(Res.drawable.person_24px),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = iconTint,
                        )
                    },
                    cornerRadius = 12.dp,
                    singleLine = true,
                )

                // 地点输入
                MiuixTextField(
                    value = scheme.position,
                    onValueChange = onPositionChange,
                    placeholder = stringResource(Res.string.label_position),
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        Icon(
                            vectorResource(Res.drawable.location_on_24px),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = iconTint,
                        )
                    },
                    cornerRadius = 12.dp,
                    singleLine = true
                )

                // 学分输入框
                MiuixTextField(
                    value = scheme.credit,
                    onValueChange = { newValue ->
                        if (newValue.isEmpty() || (newValue.all { it.isDigit() || it == '.' } && newValue.count { it == '.' } <= 1)) {
                            onCreditChange(newValue)
                        }
                    },
                    placeholder = stringResource(Res.string.label_credit),
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        Icon(
                            vectorResource(Res.drawable.award_star_24px),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = iconTint,
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal
                    ),
                    cornerRadius = 12.dp,
                    singleLine = true,
                    isError = isCreditError,
                    supportingText = if (isCreditError) {
                        stringResource(Res.string.credit_error_invalid)
                    } else {
                        stringResource(Res.string.credit_support_format)
                    }
                )

                // 备注输入
                MiuixTextField(
                    value = scheme.remark,
                    onValueChange = onRemarkChange,
                    placeholder = stringResource(Res.string.label_remark),
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        Icon(
                            imageVector = vectorResource(Res.drawable.sticky_note_2_24px),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = iconTint,
                        )
                    },
                    minLines = 1,
                    maxLines = 5,
                    supportingText = "${scheme.remark.length} / 300",
                    cornerRadius = 12.dp,
                )

                Spacer(modifier = Modifier.height(2.dp))

                // 底部区域：时间与周次
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 时间显示逻辑
                    if (scheme.isCustomTime) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TimeSection(
                                dayName = stringResource(Res.string.label_day_of_week),
                                timeDesc = dayNames.getOrNull(scheme.day - 1) ?: "",
                                onClick = onDayClick,
                                modifier = Modifier.fillMaxWidth()
                            )
                            TimeSection(
                                dayName = stringResource(Res.string.label_custom_time),
                                timeDesc = "${scheme.customStartTime.ifBlank { "00:00" }}-${scheme.customEndTime.ifBlank { "00:00" }}",
                                onClick = onTimeClick,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        val startAlias = timeSlots.find { it.number == scheme.startSection }?.alias
                        val endAlias = timeSlots.find { it.number == scheme.endSection }?.alias
                        val startDisplay = startAlias ?: scheme.startSection.toString()
                        val endDisplay = endAlias ?: scheme.endSection.toString()

                        val sectionRangeSuffix = stringResource(Res.string.label_section_range_suffix)
                        val timeDesc = if (startDisplay == endDisplay) {
                            "$startDisplay $sectionRangeSuffix"
                        } else {
                            "$startDisplay-$endDisplay $sectionRangeSuffix"
                        }

                        TimeSection(
                            dayName = dayNames.getOrNull(scheme.day - 1) ?: "",
                            timeDesc = timeDesc,
                            onClick = onTimeClick,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }

                    // 周次展示（展示完整周次，撑起整个卡片高度）
                    WeekSection(
                        selectedWeeks = scheme.weeks,
                        onClick = onWeeksClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}