package com.lentlog.app.ui.lock

import com.lentlog.app.ui.theme.LauncherIconManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockManagerTest {

    @Test
    fun shouldLockImmediatelyWhenEnabledAndNotSuppressed() {
        assertTrue(
            AppLockManager.shouldLockOnForeground(
                appLockEnabled = true,
                timeoutSeconds = 0,
                backgroundedAtElapsedMillis = 10_000L,
                nowElapsedMillis = 10_100L,
                wasSuppressed = false
            )
        )
        assertFalse(
            AppLockManager.shouldLockOnForeground(
                appLockEnabled = false,
                timeoutSeconds = 0,
                backgroundedAtElapsedMillis = 10_000L,
                nowElapsedMillis = 50_000L,
                wasSuppressed = false
            )
        )
    }

    @Test
    fun shouldRespectOneMinuteAndFiveMinuteTimeouts() {
        // 1 min timeout
        assertFalse(
            AppLockManager.shouldLockOnForeground(
                appLockEnabled = true,
                timeoutSeconds = 60,
                backgroundedAtElapsedMillis = 10_000L,
                nowElapsedMillis = 69_999L,
                wasSuppressed = false
            )
        )
        assertTrue(
            AppLockManager.shouldLockOnForeground(
                appLockEnabled = true,
                timeoutSeconds = 60,
                backgroundedAtElapsedMillis = 10_000L,
                nowElapsedMillis = 70_000L,
                wasSuppressed = false
            )
        )

        // 5 min timeout
        assertFalse(
            AppLockManager.shouldLockOnForeground(
                appLockEnabled = true,
                timeoutSeconds = 300,
                backgroundedAtElapsedMillis = 0L,
                nowElapsedMillis = 299_000L,
                wasSuppressed = false
            )
        )
        assertTrue(
            AppLockManager.shouldLockOnForeground(
                appLockEnabled = true,
                timeoutSeconds = 300,
                backgroundedAtElapsedMillis = 0L,
                nowElapsedMillis = 300_000L,
                wasSuppressed = false
            )
        )
    }

    @Test
    fun externalLaunchSuppressionPreventsBothIconSwapAndFalseRelock() {
        assertFalse(
            AppLockManager.shouldLockOnForeground(
                appLockEnabled = true,
                timeoutSeconds = 0,
                backgroundedAtElapsedMillis = 1_000L,
                nowElapsedMillis = 5_000L,
                wasSuppressed = true
            )
        )

        LauncherIconManager.clearSuppress()
        LauncherIconManager.suppressNextExternalLaunch()
        assertTrue(LauncherIconManager.consumeSuppressIconSwap())
        assertTrue(LauncherIconManager.consumeSuppressAppLock())
        assertFalse(LauncherIconManager.consumeSuppressIconSwap())
        assertFalse(LauncherIconManager.consumeSuppressAppLock())

        LauncherIconManager.suppressNextExternalLaunch()
        LauncherIconManager.clearSuppress()
        assertFalse(LauncherIconManager.consumeSuppressIconSwap())
        assertFalse(LauncherIconManager.consumeSuppressAppLock())
    }

    @Test
    fun shouldShowRecentsPrivacyMasksOnlyWhenAppLockEnabledOrLockedAndUnfocused() {
        // App lock off and unlocked -> never blur
        assertFalse(AppLockManager.shouldShowRecentsPrivacy(appLockEnabled = false, isLocked = false, hasWindowFocus = false))
        assertFalse(AppLockManager.shouldShowRecentsPrivacy(appLockEnabled = false, isLocked = false, hasWindowFocus = true))

        // App lock on and focused while unlocked -> never blur (keeps normal screenshots working)
        assertFalse(AppLockManager.shouldShowRecentsPrivacy(appLockEnabled = true, isLocked = false, hasWindowFocus = true))

        // App lock on and unfocused -> blur in Recents
        assertTrue(AppLockManager.shouldShowRecentsPrivacy(appLockEnabled = true, isLocked = false, hasWindowFocus = false))

        // Locked and unfocused -> blur in Recents
        assertTrue(AppLockManager.shouldShowRecentsPrivacy(appLockEnabled = true, isLocked = true, hasWindowFocus = false))
        assertTrue(AppLockManager.shouldShowRecentsPrivacy(appLockEnabled = false, isLocked = true, hasWindowFocus = false))

        // Locked and focused -> leave lock screen sharp so user can tap Unlock
        assertFalse(AppLockManager.shouldShowRecentsPrivacy(appLockEnabled = true, isLocked = true, hasWindowFocus = true))
    }
}
