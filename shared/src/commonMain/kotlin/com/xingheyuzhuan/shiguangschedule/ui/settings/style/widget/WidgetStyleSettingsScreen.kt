package com.xingheyuzhuan.shiguangschedule.ui.settings.style.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassBottomSheet
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassDialog
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixSegmentedTabs
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.xingheyuzhuan.shiguangschedule.data.model.schedule_style.WidgetThemeModeProto
import com.xingheyuzhuan.shiguangschedule.ui.components.AdvancedColorPicker
import com.xingheyuzhuan.shiguangschedule.ui.components.ColorPickerConfig
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixSubPageScaffold
import com.xingheyuzhuan.shiguangschedule.ui.components.SliderWithInputField
import com.xingheyuzhuan.shiguangschedule.ui.settings.style.StyleSwitchItem
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.action_cancel
import shiguangschedule.shared.generated.resources.action_confirm
import shiguangschedule.shared.generated.resources.action_reset
import shiguangschedule.shared.generated.resources.action_reset_style
import shiguangschedule.shared.generated.resources.dialog_reset_message
import shiguangschedule.shared.generated.resources.dialog_reset_title
import shiguangschedule.shared.generated.resources.label_font_scale
import shiguangschedule.shared.generated.resources.label_hide_date
import shiguangschedule.shared.generated.resources.label_hide_location
import shiguangschedule.shared.generated.resources.label_hide_teacher
import shiguangschedule.shared.generated.resources.label_opacity
import shiguangschedule.shared.generated.resources.refresh_24px
import shiguangschedule.shared.generated.resources.status_not_set
import shiguangschedule.shared.generated.resources.style_category_course_block
import shiguangschedule.shared.generated.resources.style_category_grid_size
import shiguangschedule.shared.generated.resources.theme_dark
import shiguangschedule.shared.generated.resources.theme_follow_system
import shiguangschedule.shared.generated.resources.theme_light
import shiguangschedule.shared.generated.resources.theme_settings_title
import shiguangschedule.shared.generated.resources.title_theme_seed_color
import shiguangschedule.shared.generated.resources.title_widget_style

@Composable
fun WidgetStyleSettingsScreen(
    onBack: () -> Unit = {},
    viewModel: WidgetStyleViewModel = koinViewModel()
) {
    val widgetStyle by viewModel.widgetStyle.collectAsState()
    var showResetDialog by remember { mutableStateOf(false) }

    if (showResetDialog) {
        MiuixGlassDialog(
            onDismissRequest = { showResetDialog = false },
            title = stringResource(Res.string.dialog_reset_title),
            summary = stringResource(Res.string.dialog_reset_message),
            confirmText = stringResource(Res.string.action_confirm),
            confirmDestructive = true,
            onConfirm = {
                viewModel.resetWidgetStyle()
                showResetDialog = false
            },
            dismissText = stringResource(Res.string.action_cancel),
        )
    }

    MiuixSubPageScaffold(
        title = stringResource(Res.string.title_widget_style),
        onBack = onBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. 主题与外观分类
            Os4WidgetSection(title = stringResource(Res.string.theme_settings_title)) {
                WidgetThemeModeSelector(
                    currentMode = widgetStyle.themeMode,
                    onModeChange = { viewModel.updateThemeMode(it) }
                )
                Spacer(modifier = Modifier.height(6.dp))
                WidgetSeedColorPickerItem(
                    label = stringResource(Res.string.title_theme_seed_color),
                    currentColor = widgetStyle.seedColor?.let { Color(it) },
                    onColorChanged = { viewModel.updateSeedColor(it) },
                    onReset = { viewModel.updateSeedColor(null) }
                )
            }

            // 2. 尺寸与排版分类
            Os4WidgetSection(title = stringResource(Res.string.style_category_grid_size)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SliderWithInputField(
                        label = stringResource(Res.string.label_font_scale),
                        value = widgetStyle.fontScale,
                        range = 0.5f..2.0f,
                        stepValue = 0.1f,
                        onValueChange = { viewModel.updateFontScale(it) }
                    )

                    SliderWithInputField(
                        label = stringResource(Res.string.label_opacity),
                        value = widgetStyle.backgroundAlpha,
                        range = 0.0f..1.0f,
                        stepValue = 0.05f,
                        onValueChange = { viewModel.updateBackgroundAlpha(it) }
                    )
                }
            }

            // 3. 显示控制分类
            Os4WidgetSection(title = stringResource(Res.string.style_category_course_block)) {
                StyleSwitchItem(
                    label = stringResource(Res.string.label_hide_teacher),
                    checked = widgetStyle.hideTeacher,
                    onCheckedChange = { viewModel.updateHideTeacher(it) }
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.45f))
                )
                StyleSwitchItem(
                    label = stringResource(Res.string.label_hide_location),
                    checked = widgetStyle.hideLocation,
                    onCheckedChange = { viewModel.updateHideLocation(it) }
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.45f))
                )
                StyleSwitchItem(
                    label = stringResource(Res.string.label_hide_date),
                    checked = widgetStyle.hideDate,
                    onCheckedChange = { viewModel.updateHideDate(it) }
                )
            }

            // 4. OS4 红字白底重置卡
            MiuixCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { showResetDialog = true },
                cornerRadius = 18.dp,
                colors = MiuixCardDefaults.defaultColors(
                    color = MiuixTheme.colorScheme.surfaceContainer,
                ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 15.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(Res.string.action_reset_style),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFE53935),
                    )
                }
            }

            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}

@Composable
private fun Os4WidgetSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.padding(start = 12.dp, bottom = 6.dp),
        )
        MiuixCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            colors = MiuixCardDefaults.defaultColors(
                color = MiuixTheme.colorScheme.surfaceContainer,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun WidgetThemeModeSelector(
    currentMode: WidgetThemeModeProto,
    onModeChange: (WidgetThemeModeProto) -> Unit
) {
    val modes = listOf(
        WidgetThemeModeProto.WIDGET_THEME_FOLLOW_SYSTEM to stringResource(Res.string.theme_follow_system),
        WidgetThemeModeProto.WIDGET_THEME_LIGHT to stringResource(Res.string.theme_light),
        WidgetThemeModeProto.WIDGET_THEME_DARK to stringResource(Res.string.theme_dark)
    )

    val tabs = modes.map { it.second }
    val selectedIndex = modes.indexOfFirst { it.first == currentMode }.coerceAtLeast(0)

    MiuixSegmentedTabs(
        tabs = tabs,
        selectedTabIndex = selectedIndex,
        onTabSelected = { index -> modes.getOrNull(index)?.first?.let(onModeChange) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    )
}

@Composable
private fun WidgetSeedColorPickerItem(
    label: String,
    currentColor: Color?,
    onColorChanged: (Color) -> Unit,
    onReset: () -> Unit
) {
    var showSheet by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { showSheet = true }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MiuixTheme.colorScheme.onSurface,
        )

        if (currentColor != null) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(currentColor)
                    .border(1.dp, MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.6f), CircleShape)
            )
        } else {
            Text(
                text = stringResource(Res.string.status_not_set),
                style = MaterialTheme.typography.labelMedium,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }
    }

    if (showSheet) {
        MiuixGlassBottomSheet(
            onDismissRequest = { showSheet = false },
            title = label,
            endAction = {
                TextButton(onClick = {
                    onReset()
                    showSheet = false
                }) {
                    Icon(
                        vectorResource(Res.drawable.refresh_24px),
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(Res.string.action_reset),
                        color = MiuixTheme.colorScheme.primary,
                    )
                }
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 12.dp, end = 12.dp, bottom = 16.dp, top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val pickerInitialColor = currentColor ?: MiuixTheme.colorScheme.primary

                AdvancedColorPicker(
                    initialColor = pickerInitialColor,
                    onColorChanged = onColorChanged,
                    config = ColorPickerConfig(
                        showAlpha = false,
                        showInputMode = true
                    )
                )
            }
        }
    }
}