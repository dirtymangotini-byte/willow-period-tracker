package com.mangotini.willow.updates

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckTest {

    private val releaseJson = """
        {
          "tag_name": "android-latest",
          "name": "Willow Period Tracker — Android APK",
          "html_url": "https://github.com/dirtymangotini-byte/willow-period-tracker/releases/tag/android-latest",
          "body": "Version 1.2.0 · build 77\n\nDebug build of Willow for Android.\n\nInstall from the APK.",
          "assets": [
            {"name": "other.txt", "browser_download_url": "https://example.com/other.txt"},
            {"name": "willow-1.2.0-debug.apk", "browser_download_url": "https://example.com/willow-1.2.0-debug.apk"}
          ]
        }
    """.trimIndent()

    private fun info(version: String, build: Int) = UpdateInfo(
        versionName = version,
        buildNumber = build,
        notes = "notes",
        apkUrl = "https://example.com/willow.apk",
        releaseUrl = "https://example.com/release"
    )

    @Test
    fun parseReleaseJson_readsTheVersionMarkerNotesAndVersionedAssetUrl() {
        val parsed = UpdateCheck.parseReleaseJson(releaseJson)
        assertNotNull(parsed)
        parsed!!
        assertEquals("1.2.0", parsed.versionName)
        assertEquals(77, parsed.buildNumber)
        assertEquals("https://example.com/willow-1.2.0-debug.apk", parsed.apkUrl)
        assertEquals("Debug build of Willow for Android.\n\nInstall from the APK.", parsed.notes)
        assertTrue(parsed.releaseUrl.contains("android-latest"))
        assertEquals("1.2.0-77", parsed.key)
    }

    @Test
    fun assetNameFor_putsTheVersionInTheFileName() {
        assertEquals("willow-1.5.0-debug.apk", UpdateCheck.assetNameFor("1.5.0"))
        assertEquals("willow-2.0.1-debug.apk", UpdateCheck.assetNameFor("v2.0.1"))
    }

    @Test
    fun parseReleaseJson_fallsBackToAnotherVersionedNameOrTheLegacyName() {
        // A later release with a different version in the file name still resolves.
        val otherVersion = releaseJson.replace(
            "\"name\": \"willow-1.2.0-debug.apk\"",
            "\"name\": \"willow-1.3.0-debug.apk\""
        )
        assertEquals("https://example.com/willow-1.2.0-debug.apk", UpdateCheck.parseReleaseJson(otherVersion)?.apkUrl)

        // An older release with the fixed legacy name still resolves.
        val legacy = releaseJson.replace(
            "\"name\": \"willow-1.2.0-debug.apk\"",
            "\"name\": \"willow-period-tracker-debug.apk\""
        )
        assertEquals("https://example.com/willow-1.2.0-debug.apk", UpdateCheck.parseReleaseJson(legacy)?.apkUrl)
    }

    @Test
    fun parseReleaseJson_prefersTheExactVersionAssetWhenSeveralExist() {
        val both = releaseJson.replace(
            """{"name": "other.txt", "browser_download_url": "https://example.com/other.txt"},""",
            """{"name": "willow-period-tracker-debug.apk", "browser_download_url": "https://example.com/old.apk"},
               {"name": "other.txt", "browser_download_url": "https://example.com/other.txt"},"""
        )
        assertEquals("https://example.com/willow-1.2.0-debug.apk", UpdateCheck.parseReleaseJson(both)?.apkUrl)
    }

    @Test
    fun parseReleaseJson_rejectsMissingAssetOrMarkerOrBadJson() {
        val noAsset = releaseJson.replace("willow-1.2.0-debug.apk", "something-else.apk")
        assertNull(UpdateCheck.parseReleaseJson(noAsset))
        val noMarker = releaseJson.replace("Version 1.2.0 · build 77", "No version here")
        assertNull(UpdateCheck.parseReleaseJson(noMarker))
        assertNull(UpdateCheck.parseReleaseJson("not json"))
    }

    @Test
    fun cleanNotes_removesTheMarkerLineAndFallsBackWhenEmpty() {
        assertEquals("Just a note.", UpdateCheck.cleanNotes("Version 1.2.0 · build 77\n\nJust a note."))
        assertEquals("A new version of Willow is ready.", UpdateCheck.cleanNotes("Version 1.2.0 · build 77\n"))
    }

    @Test
    fun isNewer_comparesVersionNameThenBuildNumber() {
        assertTrue(UpdateCheck.isNewer(info("1.2.0", 1), localVersion = "1.1.0", localBuild = 50))
        assertTrue(UpdateCheck.isNewer(info("1.2", 1), localVersion = "1.2.0", localBuild = 50) == false)
        assertTrue(UpdateCheck.isNewer(info("1.1.0", 43), localVersion = "1.1.0", localBuild = 42))
        assertFalse(UpdateCheck.isNewer(info("1.1.0", 42), localVersion = "1.1.0", localBuild = 42))
        assertFalse(UpdateCheck.isNewer(info("1.0.0", 99), localVersion = "1.1.0", localBuild = 0))
        assertTrue(UpdateCheck.isNewer(info("2.0.0", 0), localVersion = "1.9.9", localBuild = 999))
    }

    @Test
    fun sameVersionOlderBuild_offersUpdate() {
        // Installed build 108, release build 114 of the same version: this is an update.
        assertTrue(UpdateCheck.isNewer(info("1.5.0", 114), localVersion = "1.5.0", localBuild = 108))
    }

    @Test
    fun sameVersionSameBuild_saysUpToDate() {
        assertFalse(UpdateCheck.isNewer(info("1.5.0", 108), localVersion = "1.5.0", localBuild = 108))
    }

    @Test
    fun sameVersionNewerLocalBuild_saysUpToDate() {
        assertFalse(UpdateCheck.isNewer(info("1.5.0", 108), localVersion = "1.5.0", localBuild = 113))
    }

    @Test
    fun newerVersion_offersUpdate() {
        assertTrue(UpdateCheck.isNewer(info("1.5.1", 1), localVersion = "1.5.0", localBuild = 108))
    }

    @Test
    fun updateKey_changesWithTheBuildNumber() {
        assertTrue(info("1.5.0", 108).key != info("1.5.0", 114).key)
    }

    private fun release(tag: String, version: String, build: Int, asset: String) = """
        {
          "tag_name": "$tag",
          "html_url": "https://github.com/dirtymangotini-byte/willow-period-tracker/releases/tag/$tag",
          "body": "Version $version · build $build\n\nNotes for $version.",
          "assets": [
            {"name": "$asset", "browser_download_url": "https://example.com/$asset"}
          ]
        }
    """.trimIndent()

    @Test
    fun parseReleasesJson_picksTheNewestVersionedRelease() {
        val list = "[" + listOf(
            release("android-latest", "1.5.1", 114, "willow-1.5.1-debug.apk"),
            release("v1.5.0", "1.5.0", 108, "willow-1.5.0-debug.apk"),
            release("v1.5.1", "1.5.1", 114, "willow-1.5.1-debug.apk")
        ).joinToString(",") + "]"
        val list = "[" + listOf(
            release("android-latest", "1.5.1", 114, "willow-1.5.1-debug.apk"),
            release("v1.5.0", "1.5.0", 108, "willow-1.5.0-debug.apk"),
            release("v1.5.1", "1.5.1", 114, "willow-1.5.1-debug.apk")
        ).joinToString(",") + "]"
        val parsed = UpdateCheck.parseReleasesJson(list)
        assertNotNull(parsed)
        assertEquals("1.5.1", parsed!!.versionName)
        assertEquals(114, parsed.buildNumber)
        assertEquals("https://example.com/willow-1.5.1-debug.apk", parsed.apkUrl)
        assertEquals("https://github.com/dirtymangotini-byte/willow-period-tracker/releases/tag/v1.5.1", parsed.releaseUrl)
    }

    @Test
    fun parseReleasesJson_sameVersionKeepsTheHigherBuild() {
        val list = "[" + listOf(
            release("v1.5.0", "1.5.0", 108, "willow-1.5.0-debug.apk"),
            release("v1.5.0", "1.5.0", 111, "willow-1.5.0-debug.apk"),
            release("android-latest", "1.5.0", 113, "willow-1.5.0-debug.apk")
        ).joinToString(",") + "]"
        val parsed = UpdateCheck.parseReleasesJson(list)
        assertEquals(111, parsed?.buildNumber)
        assertEquals("https://github.com/dirtymangotini-byte/willow-period-tracker/releases/tag/v1.5.0", parsed?.releaseUrl)
    }

    @Test
    fun parseReleasesJson_fallsBackToAndroidLatestOnlyWhenNoVersionedReleaseExists() {
        val list = "[" + release("android-latest", "1.5.0", 113, "willow-1.5.0-debug.apk") + "]"
        assertEquals(113, UpdateCheck.parseReleasesJson(list)?.buildNumber)
        assertNull(UpdateCheck.parseReleasesJson("[]"))
        assertNull(UpdateCheck.parseReleasesJson("not json"))
    }

    @Test
    fun signersMatch_requiresTheSameNonEmptyCertificateSet() {
        val installed = setOf("certA")
        assertTrue(UpdateCheck.signersMatch(setOf("certA"), installed))
        assertFalse("A different signing key must be refused", UpdateCheck.signersMatch(setOf("certB"), installed))
        assertFalse("An unsigned APK must be refused", UpdateCheck.signersMatch(emptySet(), installed))
        assertFalse("A missing installed signature must be refused", UpdateCheck.signersMatch(setOf("certA"), emptySet()))
        assertFalse(UpdateCheck.signersMatch(setOf("certA", "certB"), installed))
    }

    @Test
    fun selectApkUrl_prefersTheSplitMatchingTheDeviceAbi() {
        val info = UpdateInfo(
            versionName = "2.6.0",
            buildNumber = 23,
            notes = "notes",
            apkUrl = "https://example.com/willow-2.6.0-debug.apk",
            releaseUrl = "https://example.com/release",
            abiUrls = mapOf(
                "arm64-v8a" to "https://example.com/willow-2.6.0-arm64-v8a.apk",
                "armeabi-v7a" to "https://example.com/willow-2.6.0-armeabi-v7a.apk"
            )
        )
        assertEquals("https://example.com/willow-2.6.0-arm64-v8a.apk", UpdateCheck.selectApkUrl(info, listOf("arm64-v8a", "armeabi-v7a")))
        assertEquals("https://example.com/willow-2.6.0-armeabi-v7a.apk", UpdateCheck.selectApkUrl(info, listOf("armeabi-v7a")))
        assertEquals("https://example.com/willow-2.6.0-debug.apk", UpdateCheck.selectApkUrl(info, listOf("x86")))
    }

    @Test
    fun compareVersions_handlesDifferentLengthsAndLeadingV() {
        assertTrue(UpdateCheck.compareVersions("1.10.0", "1.9.0") > 0)
        assertTrue(UpdateCheck.compareVersions("v1.2", "1.2.0") == 0)
        assertTrue(UpdateCheck.compareVersions("1.0.0", "1.0.1") < 0)
        assertEquals(listOf(1, 2, 3), UpdateCheck.parseVersion("1.2.3"))
    }
}
