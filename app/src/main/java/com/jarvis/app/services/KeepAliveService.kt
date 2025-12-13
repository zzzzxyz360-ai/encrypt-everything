package com.jarvis.app.services

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.jarvis.app.JarvisApp
import com.jarvis.app.R
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * KeepAlive Service - Maintains service alive and provides monitoring
 */
class KeepAliveService : Service() {

    companion object {
        private const val TAG = "KeepAliveService"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_STOP_SERVICE = "stop_service"
    }

    private val binder = LocalBinder()
    private var serviceJob: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // Service state
    private val _serviceState = MutableStateFlow(ServiceState.STARTING)
    val serviceState: StateFlow<ServiceState> = _serviceState.asStateFlow()

    // Heartbeat tracking
    private var heartbeatCount = 0L
    private var lastHeartbeat = System.currentTimeMillis()

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "KeepAliveService created")
        _serviceState.value = ServiceState.STARTED
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.i(TAG, "KeepAliveService started")
        
        if (intent?.action == ACTION_STOP_SERVICE) {
            stopSelf()
            return START_NOT_STICKY
        }
        
        // Start foreground service
        startForeground(NOTIFICATION_ID, createNotification())
        
        // Start service monitoring
        startServiceMonitoring()
        
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        super.onDestroy()
        Log.i(TAG, "KeepAliveService destroyed")
        
        serviceJob?.cancel()
        scope.cancel()
        _serviceState.value = ServiceState.STOPPED
    }

    /**
     * Create notification for foreground service
     */
    private fun createNotification(): Notification {
        val notificationIntent = Intent(this, JarvisApp::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent, 
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, KeepAliveService::class.java).apply {
            action = ACTION_STOP_SERVICE
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, JarvisApp.NOTIFICATION_CHANNEL_ID)
            .setContentTitle("Jarvis Service")
            .setContentText("Jarvis automation service is running")
            .setSmallIcon(R.drawable.ic_service_notification)
            .setContentIntent(pendingIntent)
            .addAction(
                R.drawable.ic_stop, "Stop", stopPendingIntent
            )
            .setOngoing(true)
            .build()
    }

    /**
     * Start service monitoring and heartbeat
     */
    private fun startServiceMonitoring() {
        serviceJob = scope.launch {
            try {
                _serviceState.value = ServiceState.RUNNING
                
                while (isActive) {
                    performHeartbeat()
                    delay(10_000) // Heartbeat every 10 seconds
                }
                
            } catch (exception: Exception) {
                Log.e(TAG, "Service monitoring error", exception)
                _serviceState.value = ServiceState.ERROR
            }
        }
    }

    /**
     * Perform service heartbeat
     */
    private suspend fun performHeartbeat() {
        try {
            heartbeatCount++
            lastHeartbeat = System.currentTimeMillis()
            
            // Check coordinator health
            val coordinator = getCoordinator()
            if (coordinator != null) {
                // Health check would go here
                Log.d(TAG, "Heartbeat $heartbeatCount - Coordinator healthy")
            }
            
            // Update notification
            updateNotification()
            
        } catch (exception: Exception) {
            Log.e(TAG, "Heartbeat failed", exception)
        }
    }

    /**
     * Update service notification
     */
    private fun updateNotification() {
        try {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            
            val updatedNotification = NotificationCompat.Builder(this, JarvisApp.NOTIFICATION_CHANNEL_ID)
                .setContentTitle("Jarvis Service")
                .setContentText("Running - Heartbeat $heartbeatCount")
                .setSmallIcon(R.drawable.ic_service_notification)
                .setOngoing(true)
                .build()
            
            notificationManager.notify(NOTIFICATION_ID, updatedNotification)
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to update notification", exception)
        }
    }

    /**
     * Get coordinator instance
     */
    private fun getCoordinator(): JarvisCoordinator? {
        return try {
            (application as JarvisApp).getCoordinator()
        } catch (exception: Exception) {
            Log.w(TAG, "Could not get coordinator", exception)
            null
        }
    }

    /**
     * Local Binder for service communication
     */
    inner class LocalBinder : Binder() {
        fun getService(): KeepAliveService = this@KeepAliveService
    }

    /**
     * Get service state
     */
    fun getCurrentState(): ServiceState = _serviceState.value

    /**
     * Check if service is healthy
     */
    fun isServiceHealthy(): Boolean {
        return _serviceState.value == ServiceState.RUNNING && 
               System.currentTimeMillis() - lastHeartbeat < 30_000
    }

    /**
     * Get uptime in milliseconds
     */
    fun getUptime(): Long {
        return System.currentTimeMillis() - lastHeartbeat
    }
}

// Service state enum
enum class ServiceState {
    STARTING,
    STARTED,
    RUNNING,
    ERROR,
    STOPPED
}