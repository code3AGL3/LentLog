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
}
