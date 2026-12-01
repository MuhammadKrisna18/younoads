package com.example.yoouutt.util

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.yoouutt.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GlobalCrashHandler private constructor(
    private val context: Context,
    private val defaultHandler: Thread.UncaughtExceptionHandler?
) : Thread.UncaughtExceptionHandler {

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        try {
            saveCrashLog(thread, throwable)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist crash log", e)
        } finally {
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    private fun saveCrashLog(thread: Thread, throwable: Throwable) {
        val stackTrace = StringWriter().apply {
            throwable.printStackTrace(PrintWriter(this))
        }.toString()

        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val report = buildString {
            appendLine("Timestamp: $timestamp")
            appendLine("App Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Android SDK: ${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Thread: ${thread.name}")
            appendLine("--- StackTrace ---")
            appendLine(stackTrace)
        }

        Log.e(TAG, report)

        val logDir = File(context.filesDir, "crash_logs")
        if (!logDir.exists()) {
            logDir.mkdirs()
        }
        val crashFile = File(logDir, "latest_crash.txt")
        crashFile.writeText(report)
    }

    companion object {
        private const val TAG = "GlobalCrashHandler"

        fun install(context: Context) {
            val current = Thread.getDefaultUncaughtExceptionHandler()
            if (current !is GlobalCrashHandler) {
                Thread.setDefaultUncaughtExceptionHandler(
                    GlobalCrashHandler(context.applicationContext, current)
                )
            }
        }
    }
}
