package dev.yasir.reelcap.flavor

import android.content.Context
import android.content.Intent

/**
 * Google Play build. Everything runs through the AccessibilityService and
 * Usage access: no foreground service, no overlay permission, no VPN, no Device Admin.
 * The `full` flavor has an object with the same API.
 */
object FlavorFeatures {
    /** Installed from a file, so Android's "restricted settings" apply. */
    const val IS_SIDELOADED = false
    const val SUPPORTS_VPN = false
    const val SUPPORTS_DEVICE_ADMIN = false
    const val SUPPORTS_OVERLAY_FALLBACK = false

    fun onAppStarted(context: Context) = Unit
    fun onDailyLimitReached(context: Context, vpnEnabled: Boolean) = Unit
    fun onVpnSettingChanged(context: Context, enabled: Boolean) = Unit

    fun vpnPrepareIntent(context: Context): Intent? = null
    fun isDeviceAdminActive(context: Context): Boolean = false
    fun deviceAdminRequestIntent(context: Context): Intent? = null
    fun canDrawOverlays(context: Context): Boolean = true
    fun overlayPermissionIntent(context: Context): Intent? = null
}
