package dev.yasir.reelcap.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import dev.yasir.reelcap.flavor.FlavorFeatures

/** FULL FLAVOR ONLY. Restarts the fallback monitor after reboot or an app update. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> {
                runCatching { FlavorFeatures.onAppStarted(context) }
                    .onFailure { Log.w("BootReceiver", "restart failed: ${it.message}") }
            }
        }
    }
}
