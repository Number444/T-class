@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.xingheyuzhuan.shiguangschedule.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.unit.dp
import com.xingheyuzhuan.shiguangschedule.ui.components.settingsgroup.items.SettingsIcon
import org.jetbrains.compose.resources.vectorResource
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.check_24px
import top.yukonga.miuix.kmp.glass.GlassPopupItem

/** 菜单高度上限。 */
private val MenuMaxHeight = 360.dp

/** 选中项的对勾图标（回退模式使用）。 */
@Composable
private fun MenuCheckIcon() {
    SettingsIcon(imageVector = vectorResource(Res.drawable.check_24px))
}

/**
 * HyperOS 4 柔光玻璃垂直选择菜单。
 *
 * 在窄屏手机模式下自动挂载到同窗口 [LocalGlassDropdownHost]，使用 Miuix 官方 [top.yukonga.miuix.kmp.glass.GlassDropdownPopup]
 * 实现实时背景模糊折射、形变圆角与原生选中动效；在大屏/无宿主环境下平滑回退至标准下拉菜单。
 */
@Composable
fun <T> VerticalSelectionMenu(
    expanded: Boolean,
    values: List<T>,
    selectedValue: T,
    onDismiss: () -> Unit,
    onConfirm: (T) -> Unit,
    itemLabel: @Composable (T) -> String,
    modifier: Modifier = Modifier,
) {
    val hostState = LocalGlassDropdownHost.current
    val ownerToken = remember { Any() }
    var anchorBounds by remember { mutableStateOf(Rect.Zero) }
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val stableDismiss = remember { { currentOnDismiss() } }

    // 采集父容器（锚点）在窗口中的精确边界
    Box(
        modifier = Modifier.onGloballyPositioned { coords ->
            val bounds = coords.parentLayoutCoordinates?.boundsInWindow() ?: coords.boundsInWindow()
            if (bounds != anchorBounds) {
                anchorBounds = bounds
            }
        }
    )

    if (hostState != null) {
        LaunchedEffect(expanded, values, selectedValue, anchorBounds) {
            if (expanded) {
                hostState.open(
                    owner = ownerToken,
                    bounds = anchorBounds,
                    onDismiss = stableDismiss,
                ) {
                    val scrollState = rememberScrollState()
                    var selectedItemTop by remember { mutableIntStateOf(-1) }

                    LaunchedEffect(selectedItemTop) {
                        if (selectedItemTop >= 0) scrollState.scrollTo(selectedItemTop)
                    }

                    Column(
                        modifier = modifier
                            .heightIn(max = MenuMaxHeight)
                            .verticalScroll(scrollState)
                    ) {
                        values.forEach { value ->
                            val isSelected = value == selectedValue
                            GlassPopupItem(
                                text = itemLabel(value),
                                selected = isSelected,
                                onClick = {
                                    onConfirm(value)
                                    hostState.close(ownerToken)
                                    stableDismiss()
                                },
                                modifier = Modifier.onGloballyPositioned { coordinates ->
                                    if (isSelected) {
                                        selectedItemTop = coordinates.positionInParent().y.toInt()
                                    }
                                }
                            )
                        }
                    }
                }
            } else {
                hostState.close(ownerToken)
            }
        }

        DisposableEffect(ownerToken) {
            onDispose { hostState.close(ownerToken) }
        }
        return
    }

    // 回退路径（平板/桌面端无 GlassDropdownHost 时）
    DropdownMenuPopup(
        expanded = expanded,
        onDismissRequest = onDismiss,
        popupPositionProvider = MenuDefaults.rememberDropdownMenuPopupPositionProvider(
            MenuAnchorPosition.Below
        )
    ) {
        val scrollState = rememberScrollState()
        var selectedItemTop by remember { mutableIntStateOf(-1) }

        LaunchedEffect(selectedItemTop) {
            if (selectedItemTop >= 0) scrollState.scrollTo(selectedItemTop)
        }

        DropdownMenuGroup(
            shapes = MenuDefaults.groupShape(0, 1),
            modifier = modifier.heightIn(max = MenuMaxHeight).verticalScroll(scrollState)
        ) {
            values.forEachIndexed { index, value ->
                DropdownMenuItem(
                    selected = value == selectedValue,
                    onClick = {
                        onConfirm(value)
                        onDismiss()
                    },
                    text = { Text(itemLabel(value)) },
                    shapes = MenuDefaults.itemShape(index, values.size),
                    trailingIcon = { if (value == selectedValue) MenuCheckIcon() },
                    modifier = Modifier.onGloballyPositioned { coordinates ->
                        if (value == selectedValue) {
                            selectedItemTop = coordinates.positionInParent().y.toInt()
                        }
                    }
                )
            }
        }
    }
}
