package com.github.mytv.music.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.github.mytv.music.BuildConfig
import com.github.mytv.music.R
import com.github.mytv.music.ui.InfoNote
import com.github.mytv.music.ui.rememberManualUpdateCheck
import androidx.compose.material.icons.filled.SystemUpdate
import com.github.mytv.music.ui.components.ListRow
import com.github.mytv.music.ui.components.SegmentedGroup

/** 关于：版本、检查更新（查自己的 xibu 镜像）、隐私说明与开源许可。fork 版不带上游链接。 */
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onLicenses: () -> Unit,
    onPrivacy: () -> Unit,
    embedded: Boolean = false,
) {
    SettingsPage(
        SettingsSection.About,
        embedded,
        onBack,
        subtitle = "版本 ${BuildConfig.VERSION_NAME}（构建 ${BuildConfig.VERSION_CODE}）",
    ) {
        item(key = "head", contentType = "appHeader") { AppHeader() }
        item(key = "rows", contentType = "settingsGroup") {
            val checkUpdate = rememberManualUpdateCheck()
            SegmentedGroup(Modifier.padding(top = 12.dp)) {
                ListRow(
                    title = "检查更新",
                    index = 0,
                    count = 3,
                    onClick = checkUpdate,
                    icon = Icons.Filled.SystemUpdate,
                    summary = "有新版时应用内下载安装",
                )
                ListRow(
                    title = "隐私说明",
                    index = 1,
                    count = 3,
                    onClick = onPrivacy,
                    icon = Icons.Filled.PrivacyTip,
                    summary = "哪些数据留在本机，哪些会离开",
                )
                ListRow(
                    title = "开源许可",
                    index = 2,
                    count = 3,
                    onClick = onLicenses,
                    icon = Icons.Filled.Code,
                    summary = "AGPL-3.0 · music-lib、Folia 模组、Rush、AMLL 与第三方依赖",
                )
            }
        }
        item(key = "note", contentType = "infoNote") {
            Box(Modifier.padding(top = 16.dp)) {
                InfoNote("Cookie、播放记录和下载文件只保存在本机。同步仅使用你选择的 Gist / Gitee 账号或 WebDAV 服务器，写入自建歌单数据；应用没有集中式服务器。")
            }
        }
        item(key = "footer", contentType = "footer") {
            Text(
                "平台层 music-lib / 7cc4467b\n学习项目，请遵守各音乐平台服务条款。",
                Modifier.fillMaxWidth().padding(top = 16.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** 与 res/drawable/ic_launcher_background.xml 相同的渐变（左上到右下）；那份 XML 由品牌仓库生成，改色时两处一起改。 */
private val LauncherIconBackground = Brush.linearGradient(
    listOf(Color(0xFF1E9483), Color(0xFF006B5F), Color(0xFF00524A)),
)

@Composable
private fun AppHeader() {
    Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(LauncherIconBackground),
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(126.dp))
        }
        Text("myMusic", Modifier.padding(top = 10.dp), style = MaterialTheme.typography.headlineSmall)
        Text(
            "版本 ${BuildConfig.VERSION_NAME}（构建 ${BuildConfig.VERSION_CODE}） · AGPL-3.0",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
