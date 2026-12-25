package com.lentlog.app.ui.changelog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangelogDataTest {

    @Test
    fun changelogEntriesAreNonEmptyUniqueAndLatestMatchesReleaseVersion() {
        assertTrue(ChangelogData.entries.isNotEmpty())
        val names = ChangelogData.entries.map { it.versionName }
        assertEquals(names.size, names.toSet().size)
        assertEquals("0.1.8", ChangelogData.latest.versionName)
        assertTrue(ChangelogData.entries.all { it.releaseDate.isNotBlank() && it.newFeatures.isNotEmpty() })
        assertTrue(names.none { it.contains("0.1.8-test") })
        assertTrue(names.none { it.contains("0.1.7-test") })
        assertTrue(names.contains("0.1.7"))
        assertTrue(names.contains("0.1.4"))
        assertTrue(names.contains("0.1.1"))
        assertTrue(names.contains("0.1.0"))
        assertFalse(names.contains("0.1.2"))
        assertFalse(names.contains("0.1.3"))
    }

    @Test
    fun shouldShowWhatsNewFollowsFreshInstallUpgradeAndDismissRules() {
        // Fresh install before setup finishes -> never show What's New
        assertFalse(
            ChangelogData.shouldShowWhatsNew(
                hasCompletedSetup = false,
                currentVersionCode = 19,
                currentVersionName = "0.1.8",
                lastSeenVersionCode = 0,
                lastSeenVersionName = null,
                lastSeenChangelogVersion = null
            )
        )

        // Fresh install after completing setup -> marks current version seen, stays hidden
        assertFalse(
            ChangelogData.shouldShowWhatsNew(
                hasCompletedSetup = true,
                currentVersionCode = 19,
                currentVersionName = "0.1.8",
                lastSeenVersionCode = 19,
                lastSeenVersionName = "0.1.8",
                lastSeenChangelogVersion = "0.1.8"
            )
        )

        // Existing user upgrading from v0.1.0 (versionCode 1) to 0.1.8 -> show once
        assertTrue(
            ChangelogData.shouldShowWhatsNew(
                hasCompletedSetup = true,
                currentVersionCode = 19,
                currentVersionName = "0.1.8",
                lastSeenVersionCode = 1,
                lastSeenVersionName = "0.1.0",
                lastSeenChangelogVersion = null
            )
        )

        // Existing user upgrading from v0.1.1 (versionCode 2) to 0.1.8 -> show once
        assertTrue(
            ChangelogData.shouldShowWhatsNew(
                hasCompletedSetup = true,
                currentVersionCode = 19,
                currentVersionName = "0.1.8",
                lastSeenVersionCode = 2,
                lastSeenVersionName = "0.1.1",
                lastSeenChangelogVersion = null
            )
        )

        // Existing user upgrading from v0.1.7 (versionCode 15) to 0.1.8 -> show once
        assertTrue(
            ChangelogData.shouldShowWhatsNew(
                hasCompletedSetup = true,
                currentVersionCode = 19,
                currentVersionName = "0.1.8",
                lastSeenVersionCode = 15,
                lastSeenVersionName = "0.1.7",
                lastSeenChangelogVersion = "0.1.7"
            )
        )

        // After tapping Got it / dismissing -> stays hidden even if versionCode differs
        assertFalse(
            ChangelogData.shouldShowWhatsNew(
                hasCompletedSetup = true,
                currentVersionCode = 19,
                currentVersionName = "0.1.8",
                lastSeenVersionCode = 15,
                lastSeenVersionName = "0.1.7",
                lastSeenChangelogVersion = "0.1.8"
            )
        )
    }
}
