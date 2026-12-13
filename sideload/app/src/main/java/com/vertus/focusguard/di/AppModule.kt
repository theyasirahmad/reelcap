package com.vertus.focusguard.di

import android.content.Context
import com.vertus.focusguard.data.db.AppDatabase
import com.vertus.focusguard.data.db.FocusRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides @Singleton
    fun provideDatabase(@ApplicationContext ctx: Context): AppDatabase =
        AppDatabase.getInstance(ctx)

    @Provides @Singleton
    fun provideRepository(db: AppDatabase): FocusRepository = FocusRepository(db)
}
