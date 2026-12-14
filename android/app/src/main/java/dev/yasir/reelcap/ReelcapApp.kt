package dev.yasir.reelcap

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import dev.yasir.reelcap.data.db.LimitsRepository
import dev.yasir.reelcap.util.Notifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class ReelcapApp : Application() {

    @Inject lateinit var repository: LimitsRepository

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
        appScope.launch { repository.seedIfEmpty() }
    }
}
