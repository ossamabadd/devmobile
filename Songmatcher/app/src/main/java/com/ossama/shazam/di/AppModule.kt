package com.ossama.shazam.di

import android.content.Context
import com.ossama.shazam.audio.AudioRecorderHelper
import com.ossama.shazam.data.local.ShazamDatabase
import com.ossama.shazam.data.network.SupabaseClientProvider
import com.ossama.shazam.data.repository.DiscoveryRepository
import com.ossama.shazam.data.repository.ShazamRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideShazamDatabase(@ApplicationContext context: Context): ShazamDatabase {
        return ShazamDatabase.getInstance(context)
    }

    @Provides
    @Singleton
    fun provideShazamRepository(database: ShazamDatabase): ShazamRepository {
        return ShazamRepository(database)
    }

    @Provides
    @Singleton
    fun provideAudioRecorderHelper(@ApplicationContext context: Context): AudioRecorderHelper {
        return AudioRecorderHelper(context)
    }

    @Provides
    @Singleton
    fun provideLocationHelper(@ApplicationContext context: Context): com.ossama.shazam.location.LocationHelper {
        return com.ossama.shazam.location.LocationHelper(context)
    }

    // ── Supabase ──

    @Provides
    @Singleton
    fun provideSupabaseClient(): SupabaseClient {
        return SupabaseClientProvider.client
    }

    @Provides
    @Singleton
    fun provideDiscoveryRepository(supabaseClient: SupabaseClient): DiscoveryRepository {
        return DiscoveryRepository(supabaseClient)
    }
}
