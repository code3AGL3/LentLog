package com.lentlog.app.ui.changelog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangelogDataTest {

    @Test
    fun changelogEntriesAreNonEmptyUniqueAndLatestMatchesCurrentTestVersion() {
        assertTrue(ChangelogData.entries.isNotEmpty())
        val names = ChangelogData.entries.map { it.versionName }
        assertEquals(names.size, names.toSet().size)
        assertEquals("0.1.4-test.5", ChangelogData.latest.versionName)
        assertTrue(ChangelogData.entries.all { it.releaseDate.isNotBlank() && it.newFeatures.isNotEmpty() })
        assertTrue(names.contains("0.1.4-test.4"))
        assertTrue(names.contains("0.1.4-test.3"))
        assertTrue(names.contains("0.1.4-test.2"))
        assertTrue(names.contains("0.1.4-test.1"))
        assertTrue(names.contains("0.1.1"))
        assertTrue(names.contains("0.1.0"))
        // Only v0.1.0 and v0.1.1 exist in git tags prior to test branches.
        assertFalse(names.contains("0.1.2"))
        assertFalse(names.contains("0.1.3"))
    }

    @Test
    fun shouldShowWhatsNewFollowsFreshInstallUpgradeAndDismissRules() {
        // Fresh install before setup finishes -> never show What's New
        assertFalse(
            ChangelogData.shouldShowWhatsNew(
                hasCompletedSetup = false,
                currentVersionCode = 6,
                currentVersionName = "0.1.4-test.5",
                lastSeenVersionCode = 0,
                lastSeenVersionName = null,
                lastSeenChangelogVersion = null
            )
        )

        // Fresh install after completing setup -> marks current version seen, stays hidden
        assertFalse(
            ChangelogData.shouldShowWhatsNew(
                hasCompletedSetup = true,
                currentVersionCode = 6,
                currentVersionName = "0.1.4-test.5",
                lastSeenVersionCode = 6,
                lastSeenVersionName = "0.1.4-test.5",
                lastSeenChangelogVersion = "0.1.4-test.5"
            )
        )

        // Upgrading from 0.1.4-test.1 (no lastSeenChangelogVersion yet) to 0.1.4-test.5 -> show once
        assertTrue(
            ChangelogData.shouldShowWhatsNew(
                hasCompletedSetup = true,
                currentVersionCode = 6,
                currentVersionName = "0.1.4-test.5",
                lastSeenVersionCode = 2,
                lastSeenVersionName = "0.1.4-test.1",
                lastSeenChangelogVersion = null
            )
        )

        // Upgrading from 0.1.4-test.4 to 0.1.4-test.5 via lastSeenChangelogVersion -> show once
        assertTrue(
            ChangelogData.shouldShowWhatsNew(
                hasCompletedSetup = true,
                currentVersionCode = 6,
                currentVersionName = "0.1.4-test.5",
                lastSeenVersionCode = 5,
                lastSeenVersionName = "0.1.4-test.4",
                lastSeenChangelogVersion = "0.1.4-test.4"
            )
        )

        // Existing user upgrading from v0.1.1 (versionCode 2) to 0.1.4-test.5 -> show once
        assertTrue(
            ChangelogData.shouldShowWhatsNew(
                hasCompletedSetup = true,
                currentVersionCode = 6,
                currentVersionName = "0.1.4-test.5",
                lastSeenVersionCode = 2,
                lastSeenVersionName = "0.1.1",
                lastSeenChangelogVersion = null
            )
        )

        // After tapping Got it / dismissing -> stays hidden even if versionCode differs
        assertFalse(
            ChangelogData.shouldShowWhatsNew(
                hasCompletedSetup = true,
                currentVersionCode = 6,
                currentVersionName = "0.1.4-test.5",
                lastSeenVersionCode = 5,
                lastSeenVersionName = "0.1.4-test.4",
                lastSeenChangelogVersion = "0.1.4-test.5"
            )
        )
    }
}
