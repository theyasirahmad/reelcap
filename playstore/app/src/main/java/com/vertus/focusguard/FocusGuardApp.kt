package com.vertus.focusguard

import android.app.Application
import com.vertus.focusguard.data.db.AppDatabase
import com.vertus.focusguard.data.db.FocusRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class FocusGuardApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Seed DB on first launch
        appScope.launch {
            val db   = AppDatabase.getInstance(this@FocusGuardApp)
            val repo = FocusRepository(db)
            repo.seedIfEmpty()
        }
    }
}
