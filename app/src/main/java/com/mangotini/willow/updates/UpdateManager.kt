package com.mangotini.willow.updates

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Base64
import androidx.core.content.FileProvider
import com.mangotini.willow.R
import com.mangotini.willow.data.ErrorLog
import com.mangotini.willow.text.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Result of a network or install step. Errors carry a short plain-English message. */
sealed interface UpdateResult<out T> {
    data class Ok<T>(val value: T) : UpdateResult<T>
    data class Error(val message: String) : UpdateResult<Nothing>
}

/**
 * Talks to GitHub Releases only to check for an update and download its APK. Every call is
 * wrapped so no network, rate limit or download error can crash Willow. Nothing is installed
 * without the user tapping Update, and Android asks for permission before the installer opens.
 *
 * Before the installer is opened, the downloaded APK is checked against the installed app:
 * same package name, not a lower version code, and the same signing certificate. If the
 * signature or version differs (for example an old install with a different signing key),
 * Willow shows a plain message that tells the user to uninstall the old app once. The Android
 * installer (ACTION_VIEW) does not return its result to Willow, so this check is done before
 * the installer is launched.
 */
class UpdateManager(context: Context) {

    private val appContext = context.applicationContext

    /** Asks the GitHub API for the release list and reads the newest versioned release. Runs on the IO dispatcher. */
    suspend fun fetchLatest(): UpdateResult<UpdateInfo> = withContext(Dispatchers.IO) {
        try {
            val connection = openConnection(UpdateCheck.RELEASES_API_URL, accept = "application/vnd.github+json")
            val code = connection.responseCode
            if (code == 403 || code == 429) {
                connection.disconnect()
                return@withContext UpdateResult.Error(AppStrings.get(R.string.update_github_busy))
            }
            if (code == 404) {
                connection.disconnect()
                return@withContext UpdateResult.Error(AppStrings.get(R.string.update_release_not_found))
            }
            if (code !in 200..299) {
                connection.disconnect()
                return@withContext UpdateResult.Error(AppStrings.get(R.string.update_github_code, code))
            }
            val text = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            connection.disconnect()
            val info = UpdateCheck.parseReleasesJson(text)
            if (info == null) {
                UpdateResult.Error(AppStrings.get(R.string.update_unreadable_details))
            } else {
                UpdateResult.Ok(info)
            }
        } catch (e: Exception) {
            UpdateResult.Error(AppStrings.get(R.string.update_unreachable))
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
                        return@withContext UpdateResult.Error(AppStrings.get(R.string.update_download_failed))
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
                return@withContext UpdateResult.Error(AppStrings.get(R.string.update_download_http_code, connection.responseCode))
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
                return@withContext UpdateResult.Error(AppStrings.get(R.string.update_empty_file))
            }
            val archive = packageInfo(temp)
            if (archive == null || archive.packageName != appContext.packageName) {
                temp.delete()
                return@withContext UpdateResult.Error(AppStrings.get(R.string.update_not_willow))
            }
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.delete()
                return@withContext UpdateResult.Error(AppStrings.get(R.string.update_save_failed))
            }
            UpdateResult.Ok(target)
        } catch (e: Exception) {
            UpdateResult.Error(AppStrings.get(R.string.update_download_connection))
        }
    }

    /** True when Android already allows Willow to open its own update installer. */
    fun canInstall(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { appContext.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }

    /**
     * Checks whether [apk] can install over the app on this phone. Returns an error with the
     * "signature or version conflict" message when the package name differs, the version code
     * is lower than the installed app, or the signing certificate differs. Never throws.
     */
    fun installCheck(apk: File): UpdateResult<Unit> = try {
        if (!apk.isFile || apk.length() <= 0L) {
            UpdateResult.Error(AppStrings.get(R.string.update_not_willow))
        } else {
            val archive = packageInfo(apk)
            if (archive == null || archive.packageName != appContext.packageName) {
                ErrorLog.record(appContext, "Update blocked: not a Willow APK")
                UpdateResult.Error(AppStrings.get(R.string.update_not_willow))
            } else {
                val installed = runCatching {
                    appContext.packageManager.getPackageInfo(appContext.packageName, signingFlags())
                }.getOrNull()
                when {
                    installed == null -> {
                        runCatching { ErrorLog.record(appContext, "Update blocked: cannot read installed signature") }
                        UpdateResult.Error(AppStrings.get(R.string.update_cannot_verify))
                    }
                    versionCodeOf(archive) < versionCodeOf(installed) -> conflict("lower version code")
                    else -> {
                        if (!UpdateCheck.signersMatch(signerDigests(archive), signerDigests(installed))) {
                            signatureConflict()
                        } else {
                            UpdateResult.Ok(Unit)
                        }
                    }
                }
            }
        }
    } catch (t: Throwable) {
        ErrorLog.record(appContext, "Update check error: ${t.javaClass.simpleName}")
        UpdateResult.Error(AppStrings.get(R.string.update_unreadable_details))
    }

    /** Clear refusal when the downloaded APK is signed with a different key than the app. */
    private fun signatureConflict(): UpdateResult.Error {
        runCatching { ErrorLog.record(appContext, "Update blocked: signing certificate differs") }
        return UpdateResult.Error(AppStrings.get(R.string.update_signature_refused))
    }

    private fun conflict(detail: String): UpdateResult.Error {
        runCatching { ErrorLog.record(appContext, "Update blocked: $detail") }
        val short = AppStrings.get(R.string.update_conflict_short)
        val help = AppStrings.get(R.string.update_conflict_help)
        return UpdateResult.Error("$short\n\n$help")
    }

    /**
     * Opens the Android package installer for the downloaded APK. Never runs without a tap.
     * If the signature or version conflicts, the installer is not opened and a plain message
     * explains that the old app must be uninstalled once.
     */
    fun install(apk: File): UpdateResult<Unit> {
        when (val check = installCheck(apk)) {
            is UpdateResult.Error -> return check
            is UpdateResult.Ok -> Unit
        }
        return try {
            val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", apk)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                clipData = ClipData.newRawUri(apk.name, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(appContext.packageManager) == null) {
                UpdateResult.Error(AppStrings.get(R.string.update_no_installer))
            } else {
                appContext.startActivity(intent)
                UpdateResult.Ok(Unit)
            }
        } catch (e: ActivityNotFoundException) {
            UpdateResult.Error(AppStrings.get(R.string.update_no_installer))
        } catch (e: SecurityException) {
            ErrorLog.record(appContext, "Update installer blocked: SecurityException")
            UpdateResult.Error(AppStrings.get(R.string.update_no_installer))
        } catch (t: Throwable) {
            ErrorLog.record(appContext, "Update installer failed: ${t.javaClass.simpleName}")
            UpdateResult.Error(AppStrings.get(R.string.update_installer_failed))
        }
    }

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

    private fun signingFlags(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }

    @Suppress("DEPRECATION")
    private fun packageInfo(file: File): PackageInfo? =
        runCatching { appContext.packageManager.getPackageArchiveInfo(file.absolutePath, signingFlags()) }.getOrNull()

    private fun versionCodeOf(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }

    /** SHA-256 digests of the signing certificates, as base64 strings. Empty when unknown. */
    @Suppress("DEPRECATION")
    private fun signerDigests(info: PackageInfo): Set<String> {
        val signatures: List<Signature>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signing = runCatching { info.signingInfo }.getOrNull()
            when {
                signing == null -> null
                else -> runCatching {
                    signing.apkContentsSigners?.takeIf { it.isNotEmpty() }?.toList()
                        ?: signing.signingCertificateHistory?.toList()
                }.getOrNull()
            }
        } else {
            info.signatures?.toList()
        }
        if (signatures.isNullOrEmpty()) return emptySet()
        val out = LinkedHashSet<String>()
        for (signature in signatures) {
            runCatching {
                val digest = MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
                out += Base64.encodeToString(digest, Base64.NO_WRAP)
            }
        }
        return out
    }
}
