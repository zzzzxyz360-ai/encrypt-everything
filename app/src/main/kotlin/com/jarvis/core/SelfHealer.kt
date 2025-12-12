package com.jarvis.core

import android.app.Activity
import android.app.Service
import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.system.exitProcess

data class ErrorLog(
    val timestamp: Long = System.currentTimeMillis(),
    val errorType: String = "",
    val macroName: String = "",
    val errorMessage: String = "",
    val stackTrace: String = "",
    val resolutionTaken: String = ""
) {
    fun toJson(): String {
        return """
        {
            "timestamp": "$timestamp",
            "date": "${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(timestamp))}",
            "errorType": "$errorType",
            "macroName": "$macroName",
            "errorMessage": "$errorMessage",
            "stackTrace": "$stackTrace",
            "resolutionTaken": "$resolutionTaken"
        }
        """.trimIndent()
    }
}

class SelfHealer(private val context: Context) {
    companion object {
        private const val TAG = "SelfHealer"
        private const val STALL_TIMEOUT_MS = 10000L
        private const val MAX_RETRIES = 3
        private const val PREFS_NAME = "selfhealer_prefs"
        private const val KEY_ERROR_LOGS = "error_logs"
        private const val KEY_CRASH_COUNT = "crash_count"
        private const val KEY_LAST_CRASH_TIME = "last_crash_time"
        private const val NOTIFICATION_ID = 2001
        private const val CHANNEL_ID = "selfhealer_recovery_channel"
        private const val CHANNEL_NAME = "Self-Healer Recovery"

        @Volatile
        private var instance: SelfHealer? = null

        fun getInstance(context: Context): SelfHealer {
            return instance ?: synchronized(this) {
                instance ?: SelfHealer(context.applicationContext).also { instance = it }
            }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private var macroExecutionStartTime: Long = 0
    private var currentMacroName: String = ""
    private var retryCount: Int = 0
    private var stallDetectionRunnable: Runnable? = null

    init {
        setupUncaughtExceptionHandler()
        android.util.Log.i(TAG, "SelfHealer initialized")
    }

    private fun setupUncaughtExceptionHandler() {
        val defaultExceptionHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, exception ->
            android.util.Log.e(TAG, "Uncaught exception detected", exception)
            handleCrash(exception, thread)
            defaultExceptionHandler?.uncaughtException(thread, exception)
        }
    }

    fun startMacroExecution(macroName: String) {
        currentMacroName = macroName
        macroExecutionStartTime = System.currentTimeMillis()
        retryCount = 0
        startStallDetection()
        android.util.Log.i(TAG, "Macro execution started: $macroName")
    }

    fun endMacroExecution(macroName: String? = null) {
        val name = macroName ?: currentMacroName
        val duration = System.currentTimeMillis() - macroExecutionStartTime
        stopStallDetection()
        android.util.Log.i(TAG, "Macro execution ended: $name (duration: ${duration}ms)")
    }

    private fun startStallDetection() {
        stopStallDetection()
        stallDetectionRunnable = Runnable {
            val elapsed = System.currentTimeMillis() - macroExecutionStartTime
            if (elapsed > STALL_TIMEOUT_MS) {
                android.util.Log.w(TAG, "Stall detected for macro: $currentMacroName (${elapsed}ms)")
                triggerEmergencyReset(currentMacroName)
            }
        }
        handler.postDelayed(stallDetectionRunnable!!, STALL_TIMEOUT_MS)
    }

    private fun stopStallDetection() {
        stallDetectionRunnable?.let {
            handler.removeCallbacks(it)
            stallDetectionRunnable = null
        }
    }

    private fun triggerEmergencyReset(macroName: String) {
        android.util.Log.w(TAG, "Triggering emergency reset for: $macroName")

        if (retryCount >= MAX_RETRIES) {
            android.util.Log.e(TAG, "Max retries exceeded for: $macroName")
            logError(
                ErrorLog(
                    errorType = "STALL_DETECTION",
                    macroName = macroName,
                    errorMessage = "Macro exceeded 10 second timeout - max retries reached",
                    resolutionTaken = "FAILED_AFTER_3_RETRIES"
                )
            )
            return
        }

        retryCount++

        try {
            performEmergencyResetSequence()
            logError(
                ErrorLog(
                    errorType = "STALL_DETECTION",
                    macroName = macroName,
                    errorMessage = "Macro exceeded 10 second timeout",
                    resolutionTaken = "EMERGENCY_RESET_TRIGGERED_RETRY_$retryCount"
                )
            )

            handler.postDelayed({
                restartMacro(macroName)
            }, 1000L)
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Error during emergency reset: ${e.message}", e)
            logError(
                ErrorLog(
                    errorType = "EMERGENCY_RESET_FAILED",
                    macroName = macroName,
                    errorMessage = e.message ?: "Unknown error during reset",
                    stackTrace = e.stackTraceToString(),
                    resolutionTaken = "RESET_SEQUENCE_FAILED"
                )
            )
        }
    }

    private fun performEmergencyResetSequence() {
        android.util.Log.i(TAG, "Executing emergency reset sequence")

        try {
            pressGlobalHome()
            handler.postDelayed({
                pressGlobalRecents()
            }, 500L)

            handler.postDelayed({
                swipeUp()
            }, 1000L)
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Error in emergency reset sequence: ${e.message}", e)
            throw e
        }
    }

    private fun pressGlobalHome() {
        try {
            val intent = Intent(Intent.ACTION_MAIN)
            intent.addCategory(Intent.CATEGORY_HOME)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            context.startActivity(intent)
            android.util.Log.i(TAG, "Global home pressed")
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Error pressing home: ${e.message}")
        }
    }

    private fun pressGlobalRecents() {
        try {
            val intent = Intent()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                intent.action = Intent.ACTION_MAIN
                intent.addCategory(Intent.CATEGORY_HOME)
            } else {
                intent.action = "android.intent.action.RECENT_APPS"
            }
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            context.startActivity(intent)
            android.util.Log.i(TAG, "Global recents pressed")
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Error pressing recents: ${e.message}")
        }
    }

    private fun swipeUp() {
        try {
            val intent = Intent()
            intent.action = Intent.ACTION_CLOSE_SYSTEM_DIALOGS
            context.sendBroadcast(intent)
            android.util.Log.i(TAG, "Swipe up gesture performed (app close attempted)")
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Error performing swipe up: ${e.message}")
        }
    }

    private fun restartMacro(macroName: String) {
        try {
            android.util.Log.i(TAG, "Restarting macro: $macroName (attempt $retryCount/$MAX_RETRIES)")
            startMacroExecution(macroName)
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Error restarting macro: ${e.message}", e)
        }
    }

    private fun handleCrash(exception: Throwable, thread: Thread) {
        android.util.Log.e(TAG, "App crash detected in thread: ${thread.name}", exception)

        val crashCount = prefs.getInt(KEY_CRASH_COUNT, 0) + 1
        prefs.edit().putInt(KEY_CRASH_COUNT, crashCount).putLong(KEY_LAST_CRASH_TIME, System.currentTimeMillis()).apply()

        logError(
            ErrorLog(
                errorType = "CRASH",
                macroName = currentMacroName,
                errorMessage = exception.message ?: "Unknown crash",
                stackTrace = exception.stackTraceToString(),
                resolutionTaken = "SERVICE_RESTART_TRIGGERED"
            )
        )

        restartBackgroundService()

        notifyUserOfCrash(exception)
    }

    private fun restartBackgroundService() {
        try {
            android.util.Log.i(TAG, "Attempting to restart background service")
            val intent = Intent(context, context::class.java)
            intent.action = "com.jarvis.action.RESTART_SERVICE"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            android.util.Log.i(TAG, "Background service restart initiated")
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Error restarting background service: ${e.message}", e)
        }
    }

    private fun notifyUserOfCrash(exception: Throwable) {
        try {
            android.util.Log.i(TAG, "Notifying user of crash recovery")

            val errorMessage = "App crashed: ${exception.message}\nRecovery attempted automatically"
            val shortMessage = "Jarvis recovered from crash"

            val intent = Intent(Intent.ACTION_MAIN)
            intent.setPackage(context.packageName)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED

            try {
                val pendingIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    android.app.PendingIntent.getActivity(
                        context,
                        0,
                        intent,
                        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                    )
                } else {
                    android.app.PendingIntent.getActivity(
                        context,
                        0,
                        intent,
                        android.app.PendingIntent.FLAG_UPDATE_CURRENT
                    )
                }

                android.util.Log.d(TAG, "Crash notification would be shown: $shortMessage")
            } catch (e: Exception) {
                android.util.Log.e(TAG, "Error creating notification: ${e.message}")
            }
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Error notifying user: ${e.message}", e)
        }
    }

    fun logError(errorLog: ErrorLog) {
        try {
            val currentLogs = getErrorLogs().toMutableList()
            currentLogs.add(errorLog)

            val logsJson = currentLogs.map { it.toJson() }.joinToString(",\n", "[\n", "\n]")
            prefs.edit().putString(KEY_ERROR_LOGS, logsJson).apply()

            android.util.Log.i(
                TAG,
                "Error logged - Type: ${errorLog.errorType}, Macro: ${errorLog.macroName}, Resolution: ${errorLog.resolutionTaken}"
            )
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Error saving error log: ${e.message}", e)
        }
    }

    fun getErrorLogs(): List<ErrorLog> {
        return try {
            val logsJson = prefs.getString(KEY_ERROR_LOGS, "[]") ?: "[]"
            val errorLogs = mutableListOf<ErrorLog>()

            val regex = Regex(
                """"timestamp":\s*"(\d+)".*?"errorType":\s*"([^"]*)".*?"macroName":\s*"([^"]*)".*?"errorMessage":\s*"([^"]*)".*?"stackTrace":\s*"([^"]*)".*?"resolutionTaken":\s*"([^"]*)"""",
                RegexOption.DOT_MATCHES_ALL
            )

            regex.findAll(logsJson).forEach { matchResult ->
                try {
                    val (timestamp, type, macro, message, stackTrace, resolution) = matchResult.destructured
                    errorLogs.add(
                        ErrorLog(
                            timestamp = timestamp.toLongOrNull() ?: System.currentTimeMillis(),
                            errorType = type,
                            macroName = macro,
                            errorMessage = message,
                            stackTrace = stackTrace,
                            resolutionTaken = resolution
                        )
                    )
                } catch (e: Exception) {
                    android.util.Log.w(TAG, "Error parsing error log entry: ${e.message}")
                }
            }

            errorLogs
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Error retrieving error logs: ${e.message}", e)
            emptyList()
        }
    }

    fun clearErrorLogs() {
        try {
            prefs.edit().putString(KEY_ERROR_LOGS, "[]").apply()
            android.util.Log.i(TAG, "Error logs cleared")
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Error clearing logs: ${e.message}", e)
        }
    }

    fun checkAccessibilityServiceRunning(): Boolean {
        return try {
            val accessibilityManager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: ""

            val isRunning = enabledServices.contains(context.packageName)
            if (!isRunning) {
                android.util.Log.w(TAG, "Accessibility service not running")
                logError(
                    ErrorLog(
                        errorType = "ACCESSIBILITY_SERVICE_STOPPED",
                        errorMessage = "Accessibility service is not running",
                        resolutionTaken = "LOGGED_AND_ALERT_USER"
                    )
                )
            }
            isRunning
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Error checking accessibility service: ${e.message}", e)
            false
        }
    }

    fun verifyPermissions(): List<String> {
        val requiredPermissions = listOf(
            android.Manifest.permission.INTERNET,
            android.Manifest.permission.RECORD_AUDIO,
            android.Manifest.permission.READ_CONTACTS
        )

        val revokedPermissions = mutableListOf<String>()
        for (permission in requiredPermissions) {
            val result = ContextCompat.checkSelfPermission(context, permission)
            if (result != PackageManager.PERMISSION_GRANTED) {
                revokedPermissions.add(permission)
                android.util.Log.w(TAG, "Permission revoked: $permission")
                logError(
                    ErrorLog(
                        errorType = "PERMISSION_REVOKED",
                        errorMessage = "Permission revoked: $permission",
                        resolutionTaken = "LOGGED_AND_PERMISSION_TRACKING"
                    )
                )
            }
        }

        return revokedPermissions
    }

    fun checkBatteryOptimization(): Boolean {
        return try {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
            val isIgnoringBatteryOptimization = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                powerManager.isIgnoringBatteryOptimizations(context.packageName)
            } else {
                true
            }

            if (!isIgnoringBatteryOptimization) {
                android.util.Log.w(TAG, "App is in battery optimization (doze mode)")
                logError(
                    ErrorLog(
                        errorType = "BATTERY_OPTIMIZATION_ENABLED",
                        errorMessage = "App is affected by battery optimization/doze mode",
                        resolutionTaken = "LOGGED_AND_TRACKING"
                    )
                )
            }
            isIgnoringBatteryOptimization
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Error checking battery optimization: ${e.message}", e)
            true
        }
    }

    fun performResilienceCheck(): Map<String, Boolean> {
        return mapOf(
            "accessibility_service" to checkAccessibilityServiceRunning(),
            "permissions_valid" to verifyPermissions().isEmpty(),
            "battery_optimization" to checkBatteryOptimization()
        )
    }

    fun getCrashCount(): Int {
        return prefs.getInt(KEY_CRASH_COUNT, 0)
    }

    fun getLastCrashTime(): Long {
        return prefs.getLong(KEY_LAST_CRASH_TIME, 0)
    }

    fun resetCrashCount() {
        prefs.edit().putInt(KEY_CRASH_COUNT, 0).putLong(KEY_LAST_CRASH_TIME, 0).apply()
        android.util.Log.i(TAG, "Crash count reset")
    }

    fun destroy() {
        try {
            stopStallDetection()
            handler.removeCallbacksAndMessages(null)
            android.util.Log.i(TAG, "SelfHealer destroyed")
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Error during destroy: ${e.message}", e)
        }
    }
}
