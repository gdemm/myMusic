package com.github.mytv.music.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import com.github.mytv.music.ui.components.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.github.mytv.music.data.AppUpdater
import kotlinx.coroutines.launch

/**
 * 应用内更新弹窗（fork，查 xibu 镜像）。[autoCheck] 为 true 时启动静默检查一次，
 * 有新版才弹窗，点「稍后」即消失、不常驻打扰；手动检查由关于页触发同一弹窗。
 */
@Composable
fun UpdateDialogHost(autoCheck: Boolean = true) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var release by remember { mutableStateOf<AppUpdater.Release?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }

    if (autoCheck) {
        LaunchedEffect(Unit) {
            val latest = AppUpdater.checkLatest()
            if (latest != null && AppUpdater.isNewer(latest)) release = latest
        }
    }

    val current = release ?: return
    AlertDialog(
        onDismissRequest = { if (!downloading) release = null },
        title = { Text("有新版本 ${current.version}") },
        text = {
            when {
                error != null -> Text(error.orEmpty())
                downloading -> {
                    Text("正在下载… $progress%")
                    LinearProgressIndicator(progress = { progress / 100f })
                }
                else -> Text(current.notes.ifBlank { "更新到 ${current.version}？" })
            }
        },
        confirmButton = {
            TextButton(
                enabled = !downloading,
                onClick = {
                    if (!AppUpdater.canInstall(context)) {
                        AppUpdater.requestInstallPermission(context)
                        error = "请先允许「安装未知应用」，回来再点下载安装"
                        return@TextButton
                    }
                    downloading = true
                    error = null
                    scope.launch {
                        runCatching {
                            val file = AppUpdater.download(context, current) { progress = it }
                            AppUpdater.install(context, file)
                        }.onFailure { error = "下载失败：${it.message ?: it.javaClass.simpleName}" }
                        downloading = false
                    }
                },
            ) { Text("下载安装") }
        },
        dismissButton = {
            TextButton(enabled = !downloading, onClick = { release = null }) { Text("稍后") }
        },
    )
}

/** 关于页手动检查：点击后检查一次，无新版/失败用弹窗说明，不常驻。 */
@Composable
fun rememberManualUpdateCheck(): () -> Unit {
    val scope = rememberCoroutineScope()
    var release by remember { mutableStateOf<AppUpdater.Release?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    val current = release
    if (current != null) {
        AlertDialog(
            onDismissRequest = { if (!downloading) release = null },
            title = { Text("有新版本 ${current.version}") },
            text = {
                if (downloading) {
                    Text("正在下载… $progress%")
                    LinearProgressIndicator(progress = { progress / 100f })
                } else {
                    Text(current.notes.ifBlank { "更新到 ${current.version}？" })
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !downloading,
                    onClick = {
                        if (!AppUpdater.canInstall(context)) {
                            AppUpdater.requestInstallPermission(context)
                            message = "请先允许「安装未知应用」，回来再点下载安装"
                            release = null
                            return@TextButton
                        }
                        downloading = true
                        scope.launch {
                            runCatching {
                                val file = AppUpdater.download(context, current) { progress = it }
                                AppUpdater.install(context, file)
                            }.onFailure { message = "下载失败：${it.message ?: it.javaClass.simpleName}" }
                            downloading = false
                        }
                    },
                ) { Text("下载安装") }
            },
            dismissButton = {
                TextButton(enabled = !downloading, onClick = { release = null }) { Text("稍后") }
            },
        )
    }
    message?.let { text ->
        AlertDialog(
            onDismissRequest = { message = null },
            title = { Text("检查更新") },
            text = { Text(text) },
            confirmButton = { TextButton(onClick = { message = null }) { Text("知道了") } },
        )
    }

    return remember {
        {
            scope.launch {
                val latest = AppUpdater.checkLatest()
                when {
                    latest == null -> message = "检查失败，稍后再试"
                    AppUpdater.isNewer(latest) -> release = latest
                    else -> message = "已是最新版本"
                }
            }
        }
    }
}
