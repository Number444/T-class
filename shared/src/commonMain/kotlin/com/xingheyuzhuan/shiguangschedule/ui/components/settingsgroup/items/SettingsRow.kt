@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.xingheyuzhuan.shiguangschedule.ui.components.settingsgroup.items

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.xingheyuzhuan.shiguangschedule.ui.components.settingsgroup.LocalInMiuixSettingsCard
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Miuix 标准设置行（自动感知是否位于 SettingsGroupCard 内，独立使用时自动包 Miuix Card）。
 *
 * @param shapes 保留参数兼容旧调用方
 */
@Composable
fun SettingsRow(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    @Suppress("UNUSED_PARAMETER") shapes: ListItemShapes? = null,
) {
    val inSettingsCard = LocalInMiuixSettingsCard.current
    val normalizedSummary = subtitle?.takeIf { it.isNotEmpty() }
    val endActions: (@Composable RowScope.() -> Unit)? = remember(trailing) {
        trailing?.let { t ->
            {
                Spacer(modifier = Modifier.width(12.dp))
                t()
            }
        }
    }
    val rowContent: @Composable () -> Unit = {
        BasicComponent(
            modifier = if (inSettingsCard) modifier else Modifier.fillMaxWidth(),
            title = title,
            summary = normalizedSummary,
            startAction = leading,
            endActions = endActions,
            onClick = onClick,
            enabled = enabled,
        )
    }

    if (inSettingsCard) {
        rowContent()
    } else {
        Card(modifier = modifier.fillMaxWidth()) {
            rowContent()
        }
    }
}

/** 设置行专用标准图标（24dp，适配 Miuix 配色）。 */
@Composable
fun SettingsIcon(
    modifier: Modifier = Modifier,
    imageVector: ImageVector,
    contentDescription: String? = null,
) {
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        modifier = modifier.size(24.dp),
        tint = MiuixTheme.colorScheme.onSurfaceVariantActions
    )
}
