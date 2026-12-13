package com.vertus.focusguard.service

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * SIDELOAD ONLY — Device Admin Receiver.
 *
 * When Device Admin is active, Android requires the user to
 * FIRST deactivate Device Admin in Settings before they can
 * uninstall the app. This adds a meaningful friction barrier.
 *
 * To activate: DevicePolicyManager.addUserRestriction() on first launch.
 * The user is shown the standard Android Device Admin consent dialog.
 *
 * To deactivate (if user really wants to uninstall):
 *   Settings → Security → Device Admin Apps → FocusGuard → Deactivate
 *   Then: Settings → Apps → FocusGuard → Uninstall
 *
 * That's 4-5 screens of navigation — enough friction to break impulse.
 */
class FocusDeviceAdminReceiver : DeviceAdminReceiver() {

    companion object {
        private const val TAG = "DeviceAdmin"
    }

    override fun onEnabled(context: Context, intent: Intent) {
        Log.d(TAG, "Device Admin enabled")
    }

    override fun onDisabled(context: Context, intent: Intent) {
        Log.d(TAG, "Device Admin disabled — app can now be uninstalled")
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "Disabling FocusGuard will remove all app blocking protections. " +
               "Are you sure you want to do this?"
    }
}
