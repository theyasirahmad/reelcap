package dev.yasir.reelcap.flavor

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.provider.Settings
import android.util.Log
import dev.yasir.reelcap.R
import dev.yasir.reelcap.admin.ReelcapDeviceAdminReceiver
import dev.yasir.reelcap.service.UsageMonitorService
import dev.yasir.reelcap.service.WatchdogWorker
import dev.yasir.reelcap.vpn.ReelcapVpnService

/**
 * Self-distributed build (GitHub Releases / F-Droid). Adds:
 *  - the on-device DNS filter (VpnService) for browsers;
 *  - optional Device Admin, which makes uninstalling take an extra step;
 *  - a foreground-service poll monitor with an overlay-permission lock screen,
 *    used only when the AccessibilityService is off.
 */
object FlavorFeatures {
    const val IS_SIDELOADED = true
    const val SUPPORTS_VPN = true
    const val SUPPORTS_DEVICE_ADMIN = true
    const val SUPPORTS_OVERLAY_FALLBACK = true

    private const val TAG = "FlavorFeatures"

    fun onAppStarted(context: Context) {
        runCatching { UsageMonitorService.start(context) }
            .onFailure { Log.w(TAG, "monitor not started: ${it.message}") }
        WatchdogWorker.schedule(context)
    }

    fun onDailyLimitReached(context: Context, vpnEnabled: Boolean) {
        if (vpnEnabled && VpnService.prepare(context) == null) {
            runCatching { ReelcapVpnService.start(context) }
                .onFailure { Log.w(TAG, "VPN not started: ${it.message}") }
        }
    }

    fun onVpnSettingChanged(context: Context, enabled: Boolean) {
        if (!enabled) runCatching { ReelcapVpnService.stop(context) }
    }

    fun vpnPrepareIntent(context: Context): Intent? = VpnService.prepare(context)

    fun isDeviceAdminActive(context: Context): Boolean =
        context.getSystemService(DevicePolicyManager::class.java)
            ?.isAdminActive(ComponentName(context, ReelcapDeviceAdminReceiver::class.java)) == true

    fun deviceAdminRequestIntent(context: Context): Intent? {
        if (isDeviceAdminActive(context)) return null
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, ComponentName(context, ReelcapDeviceAdminReceiver::class.java))
            putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, context.getString(R.string.device_admin_description))
        }
    }

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun overlayPermissionIntent(context: Context): Intent? =
        if (Settings.canDrawOverlays(context)) null
        else Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
}
