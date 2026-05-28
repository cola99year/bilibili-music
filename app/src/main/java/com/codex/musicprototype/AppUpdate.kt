package com.codex.musicprototype

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

internal const val AppUpdateManifestUrl = "http://47.106.34.86/update.json"

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val forceUpdate: Boolean,
    val title: String,
    val message: String
)

data class AppUpdateUiState(
    val isChecking: Boolean = false,
    val isDownloading: Boolean = false,
    val availableUpdate: AppUpdateInfo? = null,
    val dialogVisible: Boolean = false,
    val downloadedApkPath: String? = null
)

internal suspend fun fetchRemoteAppUpdate(
    manifestUrl: String = AppUpdateManifestUrl
): AppUpdateInfo = withContext(Dispatchers.IO) {
    val connection = (URL(manifestUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 8_000
        readTimeout = 8_000
        instanceFollowRedirects = true
        setRequestProperty("Accept", "application/json")
    }
    try {
        val responseCode = connection.responseCode
        if (responseCode !in 200..299) {
            error("更新服务器返回异常：$responseCode")
        }
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        parseRemoteAppUpdate(body = body, manifestUrl = manifestUrl)
    } finally {
        connection.disconnect()
    }
}

private fun parseRemoteAppUpdate(
    body: String,
    manifestUrl: String
): AppUpdateInfo {
    val json = JSONObject(body)
    val versionCode = json.optInt("versionCode", 0)
    val versionName = json.optString("versionName").trim()
    val rawApkUrl = json.optString("apkUrl")
        .ifBlank { json.optString("apkPath") }
        .trim()
    if (versionCode <= 0) error("更新配置缺少有效的 versionCode")
    if (versionName.isBlank()) error("更新配置缺少有效的 versionName")
    if (rawApkUrl.isBlank()) error("更新配置缺少有效的 apkUrl")
    val resolvedApkUrl = URL(URL(manifestUrl), rawApkUrl).toString()
    return AppUpdateInfo(
        versionCode = versionCode,
        versionName = versionName,
        apkUrl = resolvedApkUrl,
        forceUpdate = json.optBoolean("forceUpdate", false),
        title = json.optString("title").takeIf { it.isNotBlank() } ?: "发现新版本",
        message = json.optString("message").takeIf { it.isNotBlank() }
            ?: "检测到新版本，建议立即更新。"
    )
}

internal suspend fun downloadAppUpdateApk(
    context: Context,
    updateInfo: AppUpdateInfo
): File = withContext(Dispatchers.IO) {
    val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
    val outputFile = File(updatesDir, "musicprototype-${updateInfo.versionCode}.apk")
    if (outputFile.exists()) {
        outputFile.delete()
    }
    val connection = (URL(updateInfo.apkUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 12_000
        readTimeout = 60_000
        instanceFollowRedirects = true
    }
    try {
        val responseCode = connection.responseCode
        if (responseCode !in 200..299) {
            error("下载更新包失败：$responseCode")
        }
        connection.inputStream.use { input ->
            FileOutputStream(outputFile).use { output ->
                input.copyTo(output)
                output.flush()
            }
        }
        outputFile
    } catch (error: Throwable) {
        outputFile.delete()
        throw error
    } finally {
        connection.disconnect()
    }
}

internal fun openUnknownAppSourcesSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    context.startActivity(
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

internal fun canInstallUnknownApps(context: Context): Boolean {
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
        context.packageManager.canRequestPackageInstalls()
}

internal fun installDownloadedApk(
    context: Context,
    apkFile: File
) {
    val apkUri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        apkFile
    )
    context.startActivity(
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    )
}
