package com.vibe.app.di

import android.content.Context
import com.vibe.app.BuildConfig
import com.vibe.app.data.repository.AuthRepository
import com.vibe.app.data.repository.PostRepository
import com.vibe.app.data.repository.ProfileRepository
import com.vibe.app.data.repository.StoryRepository
import com.vibe.app.data.repository.MessageRepository
import com.vibe.app.data.repository.NotificationRepository
import com.vibe.app.data.security.EncryptedSessionManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.gotrue.FlowType
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideSupabaseClient(@ApplicationContext context: Context): SupabaseClient {
        return createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_ANON_KEY
        ) {
            install(Auth) {
                flowType = FlowType.PKCE
                scheme = "vibe"
                host = "callback"
                sessionManager = EncryptedSessionManager(context)
            }
            install(Postgrest)
            install(Realtime)
            install(Storage)
        }
    }

    @Provides
    @Singleton
    fun provideAuthRepository(client: SupabaseClient): AuthRepository = AuthRepository(client)

    @Provides
    @Singleton
    fun providePostRepository(client: SupabaseClient): PostRepository = PostRepository(client)

    @Provides
    @Singleton
    fun provideProfileRepository(client: SupabaseClient): ProfileRepository = ProfileRepository(client)

    @Provides
    @Singleton
    fun provideStoryRepository(client: SupabaseClient): StoryRepository = StoryRepository(client)

    @Provides
    @Singleton
    fun provideMessageRepository(client: SupabaseClient): MessageRepository = MessageRepository(client)

    @Provides
    @Singleton
    fun provideNotificationRepository(client: SupabaseClient): NotificationRepository = NotificationRepository(client)
}
