package com.lentlog.app.ui.changelog

// IMPORTANT: Whenever you bump `versionName` in app/build.gradle.kts, prepend a new entry
// at the top of `CHANGELOG_ENTRIES` so users upgrading see the latest "What's New" summary once.

data class ChangelogEntry(
    val versionName: String,
    val releaseDate: String,
    val newFeatures: List<String>,
    val fixes: List<String> = emptyList()
)

object ChangelogData {
    val entries: List<ChangelogEntry> = listOf(
        ChangelogEntry(
            versionName = "0.1.4-test.7",
            releaseDate = "25 Dec 2026",
            newFeatures = listOf(
                "Root Back exit now commits the Recents privacy blur before moving LentLog to the background."
            ),
            fixes = listOf(
                "Fixed pressing or swiping Back from Home leaving LentLog unblurred in Recent Apps when App Lock is enabled."
            )
        ),
        ChangelogEntry(
            versionName = "0.1.4-test.6",
            releaseDate = "25 Dec 2026",
            newFeatures = listOf(
                "Explicit persistent debug signing in CI with automated SHA-256 certificate verification."
            ),
            fixes = listOf(
                "Fixed CI debug builds falling back to ephemeral signing keys instead of the restored persistent debug keystore."
            )
        ),
        ChangelogEntry(
            versionName = "0.1.4-test.5",
            releaseDate = "25 Dec 2026",
            newFeatures = listOf(
                "Uses a single permanent dark app icon so changing themes no longer disables launcher aliases."
            ),
            fixes = listOf(
                "Removed dynamic launcher-icon switching so switching Light/Dark/System theme in Setup or Settings never drops LentLog from Recent Apps."
            )
        ),
        ChangelogEntry(
            versionName = "0.1.4-test.4",
            releaseDate = "24 Dec 2026",
            newFeatures = listOf(
                "Persistent debug APK signing in CI so future test builds update in-place without uninstalling."
            ),
            fixes = listOf(
                "Fixed minimize/reopen crash on Samsung One UI by gating launcher-icon alias swaps to explicit theme changes and adding safer BiometricPrompt lifecycle checks.",
                "Fixed repeated Setup screen on unlock/reopen by deriving start state from live DataStore settings via RootScreen gating."
            )
        ),
        ChangelogEntry(
            versionName = "0.1.4-test.3",
            releaseDate = "24 Dec 2026",
            newFeatures = listOf(
                "Instant, smooth Home to person ledger navigation with frame-0 populated content."
            ),
            fixes = listOf(
                "Added an in-memory loan summary cache to seed PersonLedgerViewModel immediately and eliminate the blank opening stall.",
                "Replaced multi-pass table auto-sizing with single-pass responsive text sizing and remembered table totals/actions.",
                "Unified opaque 280ms FastOutSlowInEasing slide transitions across navigation routes."
            )
        ),
        ChangelogEntry(
            versionName = "0.1.4-test.2",
            releaseDate = "24 Dec 2026",
            newFeatures = listOf(
                "Recent Apps privacy blur when App Lock is enabled (API 31+ RenderEffect blur, API < 31 privacy overlay, and protected modal sheets/dialogs).",
                "Automatic dismissible What's New sheet shown once on Home after installing or updating to a new version."
            ),
            fixes = listOf(
                "Kept normal in-app screenshots working when unlocked and focused.",
                "Ensured the What's New popup waits until App Lock is unlocked before appearing."
            )
        ),
        ChangelogEntry(
            versionName = "0.1.4-test.1",
            releaseDate = "24 Dec 2026",
            newFeatures = listOf(
                "Two-way tracking (I Lent & I Borrowed) with net balances, direction-scoped repayments, and backward-compatible v0.1.0/v0.1.1 backup restore.",
                "One-tap offline PDF statement per person (multi-page A4 with two-way summary, Share PDF, and Save PDF copy).",
                "Optional Biometric / Device PIN App Lock with Immediately, 1 min, or 5 min auto-lock timeout.",
                "Automatic \"What's New\" summary after updates and full Changelog history in Settings."
            ),
            fixes = listOf(
                "Pinned androidx.fragment:fragment:1.9.2 to fix the \"Can only use lower 16 bits for requestCode\" error on Save PDF and Import/Restore file pickers.",
                "Replaced uncaught launcher rethrows in Settings with user-visible error messages.",
                "Merged the two-way I Lent / I Borrowed feature branch so all directions stay available alongside PDF export, app lock, and changelog.",
                "Shared external-launch guard prevents both launcher icon swaps and false app re-locks across file pickers, share sheets, and permission prompts."
            )
        ),
        ChangelogEntry(
            versionName = "0.1.1",
            releaseDate = "23 Dec 2026",
            newFeatures = listOf(
                "Light & dark auto-switching in-app logo and adaptive launcher icons.",
                "3-screen first-run setup guide covering Welcome, Default Currency, and Color Mode."
            ),
            fixes = listOf(
                "Fixed theme-switch crash by handling uiMode in-place and deduplicating API 31+ night-mode sync.",
                "Skipped launcher icon swaps during SAF file pickers, share sheets, and permission prompts.",
                "Fixed truncated due-date subtitles (e.g., \"Due 30 Dec\") in the person ledger table.",
                "Used neutral text tint instead of green when paid/returned total is 0.",
                "Restricted \"Replay setup guide\" to debug/test builds."
            )
        ),
        ChangelogEntry(
            versionName = "0.1.0",
            releaseDate = "23 Dec 2026",
            newFeatures = listOf(
                "100% offline lending ledger built with Kotlin, Jetpack Compose, Material 3, and Room.",
                "Person-wise grouping on Home with tabular ledger table, Balance/NIL column, and Share balance summary.",
                "Partial repayments with per-entry selection and oldest-first auto-splitting.",
                "Local JSON and CSV backup/restore via Android Storage Access Framework.",
                "Optional daily WorkManager due-date notifications (permission requested only when enabled).",
                "Light/Dark/System themes with Material You dynamic color toggle and 7 supported currencies."
            ),
            fixes = listOf(
                "Keyboard-safe scrollable bottom sheets preventing clipped action buttons.",
                "Continuous green repayment progress bars with coral-red accents scoped strictly to overdue items."
            )
        )
    )

    val latest: ChangelogEntry
        get() = entries.first()

    /**
     * Pure JVM helper deciding whether to automatically display the "What's New" sheet on Home.
     * Keyed primarily by [lastSeenChangelogVersion], with fallback to versionCode/versionName
     * when upgrading from builds prior to `lastSeenChangelogVersion`.
     * Brand-new installs skip it because setup completes with the current version marked seen.
     */
    fun shouldShowWhatsNew(
        hasCompletedSetup: Boolean,
        currentVersionCode: Int,
        currentVersionName: String,
        lastSeenVersionCode: Int,
        lastSeenVersionName: String?,
        lastSeenChangelogVersion: String? = null
    ): Boolean {
        if (!hasCompletedSetup) return false
        if (currentVersionName.isNotBlank() && lastSeenChangelogVersion == currentVersionName) {
            return false
        }
        if (lastSeenChangelogVersion != null && lastSeenChangelogVersion != currentVersionName) {
            return true
        }
        return currentVersionCode > lastSeenVersionCode || currentVersionName != lastSeenVersionName
    }
}
