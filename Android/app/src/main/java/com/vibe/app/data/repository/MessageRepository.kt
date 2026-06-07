package com.vibe.app.data.repository

import com.vibe.app.data.model.Message
import com.vibe.app.data.model.Profile
import com.vibe.app.data.model.Conversation
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MessageRepository @Inject constructor(
    private val client: SupabaseClient
) {
    private val postgrest = client.postgrest
    private val auth = client.auth
    private val realtime = client.realtime

    suspend fun getConversations(): Result<List<Conversation>> {
        return try {
            val userId = auth.currentUserOrNull()?.id ?: throw Exception("Not authenticated")
            
            // Get all messages involving current user
            val messages = postgrest.from("messages")
                .select(Columns.raw("*, sender_profile:profiles!sender_id(*), receiver_profile:profiles!receiver_id(*)")) {
                    filter {
                        or {
                            eq("sender_id", userId)
                            eq("receiver_id", userId)
                        }
                    }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<Message>()

            // Group by conversation partner
            val conversationMap = mutableMapOf<String, Conversation>()
            for (message in messages) {
                val partnerId = if (message.senderId == userId) message.receiverId else message.senderId
                val partnerProfile = if (message.senderId == userId) message.receiverProfile else message.senderProfile
                
                if (partnerProfile != null && !conversationMap.containsKey(partnerId)) {
                    val unreadCount = messages.count { 
                        it.senderId == partnerId && it.readAt == null 
                    }
                    conversationMap[partnerId] = Conversation(
                        partnerId = partnerId,
                        partnerProfile = partnerProfile,
                        lastMessage = message,
                        unreadCount = unreadCount
                    )
                }
            }
            
            Result.success(conversationMap.values.toList())
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    suspend fun getMessages(partnerId: String): Result<List<Message>> {
        return try {
            val userId = auth.currentUserOrNull()?.id ?: throw Exception("Not authenticated")
            
            val messages = postgrest.from("messages")
                .select(Columns.raw("*, sender_profile:profiles!sender_id(*), receiver_profile:profiles!receiver_id(*)")) {
                    filter {
                        or {
                            and {
                                eq("sender_id", userId)
                                eq("receiver_id", partnerId)
                            }
                            and {
                                eq("sender_id", partnerId)
                                eq("receiver_id", userId)
                            }
                        }
                    }
                    order("created_at", Order.ASCENDING)
                }
                .decodeList<Message>()
            Result.success(messages)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    suspend fun sendMessage(receiverId: String, content: String): Result<Message> {
        return try {
            val userId = auth.currentUserOrNull()?.id ?: throw Exception("Not authenticated")
            
            val message = postgrest.from("messages")
                .insert(mapOf(
                    "sender_id" to userId,
                    "receiver_id" to receiverId,
                    "content" to content
                )) {
                    select(Columns.raw("*, sender_profile:profiles!sender_id(*), receiver_profile:profiles!receiver_id(*)"))
                }
                .decodeSingle<Message>()
            Result.success(message)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    suspend fun markAsRead(messageId: String): Result<Unit> {
        return try {
            postgrest.from("messages")
                .update(mapOf("read_at" to "now()")) {
                    filter { eq("id", messageId) }
                }
            Result.success(Unit)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    fun getCurrentUserId(): String? = auth.currentUserOrNull()?.id

    suspend fun subscribeToMessages(partnerId: String): Flow<Message> {
        val userId = auth.currentUserOrNull()?.id ?: throw Exception("Not authenticated")
        val channel = realtime.channel("chat_$partnerId")
        
        val flow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "messages"
        }
        
        channel.subscribe()
        
        val json = Json { ignoreUnknownKeys = true }
        
        return flow.mapNotNull { action ->
            if (action is PostgresAction.Insert) {
                try {
                    val message = json.decodeFromJsonElement<Message>(action.record)
                    if ((message.senderId == userId && message.receiverId == partnerId) ||
                        (message.senderId == partnerId && message.receiverId == userId)) {
                        message
                    } else {
                        null
                    }
                } catch (e: Exception) {
                    null
                }
            } else {
                null
            }
        }
    }
}
