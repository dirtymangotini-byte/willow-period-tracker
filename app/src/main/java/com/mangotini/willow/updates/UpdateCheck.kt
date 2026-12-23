package com.mangotini.willow.updates

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import org.json.JSONObject

/** Details of the latest published APK from the android-latest GitHub release. */
data class UpdateInfo(
    val versionName: String,
    val buildNumber: Int,
    val notes: String,
    val apkUrl: String,
    val releaseUrl: String
) {
    /** Used to remember a dismissed update for this version. */
    val key: String get() = versionName
}

/**
 * Pure update logic: reads the GitHub release JSON and compares versions. No Android or
 * network code lives here, so it is unit tested on the JVM.
 *
 * The release asset name carries the version, for example `willow-1.5.0-debug.apk`. The check
 * reads the version from the release marker line and picks the asset with that version in its
 * name. If the exact name is absent it still accepts any `willow-*-debug.apk` asset, and the
 * old fixed name `willow-period-tracker-debug.apk` as a last fallback, so a rename of the asset
 * in a later release does not break the updater.
 */
object UpdateCheck {

    const val REPO = "dirtymangotini-byte/willow-period-tracker"
    const val RELEASE_TAG = "android-latest"

    /** Old fixed asset name, kept only as a fallback for older releases. */
    const val APK_ASSET_NAME = "willow-period-tracker-debug.apk"
    const val RELEASE_API_URL = "https://api.github.com/repos/$REPO/releases/tags/$RELEASE_TAG"

    private val VERSIONED_ASSET = Regex("""^willow-.*-debug\.apk$""", RegexOption.IGNORE_CASE)

    private val VERSION_MARKER = Regex(
        """Version\s+(\d+(?:\.\d+)*)\s*[·•|,-]?\s*build\s+(\d+)""",
        RegexOption.IGNORE_CASE
    )

    /** The versioned APK file name for [versionName], for example `willow-1.5.0-debug.apk`. */
    fun assetNameFor(versionName: String): String = "willow-${versionName.trim().removePrefix("v")}-debug.apk"

    /**
     * Reads the release JSON. The release body must hold the marker line written by the
     * GitHub Actions workflow, for example "Version 1.1.0 · build 42". Returns null when the
     * JSON or the matching APK asset is missing.
     */
    fun parseReleaseJson(json: String): UpdateInfo? = runCatching {
        val root = JSONObject(json)
        val body = root.optString("body")
        val match = VERSION_MARKER.find(body) ?: return null
        val version = match.groupValues[1]
        val build = match.groupValues[2].toIntOrNull() ?: return null
        val assets = root.optJSONArray("assets")
        val candidates = ArrayList<Pair<String, String>>()
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name")
                val url = asset.optString("browser_download_url")
                if (name.isNotBlank() && url.isNotBlank()) candidates += name to url
            }
        }
        val expected = assetNameFor(version)
        val url = candidates.firstOrNull { it.first == expected }?.second
            ?: candidates.firstOrNull { VERSIONED_ASSET.matches(it.first) }?.second
            ?: candidates.firstOrNull { it.first == APK_ASSET_NAME }?.second
            ?: return null
        UpdateInfo(
            versionName = version,
            buildNumber = build,
            notes = cleanNotes(body),
            apkUrl = url,
            releaseUrl = root.optString("html_url")
        )
    }.getOrNull()

    /** Release notes without the version marker line. */
    fun cleanNotes(body: String): String =
        body.lines()
            .filterNot { VERSION_MARKER.containsMatchIn(it) }
            .joinToString("\n")
            .trim()
            .ifBlank { AppStrings.get(R.string.update_new_version_ready) }

    /** Turns "1.2.3" into [1, 2, 3]. A leading "v" is allowed. */
    fun parseVersion(version: String): List<Int> =
        version.trim().removePrefix("v").split('.').map { it.toIntOrNull() ?: 0 }

    /** Compares dotted versions. Returns a negative number, zero or a positive number. */
    fun compareVersions(remote: String, local: String): Int {
        val a = parseVersion(remote)
        val b = parseVersion(local)
        val size = maxOf(a.size, b.size)
        for (i in 0 until size) {
            val diff = (a.getOrNull(i) ?: 0) - (b.getOrNull(i) ?: 0)
            if (diff != 0) return diff
        }
        return 0
    }

    /** True when the release is newer than this build, by version name or by build number. */
    fun isNewer(remote: UpdateInfo, localVersion: String, localBuild: Int): Boolean {
        val cmp = compareVersions(remote.versionName, localVersion)
        return cmp > 0 || (cmp == 0 && remote.buildNumber > localBuild)
    }
}
