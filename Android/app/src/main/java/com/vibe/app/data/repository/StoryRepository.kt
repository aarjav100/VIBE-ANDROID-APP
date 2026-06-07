package com.vibe.app.data.repository

import com.vibe.app.data.model.Story
import com.vibe.app.data.model.Profile
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StoryRepository @Inject constructor(
    private val client: SupabaseClient
) {
    private val postgrest = client.postgrest
    private val auth = client.auth
    private val storage = client.storage

    suspend fun getStories(): Result<List<Story>> {
        return try {
            val nowStr = Instant.now().toString()
            val stories = postgrest.from("stories")
                .select(Columns.raw("*, profile:profiles(*)")) {
                    filter { gt("expires_at", nowStr) }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<Story>()
            Result.success(stories)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    suspend fun getUserStories(userId: String): Result<List<Story>> {
        return try {
            val nowStr = Instant.now().toString()
            val stories = postgrest.from("stories")
                .select(Columns.raw("*, profile:profiles(*)")) {
                    filter { 
                        eq("user_id", userId)
                        gt("expires_at", nowStr)
                    }
                    order("created_at", Order.ASCENDING)
                }
                .decodeList<Story>()
            Result.success(stories)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    suspend fun createStory(mediaBytes: ByteArray, mediaType: String): Result<Story> {
        return try {
            val userId = auth.currentUserOrNull()?.id ?: throw Exception("Not authenticated")
            val timestamp = System.currentTimeMillis()
            val extension = if (mediaType == "video") "mp4" else "jpg"
            val fileName = "stories/${userId}_$timestamp.$extension"

            // Upload media
            val bucket = storage.from("media")
            bucket.upload(fileName, mediaBytes)
            val mediaUrl = bucket.publicUrl(fileName)

            // Create story (expires in 24 hours)
            val expiryStr = Instant.now().plusSeconds(24 * 3600).toString()
            val story = postgrest.from("stories")
                .insert(mapOf(
                    "user_id" to userId,
                    "media_url" to mediaUrl,
                    "media_type" to mediaType,
                    "expires_at" to expiryStr
                )) {
                    select(Columns.raw("*, profile:profiles(*)"))
                }
                .decodeSingle<Story>()
            Result.success(story)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    suspend fun markAsViewed(storyId: String): Result<Unit> {
        return try {
            val userId = auth.currentUserOrNull()?.id ?: throw Exception("Not authenticated")
            postgrest.from("story_views")
                .insert(mapOf(
                    "story_id" to storyId,
                    "viewer_id" to userId
                ))
            Result.success(Unit)
        } catch (e: Throwable) {
            // Ignore if already viewed
            Result.success(Unit)
        }
    }

    suspend fun deleteStory(storyId: String): Result<Unit> {
        return try {
            val userId = auth.currentUserOrNull()?.id ?: throw Exception("Not authenticated")
            postgrest.from("stories")
                .delete {
                    filter {
                        eq("id", storyId)
                        eq("user_id", userId)
                    }
                }
            Result.success(Unit)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }
}
