@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.xingheyuzhuan.shiguangschedule.ui.components.settingsgroup

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle

internal val LocalInMiuixSettingsCard = compositionLocalOf { false }

class SettingsGroupScope {
    internal val items = mutableListOf<@Composable () -> Unit>()

    /** 在分组中添加一个条目。 */
    fun item(content: @Composable () -> Unit) {
        items.add(content)
    }
}

/**
 * Miuix 风格设置分组卡片（超椭圆大圆角单卡片分组 + HyperOS 小标题）。
 *
 * @param title 分组标题，为空时不显示
 */
@Composable
fun SettingsGroupCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: SettingsGroupScope.() -> Unit
) {
    val scope = remember(content) {
        SettingsGroupScope().apply(content)
    }
    val itemCount = scope.items.size

    Column(modifier = modifier.fillMaxWidth()) {
        if (!title.isNullOrBlank()) {
            SmallTitle(
                text = title,
                insideMargin = PaddingValues(start = 12.dp, top = 4.dp, bottom = 8.dp)
            )
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            CompositionLocalProvider(LocalInMiuixSettingsCard provides true) {
                scope.items.forEachIndexed { index, itemComposable ->
                    val shapes = ListItemDefaults.segmentedShapes(index = index, count = itemCount)
                    CompositionLocalProvider(LocalItemShapes provides shapes) {
                        itemComposable()
                    }
                }
            }
        }
    }
}
