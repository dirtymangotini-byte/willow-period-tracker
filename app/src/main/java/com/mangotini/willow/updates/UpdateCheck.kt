package com.mangotini.willow.updates

import com.mangotini.willow.R
import com.mangotini.willow.text.AppStrings
import org.json.JSONArray
import org.json.JSONObject

/** Details of the latest published APK from a versioned GitHub release. */
data class UpdateInfo(
    val versionName: String,
    val buildNumber: Int,
    val notes: String,
    val apkUrl: String,
    val releaseUrl: String,
    /** APK download URLs keyed by ABI, for split release builds. Empty when only a universal APK exists. */
    val abiUrls: Map<String, String> = emptyMap()
) {
    /** Used to remember a dismissed update for this version and build. */
    val key: String get() = "$versionName-$buildNumber"
}

/**
 * Pure update logic: reads the GitHub release JSON and compares versions. No Android or
 * network code lives here, so it is unit tested on the JVM.
 *
 * Each app version has its own release tagged `v<version>`, for example `v1.5.1`. The check
 * reads the release list and picks the newest versioned release, then compares the version
 * name and the build number with the installed app. The old `android-latest` release is only
 * a fallback and is ignored when a versioned release exists.
 *
 * The release asset name carries the version, for example `willow-1.5.1-debug.apk`. If the
 * exact name is absent it still accepts any `willow-*-debug.apk` asset, and the old fixed
 * name `willow-period-tracker-debug.apk` as a last fallback.
 */
object UpdateCheck {

    const val REPO = "dirtymangotini-byte/willow-period-tracker"
    const val RELEASE_TAG = "android-latest"

    /** Old fixed asset name, kept only as a fallback for older releases. */
    const val APK_ASSET_NAME = "willow-period-tracker-debug.apk"
    const val RELEASE_API_URL = "https://api.github.com/repos/$REPO/releases/tags/$RELEASE_TAG"
    const val RELEASES_API_URL = "https://api.github.com/repos/$REPO/releases?per_page=30"

    private val VERSIONED_ASSET = Regex("""^willow-.*-debug\.apk$""", RegexOption.IGNORE_CASE)

    private val VERSION_MARKER = Regex(
        """Version\s+(\d+(?:\.\d+)*)\s*[·•|,-]?\s*build\s+(\d+)""",
        RegexOption.IGNORE_CASE
    )

    /** The versioned APK file name for [versionName], for example `willow-1.5.1-debug.apk`. */
    fun assetNameFor(versionName: String): String = "willow-${versionName.trim().removePrefix("v")}-debug.apk"

    /** Picks the best APK URL for the device ABIs: a split matching the first supported ABI, else the universal APK. */
    fun selectApkUrl(info: UpdateInfo, supportedAbis: List<String>): String {
        for (abi in supportedAbis) {
            val url = info.abiUrls[abi]
            if (!url.isNullOrBlank()) return url
        }
        return info.apkUrl
    }

    /** The release tag for [versionName], for example `v1.5.1`. */
    fun releaseTagFor(versionName: String): String = "v${versionName.trim().removePrefix("v")}"

    /**
     * Reads one release JSON object. The release body must hold the marker line written by
     * the GitHub Actions workflow, for example "Version 1.5.1 · build 114". Returns null when
     * the JSON or the matching APK asset is missing.
     */
    fun parseReleaseJson(json: String): UpdateInfo? = runCatching {
        parseReleaseObject(JSONObject(json))
    }.getOrNull()

    private fun parseReleaseObject(root: JSONObject): UpdateInfo? {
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
        val abis = setOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
        val abiUrls = mutableMapOf<String, String>()
        for ((name, candidateUrl) in candidates) {
            for (abi in abis) {
                if (name.contains(abi, ignoreCase = true) && name.endsWith(".apk", ignoreCase = true)) {
                    abiUrls[abi] = candidateUrl
                }
            }
        }
        return UpdateInfo(
            versionName = version,
            buildNumber = build,
            notes = cleanNotes(body),
            apkUrl = url,
            releaseUrl = root.optString("html_url"),
            abiUrls = abiUrls
        )
    }

    /**
     * Reads the GitHub releases list and returns the newest versioned release (tag `v<version>`).
     * The `android-latest` release is ignored when a versioned release exists. Returns null when
     * the JSON is bad or holds no usable release.
     */
    fun parseReleasesJson(json: String): UpdateInfo? = runCatching {
        val list = JSONArray(json)
        val parsed = ArrayList<Pair<String, UpdateInfo>>()
        for (i in 0 until list.length()) {
            val obj = list.optJSONObject(i) ?: continue
            val tag = obj.optString("tag_name")
            val info = parseReleaseObject(obj) ?: continue
            parsed += tag to info
        }
        if (parsed.isEmpty()) return null
        val versioned = parsed.filter { (tag, info) ->
            tag.startsWith("v") && compareVersions(info.versionName, tag.removePrefix("v")) == 0
        }
        val pool = versioned.ifEmpty { parsed }
        pool.reduceOrNull { best, next ->
            if (compareReleaseOrder(next.second, best.second) > 0) next else best
        }?.second
    }.getOrNull()

    /** Compares two releases by version name first, then by build number. */
    fun compareReleaseOrder(a: UpdateInfo, b: UpdateInfo): Int {
        val cmp = compareVersions(a.versionName, b.versionName)
        return if (cmp != 0) cmp else a.buildNumber.compareTo(b.buildNumber)
    }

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

    /**
     * True when the APK is signed by exactly the same set of certificates as the installed app.
     * An empty set on either side never matches, so a missing signature always fails.
     */
    fun signersMatch(apkCertDigests: Set<String>, installedCertDigests: Set<String>): Boolean =
        apkCertDigests.isNotEmpty() && apkCertDigests == installedCertDigests

    /**
     * True when the release is newer than the installed app. A newer version name is always an
     * update. For the same version name the build number decides: a higher remote build is an
     * update, and the same or a lower remote build is up to date.
     */
    fun isNewer(remote: UpdateInfo, localVersion: String, localBuild: Int): Boolean {
        val cmp = compareVersions(remote.versionName, localVersion)
        if (cmp != 0) return cmp > 0
        return remote.buildNumber > localBuild
    }
}
