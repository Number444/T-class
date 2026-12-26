package com.xingheyuzhuan.shiguangschedule.ui.schedule.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassBottomSheet
import org.jetbrains.compose.resources.stringResource
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.title_current_week
import shiguangschedule.shared.generated.resources.title_select_week
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 周选择器底部动作条。
 *
 * @param totalWeeks 学期总周数。
 * @param currentWeek 当前的自然周数。
 * @param onWeekSelected 当用户选择周次时触发的回调。
 * @param onDismissRequest 当底部动作条被关闭时触发的回调。
 */
@Composable
fun WeekSelectorBottomSheet(
    totalWeeks: Int,
    currentWeek: Int?,
    selectedWeek: Int?,
    onWeekSelected: (Int) -> Unit,
    onDismissRequest: () -> Unit
) {
    val gridState = rememberLazyGridState()
    val scrollTargetWeek = selectedWeek?.takeIf { it in 1..totalWeeks }
        ?: currentWeek?.takeIf { it in 1..totalWeeks }

    // 默认滚动到当前/已选周
    LaunchedEffect(scrollTargetWeek) {
        if (scrollTargetWeek != null) {
            gridState.scrollToItem((scrollTargetWeek - 1).coerceAtLeast(0))
        }
    }

    val chipShape = RoundedCornerShape(12.dp)

    MiuixGlassBottomSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(Res.string.title_select_week),
        endAction = if (currentWeek != null && currentWeek in 1..totalWeeks && selectedWeek != currentWeek) {
            {
                TextButton(onClick = { onWeekSelected(currentWeek) }) {
                    MiuixText(
                        text = stringResource(Res.string.title_current_week, currentWeek.toString()),
                        color = MiuixTheme.colorScheme.primary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            null
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 网格状的周次选择器
            LazyVerticalGrid(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .padding(vertical = 8.dp),
                columns = GridCells.Adaptive(minSize = 60.dp),
                state = gridState,
                contentPadding = PaddingValues(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    count = totalWeeks.coerceAtLeast(0),
                    key = { it + 1 }
                ) { weekIndex ->
                    val weekNumber = weekIndex + 1
                    val isCurrentWeek = weekNumber == currentWeek
                    val isSelectedWeek = weekNumber == selectedWeek

                    val backgroundColor = when {
                        isSelectedWeek -> MiuixTheme.colorScheme.primary
                        isCurrentWeek -> MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)
                        else -> MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f)
                    }
                    val textColor = when {
                        isSelectedWeek -> MiuixTheme.colorScheme.onPrimary
                        isCurrentWeek -> MiuixTheme.colorScheme.primary
                        else -> MiuixTheme.colorScheme.onSurface
                    }

                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(chipShape)
                            .background(backgroundColor)
                            .then(
                                if (isCurrentWeek && !isSelectedWeek) {
                                    Modifier.border(
                                        width = 1.dp,
                                        color = MiuixTheme.colorScheme.primary.copy(alpha = 0.45f),
                                        shape = chipShape
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { onWeekSelected(weekNumber) }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        MiuixText(
                            text = "$weekNumber",
                            color = textColor,
                            fontSize = 15.sp,
                            fontWeight = if (isSelectedWeek || isCurrentWeek) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}