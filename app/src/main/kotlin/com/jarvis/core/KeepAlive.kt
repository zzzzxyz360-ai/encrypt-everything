package com.jarvis.core

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

class KeepAlive : Service() {

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "jarvis_voice_assistant"
        private const val CHANNEL_NAME = "Voice Assistant Service"
        private const val PREFS_NAME = "jarvis_prefs"
        private const val KEY_BATTERY_OPT_CHECKED = "battery_optimization_checked"
        
        private const val PERMISSION_RECORD_AUDIO = android.Manifest.permission.RECORD_AUDIO
        private const val PERMISSION_READ_CONTACTS = android.Manifest.permission.READ_CONTACTS
        private const val PERMISSION_GET_ACCOUNTS = android.Manifest.permission.GET_ACCOUNTS
        private const val PERMISSION_INTERNET = android.Manifest.permission.INTERNET
        private const val PERMISSION_WAKE_LOCK = android.Manifest.permission.WAKE_LOCK
        
        private var wakeLock: PowerManager.WakeLock? = null
    }

    private lateinit var notificationManager: NotificationManager
    private lateinit var powerManager: PowerManager
    private lateinit var alarmManager: AlarmManager

    override fun onCreate() {
        super.onCreate()
        
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())
        
        checkAllPermissions()
        checkBatteryOptimization()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onDestroy() {
        super.onDestroy()
        releaseWakeLock()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Keeps the voice assistant running in the background"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val notificationBuilder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationCompat.Builder(this, CHANNEL_ID)
        } else {
            NotificationCompat.Builder(this)
        }

        return notificationBuilder
            .setContentTitle("Voice Assistant Running")
            .setContentText("Jarvis is listening and ready to assist")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    private fun checkAllPermissions() {
        val requiredPermissions = mutableListOf<String>()
        
        if (!isPermissionGranted(PERMISSION_RECORD_AUDIO)) {
            requiredPermissions.add("RECORD_AUDIO")
        }
        
        if (!isPermissionGranted(PERMISSION_READ_CONTACTS)) {
            requiredPermissions.add("READ_CONTACTS")
        }
        
        if (!isPermissionGranted(PERMISSION_GET_ACCOUNTS)) {
            requiredPermissions.add("GET_ACCOUNTS")
        }
        
        if (!isPermissionGranted(PERMISSION_INTERNET)) {
            requiredPermissions.add("INTERNET")
        }
        
        if (!isPermissionGranted(PERMISSION_WAKE_LOCK)) {
            requiredPermissions.add("WAKE_LOCK")
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                requiredPermissions.add("SCHEDULE_EXACT_ALARM")
            }
        }
        
        if (!isAccessibilityServiceEnabled()) {
            requiredPermissions.add("BIND_ACCESSIBILITY_SERVICE")
        }
        
        if (requiredPermissions.isNotEmpty()) {
            android.util.Log.w("KeepAlive", "Missing permissions: ${requiredPermissions.joinToString(", ")}")
        } else {
            android.util.Log.i("KeepAlive", "All permissions granted")
        }
    }

    private fun isPermissionGranted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        var accessibilityEnabled = 0
        try {
            accessibilityEnabled = Settings.Secure.getInt(
                contentResolver,
                Settings.Secure.ACCESSIBILITY_ENABLED
            )
        } catch (e: Settings.SettingNotFoundException) {
            android.util.Log.e("KeepAlive", "Error finding accessibility setting: ${e.message}")
        }
        
        if (accessibilityEnabled == 1) {
            val service = "${packageName}/com.jarvis.core.JarvisAccessibilityService"
            val settingValue = Settings.Secure.getString(
                contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
            if (settingValue != null) {
                return settingValue.contains(service)
            }
        }
        
        return false
    }

    private fun checkBatteryOptimization() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val alreadyChecked = prefs.getBoolean(KEY_BATTERY_OPT_CHECKED, false)
            
            if (!powerManager.isIgnoringBatteryOptimizations(packageName)) {
                if (!alreadyChecked) {
                    requestBatteryOptimizationExemption()
                    prefs.edit().putBoolean(KEY_BATTERY_OPT_CHECKED, true).apply()
                }
            } else {
                android.util.Log.i("KeepAlive", "Battery optimization already bypassed")
            }
        }
    }

    private fun requestBatteryOptimizationExemption() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = android.net.Uri.parse("package:$packageName")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
                android.util.Log.i("KeepAlive", "Requesting battery optimization exemption")
            } catch (e: Exception) {
                android.util.Log.e("KeepAlive", "Error requesting battery optimization: ${e.message}")
            }
        }
    }

    fun scheduleExactAlarm(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                android.util.Log.w("KeepAlive", "Cannot schedule exact alarms - permission not granted")
                try {
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(intent)
                } catch (e: Exception) {
                    android.util.Log.e("KeepAlive", "Error requesting exact alarm permission: ${e.message}")
                }
                return
            }
        }
        
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
                android.util.Log.i("KeepAlive", "Exact alarm scheduled for $triggerAtMillis")
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (e: Exception) {
            android.util.Log.e("KeepAlive", "Error scheduling alarm: ${e.message}")
        }
    }

    fun cancelAlarm(pendingIntent: PendingIntent) {
        try {
            alarmManager.cancel(pendingIntent)
            android.util.Log.i("KeepAlive", "Alarm cancelled")
        } catch (e: Exception) {
            android.util.Log.e("KeepAlive", "Error cancelling alarm: ${e.message}")
        }
    }

    fun acquireWakeLock(tag: String, timeout: Long = 60000L) {
        try {
            releaseWakeLock()
            
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "Jarvis::$tag"
            ).apply {
                acquire(timeout)
            }
            android.util.Log.i("KeepAlive", "WakeLock acquired: $tag (timeout: ${timeout}ms)")
        } catch (e: Exception) {
            android.util.Log.e("KeepAlive", "Error acquiring WakeLock: ${e.message}")
        }
    }

    fun releaseWakeLock() {
        try {
            wakeLock?.let {
                if (it.isHeld) {
                    it.release()
                    android.util.Log.i("KeepAlive", "WakeLock released")
                }
            }
            wakeLock = null
        } catch (e: Exception) {
            android.util.Log.e("KeepAlive", "Error releasing WakeLock: ${e.message}")
        }
    }

    fun executeWithWakeLock(tag: String, timeout: Long = 30000L, block: () -> Unit) {
        try {
            acquireWakeLock(tag, timeout)
            block()
        } finally {
            releaseWakeLock()
        }
    }
}
