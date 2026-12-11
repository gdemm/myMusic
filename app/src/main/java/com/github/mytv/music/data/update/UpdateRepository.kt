package com.github.mytv.music.data.update

import android.content.Context
import android.os.Build
import com.github.mytv.music.data.SettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// fork 版已去除软件内更新：不联网检查、不下载、不安装。保留类型与接口供 UI 编译，状态恒为 Idle。

data class UpdateInfo(
    val versionCode: Long,
    val versionName: String,
    val tag: String,
    val publishedAt: String,
    val size: Long,
    val url: String,
    val sha256: String,
    val notes: List<String>,
)

enum class UpdatePhase { Idle, Checking, Available, Downloading, Verifying, Ready, Error }

data class UpdateUiState(
    val currentVersionName: String = "",
    val currentVersionCode: Long = 0,
    val phase: UpdatePhase = UpdatePhase.Idle,
    val info: UpdateInfo? = null,
    val progress: Float = 0f,
    val phaseLabel: String = "",
    val message: String = "",
    val error: String = "",
    val file: File? = null,
    val permissionRequired: Boolean = false,
    val silentInstallExpected: Boolean = false,
)

enum class InstallResult { Launched, NeedsPermission, Failed }

class UpdateRepository(
    private val context: Context,
    @Suppress("unused") private val settings: SettingsStore,
) {
    private val _state = MutableStateFlow(
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val code = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
            UpdateUiState(currentVersionName = info.versionName.orEmpty(), currentVersionCode = code)
        }.getOrDefault(UpdateUiState()),
    )
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    suspend fun check(manual: Boolean): Boolean = false
    suspend fun download(): Boolean = false
    fun cancelDownload() {}
    fun canInstallPackages(): Boolean = false
    suspend fun install(file: File): InstallResult = InstallResult.Failed
    fun onInstallStatus(status: Int, message: String) {}
    suspend fun openInstallPermissionSettings(): Boolean = false
    suspend fun exportForManualInstall() {}
    fun openReleasePage() {}
    fun clearError() {}
    fun dismissUpdate() {}
}

fun formatSize(bytes: Long): String = when {
    bytes >= 1024L * 1024 * 1024 -> String.format(java.util.Locale.ROOT, "%.1f GB", bytes / 1024.0 / 1024 / 1024)
    bytes >= 1024L * 1024 -> String.format(java.util.Locale.ROOT, "%.1f MB", bytes / 1024.0 / 1024)
    bytes >= 1024L -> String.format(java.util.Locale.ROOT, "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}

fun formatReleaseDate(value: String, zone: ZoneId): String = runCatching {
    DateTimeFormatter.ISO_LOCAL_DATE.withZone(zone).format(Instant.parse(value))
}.getOrDefault(value)
