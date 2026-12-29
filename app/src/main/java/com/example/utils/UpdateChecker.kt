package com.example.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.BuildConfig
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val versionTag: String,
    val releaseUrl: String,
    val apkDownloadUrl: String?,
    val notes: String,
) {
    val openUrl: String get() = apkDownloadUrl ?: releaseUrl
}

sealed interface UpdateCheckResult {
    data object Idle : UpdateCheckResult
    data object Checking : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class UpdateAvailable(val release: ReleaseInfo, val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

/**
 * Checks GitHub Releases for newer versions of Bolo! using standard JDK HTTP
 * APIs (no extra libraries). Posts a notification if a newer release exists.
 */
object UpdateChecker {
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/Code-Beaker/bolo-app/releases/latest"
    private const val CHANNEL_ID = "bolo_updates_channel"
    private const val NOTIFICATION_ID = 4202
    private const val TIMEOUT_MS = 10_000

    suspend fun checkForUpdates(
        context: Context,
        currentVersion: String = BuildConfig.VERSION_NAME,
        notifyIfAvailable: Boolean = true,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Bolo-Android/$currentVersion")
            }
            val code = conn.responseCode
            try {
                if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                    return@withContext UpdateCheckResult.UpToDate(currentVersion)
                }
                if (code != HttpURLConnection.HTTP_OK) {
                    return@withContext UpdateCheckResult.Error("GitHub returned HTTP $code.")
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tag = json.optString("tag_name", "").trim()
                val name = json.optString("name", "").trim()
                val resolvedVersion = resolveVersionLabel(tag, name)
                val htmlUrl = json.optString("html_url", "").trim()
                val notes = json.optString("body", "").trim()
                if (resolvedVersion.isEmpty() || htmlUrl.isEmpty()) {
                    return@withContext UpdateCheckResult.UpToDate(currentVersion)
                }

                var apkUrl: String? = null
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url", "").takeIf { it.isNotBlank() }
                            break
                        }
                    }
                }

                val release = ReleaseInfo(
                    versionTag = resolvedVersion,
                    releaseUrl = htmlUrl,
                    apkDownloadUrl = apkUrl,
                    notes = notes,
                )
                if (isNewerVersion(resolvedVersion, currentVersion)) {
                    if (notifyIfAvailable) {
                        showUpdateNotification(context, release)
                    }
                    UpdateCheckResult.UpdateAvailable(release, currentVersion)
                } else {
                    UpdateCheckResult.UpToDate(currentVersion)
                }
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Could not check for updates.")
        }
    }

    internal fun resolveVersionLabel(tagName: String, releaseName: String): String {
        return when {
            parseVersionParts(tagName).isNotEmpty() -> tagName.trim()
            parseVersionParts(releaseName).isNotEmpty() -> releaseName.trim()
            else -> tagName.trim().ifEmpty { releaseName.trim() }
        }
    }

    internal fun isNewerVersion(latestTag: String, currentVersion: String): Boolean {
        val latestParts = parseVersionParts(latestTag)
        val currentParts = parseVersionParts(currentVersion)
        if (latestParts.isEmpty() || currentParts.isEmpty()) return false
        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        if (cleaned.isEmpty()) return emptyList()
        return cleaned.split(".").mapNotNull { it.toIntOrNull() }
    }

    private fun showUpdateNotification(context: Context, release: ReleaseInfo) {
        if (!PermissionHelper.hasNotificationPermission(context)) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "App Updates",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Notifies when a new Bolo! release is available on GitHub."
            }
            nm.createNotificationChannel(channel)
        }

        val openIntent = Intent(Intent.ACTION_VIEW, Uri.parse(release.openUrl)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val pending = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_bolo)
            .setColor(0xFF1701AE.toInt())
            .setContentTitle("Bolo! ${release.versionTag} is available")
            .setContentText("Tap to download the latest update from GitHub.")
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        nm.notify(NOTIFICATION_ID, notification)
    }

    fun openReleaseInBrowser(context: Context, url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }
    }
}
