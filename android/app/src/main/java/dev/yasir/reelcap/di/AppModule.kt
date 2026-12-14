package dev.yasir.reelcap.di

import android.content.Context
import androidx.room.Room
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.yasir.reelcap.data.db.AppDatabase
import dev.yasir.reelcap.data.db.BlockConfigDao
import dev.yasir.reelcap.data.db.BlockedAppDao
import dev.yasir.reelcap.data.db.BlockedDomainDao
import dev.yasir.reelcap.data.db.CooldownStateDao
import dev.yasir.reelcap.data.db.DailyUsageDao
import dev.yasir.reelcap.data.db.ReelSessionDao
import dev.yasir.reelcap.util.DeviceClock
import dev.yasir.reelcap.util.SystemDeviceClock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides @Singleton
    fun provideDatabase(@ApplicationContext ctx: Context): AppDatabase =
        Room.databaseBuilder(ctx, AppDatabase::class.java, AppDatabase.NAME).build()

    @Provides fun blockedAppDao(db: AppDatabase): BlockedAppDao = db.blockedAppDao()
    @Provides fun dailyUsageDao(db: AppDatabase): DailyUsageDao = db.dailyUsageDao()
    @Provides fun blockConfigDao(db: AppDatabase): BlockConfigDao = db.blockConfigDao()
    @Provides fun blockedDomainDao(db: AppDatabase): BlockedDomainDao = db.blockedDomainDao()
    @Provides fun reelSessionDao(db: AppDatabase): ReelSessionDao = db.reelSessionDao()
    @Provides fun cooldownStateDao(db: AppDatabase): CooldownStateDao = db.cooldownStateDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ClockModule {
    @Binds abstract fun bindDeviceClock(impl: SystemDeviceClock): DeviceClock
}
