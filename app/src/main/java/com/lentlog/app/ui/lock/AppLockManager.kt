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
import com.lentlog.app.ui.theme.LauncherIconManager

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
     * Pure JVM helper deciding whether Recents privacy masking should be active.
     * Masks whenever the window loses focus while App Lock is enabled or currently locked,
     * and clears as soon as focus returns while unlocked.
     */
    fun shouldShowRecentsPrivacy(
        appLockEnabled: Boolean,
        isLocked: Boolean,
        hasWindowFocus: Boolean
    ): Boolean {
        if (!appLockEnabled && !isLocked) return false
        return !hasWindowFocus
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
     * Suppresses external-launch icon swaps and false re-locks while the system sheet is active.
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
                LauncherIconManager.clearSuppress()
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                LauncherIconManager.clearSuppress()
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

        LauncherIconManager.suppressNextExternalLaunch()
        return try {
            BiometricPrompt(activity, executor, callback).authenticate(promptBuilder.build())
            true
        } catch (e: Exception) {
            LauncherIconManager.clearSuppress()
            onErrorOrCancel(e.message ?: "Unable to start authentication.")
            true
        }
    }

    /**
     * Opens system biometric/security enrollment settings while suppressing icon swaps and app lock.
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

        LauncherIconManager.suppressNextExternalLaunch()
        return try {
            context.startActivity(enrollIntent)
            true
        } catch (_: ActivityNotFoundException) {
            try {
                context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                true
            } catch (_: Exception) {
                LauncherIconManager.clearSuppress()
                false
            }
        } catch (_: Exception) {
            LauncherIconManager.clearSuppress()
            false
        }
    }
}
