package com.mangotini.willow.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupLearningTest {

    @Test
    fun learnFromHistory_roundTripsAndDefaultsToTrueForOlderBackups() {
        val profile = UserProfile(onboarded = true, learnFromHistory = false)
        val json = BackupCodec.encode(profile, ReminderSettings(), emptyList())
        val restored = (BackupCodec.decode(json) as BackupParseResult.Success).data
        assertFalse(restored.profile.learnFromHistory)

        val older = """{"format":"willow-backup","version":1,"profile":{"goal":"TRACK_CYCLE","lastPeriodStart":"2026-01-01"},"logs":[]}"""
        val olderRestored = (BackupCodec.decode(older) as BackupParseResult.Success).data
        assertTrue(olderRestored.profile.learnFromHistory)
    }
}
