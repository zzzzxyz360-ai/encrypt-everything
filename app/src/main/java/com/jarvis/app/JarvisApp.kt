package com.jarvis.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import com.jarvis.app.database.JarvisDatabase
import com.jarvis.app.services.KeepAliveService
import com.jarvis.app.services.JarvisCoordinator
import com.jarvis.app.crash.CrashHandler
import com.jarvis.app.analytics.AnalyticsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Main Application singleton for Jarvis
 * Initializes all core components, database, services, and error handling
 */
class JarvisApp : Application() {

    companion object {
        private const val TAG = "JarvisApp"
        const val NOTIFICATION_CHANNEL_ID = "jarvis_service_channel"
    }

    // Application singleton instance
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Core components
    private lateinit var coordinator: JarvisCoordinator
    private lateinit var analyticsManager: AnalyticsManager
    private lateinit var crashHandler: CrashHandler
    
    // Database
    val database by lazy {
        JarvisDatabase.getInstance(this)
    }

    override fun onCreate() {
        super.onCreate()
        
        Log.i(TAG, "Initializing Jarvis Application...")
        
        try {
            // Initialize core components
            initializeCoreComponents()
            
            // Set up crash handler
            setupCrashHandler()
            
            // Initialize database
            initializeDatabase()
            
            // Set up notification channel for services
            createNotificationChannel()
            
            // Start KeepAlive service
            startKeepAliveService()
            
            // Initialize coordinator
            initializeCoordinator()
            
            // Configure logging and analytics
            configureAnalytics()
            
            Log.i(TAG, "Jarvis Application initialized successfully")
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to initialize Jarvis Application", exception)
            throw RuntimeException("Application initialization failed", exception)
        }
    }

    /**
     * Initialize core application components
     */
    private fun initializeCoreComponents() {
        coordinator = JarvisCoordinator.getInstance(this)
        analyticsManager = AnalyticsManager.getInstance(this)
        crashHandler = CrashHandler.getInstance(this)
    }

    /**
     * Set up global crash handler
     */
    private fun setupCrashHandler() {
        Thread.setDefaultUncaughtExceptionHandler(crashHandler)
        Log.d(TAG, "Global crash handler installed")
    }

    /**
     * Initialize Room database
     */
    private fun initializeDatabase() {
        applicationScope.launch {
            try {
                // Force database creation and any migrations
                database.userPreferencesDao()
                database.commandHistoryDao()
                database.serviceHealthDao()
                
                Log.d(TAG, "Database initialized successfully")
            } catch (exception: Exception) {
                Log.e(TAG, "Failed to initialize database", exception)
                analyticsManager.logEvent("database_init_failed", mapOf(
                    "error" to exception.message ?: "Unknown error"
                ))
            }
        }
    }

    /**
     * Create notification channel for services
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "Jarvis Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Jarvis background services and notifications"
            }
            
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
            
            Log.d(TAG, "Notification channel created")
        }
    }

    /**
     * Start KeepAlive service on app launch
     */
    private fun startKeepAliveService() {
        // Service will be started by the coordinator
        Log.d(TAG, "KeepAlive service will be managed by coordinator")
    }

    /**
     * Initialize the service coordinator
     */
    private fun initializeCoordinator() {
        coordinator.initialize()
        Log.d(TAG, "Service coordinator initialized")
    }

    /**
     * Configure logging and analytics
     */
    private fun configureAnalytics() {
        analyticsManager.initialize()
        
        // Log app launch
        analyticsManager.logEvent("app_launch", emptyMap())
        
        Log.d(TAG, "Analytics and logging configured")
    }

    /**
     * Get the service coordinator instance
     */
    fun getCoordinator(): JarvisCoordinator = coordinator

    /**
     * Get the analytics manager instance
     */
    fun getAnalyticsManager(): AnalyticsManager = analyticsManager

    /**
     * Get the crash handler instance
     */
    fun getCrashHandler(): CrashHandler = crashHandler

    override fun onTerminate() {
        super.onTerminate()
        Log.i(TAG, "Jarvis Application terminating...")
        
        // Clean up resources
        coordinator.shutdown()
        analyticsManager.shutdown()
        
        Log.i(TAG, "Jarvis Application terminated")
    }
}