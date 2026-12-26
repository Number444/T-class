package com.xingheyuzhuan.shiguangschedule.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import top.yukonga.miuix.kmp.basic.Slider as MiuixSlider
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.action_cancel
import shiguangschedule.shared.generated.resources.action_confirm
import shiguangschedule.shared.generated.resources.label_range
import shiguangschedule.shared.generated.resources.placeholder_input_value
import kotlin.math.roundToInt

private val ValueChipShape = RoundedCornerShape(8.dp)

/**
 * 通用带数字手动输入弹窗的 Slider 组件
 *
 * @param label 标题文本
 * @param value 当前浮点数值
 * @param range 数值可选范围
 * @param stepValue 步进粒度，小于 1f 时按小数格式化，大于等于 1f 时按整数处理
 * @param modifier 外部修饰符
 * @param onValueChange 数值变更回调
 */
@Composable
fun SliderWithInputField(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    stepValue: Float = 1f,
    modifier: Modifier = Modifier,
    onValueChange: (Float) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    val isIntegerStep = stepValue >= 1f
    val clampedDisplayValue = value.coerceIn(range.start, range.endInclusive)
    val allowNegative = range.start < 0f

    fun formatValue(v: Float): String {
        return if (isIntegerStep) {
            "${v.roundToInt()}"
        } else {
            val factor = maxOf(100, (1f / stepValue).roundToInt())
            val rounded = (v * factor).roundToInt() / factor.toDouble()
            if (rounded % 1.0 == 0.0) "${rounded.toInt()}.0" else "$rounded"
        }
    }

    val steps = remember(range, stepValue) {
        if (stepValue > 0f) {
            (((range.endInclusive - range.start) / stepValue).roundToInt() - 1).coerceAtLeast(0)
        } else 0
    }

    if (showDialog) {
        var textFieldValue by remember { mutableStateOf(formatValue(clampedDisplayValue)) }
        val parsedValue = textFieldValue.toFloatOrNull()
        val confirmInput = {
            if (parsedValue != null) {
                val clampedValue = parsedValue.coerceIn(range.start, range.endInclusive)
                val steppedValue = if (stepValue > 0f) {
                    val count = ((clampedValue - range.start) / stepValue).roundToInt()
                    val raw = range.start + count * stepValue
                    if (isIntegerStep) raw.roundToInt().toFloat() else raw
                } else clampedValue

                onValueChange(steppedValue.coerceIn(range.start, range.endInclusive))
                showDialog = false
            }
        }

        MiuixGlassDialog(
            onDismissRequest = { showDialog = false },
            title = label,
            summary = "${stringResource(Res.string.label_range)}: ${formatValue(range.start)} - ${formatValue(range.endInclusive)}",
            confirmText = stringResource(Res.string.action_confirm),
            confirmEnabled = parsedValue != null,
            onConfirm = confirmInput,
            dismissText = stringResource(Res.string.action_cancel),
        ) {
            MiuixTextField(
                value = textFieldValue,
                onValueChange = { rawInput ->
                    val input = rawInput.trim()
                    val isValidChars = input.withIndex().all { (idx, ch) ->
                        ch.isDigit() ||
                            (allowNegative && idx == 0 && ch == '-') ||
                            (!isIntegerStep && ch == '.')
                    }
                    if (isValidChars && input.count { it == '.' } <= 1) {
                        textFieldValue = input
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                isError = textFieldValue.isNotEmpty() && parsedValue == null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (isIntegerStep) KeyboardType.Number else KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { confirmInput() }),
                placeholder = stringResource(Res.string.placeholder_input_value)
            )
        }
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )
            Box(
                modifier = Modifier
                    .clip(ValueChipShape)
                    .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.10f))
                    .clickable(role = Role.Button) { showDialog = true }
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = formatValue(clampedDisplayValue),
                    style = MaterialTheme.typography.labelLarge,
                    color = MiuixTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        MiuixSlider(
            value = clampedDisplayValue,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
        )
    }
}