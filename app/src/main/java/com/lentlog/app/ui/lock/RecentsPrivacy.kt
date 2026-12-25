package com.lentlog.app.ui.lock

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.ViewTreeObserver
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider

/**
 * Tracks whether App Lock is currently enabled so separate-window overlays
 * (ModalBottomSheet, AlertDialog, DatePickerDialog) can protect their own windows in Recents.
 */
val LocalAppLockEnabled = compositionLocalOf { false }

/**
 * Protects a Compose Dialog / ModalBottomSheet window when App Lock is enabled so sensitive
 * overlay content cannot leak above the MainActivity blur in Recent Apps.
 *
 * - API 31+: applies [RenderEffect] blur to the dialog window's decorView only when it loses
 *   focus (keeping normal screenshots working while the dialog is unlocked and focused).
 * - API < 31: applies `FLAG_SECURE` temporarily while the overlay window is open and clears it
 *   on dispose (leaving MainActivity screenshots unaffected once closed).
 */
@Composable
fun ProtectOverlayWindow(enabled: Boolean = LocalAppLockEnabled.current) {
    val view = LocalView.current
    DisposableEffect(view, enabled) {
        if (!enabled) return@DisposableEffect onDispose {}
        val window = (view.parent as? DialogWindowProvider)?.window
            ?: return@DisposableEffect onDispose {}
        val decorView = window.decorView

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val blurEffect = RenderEffect.createBlurEffect(28f, 28f, Shader.TileMode.CLAMP)
            val listener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
                decorView.setRenderEffect(if (hasFocus) null else blurEffect)
            }
            if (!decorView.hasWindowFocus()) {
                decorView.setRenderEffect(blurEffect)
            }
            decorView.viewTreeObserver.addOnWindowFocusChangeListener(listener)
            onDispose {
                if (decorView.viewTreeObserver.isAlive) {
                    decorView.viewTreeObserver.removeOnWindowFocusChangeListener(listener)
                }
                decorView.setRenderEffect(null)
            }
        } else {
            val wasSecure = (window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
            if (!wasSecure) {
                window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            onDispose {
                if (!wasSecure) {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
        }
    }
}
