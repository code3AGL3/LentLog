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
            versionName = "0.1.8-test.3",
            releaseDate = "25 Dec 2026",
            newFeatures = listOf(
                "Upgraded card separation across Light, Dark, and AMOLED with stronger surface contrast and crisp 1dp hairline borders.",
                "Added AMOLED pure-black theme mode in Settings → Appearance and Setup (keeps dynamic wallpaper accents when Dynamic color is enabled).",
                "Added a shared 7-swatch Accent color picker (Blue, Emerald, Teal, Violet, Amber, Coral, Mono) that automatically switches off Dynamic color when tapped."
            )
        ),
        ChangelogEntry(
            versionName = "0.1.8-test.2",
            releaseDate = "25 Dec 2026",
            newFeatures = listOf(
                "Moved polite reminder out of the Share menu into a slim, clearly labeled button inside the top balance card (\"Send polite reminder\", \"Send balance note\", or \"Send thank-you note\")."
            ),
            fixes = listOf(
                "Removed the contact name picker from Add / Edit Entry."
            )
        ),
        ChangelogEntry(
            versionName = "0.1.8-test.1",
            releaseDate = "25 Dec 2026",
            newFeatures = listOf(
                "Polite reminder templates (Friendly, Short, Formal) inside the person ledger Share menu — direction-aware, editable, with Copy and Share actions.",
                "Contact name picker button on Add / Edit Entry using Android's system contact picker with zero READ_CONTACTS permission."
            )
        ),
        ChangelogEntry(
            versionName = "0.1.7",
            releaseDate = "25 Dec 2026",
            newFeatures = listOf(
                "Offline error log viewer in Settings (local-only crash and error logs with copy, share, and clear — no names, remarks, or amounts stored).",
                "Search by remark or amount (with subtle match hints on person cards) and due-date quick chips (+7d, +15d, +30d, +1 month).",
                "Number format toggle (Auto, Indian, International) applied across screens, share text, PDF statements, and notifications.",
                "Hide in Recents privacy toggle in Settings → Security (hides balances in Recent Apps while keeping normal and long screenshots allowed)."
            ),
            fixes = listOf(
                "Replaced the cramped ledger table with readable, equal-height stacked entry cards (no text clipping on large amounts, full due dates, or long remarks) and a clearly distinct SUMMARY card.",
                "Fixed the mixed All-tab summary footer to show separate Lent and Borrowed totals and net balance instead of summing both directions together.",
                "Fixed App Lock returning to Home instead of the last open screen (ledger, settings, etc.) after unlocking.",
                "Prevented Recents privacy hiding from blurring long/scrolling screenshots."
            )
        ),
        ChangelogEntry(
            versionName = "0.1.4",
            releaseDate = "25 Dec 2026",
            newFeatures = listOf(
                "Two-way tracking for both \"I Lent\" and \"I Borrowed\" entries with net balances, direction-scoped repayments, and seamless v0.1.0/v0.1.1 backup restore.",
                "One-tap offline PDF statements per person (multi-page A4 with Share PDF, Save PDF copy, and text summary).",
                "Optional App Lock (biometric or device PIN) with Immediately, 1 min, or 5 min auto-lock timeout and Recent Apps privacy blur (including Back-exit blur on Android 12+ and privacy overlay on older versions).",
                "Permanent dark app icon with smooth in-app Light, Dark, and System theme switching.",
                "Update-only \"What's New\" summary on Home and full Changelog history in Settings."
            ),
            fixes = listOf(
                "Removed dynamic launcher-icon switching so changing themes no longer drops LentLog from Recent Apps.",
                "Fixed pressing or swiping Back from Home leaving LentLog unblurred in Recent Apps when App Lock is enabled.",
                "Fixed file-picker and export crashes, including Save PDF and Import/Restore backup stability.",
                "Smoothed Home-to-ledger screen transitions and prevented false App Lock re-locks during file pickers, share sheets, and permission prompts.",
                "Hardened startup state gating so reopening or unlocking never flashes Setup or skips App Lock."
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
