package com.xingheyuzhuan.shiguangschedule.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePickerColors
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xingheyuzhuan.shiguangschedule.ui.theme.LocalIsDarkTheme
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TextField as MiuixBasicTextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults as MiuixTextFieldDefaults
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 统一的 HyperOS 4 柔光玻璃弹窗封装：
 * - 自动读取当前页面的 LocalPageBackdrop
 * - 支持标准标题、摘要、自定义内容与双按钮栏（Normal / Primary / Destructive）
 */
@Composable
fun MiuixGlassDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    show: Boolean = true,
    title: String? = null,
    summary: String? = null,
    confirmText: String? = null,
    onConfirm: (() -> Unit)? = null,
    confirmEnabled: Boolean = true,
    confirmDestructive: Boolean = false,
    dismissText: String? = null,
    onDismissButtonClick: (() -> Unit)? = null,
    content: (@Composable () -> Unit)? = null,
) {
    val backdrop = LocalPageBackdrop.current
    DisposableEffect(show) {
        if (show) {
            NavigationBarController.pushPopupOcclusion()
        }
        onDispose {
            if (show) {
                NavigationBarController.popPopupOcclusion()
            }
        }
    }
    GlassDialog(
        show = show,
        onDismissRequest = onDismissRequest,
        backdrop = backdrop,
        modifier = modifier,
        title = title,
        summary = summary,
        renderInRootScaffold = true,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (content != null) {
                content()
                if (confirmText != null || dismissText != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
            if (confirmText != null || dismissText != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (dismissText != null) {
                        GlassDialogButton(
                            onClick = { (onDismissButtonClick ?: onDismissRequest)() },
                            role = GlassDialogButtonRole.Normal,
                            modifier = Modifier.weight(1f),
                        ) {
                            MiuixText(
                                text = dismissText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (confirmText != null && onConfirm != null) {
                        GlassDialogButton(
                            onClick = onConfirm,
                            enabled = confirmEnabled,
                            role = if (confirmDestructive) {
                                GlassDialogButtonRole.Destructive
                            } else {
                                GlassDialogButtonRole.Primary
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            MiuixText(
                                text = confirmText,
                                fontSize = 15.sp,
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
}

/**
 * 统一的 HyperOS 4 柔光玻璃底部弹层封装：
 * - 自动读取当前页面的 LocalPageBackdrop
 * - 支持标题、左右操作槽位与拖拽把手
 */
@Composable
fun MiuixGlassBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    show: Boolean = true,
    title: String? = null,
    allowDismiss: Boolean = true,
    enableNestedScroll: Boolean = true,
    startAction: (@Composable () -> Unit)? = null,
    endAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val backdrop = LocalPageBackdrop.current
    DisposableEffect(show) {
        if (show) {
            NavigationBarController.pushPopupOcclusion()
        }
        onDispose {
            if (show) {
                NavigationBarController.popPopupOcclusion()
            }
        }
    }
    GlassBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        backdrop = backdrop,
        modifier = modifier,
        title = title,
        allowDismiss = allowDismiss,
        enableNestedScroll = enableNestedScroll,
        startAction = startAction,
        endAction = endAction,
        renderInRootScaffold = true,
        content = content,
    )
}

/**
 * 统一的 HyperOS 4 柔光玻璃悬浮操作按钮（FAB）。
 */
@Composable
fun MiuixGlassFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    content: @Composable () -> Unit,
) {
    val backdrop = LocalPageBackdrop.current
    GlassFloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        backdrop = backdrop,
        size = size,
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            content()
        }
    }
}

private val SegmentedOuterShape = RoundedCornerShape(14.dp)
private val SegmentedThumbShape = RoundedCornerShape(11.dp)

/**
 * 统一的 HyperOS 4 分段选择器（浅/深灰圆角底槽 + 浮起高亮滑块），
 * 解决白底选中项贴白卡隐身、杂乱描边与长文案截断问题，自带空列表防护。
 */
@Composable
fun MiuixSegmentedTabs(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (tabs.isEmpty()) return
    val isDark = LocalIsDarkTheme.current
    val trackColor = if (isDark) Color(0xFF1F1F23) else Color(0xFFEBECEF)
    val selectedColor = if (isDark) Color(0xFF3C3C42) else Color.White
    val selectedTextColor = MiuixTheme.colorScheme.onSurface
    val unselectedTextColor = MiuixTheme.colorScheme.onSurfaceVariantSummary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SegmentedOuterShape)
            .background(trackColor)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEachIndexed { index, label ->
            val selected = index == selectedTabIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .then(
                        if (selected && !isDark) {
                            Modifier.shadow(
                                elevation = 2.dp,
                                shape = SegmentedThumbShape,
                                ambientColor = Color.Black.copy(alpha = 0.08f),
                                spotColor = Color.Black.copy(alpha = 0.08f),
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clip(SegmentedThumbShape)
                    .background(if (selected) selectedColor else Color.Transparent)
                    .semantics {
                        this.selected = selected
                    }
                    .clickable(role = Role.Tab) { onTabSelected(index) }
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                MiuixText(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) selectedTextColor else unselectedTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * 统一的 Miuix 澎湃无外框圆角输入框，平滑替代 Material 3 OutlinedTextField。
 */
@Composable
fun MiuixTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    placeholder: String = "",
    useLabelAsPlaceholder: Boolean = false,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    supportingText: String? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    cornerRadius: Dp = 14.dp,
) {
    val effectiveLabel = if (label.isNotEmpty()) label else placeholder
    val effectiveUseAsPlaceholder = useLabelAsPlaceholder || (label.isEmpty() && placeholder.isNotEmpty())
    val errorColor = if (LocalIsDarkTheme.current) Color(0xFFFF6B6B) else Color(0xFFE53935)
    val colors = if (isError) {
        MiuixTextFieldDefaults.textFieldColors(
            borderColor = errorColor,
        )
    } else {
        MiuixTextFieldDefaults.textFieldColors()
    }

    Column(modifier = modifier) {
        MiuixBasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
            cornerRadius = cornerRadius,
            label = effectiveLabel,
            useLabelAsPlaceholder = effectiveUseAsPlaceholder,
            enabled = enabled,
            readOnly = readOnly,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
        )
        if (!supportingText.isNullOrEmpty()) {
            MiuixText(
                text = supportingText,
                color = if (isError) errorColor else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 12.dp, top = 4.dp),
            )
        }
    }
}

/**
 * 透明底色的 Material 3 DatePicker / DateRangePicker 配色方案，
 * 供嵌套在 [MiuixGlassDialog] / [MiuixGlassBottomSheet] 中时完整透出底层 AGSL 柔光玻璃。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun miuixGlassDatePickerColors(): DatePickerColors = DatePickerDefaults.colors(
    containerColor = Color.Transparent,
    titleContentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    headlineContentColor = MiuixTheme.colorScheme.onBackground,
    weekdayContentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    subheadContentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    navigationContentColor = MiuixTheme.colorScheme.onBackground,
    yearContentColor = MiuixTheme.colorScheme.onBackground,
    currentYearContentColor = MiuixTheme.colorScheme.primary,
    selectedYearContentColor = MiuixTheme.colorScheme.onPrimary,
    selectedYearContainerColor = MiuixTheme.colorScheme.primary,
    dayContentColor = MiuixTheme.colorScheme.onBackground,
    selectedDayContentColor = MiuixTheme.colorScheme.onPrimary,
    selectedDayContainerColor = MiuixTheme.colorScheme.primary,
    todayContentColor = MiuixTheme.colorScheme.primary,
    todayDateBorderColor = MiuixTheme.colorScheme.primary,
    dayInSelectionRangeContainerColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.22f),
    dayInSelectionRangeContentColor = MiuixTheme.colorScheme.onBackground,
    dividerColor = MiuixTheme.colorScheme.dividerLine,
)
