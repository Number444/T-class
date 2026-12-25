package com.xingheyuzhuan.shiguangschedule.ui.settings.course

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassBottomSheet
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassDialog
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.xingheyuzhuan.shiguangschedule.data.db.main.TimeSlot
import com.xingheyuzhuan.shiguangschedule.ui.components.NativeNumberPicker
import com.xingheyuzhuan.shiguangschedule.ui.components.ToastManager
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.action_cancel
import shiguangschedule.shared.generated.resources.action_confirm
import shiguangschedule.shared.generated.resources.label_custom_time
import shiguangschedule.shared.generated.resources.label_day_of_week
import shiguangschedule.shared.generated.resources.label_end_section
import shiguangschedule.shared.generated.resources.label_end_time
import shiguangschedule.shared.generated.resources.label_start_section
import shiguangschedule.shared.generated.resources.label_start_time
import shiguangschedule.shared.generated.resources.title_select_time
import shiguangschedule.shared.generated.resources.toast_end_time_must_be_later
import shiguangschedule.shared.generated.resources.toast_time_invalid
import shiguangschedule.shared.generated.resources.week_days_full_names

/**
 * 节次时间选择底部弹窗 (节次模式)
 */
@Composable
fun CourseTimePickerBottomSheet(
    selectedDay: Int,
    onDaySelected: (Int) -> Unit,
    startSection: Int,
    onStartSectionChange: (Int) -> Unit,
    endSection: Int,
    onEndSectionChange: (Int) -> Unit,
    timeSlots: List<TimeSlot>,
    onDismissRequest: () -> Unit
) {
    var tempSelectedDay by remember(selectedDay) { mutableIntStateOf(selectedDay) }
    var tempStartSection by remember(startSection) { mutableIntStateOf(startSection) }
    var tempEndSection by remember(endSection) { mutableIntStateOf(endSection) }

    val timeInvalidText = stringResource(Res.string.toast_time_invalid)

    MiuixGlassBottomSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(Res.string.title_select_time),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // 星期
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(Res.string.label_day_of_week),
                        style = MaterialTheme.typography.titleSmall,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DayPicker(selectedDay = tempSelectedDay, onDaySelected = { tempSelectedDay = it })
                }
                // 开始节次
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(Res.string.label_start_section),
                        style = MaterialTheme.typography.titleSmall,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SectionPicker(selectedSection = tempStartSection, onSectionSelected = {
                        tempStartSection = it
                        if (it > tempEndSection) tempEndSection = it
                    }, timeSlots = timeSlots)
                }
                // 结束节次
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(Res.string.label_end_section),
                        style = MaterialTheme.typography.titleSmall,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SectionPicker(selectedSection = tempEndSection, onSectionSelected = { tempEndSection = it }, timeSlots = timeSlots)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassDialogButton(
                    onClick = onDismissRequest,
                    role = GlassDialogButtonRole.Normal,
                    modifier = Modifier.weight(1f),
                ) {
                    MiuixText(stringResource(Res.string.action_cancel))
                }
                GlassDialogButton(
                    onClick = {
                        if (tempStartSection > tempEndSection) {
                            ToastManager.show(timeInvalidText)
                        } else {
                            onDaySelected(tempSelectedDay)
                            onStartSectionChange(tempStartSection)
                            onEndSectionChange(tempEndSection)
                            onDismissRequest()
                        }
                    },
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
 * 自定义时间模式：4滚轮时间范围选择底部弹窗
 */
@Composable
fun CustomTimeRangePickerBottomSheet(
    initialStartTime: String,
    initialEndTime: String,
    onDismissRequest: () -> Unit,
    onTimeRangeSelected: (startTime: String, endTime: String) -> Unit
) {
    val confirmText = stringResource(Res.string.action_confirm)
    val titleText = stringResource(Res.string.label_custom_time)
    val startTimeLabel = stringResource(Res.string.label_start_time)
    val endTimeLabel = stringResource(Res.string.label_end_time)
    val endTimeInvalidText = stringResource(Res.string.toast_end_time_must_be_later)

    fun parse(t: String) = t.split(":").let {
        val h = (it.getOrNull(0)?.toIntOrNull() ?: 8).coerceIn(0, 23)
        val m = (it.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59)
        h to m
    }

    val (startH, startM) = parse(initialStartTime)
    val (endH, endM) = parse(initialEndTime)

    var sH by remember(initialStartTime) { mutableIntStateOf(startH) }
    var sM by remember(initialStartTime) { mutableIntStateOf(startM) }
    var eH by remember(initialEndTime) { mutableIntStateOf(endH) }
    var eM by remember(initialEndTime) { mutableIntStateOf(endM) }

    val hours = remember { (0..23).map { it.toString().padStart(2, '0') } }
    val minutes = remember { (0..59).map { it.toString().padStart(2, '0') } }

    MiuixGlassBottomSheet(
        onDismissRequest = onDismissRequest,
        title = titleText,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(
                    text = startTimeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(modifier = Modifier.width(48.dp))
                Text(
                    text = endTimeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // 开始时间滚轮组
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NativeNumberPicker(
                        values = hours,
                        // 将 Int 转换为 "08" 这样的 String 来匹配数据源
                        selectedValue = sH.toString().padStart(2, '0'),
                        onValueChange = { sH = it.toInt() }, // 拿到 "08" 转回 8 存入 sH
                        modifier = Modifier.weight(1f)
                    )
                    Text(":", style = MaterialTheme.typography.titleMedium, color = MiuixTheme.colorScheme.onSurface)
                    NativeNumberPicker(
                        values = minutes,
                        selectedValue = sM.toString().padStart(2, '0'),
                        onValueChange = { sM = it.toInt() },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    "-",
                    modifier = Modifier.padding(horizontal = 12.dp),
                    style = MaterialTheme.typography.titleMedium,
                    color = MiuixTheme.colorScheme.onSurface,
                )

                // 结束时间滚轮组
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NativeNumberPicker(
                        values = hours,
                        selectedValue = eH.toString().padStart(2, '0'),
                        onValueChange = { eH = it.toInt() },
                        modifier = Modifier.weight(1f)
                    )
                    Text(":", style = MaterialTheme.typography.titleMedium, color = MiuixTheme.colorScheme.onSurface)
                    NativeNumberPicker(
                        values = minutes,
                        selectedValue = eM.toString().padStart(2, '0'),
                        onValueChange = { eM = it.toInt() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 底部确认按钮
            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassDialogButton(
                    onClick = onDismissRequest,
                    role = GlassDialogButtonRole.Normal,
                    modifier = Modifier.weight(1f),
                ) {
                    MiuixText(stringResource(Res.string.action_cancel))
                }
                GlassDialogButton(
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Primary,
                    onClick = {
                        val startTotal = sH * 60 + sM
                        val endTotal = eH * 60 + eM

                        if (startTotal >= endTotal) {
                            ToastManager.show(endTimeInvalidText)
                        } else {
                            val startStr = "${sH.toString().padStart(2, '0')}:${sM.toString().padStart(2, '0')}"
                            val endStr = "${eH.toString().padStart(2, '0')}:${eM.toString().padStart(2, '0')}"
                            onTimeRangeSelected(startStr, endStr)
                            onDismissRequest()
                        }
                    }
                ) {
                    MiuixText(confirmText)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

/**
 * 星期选择对话框
 */
@Composable
fun DayPickerDialog(
    selectedDay: Int,
    onDismissRequest: () -> Unit,
    onDaySelected: (Int) -> Unit
) {
    var tempSelectedDay by remember { mutableIntStateOf(selectedDay) }

    MiuixGlassDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(Res.string.label_day_of_week),
        confirmText = stringResource(Res.string.action_confirm),
        onConfirm = {
            onDaySelected(tempSelectedDay)
            onDismissRequest()
        },
        dismissText = stringResource(Res.string.action_cancel),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DayPicker(selectedDay = tempSelectedDay, onDaySelected = { tempSelectedDay = it })
        }
    }
}

@Composable
fun DayPicker(selectedDay: Int, onDaySelected: (Int) -> Unit, modifier: Modifier = Modifier) {
    val days = stringArrayResource(Res.array.week_days_full_names)
    val selectedDayName = days.getOrNull(selectedDay - 1) ?: days.first()
    NativeNumberPicker(
        values = days,
        selectedValue = selectedDayName,
        onValueChange = { onDaySelected(days.indexOf(it) + 1) },
        modifier = modifier
    )
}

@Composable
fun SectionPicker(
    selectedSection: Int,
    onSectionSelected: (Int) -> Unit,
    timeSlots: List<TimeSlot>,
    modifier: Modifier = Modifier
) {
    val sortedSlots = remember(timeSlots) {
        timeSlots.sortedBy { it.number }
    }
    if (sortedSlots.isEmpty()) {
        val fallbackSections = remember { (1..12).map { it.toString() } }
        val selected = selectedSection.coerceIn(1, 12).toString()
        NativeNumberPicker(
            values = fallbackSections,
            selectedValue = selected,
            onValueChange = { value -> value.toIntOrNull()?.let(onSectionSelected) },
            modifier = modifier
        )
        return
    }
    val displayValues = remember(sortedSlots) { sortedSlots.map { it.alias ?: it.number.toString() } }
    val currentSlot = sortedSlots.find { it.number == selectedSection } ?: sortedSlots.firstOrNull()
    val selectedValueText = currentSlot?.let { it.alias ?: it.number.toString() } ?: ""

    NativeNumberPicker(
        values = displayValues,
        selectedValue = selectedValueText,
        onValueChange = { newValueText ->
            val pickedSlot = sortedSlots.find { (it.alias ?: it.number.toString()) == newValueText }
            pickedSlot?.let { onSectionSelected(it.number) }
        },
        modifier = modifier
    )
}