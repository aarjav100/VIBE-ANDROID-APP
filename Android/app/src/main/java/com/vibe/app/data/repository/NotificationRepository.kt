package com.vibe.app.data.repository

import com.vibe.app.data.model.Notification
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationRepository @Inject constructor(
    private val client: SupabaseClient
) {
    private val postgrest = client.postgrest
    private val auth = client.auth

    suspend fun getNotifications(): Result<List<Notification>> {
        return try {
            val userId = auth.currentUserOrNull()?.id ?: throw Exception("Not authenticated")
            val notifications = postgrest.from("notifications")
                .select(Columns.raw("*, actor_profile:profiles!actor_id(*)")) {
                    filter { eq("user_id", userId) }
                    order("created_at", Order.DESCENDING)
                    limit(50)
                }
                .decodeList<Notification>()
            Result.success(notifications)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    suspend fun markAsRead(notificationId: String): Result<Unit> {
        return try {
            postgrest.from("notifications")
                .update(mapOf("read" to true)) {
                    filter { eq("id", notificationId) }
                }
            Result.success(Unit)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }
}
