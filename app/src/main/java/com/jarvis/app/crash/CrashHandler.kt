package com.jarvis.app.crash

import android.content.Context
import android.util.Log
import java.io.File
import java.io.FileWriter
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.*

/**
 * Crash Handler - Global uncaught exception handler
 */
class CrashHandler private constructor(private val context: Context) : Thread.UncaughtExceptionHandler {

    companion object {
        private const val TAG = "CrashHandler"
        
        @Volatile
        private var INSTANCE: CrashHandler? = null
        
        fun getInstance(context: Context): CrashHandler {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: CrashHandler(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    private var defaultHandler: Thread.UncaughtExceptionHandler? = null

    /**
     * Initialize crash handler
     */
    fun initialize() {
        defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        
        // Create crash directory
        val crashDir = File(context.filesDir, "crashes")
        if (!crashDir.exists()) {
            crashDir.mkdirs()
        }
        
        Log.i(TAG, "Crash handler initialized")
    }

    override fun uncaughtException(thread: Thread, exception: Throwable) {
        Log.e(TAG, "Uncaught exception in thread: ${thread.name}", exception)
        
        try {
            // Log crash details
            logCrash(thread, exception)
            
            // Attempt to save application state
            saveApplicationState()
            
            // Notify any crash monitoring services
            notifyCrashMonitoring(exception)
            
            Log.i(TAG, "Crash handled successfully")
            
        } catch (handlingException: Exception) {
            Log.e(TAG, "Failed to handle crash properly", handlingException)
        } finally {
            // Always call default handler
            defaultHandler?.uncaughtException(thread, exception)
        }
    }

    /**
     * Log crash details to file
     */
    private fun logCrash(thread: Thread, exception: Throwable) {
        try {
            val crashDir = File(context.filesDir, "crashes")
            val crashFile = File(crashDir, "crash_${System.currentTimeMillis()}.log")
            
            FileWriter(crashFile).use { writer ->
                val stackTrace = getStackTrace(exception)
                
                writer.write("=== Jarvis Crash Report ===\n")
                writer.write("Timestamp: ${dateFormat.format(Date())}\n")
                writer.write("Thread: ${thread.name} (ID: ${thread.id})\n")
                writer.write("Thread Priority: ${thread.priority}\n")
                writer.write("Thread State: ${thread.state}\n")
                writer.write("Is Daemon: ${thread.isDaemon}\n")
                writer.write("\n=== Exception Details ===\n")
                writer.write("Exception Type: ${exception.javaClass.name}\n")
                writer.write("Exception Message: ${exception.message ?: "No message"}\n")
                writer.write("Stack Trace:\n$stackTrace")
                
                // Add root cause analysis
                var cause = exception.cause
                var causeLevel = 1
                while (cause != null) {
                    writer.write("\n=== Cause Level $causeLevel ===\n")
                    writer.write("Exception Type: ${cause.javaClass.name}\n")
                    writer.write("Exception Message: ${cause.message ?: "No message"}\n")
                    writer.write("Stack Trace:\n${getStackTrace(cause)}\n")
                    
                    cause = cause.cause
                    causeLevel++
                }
                
                // Add system information
                writer.write("\n=== System Information ===\n")
                writer.write("Android Version: ${android.os.Build.VERSION.RELEASE}\n")
                writer.write("Device Model: ${android.os.Build.MODEL}\n")
                writer.write("Manufacturer: ${android.os.Build.MANUFACTURER}\n")
                writer.write("App Version: ${getAppVersion()}\n")
                writer.write("Available Processors: ${Runtime.getRuntime().availableProcessors()}\n")
                writer.write("Max Memory: ${Runtime.getRuntime().maxMemory()}\n")
                writer.write("Total Memory: ${Runtime.getRuntime().totalMemory()}\n")
                writer.write("Free Memory: ${Runtime.getRuntime().freeMemory()}\n")
                
                // Add memory usage
                val runtime = Runtime.getRuntime()
                val usedMemory = runtime.totalMemory() - runtime.freeMemory()
                val memoryInfo = """
                    Memory Usage:
                    - Used: ${usedMemory / (1024 * 1024)} MB
                    - Total: ${runtime.totalMemory() / (1024 * 1024)} MB
                    - Max: ${runtime.maxMemory() / (1024 * 1024)} MB
                """.trimIndent()
                writer.write("\n$memoryInfo\n")
            }
            
            Log.i(TAG, "Crash logged to: ${crashFile.absolutePath}")
            
        } catch (logException: Exception) {
            Log.e(TAG, "Failed to log crash", logException)
        }
    }

    /**
     * Get stack trace as string
     */
    private fun getStackTrace(throwable: Throwable): String {
        val stringWriter = StringWriter()
        val printWriter = PrintWriter(stringWriter)
        throwable.printStackTrace(printWriter)
        return stringWriter.toString()
    }

    /**
     * Save current application state
     */
    private fun saveApplicationState() {
        try {
            val stateDir = File(context.filesDir, "state")
            if (!stateDir.exists()) {
                stateDir.mkdirs()
            }
            
            val stateFile = File(stateDir, "app_state_${System.currentTimeMillis()}.txt")
            
            FileWriter(stateFile).use { writer ->
                writer.write("=== Application State Save ===\n")
                writer.write("Timestamp: ${dateFormat.format(Date())}\n\n")
                
                // Save running services
                writer.write("Running Services:\n")
                writer.write("- KeepAliveService: ${isServiceRunning("KeepAliveService")}\n")
                writer.write("- AccessibilityService: ${isServiceRunning("JarvisAccessibilityService")}\n")
                
                // Save preferences (if accessible)
                writer.write("\nPreferences:\n")
                val sharedPrefs = context.getSharedPreferences("jarvis_prefs", Context.MODE_PRIVATE)
                sharedPrefs.all.forEach { (key, value) ->
                    writer.write("- $key: $value\n")
                }
                
                // Save current activity info (if accessible)
                writer.write("\nCurrent Activity: Unknown (not accessible from crash handler)\n")
            }
            
            Log.i(TAG, "Application state saved to: ${stateFile.absolutePath}")
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to save application state", exception)
        }
    }

    /**
     * Check if a service is running
     */
    private fun isServiceRunning(serviceName: String): Boolean {
        return try {
            // This is a simplified check - in real implementation,
            // we would use ActivityManager to check running services
            false // Placeholder
        } catch (exception: Exception) {
            false
        }
    }

    /**
     * Notify crash monitoring services
     */
    private fun notifyCrashMonitoring(exception: Throwable) {
        try {
            // In a real implementation, this could:
            // 1. Send crash report to analytics service
            // 2. Notify monitoring systems
            // 3. Trigger automated recovery
            
            Log.d(TAG, "Crash monitoring notified")
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to notify crash monitoring", exception)
        }
    }

    /**
     * Get app version name
     */
    private fun getAppVersion(): String {
        return try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            packageInfo.versionName
        } catch (exception: Exception) {
            "Unknown"
        }
    }

    /**
     * Get crash reports directory
     */
    fun getCrashReportsDirectory(): File {
        val crashDir = File(context.filesDir, "crashes")
        if (!crashDir.exists()) {
            crashDir.mkdirs()
        }
        return crashDir
    }

    /**
     * Get list of crash reports
     */
    fun getCrashReports(): List<File> {
        val crashDir = getCrashReportsDirectory()
        return crashDir.listFiles { file -> file.name.startsWith("crash_") && file.name.endsWith(".log") }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    /**
     * Clear old crash reports
     */
    fun clearOldCrashReports(maxAgeDays: Int = 7) {
        try {
            val cutoffTime = System.currentTimeMillis() - (maxAgeDays * 24 * 60 * 60 * 1000L)
            val crashReports = getCrashReports()
            
            var clearedCount = 0
            crashReports.forEach { file ->
                if (file.lastModified() < cutoffTime) {
                    if (file.delete()) {
                        clearedCount++
                    }
                }
            }
            
            Log.i(TAG, "Cleared $clearedCount old crash reports")
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to clear old crash reports", exception)
        }
    }
}