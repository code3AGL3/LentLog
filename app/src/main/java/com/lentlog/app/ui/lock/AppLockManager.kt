package com.lentlog.app.ui.lock

import android.app.KeyguardManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

enum class AuthAvailability {
    READY,
    NONE_ENROLLED,
    UNAVAILABLE
}

enum class RootScreen {
    LOADING,
    LOCK,
    SETUP,
    HOME
}

object AppLockManager {

    @Volatile
    private var suppressAppLock: Boolean = false

    /**
     * Suppresses App Lock from falsely re-locking on the next `onStop()` when an in-app flow
     * opens an external system Activity or sheet (file picker, share sheet, permission prompt,
     * or biometric prompt).
     */
    fun suppressNextExternalLaunch() {
        suppressAppLock = true
    }

    /** Read-only check used by `onPause()` / `onUserLeaveHint()` without consuming the flag needed by `onStop()`. */
    fun isSuppressPending(): Boolean = suppressAppLock

    /** Returns true and clears the flag if the current `onStop()` came from an in-app external launch. */
    fun consumeSuppressAppLock(): Boolean {
        val shouldSuppress = suppressAppLock
        suppressAppLock = false
        return shouldSuppress
    }

    /** Clears any leftover suppression flag (e.g., on `onResume()` or failed Activity launch). */
    fun clearSuppress() {
        suppressAppLock = false
    }

    /**
     * Pure JVM root-destination resolver so cold-start gating never flashes Setup
     * before DataStore emits and never drops an unlocked user back into Setup.
     */
    fun resolveRootScreen(
        settingsLoaded: Boolean,
        hasCompletedSetup: Boolean,
        appLockEnabled: Boolean,
        isLocked: Boolean
    ): RootScreen {
        if (!settingsLoaded) return RootScreen.LOADING
        if (appLockEnabled && isLocked) return RootScreen.LOCK
        if (!hasCompletedSetup) return RootScreen.SETUP
        return RootScreen.HOME
    }

    /**
     * Pure JVM timeout evaluator so foreground re-lock behavior is fully unit-testable.
     */
    fun shouldLockOnForeground(
        appLockEnabled: Boolean,
        timeoutSeconds: Int,
        backgroundedAtElapsedMillis: Long?,
        nowElapsedMillis: Long,
        wasSuppressed: Boolean
    ): Boolean {
        if (!appLockEnabled) return false
        if (wasSuppressed) return false
        if (backgroundedAtElapsedMillis == null) return false
        if (timeoutSeconds <= 0) return true
        val elapsedMillis = (nowElapsedMillis - backgroundedAtElapsedMillis).coerceAtLeast(0L)
        return elapsedMillis >= timeoutSeconds * 1000L
    }

    /**
     * Pure JVM helper deciding whether Recents privacy masking should be active (API < 31 overlay).
     * Masks whenever leaving the app while App Lock is enabled or currently locked and
     * [blurInRecentsEnabled] is true, and clears as soon as the user returns while unlocked.
     */
    fun shouldShowRecentsPrivacy(
        appLockEnabled: Boolean,
        isLocked: Boolean,
        hasWindowFocus: Boolean,
        blurInRecentsEnabled: Boolean = true
    ): Boolean {
        if (!blurInRecentsEnabled) return false
        if (!appLockEnabled && !isLocked) return false
        return !hasWindowFocus
    }

    /**
     * Pure JVM helper deciding whether API 31+ blur should be applied to the unlocked root content.
     * Never blurs `AppLockScreen` (`isLocked == true`) since balances are already hidden and it
     * stays sharper behind `BiometricPrompt`, and disables blur when [blurInRecentsEnabled] is false.
     */
    fun shouldBlurUnlockedContent(
        appLockEnabled: Boolean,
        isLocked: Boolean,
        isWindowObscured: Boolean,
        blurInRecentsEnabled: Boolean = true
    ): Boolean {
        if (!blurInRecentsEnabled) return false
        return appLockEnabled && isWindowObscured && !isLocked
    }

    /**
     * Pure JVM helper for API 33+ `Activity.setRecentsScreenshotEnabled(...)`.
     * Tied strictly to [blurInRecentsEnabled] (independent of App Lock) so turning
     * Hide in Recents off allows sharp Recents previews even while App Lock is enabled,
     * and turning it on hides Recents previews even while App Lock is disabled.
     */
    fun shouldAllowRecentsScreenshot(blurInRecentsEnabled: Boolean): Boolean =
        !blurInRecentsEnabled

    /**
     * Keeps the main NavHost mounted across App Lock transitions once setup is complete so
     * unlocking restores the exact screen, scroll state, and back stack instead of resetting to Home.
     */
    fun shouldMountMainNavHost(
        settingsLoaded: Boolean,
        hasCompletedSetup: Boolean,
        rootScreen: RootScreen
    ): Boolean {
        if (!settingsLoaded || rootScreen == RootScreen.LOADING) return false
        return hasCompletedSetup || rootScreen == RootScreen.SETUP || rootScreen == RootScreen.HOME
    }

    /**
     * Ensures the automatic What's New modal only appears when unlocked on Home
     * (never over App Lock or during Setup).
     */
    fun shouldAllowWhatsNewModal(rootScreen: RootScreen): Boolean =
        rootScreen == RootScreen.HOME

    /**
     * Pure JVM helper deciding whether `isWindowObscured` may be cleared.
     * Clears only when the window has focus while resumed and no Back-exit transition is active.
     */
    fun shouldClearWindowObscured(
        hasWindowFocus: Boolean,
        isResumed: Boolean,
        isExitingToBackground: Boolean
    ): Boolean {
        return hasWindowFocus && isResumed && !isExitingToBackground
    }

    /**
     * Checks whether the device has a usable biometric or screen-lock credential enrolled.
     */
    fun checkAuthAvailability(context: Context): AuthAvailability {
        val biometricManager = BiometricManager.from(context)
        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isDeviceSecure = keyguardManager?.isDeviceSecure == true

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            when (
                biometricManager.canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            ) {
                BiometricManager.BIOMETRIC_SUCCESS -> AuthAvailability.READY
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                    if (isDeviceSecure) AuthAvailability.READY else AuthAvailability.NONE_ENROLLED
                else -> if (isDeviceSecure) AuthAvailability.READY else AuthAvailability.UNAVAILABLE
            }
        } else {
            // Avoid BIOMETRIC_STRONG | DEVICE_CREDENTIAL on API 29 and below.
            val weakResult = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            when {
                weakResult == BiometricManager.BIOMETRIC_SUCCESS || isDeviceSecure -> AuthAvailability.READY
                weakResult == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> AuthAvailability.NONE_ENROLLED
                else -> AuthAvailability.UNAVAILABLE
            }
        }
    }

    /**
     * Prompts the user using Android's system biometric / device credential dialog.
     * Suppresses false re-locks while the system sheet is active.
     * Returns `true` if the prompt was launched, or `false` if skipped because the Activity
     * was finishing, destroyed, or had already saved instance state.
     */
    fun authenticate(
        activity: FragmentActivity,
        title: String = "Unlock LentLog",
        subtitle: String = "Use fingerprint, face, or device PIN",
        onSuccess: () -> Unit,
        onErrorOrCancel: (message: String?) -> Unit
    ): Boolean {
        if (activity.isFinishing || activity.isDestroyed || activity.supportFragmentManager.isStateSaved) {
            return false
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                clearSuppress()
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                clearSuppress()
                val isUserCancel = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                    errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                    errorCode == BiometricPrompt.ERROR_CANCELED
                onErrorOrCancel(if (isUserCancel) null else errString.toString())
            }

            override fun onAuthenticationFailed() {
                // Keep prompt active so the user can retry without dismissing.
            }
        }

        val promptBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Never call setNegativeButtonText() together with DEVICE_CREDENTIAL.
            promptBuilder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else {
            @Suppress("DEPRECATION")
            promptBuilder.setDeviceCredentialAllowed(true)
        }

        suppressNextExternalLaunch()
        return try {
            BiometricPrompt(activity, executor, callback).authenticate(promptBuilder.build())
            true
        } catch (e: Exception) {
            clearSuppress()
            onErrorOrCancel(e.message ?: "Unable to start authentication.")
            true
        }
    }

    /**
     * Opens system biometric/security enrollment settings while suppressing false app lock on return.
     */
    fun openSecuritySettings(context: Context): Boolean {
        val enrollIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                putExtra(
                    Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }

        suppressNextExternalLaunch()
        return try {
            context.startActivity(enrollIntent)
            true
        } catch (_: ActivityNotFoundException) {
            try {
                context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                true
            } catch (_: Exception) {
                clearSuppress()
                false
            }
        } catch (_: Exception) {
            clearSuppress()
            false
        }
    }
}
