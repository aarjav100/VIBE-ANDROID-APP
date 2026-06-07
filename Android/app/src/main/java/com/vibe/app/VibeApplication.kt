package com.vibe.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

import android.content.Intent
import android.util.Log
import com.vibe.app.ui.crash.CrashActivity
import java.io.PrintWriter
import java.io.StringWriter
import kotlin.system.exitProcess

@HiltAndroidApp
class VibeApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("VibeApplication", "Uncaught exception on thread: ${thread.name}", throwable)
            
            // Format Stack Trace
            val sw = StringWriter()
            val pw = PrintWriter(sw)
            throwable.printStackTrace(pw)
            val stackTraceString = sw.toString()
            val errorMessage = throwable.localizedMessage ?: throwable.message ?: "Unknown Error"

            try {
                val intent = Intent(this, CrashActivity::class.java).apply {
                    putExtra(CrashActivity.EXTRA_ERROR_TITLE, errorMessage)
                    putExtra(CrashActivity.EXTRA_ERROR_DETAILS, stackTraceString)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                startActivity(intent)
            } catch (e: Exception) {
                Log.e("VibeApplication", "Failed to launch CrashActivity", e)
            }

            // Terminate the crashed process cleanly
            exitProcess(1)
        }
    }
}
