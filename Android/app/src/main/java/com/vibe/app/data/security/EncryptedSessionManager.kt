package com.vibe.app.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import io.github.jan.supabase.gotrue.SessionManager
import io.github.jan.supabase.gotrue.user.UserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString

class EncryptedSessionManager(private val context: Context) : SessionManager {

    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    private var cachedPrefs: SharedPreferences? = null

    private suspend fun getPrefs(): SharedPreferences = withContext(Dispatchers.IO) {
        mutex.withLock {
            cachedPrefs?.let { return@withLock it }

            val prefs = try {
                val masterKey = MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()

                EncryptedSharedPreferences.create(
                    context,
                    "supabase_session_secure",
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            } catch (e: Exception) {
                android.util.Log.e("EncryptedSessionManager", "Failed to initialize EncryptedSharedPreferences, falling back to standard SharedPreferences", e)
                try {
                    context.deleteSharedPreferences("supabase_session_secure")
                } catch (ex: Exception) {
                    // Ignore
                }
                context.getSharedPreferences("supabase_session_secure_fallback", Context.MODE_PRIVATE)
            }
            cachedPrefs = prefs
            prefs
        }
    }

    override suspend fun saveSession(session: UserSession) {
        try {
            val sessionJson = json.encodeToString(session)
            getPrefs().edit().putString(KEY_SESSION, sessionJson).apply()
        } catch (e: Exception) {
            android.util.Log.e("EncryptedSessionManager", "Failed to save session", e)
        }
    }

    override suspend fun loadSession(): UserSession? {
        return try {
            val prefs = getPrefs()
            val sessionJson = prefs.getString(KEY_SESSION, null) ?: return null
            json.decodeFromString<UserSession>(sessionJson)
        } catch (e: Exception) {
            android.util.Log.e("EncryptedSessionManager", "Failed to load session", e)
            null
        }
    }

    override suspend fun deleteSession() {
        try {
            getPrefs().edit().remove(KEY_SESSION).apply()
        } catch (e: Exception) {
            android.util.Log.e("EncryptedSessionManager", "Failed to delete session", e)
        }
    }

    companion object {
        private const val KEY_SESSION = "user_session"
    }
}
