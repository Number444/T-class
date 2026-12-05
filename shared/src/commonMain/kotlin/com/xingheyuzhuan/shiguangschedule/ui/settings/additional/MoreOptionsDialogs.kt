package com.xingheyuzhuan.shiguangschedule.ui.settings.additional

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import com.xingheyuzhuan.shiguangschedule.ui.components.MiuixGlassDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.xingheyuzhuan.shiguangschedule.data.model.StartScreen
import com.xingheyuzhuan.shiguangschedule.tool.UpdatePlatform
import com.xingheyuzhuan.shiguangschedule.tool.UpdateStatus
import org.jetbrains.compose.resources.stringResource
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.action_cancel
import shiguangschedule.shared.generated.resources.action_confirm
import shiguangschedule.shared.generated.resources.btn_download_update
import shiguangschedule.shared.generated.resources.dialog_checking_update
import shiguangschedule.shared.generated.resources.dialog_current_version_latest
import shiguangschedule.shared.generated.resources.dialog_new_version_found
import shiguangschedule.shared.generated.resources.dialog_select_start_screen
import shiguangschedule.shared.generated.resources.dialog_select_update_channel
import shiguangschedule.shared.generated.resources.dialog_update_check_failed
import shiguangschedule.shared.generated.resources.label_error_message
import shiguangschedule.shared.generated.resources.label_version_prefix
import shiguangschedule.shared.generated.resources.tip_please_wait

/**
 * 启动页面选择弹窗
 */
@Composable
fun StartScreenSelectionDialog(
    showDialog: Boolean,
    currentSelected: StartScreen,
    onDismiss: () -> Unit,
    onConfirm: (StartScreen) -> Unit
) {
    if (!showDialog) return

    MiuixGlassDialog(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.dialog_select_start_screen),
        dismissText = stringResource(Res.string.action_cancel),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            StartScreen.entries.forEach { screen ->
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onConfirm(screen) },
                    headlineContent = { Text(stringResource(screen.labelRes)) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    leadingContent = {
                        RadioButton(
                            selected = screen == currentSelected,
                            onClick = { onConfirm(screen) }
                        )
                    }
                )
            }
        }
    }
}

/**
 * 更新渠道选择弹窗
 */
@Composable
fun ChannelSelectionDialog(
    showDialog: Boolean,
    currentSelected: UpdatePlatform,
    onDismiss: () -> Unit,
    onConfirm: (UpdatePlatform) -> Unit
) {
    if (!showDialog) return

    var selectedPlatform by remember(currentSelected) { mutableStateOf(currentSelected) }

    MiuixGlassDialog(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.dialog_select_update_channel),
        confirmText = stringResource(Res.string.action_confirm),
        onConfirm = { onConfirm(selectedPlatform) },
        dismissText = stringResource(Res.string.action_cancel),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            UpdatePlatform.entries.forEach { platform ->
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedPlatform = platform },
                    headlineContent = { Text(text = platform.title) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    leadingContent = {
                        RadioButton(
                            selected = platform == selectedPlatform,
                            onClick = { selectedPlatform = platform }
                        )
                    }
                )
            }
        }
    }
}

/**
 * 更新检查结果弹窗
 */
@Composable
fun UpdateResultDialog(
    showDialog: Boolean,
    updateStatus: UpdateStatus,
    onDismiss: () -> Unit,
    onDownloadClick: (String) -> Unit
) {
    if (!showDialog || updateStatus is UpdateStatus.Idle || updateStatus is UpdateStatus.NotSupported) return

    if (updateStatus is UpdateStatus.Checking) {
        MiuixGlassDialog(
            onDismissRequest = {},
            title = stringResource(Res.string.dialog_checking_update),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(16.dp))
                Text(stringResource(Res.string.tip_please_wait))
            }
        }
        return
    }

    val (title, text) = when (updateStatus) {
        is UpdateStatus.Found -> Pair(
            stringResource(Res.string.dialog_new_version_found, updateStatus.versionName),
            updateStatus.changelog,
        )
        is UpdateStatus.Latest -> Pair(
            stringResource(Res.string.dialog_current_version_latest),
            stringResource(Res.string.label_version_prefix, updateStatus.currentVersion),
        )
        is UpdateStatus.Error -> Pair(
            stringResource(Res.string.dialog_update_check_failed),
            stringResource(Res.string.label_error_message, updateStatus.message),
        )
    }

    MiuixGlassDialog(
        onDismissRequest = onDismiss,
        title = title,
        confirmText = if (updateStatus is UpdateStatus.Found) stringResource(Res.string.btn_download_update) else null,
        onConfirm = if (updateStatus is UpdateStatus.Found) {
            { onDownloadClick(updateStatus.targetUrl) }
        } else null,
        dismissText = stringResource(if (updateStatus is UpdateStatus.Found) Res.string.action_cancel else Res.string.action_confirm),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 350.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}