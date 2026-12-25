package com.lentlog.app.ui.lock

import org.junit.Assert.assertEquals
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
    fun externalLaunchSuppressionPreventsFalseRelock() {
        assertFalse(
            AppLockManager.shouldLockOnForeground(
                appLockEnabled = true,
                timeoutSeconds = 0,
                backgroundedAtElapsedMillis = 1_000L,
                nowElapsedMillis = 5_000L,
                wasSuppressed = true
            )
        )

        AppLockManager.clearSuppress()
        assertFalse(AppLockManager.isSuppressPending())
        AppLockManager.suppressNextExternalLaunch()
        assertTrue(AppLockManager.isSuppressPending())
        assertTrue(AppLockManager.consumeSuppressAppLock())
        assertFalse(AppLockManager.isSuppressPending())
        assertFalse(AppLockManager.consumeSuppressAppLock())

        AppLockManager.suppressNextExternalLaunch()
        AppLockManager.clearSuppress()
        assertFalse(AppLockManager.consumeSuppressAppLock())
    }

    @Test
    fun shouldShowRecentsPrivacyMasksOnlyWhenAppLockEnabledOrLockedAndUnfocused() {
        // App lock off and unlocked -> never blur
        assertFalse(AppLockManager.shouldShowRecentsPrivacy(appLockEnabled = false, isLocked = false, hasWindowFocus = false))
        assertFalse(AppLockManager.shouldShowRecentsPrivacy(appLockEnabled = false, isLocked = false, hasWindowFocus = true))

        // App lock on and focused while unlocked -> never blur (keeps normal screenshots working)
        assertFalse(AppLockManager.shouldShowRecentsPrivacy(appLockEnabled = true, isLocked = false, hasWindowFocus = true))

        // App lock on and unfocused -> blur in Recents when toggle is on
        assertTrue(AppLockManager.shouldShowRecentsPrivacy(appLockEnabled = true, isLocked = false, hasWindowFocus = false, blurInRecentsEnabled = true))

        // Toggle off -> never show legacy overlay even when unfocused or locked
        assertFalse(AppLockManager.shouldShowRecentsPrivacy(appLockEnabled = true, isLocked = false, hasWindowFocus = false, blurInRecentsEnabled = false))
        assertFalse(AppLockManager.shouldShowRecentsPrivacy(appLockEnabled = true, isLocked = true, hasWindowFocus = false, blurInRecentsEnabled = false))

        // Locked and unfocused -> blur in Recents
        assertTrue(AppLockManager.shouldShowRecentsPrivacy(appLockEnabled = true, isLocked = true, hasWindowFocus = false))
        assertTrue(AppLockManager.shouldShowRecentsPrivacy(appLockEnabled = false, isLocked = true, hasWindowFocus = false))

        // Locked and focused -> leave lock screen sharp so user can tap Unlock
        assertFalse(AppLockManager.shouldShowRecentsPrivacy(appLockEnabled = true, isLocked = true, hasWindowFocus = true))
    }

    @Test
    fun shouldBlurUnlockedContentOnlyWhenAppLockEnabledObscuredUnlockedAndToggleOn() {
        assertFalse(AppLockManager.shouldBlurUnlockedContent(appLockEnabled = false, isLocked = false, isWindowObscured = true))
        assertFalse(AppLockManager.shouldBlurUnlockedContent(appLockEnabled = true, isLocked = false, isWindowObscured = false))
        assertTrue(AppLockManager.shouldBlurUnlockedContent(appLockEnabled = true, isLocked = false, isWindowObscured = true, blurInRecentsEnabled = true))
        assertFalse(AppLockManager.shouldBlurUnlockedContent(appLockEnabled = true, isLocked = false, isWindowObscured = true, blurInRecentsEnabled = false))
        // Never blur AppLockScreen (even when BiometricPrompt obscures window focus)
        assertFalse(AppLockManager.shouldBlurUnlockedContent(appLockEnabled = true, isLocked = true, isWindowObscured = true))
        assertFalse(AppLockManager.shouldBlurUnlockedContent(appLockEnabled = true, isLocked = true, isWindowObscured = false))
    }

    @Test
    fun shouldAllowRecentsScreenshotMirrorsHideInRecentsToggle() {
        assertFalse(AppLockManager.shouldAllowRecentsScreenshot(blurInRecentsEnabled = true))
        assertTrue(AppLockManager.shouldAllowRecentsScreenshot(blurInRecentsEnabled = false))
    }

    @Test
    fun shouldClearWindowObscuredOnlyWhenFocusedResumedAndNotExiting() {
        assertTrue(AppLockManager.shouldClearWindowObscured(hasWindowFocus = true, isResumed = true, isExitingToBackground = false))
        assertFalse(AppLockManager.shouldClearWindowObscured(hasWindowFocus = false, isResumed = true, isExitingToBackground = false))
        assertFalse(AppLockManager.shouldClearWindowObscured(hasWindowFocus = true, isResumed = false, isExitingToBackground = false))
        assertFalse(AppLockManager.shouldClearWindowObscured(hasWindowFocus = true, isResumed = true, isExitingToBackground = true))
    }

    @Test
    fun resolveRootScreenFollowsColdStartLockSetupAndHomeOrder() {
        // Before DataStore's first emission -> never flash Setup or Home
        assertEquals(
            RootScreen.LOADING,
            AppLockManager.resolveRootScreen(
                settingsLoaded = false,
                hasCompletedSetup = false,
                appLockEnabled = false,
                isLocked = false
            )
        )

        // Fresh install after DataStore emits -> Setup
        assertEquals(
            RootScreen.SETUP,
            AppLockManager.resolveRootScreen(
                settingsLoaded = true,
                hasCompletedSetup = false,
                appLockEnabled = false,
                isLocked = false
            )
        )

        // After finishing setup and locking/unlocking -> ALWAYS Home, never back to Setup
        assertEquals(
            RootScreen.LOCK,
            AppLockManager.resolveRootScreen(
                settingsLoaded = true,
                hasCompletedSetup = true,
                appLockEnabled = true,
                isLocked = true
            )
        )
        assertEquals(
            RootScreen.HOME,
            AppLockManager.resolveRootScreen(
                settingsLoaded = true,
                hasCompletedSetup = true,
                appLockEnabled = true,
                isLocked = false
            )
        )
    }

    @Test
    fun shouldMountMainNavHostStaysMountedWhileLockedAfterSetup() {
        assertFalse(
            AppLockManager.shouldMountMainNavHost(
                settingsLoaded = false,
                hasCompletedSetup = true,
                rootScreen = RootScreen.LOCK
            )
        )
        assertFalse(
            AppLockManager.shouldMountMainNavHost(
                settingsLoaded = true,
                hasCompletedSetup = true,
                rootScreen = RootScreen.LOADING
            )
        )
        // Completed setup + locked -> KEEP NavHost mounted to preserve screen/back stack
        assertTrue(
            AppLockManager.shouldMountMainNavHost(
                settingsLoaded = true,
                hasCompletedSetup = true,
                rootScreen = RootScreen.LOCK
            )
        )
        assertTrue(
            AppLockManager.shouldMountMainNavHost(
                settingsLoaded = true,
                hasCompletedSetup = true,
                rootScreen = RootScreen.HOME
            )
        )
        // Before setup completes -> mount only for Setup/Home, never while locked
        assertTrue(
            AppLockManager.shouldMountMainNavHost(
                settingsLoaded = true,
                hasCompletedSetup = false,
                rootScreen = RootScreen.SETUP
            )
        )
        assertFalse(
            AppLockManager.shouldMountMainNavHost(
                settingsLoaded = true,
                hasCompletedSetup = false,
                rootScreen = RootScreen.LOCK
            )
        )
    }

    @Test
    fun shouldAllowWhatsNewModalOnlyWhenUnlockedOnHome() {
        assertFalse(AppLockManager.shouldAllowWhatsNewModal(RootScreen.LOADING))
        assertFalse(AppLockManager.shouldAllowWhatsNewModal(RootScreen.LOCK))
        assertFalse(AppLockManager.shouldAllowWhatsNewModal(RootScreen.SETUP))
        assertTrue(AppLockManager.shouldAllowWhatsNewModal(RootScreen.HOME))
    }
}
