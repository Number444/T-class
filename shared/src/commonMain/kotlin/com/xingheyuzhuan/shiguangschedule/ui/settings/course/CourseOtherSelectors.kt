package com.xingheyuzhuan.shiguangschedule.ui.settings.course

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassBottomSheet
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xingheyuzhuan.shiguangschedule.data.model.DualColor
import com.xingheyuzhuan.shiguangschedule.ui.theme.LocalIsDarkTheme
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.action_apply_to_all_schemes
import shiguangschedule.shared.generated.resources.action_cancel
import shiguangschedule.shared.generated.resources.action_confirm
import shiguangschedule.shared.generated.resources.action_double_week
import shiguangschedule.shared.generated.resources.action_select_all
import shiguangschedule.shared.generated.resources.action_single_week
import shiguangschedule.shared.generated.resources.check_24px
import shiguangschedule.shared.generated.resources.label_course_weeks
import shiguangschedule.shared.generated.resources.label_none
import shiguangschedule.shared.generated.resources.text_weeks_selected
import shiguangschedule.shared.generated.resources.title_select_color
import shiguangschedule.shared.generated.resources.title_select_weeks


@Composable
fun WeekSection(
    selectedWeeks: Set<Int>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = stringResource(Res.string.label_course_weeks)
    val noneSelected = stringResource(Res.string.label_none)
    val isEmpty = selectedWeeks.isEmpty()
    val formattedWeeks = remember(selectedWeeks) { formatWeeksCompact(selectedWeeks) }

    Surface(
        onClick = onClick,
        modifier = modifier.then(
            if (isEmpty) Modifier.border(1.dp, Color(0xFFE53935).copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            else Modifier
        ),
        color = if (isEmpty) Color(0xFFE53935).copy(alpha = 0.08f) else MiuixTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isEmpty) Color(0xFFE53935) else MiuixTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (isEmpty) {
                Text(
                    text = noneSelected,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE53935),
                )
            } else {
                Text(
                    text = stringResource(Res.string.text_weeks_selected, formattedWeeks),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurface,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

private fun formatWeeksCompact(weeks: Set<Int>): String {
    if (weeks.isEmpty()) return ""
    val sorted = weeks.sorted()
    val parts = mutableListOf<String>()
    var rangeStart = sorted.first()
    var prev = rangeStart
    for (i in 1 until sorted.size) {
        val curr = sorted[i]
        if (curr == prev + 1) {
            prev = curr
        } else {
            parts.add(if (prev - rangeStart >= 2) "$rangeStart-$prev" else if (prev > rangeStart) "$rangeStart, $prev" else "$rangeStart")
            rangeStart = curr
            prev = curr
        }
    }
    parts.add(if (prev - rangeStart >= 2) "$rangeStart-$prev" else if (prev > rangeStart) "$rangeStart, $prev" else "$rangeStart")
    return parts.joinToString(", ")
}

@Composable
fun TimeSection(
    dayName: String,
    timeDesc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        color = MiuixTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = dayName,
                style = MaterialTheme.typography.labelSmall,
                color = MiuixTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = timeDesc,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun ColorIndicatorSection(
    colorIndex: Int,
    colorMaps: List<DualColor>,
    onClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val displayColor = colorMaps.getOrNull(colorIndex)?.let {
        if (isDark) it.dark else it.light
    } ?: MiuixTheme.colorScheme.dividerLine

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(12.dp)
            .background(displayColor)
            .clickable(onClick = onClick)
    )
}


@Composable
fun WeekSelectorBottomSheet(
    totalWeeks: Int,
    selectedWeeks: Set<Int>,
    onDismissRequest: () -> Unit,
    onConfirm: (Set<Int>) -> Unit
) {
    var tempSelectedWeeks by remember(selectedWeeks) { mutableStateOf(selectedWeeks) }
    val titleSelectWeeks = stringResource(Res.string.title_select_weeks)
    val actionSelectAll = stringResource(Res.string.action_select_all)
    val actionSingleWeek = stringResource(Res.string.action_single_week)
    val actionDoubleWeek = stringResource(Res.string.action_double_week)
    val actionCancel = stringResource(Res.string.action_cancel)
    val actionConfirm = stringResource(Res.string.action_confirm)

    MiuixGlassBottomSheet(
        onDismissRequest = onDismissRequest,
        title = titleSelectWeeks,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 8.dp, end = 8.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 48.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(totalWeeks) { index ->
                    val weekNumber = index + 1
                    val isSelected = tempSelectedWeeks.contains(weekNumber)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                tempSelectedWeeks = if (isSelected) {
                                    tempSelectedWeeks - weekNumber
                                } else {
                                    tempSelectedWeeks + weekNumber
                                }
                            }
                            .background(
                                if (isSelected) MiuixTheme.colorScheme.primary
                                else MiuixTheme.colorScheme.surfaceContainerHigh
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = weekNumber.toString(),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) MiuixTheme.colorScheme.onPrimary
                            else MiuixTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            val singleWeeks = remember(totalWeeks) { (1..totalWeeks).filter { it % 2 != 0 }.toSet() }
            val doubleWeeks = remember(totalWeeks) { (1..totalWeeks).filter { it % 2 == 0 }.toSet() }

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = tempSelectedWeeks.size == totalWeeks && totalWeeks > 0,
                    onClick = {
                        tempSelectedWeeks = if (tempSelectedWeeks.size == totalWeeks) emptySet()
                        else (1..totalWeeks).toSet()
                    },
                    label = { Text(actionSelectAll) }
                )
                FilterChip(
                    selected = singleWeeks.isNotEmpty() && tempSelectedWeeks == singleWeeks,
                    onClick = {
                        tempSelectedWeeks = if (tempSelectedWeeks == singleWeeks) emptySet() else singleWeeks
                    },
                    label = { Text(actionSingleWeek) }
                )
                FilterChip(
                    selected = doubleWeeks.isNotEmpty() && tempSelectedWeeks == doubleWeeks,
                    onClick = {
                        tempSelectedWeeks = if (tempSelectedWeeks == doubleWeeks) emptySet() else doubleWeeks
                    },
                    label = { Text(actionDoubleWeek) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassDialogButton(
                    onClick = onDismissRequest,
                    role = GlassDialogButtonRole.Normal,
                    modifier = Modifier.weight(1f),
                ) {
                    MiuixText(actionCancel)
                }
                GlassDialogButton(
                    onClick = {
                        onConfirm(tempSelectedWeeks)
                        onDismissRequest()
                    },
                    role = GlassDialogButtonRole.Primary,
                    modifier = Modifier.weight(1f),
                ) {
                    MiuixText(actionConfirm)
                }
            }
        }
    }
}

@Composable
fun ColorPickerBottomSheet(
    colorMaps: List<DualColor>,
    selectedIndex: Int,
    showApplyToAllOption: Boolean = false,
    onDismissRequest: () -> Unit,
    onConfirm: (colorIndex: Int, applyToAll: Boolean) -> Unit
) {
    var tempSelectedIndex by remember(selectedIndex) { mutableIntStateOf(selectedIndex) }
    var applyToAll by remember { mutableStateOf(false) }

    val isDark = LocalIsDarkTheme.current
    val actionCancel = stringResource(Res.string.action_cancel)
    val actionConfirm = stringResource(Res.string.action_confirm)

    MiuixGlassBottomSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(Res.string.title_select_color),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 12.dp, end = 12.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            LazyVerticalGrid(
                columns = GridCells.Fixed(6),
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(colorMaps) { index, dualColor ->
                    val color = if (isDark) dualColor.dark else dualColor.light
                    val isSelected = tempSelectedIndex == index
                    val checkTint = if (color.luminance() > 0.55f) Color(0xFF1C1C1E) else Color.White

                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .clickable { tempSelectedIndex = index }
                            .then(
                                if (isSelected) Modifier.border(3.dp, MiuixTheme.colorScheme.primary, CircleShape)
                                else Modifier
                            )
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(color),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = vectorResource(Res.drawable.check_24px),
                                contentDescription = null,
                                tint = checkTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (showApplyToAllOption) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { applyToAll = !applyToAll }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                ) {
                    androidx.compose.material3.Checkbox(
                        checked = applyToAll,
                        onCheckedChange = { applyToAll = it }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(Res.string.action_apply_to_all_schemes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassDialogButton(
                    onClick = onDismissRequest,
                    role = GlassDialogButtonRole.Normal,
                    modifier = Modifier.weight(1f),
                ) {
                    MiuixText(actionCancel)
                }
                GlassDialogButton(
                    onClick = {
                        onConfirm(tempSelectedIndex, applyToAll)
                        onDismissRequest()
                    },
                    role = GlassDialogButtonRole.Primary,
                    modifier = Modifier.weight(1f),
                ) {
                    MiuixText(actionConfirm)
                }
            }
        }
    }
}