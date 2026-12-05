package com.xingheyuzhuan.shiguangschedule.ui.components

import androidx.compose.runtime.Composable
import com.xingheyuzhuan.shiguangschedule.di.platform.ShareFileSupport
import org.jetbrains.compose.resources.stringResource
import org.koin.mp.KoinPlatform
import shiguangschedule.shared.generated.resources.Res
import shiguangschedule.shared.generated.resources.action_cancel
import shiguangschedule.shared.generated.resources.action_share
import shiguangschedule.shared.generated.resources.dialog_text_file_saved_share_prompt
import shiguangschedule.shared.generated.resources.dialog_title_file_saved

/** 文件保存后的分享确认弹窗 */
@Composable
fun ShareDialog(
    filePath: String,
    onDismiss: () -> Unit
) {
    // 未注册分享能力的平台（如桌面端）不弹窗
    val shareSupport = KoinPlatform.getKoin().getOrNull<ShareFileSupport>() ?: return
    val shareFile = shareSupport.rememberShareAction()

    MiuixGlassDialog(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.dialog_title_file_saved),
        summary = stringResource(Res.string.dialog_text_file_saved_share_prompt),
        confirmText = stringResource(Res.string.action_share),
        onConfirm = {
            shareFile(filePath)
            onDismiss()
        },
        dismissText = stringResource(Res.string.action_cancel),
    )
}
