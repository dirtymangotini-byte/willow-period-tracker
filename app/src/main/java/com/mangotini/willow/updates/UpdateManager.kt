package com.mangotini.willow.updates

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Result of a network or install step. Errors carry a short plain-English message. */
sealed interface UpdateResult<out T> {
    data class Ok<T>(val value: T) : UpdateResult<T>
    data class Error(val message: String) : UpdateResult<Nothing>
}

/**
 * Talks to GitHub Releases only to check for an update and download its APK. Every call is
 * wrapped so no network, rate limit or download error can crash Willow. Nothing is installed
 * without the user tapping Update, and Android asks for permission before the installer opens.
 */
class UpdateManager(context: Context) {

    private val appContext = context.applicationContext

    /** Asks the GitHub API for the android-latest release. Runs on the IO dispatcher. */
    suspend fun fetchLatest(): UpdateResult<UpdateInfo> = withContext(Dispatchers.IO) {
        try {
            val connection = openConnection(UpdateCheck.RELEASE_API_URL, accept = "application/vnd.github+json")
            val code = connection.responseCode
            if (code == 403 || code == 429) {
                connection.disconnect()
                return@withContext UpdateResult.Error("GitHub is busy right now and asked Willow to wait. Try again later.")
            }
            if (code == 404) {
                connection.disconnect()
                return@withContext UpdateResult.Error("Willow could not find the update release on GitHub.")
            }
            if (code !in 200..299) {
                connection.disconnect()
                return@withContext UpdateResult.Error("GitHub could not answer the update check right now (code $code). Try again later.")
            }
            val text = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            connection.disconnect()
            val info = UpdateCheck.parseReleaseJson(text)
            if (info == null) {
                UpdateResult.Error("Willow could not read the latest update details. Try again later.")
            } else {
                UpdateResult.Ok(info)
            }
        } catch (e: Exception) {
            UpdateResult.Error("Could not reach GitHub. Check your internet connection and try again.")
        }
    }

    /**
     * Downloads the APK into the app cache and checks that it opens as a Willow package.
     * Returns the saved file, or an error with a short message.
     */
    suspend fun downloadApk(url: String): UpdateResult<File> = withContext(Dispatchers.IO) {
        try {
            var current = URL(url)
            var redirects = 0
            var connection: HttpURLConnection
            while (true) {
                val candidate = openConnection(current.toString(), accept = "application/octet-stream", followRedirects = false)
                val code = candidate.responseCode
                if (code in 300..399) {
                    val location = candidate.getHeaderField("Location")
                    candidate.disconnect()
                    if (location.isNullOrBlank() || redirects >= 5) {
                        return@withContext UpdateResult.Error("Could not download the update. Try again later.")
                    }
                    current = URL(location)
                    redirects++
                    continue
                }
                connection = candidate
                break
            }
            if (connection.responseCode !in 200..299) {
                connection.disconnect()
                return@withContext UpdateResult.Error("Could not download the update. GitHub answered with code ${connection.responseCode}.")
            }
            val dir = File(appContext.cacheDir, "updates").apply { mkdirs() }
            val temp = File(dir, "willow-update.apk.tmp")
            val target = File(dir, "willow-update.apk")
            connection.inputStream.use { input ->
                temp.outputStream().use { output -> input.copyTo(output) }
            }
            connection.disconnect()
            if (temp.length() <= 0L) {
                temp.delete()
                return@withContext UpdateResult.Error("The downloaded update file was empty. Try again.")
            }
            val archive = packageInfo(temp)
            if (archive == null || archive.packageName != appContext.packageName) {
                temp.delete()
                return@withContext UpdateResult.Error("The downloaded file is not a Willow update. Nothing was installed.")
            }
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.delete()
                return@withContext UpdateResult.Error("Could not save the update file. Try again.")
            }
            UpdateResult.Ok(target)
        } catch (e: Exception) {
            UpdateResult.Error("Could not download the update. Check your internet connection and try again.")
        }
    }

    /** True when Android already allows Willow to open its own update installer. */
    fun canInstall(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { appContext.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }

    /** Opens the Android package installer for the downloaded APK. Never runs without a tap. */
    fun install(apk: File): UpdateResult<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(intent)
    }.fold(
        onSuccess = { UpdateResult.Ok(Unit) },
        onFailure = { UpdateResult.Error("Android could not open the installer. Try again.") }
    )

    /** The Android settings page where the user allows installs from Willow. */
    fun installSettingsIntent(): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${appContext.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun openConnection(url: String, accept: String, followRedirects: Boolean = true): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = followRedirects
            setRequestProperty("User-Agent", "Willow-Android")
            setRequestProperty("Accept", accept)
        }

    @Suppress("DEPRECATION")
    private fun packageInfo(file: File): android.content.pm.PackageInfo? =
        runCatching { appContext.packageManager.getPackageArchiveInfo(file.absolutePath, 0) }.getOrNull()
}
