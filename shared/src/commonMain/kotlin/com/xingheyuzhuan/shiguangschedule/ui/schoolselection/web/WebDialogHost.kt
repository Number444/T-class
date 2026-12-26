package com.xingheyuzhuan.shiguangschedule.ui.schoolselection.web

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassDialog
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.*

/**
 * 宿主：监听 Bridge / 原生 WebView 事件，负责显示 JS 触发及平台抛出的 Compose 弹窗。
 */
@Composable
fun WebDialogHost(
    uiEvents: Flow<WebUiEvent>
) {
    val eventQueue = remember { mutableStateListOf<WebUiEvent>() }

    LaunchedEffect(uiEvents) {
        uiEvents.collect { event ->
            eventQueue.add(event)
        }
    }

    val popHead = {
        if (eventQueue.isNotEmpty()) {
            eventQueue.removeAt(0)
        }
    }

    when (val event = eventQueue.firstOrNull()) {
        is WebUiEvent.ShowAlert -> key(event) {
            AlertHost(event.data, onConfirm = {
                event.callback(true)
                popHead()
            }, onDismiss = {
                event.callback(false)
                popHead()
            })
        }
        is WebUiEvent.ShowPrompt -> key(event) {
            PromptHost(
                event.data,
                onRequestValidation = { input ->
                    event.onRequestValidation(input) {
                        popHead()
                    }
                },
                errorFlow = event.errorFeedbackFlow,
                onCancel = {
                    event.onCancel()
                    popHead()
                }
            )
        }
        is WebUiEvent.ShowSingleSelection -> key(event) {
            SingleSelectionHost(event.data, onResult = { index ->
                event.callback(index)
                popHead()
            })
        }
        is WebUiEvent.ShowSslWarning -> key(event) {
            SslWarningHost(
                data = event.data,
                onProceed = {
                    event.data.onProceed()
                    popHead()
                },
                onCancel = {
                    event.data.onCancel()
                    popHead()
                }
            )
        }
        null -> Unit
    }
}

/** 显示 SSL 证书错误警告弹窗。 */
@Composable
private fun SslWarningHost(
    data: SslErrorData,
    onProceed: () -> Unit,
    onCancel: () -> Unit
) {
    MiuixGlassDialog(
        onDismissRequest = onCancel,
        title = stringResource(Res.string.dialog_ssl_warning_title),
        summary = stringResource(Res.string.dialog_ssl_warning_message, data.primaryErrorUrl),
        confirmText = stringResource(Res.string.action_continue_visit),
        confirmDestructive = true,
        onConfirm = onProceed,
        dismissText = stringResource(Res.string.action_cancel),
    )
}

/** 显示 Alert/Confirm 弹窗。 */
@Composable
private fun AlertHost(data: AlertDialogData, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    MiuixGlassDialog(
        onDismissRequest = onDismiss,
        title = data.title,
        summary = data.content,
        confirmText = data.confirmText,
        onConfirm = onConfirm,
        dismissText = stringResource(Res.string.action_cancel),
    )
}

/** 显示 Prompt 弹窗。 */
@Composable
private fun PromptHost(
    data: PromptDialogData,
    onRequestValidation: (String) -> Unit,
    errorFlow: Flow<String?>,
    onCancel: () -> Unit
) {
    var inputText by rememberSaveable { mutableStateOf(data.defaultText) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(errorFlow) {
        errorFlow.collect { message ->
            errorText = message
        }
    }

    MiuixGlassDialog(
        onDismissRequest = onCancel,
        title = data.title,
        confirmText = stringResource(Res.string.action_confirm),
        onConfirm = { onRequestValidation(inputText) },
        dismissText = stringResource(Res.string.action_cancel),
    ) {
        MiuixTextField(
            value = inputText,
            onValueChange = {
                inputText = it
                errorText = null
            },
            label = data.tip,
            isError = errorText != null,
            supportingText = errorText,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** 显示单选列表弹窗。 */
@Composable
private fun SingleSelectionHost(data: SingleSelectionDialogData, onResult: (Int?) -> Unit) {
    var selectedIndex by rememberSaveable { mutableIntStateOf(data.defaultSelectedIndex) }

    MiuixGlassDialog(
        onDismissRequest = { onResult(null) },
        title = data.title,
        confirmText = stringResource(Res.string.action_confirm),
        confirmEnabled = selectedIndex != -1,
        onConfirm = { onResult(selectedIndex) },
        dismissText = stringResource(Res.string.action_cancel),
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            data.items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)
                            else Color.Transparent
                        )
                        .clickable { selectedIndex = index }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .border(
                                width = if (selected) 6.dp else 1.5.dp,
                                color = if (selected) MiuixTheme.colorScheme.primary
                                else MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.5f),
                                shape = CircleShape,
                            )
                    )
                    Text(
                        text = item,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}