package com.dschat.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dschat.app.ui.theme.LocalDsColors
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 手动“检查更新”的模态状态：检查中 / 已是最新版本 / 检查失败。 */
sealed interface UpdateCheckNotice {
    data class Checking(val version: String) : UpdateCheckNotice
    data class UpToDate(val version: String) : UpdateCheckNotice
    data class Failed(val message: String) : UpdateCheckNotice
}

/** 发现新版本或手动检查更新的结果：说明 + 下载进度 + 安装，全部走 GlassDialog。 */
@Composable
fun UpdateDialog(vm: ChatViewModel) {
    val info by vm.updateInfo.collectAsState()
    val progress by vm.updateProgress.collectAsState()
    val downloaded by vm.downloadedApk.collectAsState()
    val error by vm.updateError.collectAsState()
    val notice by vm.updateCheckNotice.collectAsState()
    val ds = LocalDsColors.current
    val context = LocalContext.current
    val update = info
    if (update == null && notice == null) return

    val title = when {
        update != null -> "发现新版本 ${update.tag}"
        notice is UpdateCheckNotice.Checking -> "检查更新"
        notice is UpdateCheckNotice.UpToDate -> "已是最新版本"
        else -> "检查更新失败"
    }

    GlassDialog(
        show = true,
        title = title,
        onDismissRequest = { if (progress == null) vm.dismissUpdate() },
        backdrop = LocalAppBackdrop.current,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (update != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        update.notes.ifBlank { "包含问题修复与体验改进。" },
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = ds.labelSecondary,
                    )
                }
                if (progress != null) {
                    Spacer(Modifier.height(14.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        progress = progress ?: 0f,
                        colors = ProgressIndicatorDefaults.progressIndicatorColors(
                            foregroundColor = ds.brand,
                            backgroundColor = ds.tag,
                        ),
                        height = 4.dp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "正在下载 ${((progress ?: 0f) * 100).toInt()}%",
                        fontSize = 12.sp,
                        color = ds.labelTertiary,
                    )
                }
                if (error != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(error!!, fontSize = 12.sp, lineHeight = 17.sp, color = ds.error)
                }
                Spacer(Modifier.height(8.dp))
                // 官网下载：默认浏览器跳转 ds.imikufans.com（绑定 CF Worker）
                GlassDialogButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://ds.imikufans.com"))
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }
                    },
                ) { Text("官网下载", style = MiuixTheme.textStyles.button) }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (progress == null) {
                        GlassDialogButton(
                            onClick = vm::dismissUpdate,
                        ) { Text("取消", style = MiuixTheme.textStyles.button) }
                    }
                    when {
                        progress != null -> GlassDialogButton(
                            onClick = vm::cancelDownload,
                        ) { Text("取消下载", style = MiuixTheme.textStyles.button) }
                        downloaded != null -> GlassDialogButton(
                            onClick = { vm.installUpdate(context) },
                            role = GlassDialogButtonRole.Primary,
                        ) { Text("安装", style = MiuixTheme.textStyles.button) }
                        else -> GlassDialogButton(
                            onClick = { vm.downloadUpdate(context) },
                            role = GlassDialogButtonRole.Primary,
                        ) { Text("下载并安装", style = MiuixTheme.textStyles.button) }
                    }
                }
            } else {
                when (val n = notice) {
                    is UpdateCheckNotice.Checking -> Text(
                        "正在检查更新，请稍候…",
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = ds.labelSecondary,
                    )
                    is UpdateCheckNotice.UpToDate -> Text(
                        "当前已是最新版本 v${n.version}，暂无可用更新。",
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = ds.labelSecondary,
                    )
                    is UpdateCheckNotice.Failed -> Text(
                        "检查更新失败：${n.message}",
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = ds.error,
                    )
                    null -> Unit
                }
                Spacer(Modifier.height(16.dp))
                if (notice is UpdateCheckNotice.Checking) {
                    GlassDialogButton(
                        onClick = vm::dismissUpdate,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("取消", style = MiuixTheme.textStyles.button) }
                } else {
                    GlassDialogButton(
                        onClick = vm::dismissUpdate,
                        modifier = Modifier.fillMaxWidth(),
                        role = GlassDialogButtonRole.Primary,
                    ) { Text("知道了", style = MiuixTheme.textStyles.button) }
                }
            }
        }
    }
}
