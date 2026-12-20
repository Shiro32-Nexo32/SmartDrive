package org.opencarproject.launcher.data.source

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.opencarproject.launcher.core.pure.AppVersion
import java.net.HttpURLConnection
import java.net.URL

/** A published release: its version, signed APK URL, and whether it is a beta pre-release. */
data class AppRelease(
    val version: String,
    val apkUrl: String,
    val isPrerelease: Boolean = false,
)

/**
 * Updates from the project's GitHub releases (stable channel and beta pre-releases).
 * The APK is streamed straight into an install session; Android then asks the user to confirm
 * (and, the first time, to allow this source). Updating in place keeps the app's data.
 */
object UpdateSource {

    private const val LATEST = "https://api.github.com/repos/Shiro32-Nexo32/SmartDrive/releases/latest"
    private const val ALL_RELEASES = "https://api.github.com/repos/Shiro32-Nexo32/SmartDrive/releases?per_page=15"
    const val ACTION_STATUS = "org.opencarproject.launcher.UPDATE_STATUS"

    fun currentVersion(context: Context): String =
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()

    /** True when the installed build is a beta/test pre-release. */
    fun isBetaInstalled(context: Context): Boolean =
        currentVersion(context).contains("beta", ignoreCase = true)

    /** The latest stable release (GitHub excludes pre-releases); null when offline. */
    suspend fun latest(): AppRelease? = withContext(Dispatchers.IO) {
        runCatching {
            val json = JSONObject(open(LATEST).inputStream.bufferedReader().use { it.readText() })
            json.toAppRelease()
        }.getOrNull()
    }

    /** The latest beta pre-release with an APK asset; null if none is published or offline. */
    suspend fun latestBeta(): AppRelease? = withContext(Dispatchers.IO) {
        runCatching {
            val arr = JSONArray(open(ALL_RELEASES).inputStream.bufferedReader().use { it.readText() })
            (0 until arr.length())
                .asSequence()
                .map { arr.getJSONObject(it) }
                .filter { it.optBoolean("prerelease", false) && !it.optBoolean("draft", false) }
                .mapNotNull { it.toAppRelease() }
                .firstOrNull()
        }.getOrNull()
    }

    /** The latest release if it is newer than the installed version. */
    suspend fun available(context: Context): AppRelease? =
        latest()?.takeIf { AppVersion.isNewer(it.version, currentVersion(context)) }

    private fun JSONObject.toAppRelease(): AppRelease? {
        val assets = optJSONArray("assets") ?: return null
        val apk = (0 until assets.length())
            .asSequence()
            .map { assets.getJSONObject(it) }
            .firstOrNull { it.optString("name").endsWith(".apk") }
            ?: return null
        return AppRelease(
            version = optString("tag_name").removePrefix("v"),
            apkUrl = apk.optString("browser_download_url"),
            isPrerelease = optBoolean("prerelease", false),
        )
    }

    /**
     * Downloads [release] into an install session and commits it; the outcome (confirmation
     * screen or error) arrives at [UpdateReceiver]. Returns false if the download failed.
     */
    suspend fun install(context: Context, release: AppRelease): Boolean = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val installer = app.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            .apply { setAppPackageName(app.packageName) }
        val id = installer.createSession(params)
        runCatching {
            installer.openSession(id).use { session ->
                val connection = open(release.apkUrl)
                connection.inputStream.use { input ->
                    session.openWrite("update.apk", 0, connection.contentLengthLong).use { out ->
                        input.copyTo(out)
                        session.fsync(out)
                    }
                }
                val status = PendingIntent.getBroadcast(
                    app, 0,
                    Intent(ACTION_STATUS).setPackage(app.packageName),
                    // Mutable: the installer adds the status extras.
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                )
                session.commit(status.intentSender)
            }
        }.onFailure { runCatching { installer.abandonSession(id) } }.isSuccess
    }

    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10_000
        readTimeout = 30_000
        setRequestProperty("Accept", "application/vnd.github+json")
    }
}
