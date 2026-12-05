package com.xingheyuzhuan.shiguangschedule.ui.schoolselection.web

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassDialog
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
    var currentEvent by remember { mutableStateOf<WebUiEvent?>(null) }

    LaunchedEffect(uiEvents) {
        uiEvents.collect { event ->
            currentEvent = event
        }
    }

    when (val event = currentEvent) {
        is WebUiEvent.ShowAlert -> {
            AlertHost(event.data, onConfirm = {
                event.callback(true)
                currentEvent = null
            }, onDismiss = {
                event.callback(false)
                currentEvent = null
            })
        }
        is WebUiEvent.ShowPrompt -> {
            PromptHost(
                event.data,
                onRequestValidation = { input ->
                    event.onRequestValidation(input) {
                        currentEvent = null
                    }
                },
                errorFlow = event.errorFeedbackFlow,
                onCancel = {
                    event.onCancel()
                    currentEvent = null
                }
            )
        }
        is WebUiEvent.ShowSingleSelection -> {
            SingleSelectionHost(event.data, onResult = { index ->
                event.callback(index)
                currentEvent = null
            })
        }
        is WebUiEvent.ShowSslWarning -> {
            SslWarningHost(
                data = event.data,
                onProceed = {
                    event.data.onProceed()
                    currentEvent = null
                },
                onCancel = {
                    event.data.onCancel()
                    currentEvent = null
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
        Column(Modifier.verticalScroll(rememberScrollState())) {
            data.items.forEachIndexed { index, item ->
                ListItem(
                    headlineContent = { Text(item) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    leadingContent = {
                        RadioButton(
                            selected = (index == selectedIndex),
                            onClick = null
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedIndex = index }
                )
            }
        }
    }
}