@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.xingheyuzhuan.shiguangschedule.ui.components.settingsgroup.items

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.xingheyuzhuan.shiguangschedule.ui.components.settingsgroup.LocalInMiuixSettingsCard
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.preference.SwitchPreference

/** Miuix 风格带开关设置行，点击整行可切换弹性开关。 */
@Composable
fun SettingsSwitchRow(
    modifier: Modifier = Modifier,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    @Suppress("UNUSED_PARAMETER") shapes: ListItemShapes? = null,
) {
    val inSettingsCard = LocalInMiuixSettingsCard.current
    val normalizedSummary = subtitle?.takeIf { it.isNotEmpty() }
    val rowContent: @Composable () -> Unit = {
        SwitchPreference(
            checked = checked,
            onCheckedChange = onCheckedChange,
            title = title,
            summary = normalizedSummary,
            startAction = leading,
            enabled = enabled,
            modifier = if (inSettingsCard) modifier else Modifier.fillMaxWidth(),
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
