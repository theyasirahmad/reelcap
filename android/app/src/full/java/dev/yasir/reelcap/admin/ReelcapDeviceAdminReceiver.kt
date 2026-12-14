package dev.yasir.reelcap.admin

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import dev.yasir.reelcap.R

/**
 * FULL FLAVOR ONLY. Optional, off by default.
 *
 * While Device Admin is active, Android makes the user deactivate it in
 * Settings before uninstalling. That extra step breaks impulse uninstalls. The app
 * declares no admin policies: it never locks, wipes or otherwise controls the
 * device.
 */
class ReelcapDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence =
        context.getString(R.string.device_admin_disable_warning)
}
