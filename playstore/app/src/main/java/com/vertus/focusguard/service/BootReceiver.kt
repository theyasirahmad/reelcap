package com.vertus.focusguard.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.vertus.focusguard.data.db.AppDatabase
import com.vertus.focusguard.data.db.FocusRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        Log.d("BootReceiver", "Boot/update received — restarting services")

        CoroutineScope(Dispatchers.IO).launch {
            val db     = AppDatabase.getInstance(context)
            val repo   = FocusRepository(db)
            val config = repo.getConfig()

            if (config.isActive) {
                UsageMonitorService.start(context)
                WatchdogWorker.schedule(context)
            }
        }
    }
}
