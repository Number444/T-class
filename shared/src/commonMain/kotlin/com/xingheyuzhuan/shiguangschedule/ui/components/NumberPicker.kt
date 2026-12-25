package com.xingheyuzhuan.shiguangschedule.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.a11y_state_not_selected
import shiguangschedule.shared.generated.resources.a11y_state_selected
import kotlin.math.abs

private val PickerTextStyle = TextStyle(
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None
    )
)

@Composable
fun <T> NativeNumberPicker(
    values: List<T>,
    selectedValue: T,
    onValueChange: (T) -> Unit,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 48.dp,
    visibleItemsCount: Int = 3,
    itemTextOffsetY: Dp = 0.dp,
    dividerColor: Color = MaterialTheme.colorScheme.primary,
    dividerSize: Dp = 1.dp,
) {
    // 校验可见项数量
    require(visibleItemsCount >= 3 && visibleItemsCount % 2 != 0) {
        "可见项数量必须是大于等于 3 的奇数"
    }
    if (values.isEmpty()) return

    val initialSelectedIndex = remember(values, selectedValue) {
        values.indexOf(selectedValue).coerceAtLeast(0)
    }

    val listState = rememberLazyListState(initialSelectedIndex)
    val itemHeightPx = with(LocalDensity.current) { itemHeight.toPx() }

    // 计算当前精确的滚动位置（用于线性插值）
    val currentScrollPosition by remember {
        derivedStateOf {
            if (itemHeightPx > 0) {
                listState.firstVisibleItemIndex + (listState.firstVisibleItemScrollOffset / itemHeightPx)
            } else initialSelectedIndex.toFloat()
        }
    }

    val centerIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) initialSelectedIndex
            else {
                // 计算视口中心线
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                // 寻找距离视口中心最近的 item
                visibleItems.minByOrNull { item ->
                    abs((item.offset + item.size / 2) - viewportCenter)
                }?.index ?: initialSelectedIndex
            }
        }
    }

    val stateSelected = stringResource(Res.string.a11y_state_selected)
    val stateNotSelected = stringResource(Res.string.a11y_state_not_selected)

    // 使用 SnapFlingBehavior 实现平滑吸附
    val snapFlingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val coroutineScope = rememberCoroutineScope()
    val currentSelectedValue by rememberUpdatedState(selectedValue)
    val currentOnValueChange by rememberUpdatedState(onValueChange)

    val selectedColor = MaterialTheme.colorScheme.primary
    val unselectedColor = MaterialTheme.colorScheme.onSurface

    // 逻辑部分：处理外部变更的平滑滚动（若正在惯性滑动则等待停止后再对齐，避免与实时回调打架）
    LaunchedEffect(initialSelectedIndex, values) {
        if (initialSelectedIndex == centerIndex && listState.firstVisibleItemScrollOffset == 0) {
            return@LaunchedEffect
        }
        if (listState.isScrollInProgress) {
            snapshotFlow { listState.isScrollInProgress }.first { !it }
        }
        if (centerIndex != initialSelectedIndex || listState.firstVisibleItemScrollOffset != 0) {
            listState.animateScrollToItem(initialSelectedIndex)
        }
    }
    LaunchedEffect(centerIndex, values) {
        if (centerIndex in values.indices && values[centerIndex] != currentSelectedValue) {
            currentOnValueChange(values[centerIndex])
        }
    }

    Box(
        modifier = modifier
            .height(itemHeight * visibleItemsCount)
            .clipToBounds()
    ) {
        // 计算分隔线位置
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight)
                .align(Alignment.Center)
        ) {
            HorizontalDivider(
                modifier = Modifier.align(Alignment.TopCenter),
                color = dividerColor,
                thickness = dividerSize
            )
            HorizontalDivider(
                modifier = Modifier.align(Alignment.BottomCenter),
                color = dividerColor,
                thickness = dividerSize
            )
        }

        LazyColumn(
            state = listState,
            flingBehavior = snapFlingBehavior,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight * visibleItemsCount),
            contentPadding = PaddingValues(vertical = itemHeight * (visibleItemsCount / 2))
        ) {
            itemsIndexed(
                items = values,
                key = { index, _ -> index }
            ) { index, item ->
                val isSelected = index == centerIndex
                val itemText = item.toString()
                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .height(itemHeight)
                        .fillMaxWidth()
                        .clickable(interactionSource = interactionSource, indication = null) {
                            if (index in values.indices) {
                                coroutineScope.launch { listState.animateScrollToItem(index) }
                            }
                        }
                        .semantics {
                            selected = isSelected
                            val stateText = if (isSelected) stateSelected else stateNotSelected
                            contentDescription = "$itemText $stateText"
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = itemText,
                        fontSize = 26.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) selectedColor else unselectedColor,
                        textAlign = TextAlign.Center,
                        style = PickerTextStyle,
                        modifier = Modifier
                            .offset(y = itemTextOffsetY)
                            .graphicsLayer {
                                val distance = abs(index - currentScrollPosition)
                                val scale = when {
                                    distance <= 1f -> 1.15f - 0.23f * distance
                                    distance <= 2f -> 0.92f - 0.14f * (distance - 1f)
                                    else -> 0.78f
                                }
                                scaleX = scale
                                scaleY = scale
                                alpha = when {
                                    distance <= 1f -> 1f - 0.32f * distance
                                    distance <= 2f -> 0.68f - 0.30f * (distance - 1f)
                                    else -> 0.38f
                                }
                            }
                    )
                }
            }
        }
    }
}