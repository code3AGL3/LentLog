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
        assertEquals("0.1.4-test.1", ChangelogData.latest.versionName)
        assertTrue(ChangelogData.entries.all { it.releaseDate.isNotBlank() && it.newFeatures.isNotEmpty() })
        assertTrue(names.contains("0.1.1"))
        assertTrue(names.contains("0.1.0"))
        // Only v0.1.0 and v0.1.1 exist in git tags prior to this branch.
        assertFalse(names.contains("0.1.2"))
        assertFalse(names.contains("0.1.3"))
    }

    @Test
    fun shouldShowWhatsNewFollowsFreshInstallUpgradeAndDismissRules() {
        // Fresh install before setup finishes -> never show What's New
        assertFalse(
            ChangelogData.shouldShowWhatsNew(
                hasCompletedSetup = false,
                currentVersionCode = 2,
                currentVersionName = "0.1.4-test.1",
                lastSeenVersionCode = 0,
                lastSeenVersionName = null
            )
        )

        // Existing user upgrading from v0.1.1 (versionCode 2) to 0.1.4-test.1 -> show once
        assertTrue(
            ChangelogData.shouldShowWhatsNew(
                hasCompletedSetup = true,
                currentVersionCode = 2,
                currentVersionName = "0.1.4-test.1",
                lastSeenVersionCode = 2,
                lastSeenVersionName = "0.1.1"
            )
        )

        // Existing user upgrading by versionCode -> show once
        assertTrue(
            ChangelogData.shouldShowWhatsNew(
                hasCompletedSetup = true,
                currentVersionCode = 3,
                currentVersionName = "0.1.4",
                lastSeenVersionCode = 2,
                lastSeenVersionName = "0.1.1"
            )
        )

        // After tapping Got it (or completing setup) -> stays hidden
        assertFalse(
            ChangelogData.shouldShowWhatsNew(
                hasCompletedSetup = true,
                currentVersionCode = 2,
                currentVersionName = "0.1.4-test.1",
                lastSeenVersionCode = 2,
                lastSeenVersionName = "0.1.4-test.1"
            )
        )
    }
}
