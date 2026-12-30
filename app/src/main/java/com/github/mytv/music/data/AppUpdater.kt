package com.github.mytv.music.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.github.mytv.music.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * fork 应用内更新（bf 2026-12-28 追加，照 TiebaLite 做法）：只查自己的 xibu 镜像，
 * 不连上游服务器、不做上游更新检查。bf 手机到 GitHub 不通，下载也走镜像。
 * latest.json 形如 {"version":"1.2.15","versionCode":15,"url":"...apk","notes":"..."}，
 * 版本比较用 versionCode（构建号），与 versionName 固定 1.2 的发布方式对应。
 */
object AppUpdater {
    data class Release(
        val version: String,
        val versionCode: Int,
        val notes: String,
        val apkUrl: String,
    )

    private const val LATEST_URL = "https://xibu.mokaa.ccwu.cc/mymusic/latest.json"
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    fun isNewer(release: Release, currentCode: Int = BuildConfig.VERSION_CODE): Boolean =
        release.versionCode > currentCode

    suspend fun checkLatest(): Release? = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(LATEST_URL)
                .header("User-Agent", "myMusic/${BuildConfig.VERSION_NAME}.${BuildConfig.VERSION_CODE}")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                response.body?.string()?.takeIf { it.isNotBlank() }?.let { parseLatest(it) }
            }
        }.getOrNull()
    }

    internal fun parseLatest(json: String): Release? {
        val version = Regex(""""version"\s*:\s*"([^"]+)"""")
            .find(json)?.groupValues?.get(1) ?: return null
        val code = Regex(""""versionCode"\s*:\s*(\d+)""")
            .find(json)?.groupValues?.get(1)?.toIntOrNull() ?: return null
        val url = Regex(""""url"\s*:\s*"([^"]+)"""")
            .find(json)?.groupValues?.get(1) ?: return null
        val notes = Regex(""""notes"\s*:\s*"([^"]*)"""")
            .find(json)?.groupValues?.get(1).orEmpty()
        return Release(version = version, versionCode = code, notes = notes, apkUrl = url)
    }

    suspend fun download(
        context: Context,
        release: Release,
        onProgress: (Int) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val file = File(dir, "myMusic-${release.version}-arm64-v8a.apk")
        val request = Request.Builder()
            .url(release.apkUrl)
            .header("User-Agent", "myMusic/${BuildConfig.VERSION_NAME}.${BuildConfig.VERSION_CODE}")
            .build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "下载失败 HTTP ${response.code}" }
            val body = checkNotNull(response.body) { "下载失败：空响应" }
            val total = body.contentLength()
            body.byteStream().use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var downloaded = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0) onProgress((downloaded * 100 / total).toInt())
                    }
                }
            }
        }
        check(file.length() > 0) { "下载失败：文件为空" }
        file
    }

    fun canInstall(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            runCatching { context.packageManager.canRequestPackageInstalls() }
                .getOrDefault(false)

    /** 未授权「安装未知应用」时跳系统设置页授权，回来再点一次即可安装。 */
    fun requestInstallPermission(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            // 个别 ROM 没有这个设置页，退到应用详情页让用户手动找权限
            runCatching { context.startActivity(intent) }.onFailure {
                runCatching {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${context.packageName}"),
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            }
        }
    }

    fun install(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        // 安装器拉不起来时退到浏览器打开镜像链接，绝不让更新流程崩掉 App
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(LATEST_URL.removeSuffix("latest.json")))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }
}
