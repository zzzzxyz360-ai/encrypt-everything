package com.jarvis.app

import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.jarvis.app.services.JarvisCoordinator
import com.jarvis.app.analytics.AnalyticsManager
import com.jarvis.app.crash.CrashHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Main Activity for Jarvis App
 * Handles the UI and coordinates with backend services
 */
class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "MainActivity"
    }

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var coordinator: JarvisCoordinator
    private lateinit var analyticsManager: AnalyticsManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        try {
            Log.i(TAG, "MainActivity onCreate started")
            
            // Initialize coordinators and managers
            initializeManagers()
            
            // Set up UI
            setupUI()
            
            Log.i(TAG, "MainActivity onCreate completed successfully")
            
        } catch (exception: Exception) {
            Log.e(TAG, "Error in MainActivity onCreate", exception)
            // Continue with basic functionality even if advanced features fail
        }
    }

    override fun onStart() {
        super.onStart()
        Log.d(TAG, "MainActivity onStart")
        
        try {
            // Resume any paused services
            resumeServices()
            
        } catch (exception: Exception) {
            Log.e(TAG, "Error resuming services", exception)
        }
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "MainActivity onResume")
        
        try {
            // Update UI state
            updateUIState()
            
            // Log analytics
            analyticsManager.logEvent("main_activity_resumed", mapOf(
                "timestamp" to System.currentTimeMillis().toString()
            ))
            
        } catch (exception: Exception) {
            Log.e(TAG, "Error in onResume", exception)
        }
    }

    override fun onPause() {
        super.onPause()
        Log.d(TAG, "MainActivity onPause")
        
        try {
            // Pause non-essential services
            pauseNonEssentialServices()
            
        } catch (exception: Exception) {
            Log.e(TAG, "Error pausing services", exception)
        }
    }

    override fun onStop() {
        super.onStop()
        Log.d(TAG, "MainActivity onStop")
        
        try {
            // Stop UI-specific operations
            stopUIOperations()
            
        } catch (exception: Exception) {
            Log.e(TAG, "Error stopping UI operations", exception)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.i(TAG, "MainActivity onDestroy")
        
        try {
            // Clean up resources
            cleanupResources()
            
        } catch (exception: Exception) {
            Log.e(TAG, "Error cleaning up resources", exception)
        }
    }

    /**
     * Initialize core managers
     */
    private fun initializeManagers() {
        val app = application as JarvisApp
        
        coordinator = app.getCoordinator()
        analyticsManager = app.getAnalyticsManager()
        
        Log.d(TAG, "Managers initialized")
    }

    /**
     * Set up the UI
     */
    private fun setupUI() {
        // In a real implementation, this would set up activities, fragments, etc.
        // For now, we'll just log that UI setup occurred
        
        Log.d(TAG, "UI setup completed")
        
        // Example of setting up UI components (would be implemented with actual UI)
        // setContentView(R.layout.activity_main)
        // initializeViews()
        // setupClickListeners()
    }

    /**
     * Resume services when activity becomes active
     */
    private fun resumeServices() {
        applicationScope.launch {
            try {
                // Resume coordinator operations
                coordinator.serviceState // Access to trigger any lazy initialization
                
                Log.d(TAG, "Services resumed")
                
            } catch (exception: Exception) {
                Log.e(TAG, "Error resuming services", exception)
            }
        }
    }

    /**
     * Update UI state based on current system state
     */
    private fun updateUIState() {
        try {
            // Update UI based on current service states
            val serviceState = coordinator.serviceState.value
            val componentHealth = coordinator.componentHealth.value
            
            Log.d(TAG, "Updating UI state - Service: ${serviceState.name}, Components: ${componentHealth.overallHealthy}")
            
            // In a real implementation, this would update UI elements
            
        } catch (exception: Exception) {
            Log.e(TAG, "Error updating UI state", exception)
        }
    }

    /**
     * Pause non-essential services when activity goes to background
     */
    private fun pauseNonEssentialServices() {
        try {
            Log.d(TAG, "Pausing non-essential services")
            
            // In a real implementation, this would pause UI-dependent services
            
        } catch (exception: Exception) {
            Log.e(TAG, "Error pausing services", exception)
        }
    }

    /**
     * Stop UI-specific operations
     */
    private fun stopUIOperations() {
        try {
            Log.d(TAG, "Stopping UI operations")
            
            // Cancel any UI-specific coroutines
            // Disable UI updates
            
        } catch (exception: Exception) {
            Log.e(TAG, "Error stopping UI operations", exception)
        }
    }

    /**
     * Clean up resources when activity is destroyed
     */
    private fun cleanupResources() {
        try {
            Log.d(TAG, "Cleaning up MainActivity resources")
            
            // Unregister any listeners
            // Cancel coroutines
            // Clear references to prevent memory leaks
            
        } catch (exception: Exception) {
            Log.e(TAG, "Error cleaning up resources", exception)
        }
    }

    /**
     * Handle deep linking and intent processing
     */
    override fun onNewIntent(intent: android.content.Intent?) {
        super.onNewIntent(intent)
        Log.d(TAG, "New intent received: ${intent?.action}")
        
        try {
            processIntent(intent)
            
        } catch (exception: Exception) {
            Log.e(TAG, "Error processing intent", exception)
        }
    }

    /**
     * Process incoming intents
     */
    private fun processIntent(intent: android.content.Intent?) {
        intent ?: return
        
        when (intent.action) {
            android.content.Intent.ACTION_VIEW -> {
                val data = intent.data
                if (data?.host == "jarvis.app") {
                    // Handle deep linking
                    handleDeepLink(data)
                }
            }
            "com.jarvis.app.ACTION_SHOW_STATUS" -> {
                // Handle status display request
                displayStatus()
            }
            else -> {
                Log.d(TAG, "Unhandled intent action: ${intent.action}")
            }
        }
    }

    /**
     * Handle deep linking
     */
    private fun handleDeepLink(data: android.net.Uri) {
        try {
            val path = data.path
            when (path) {
                "/status" -> displayStatus()
                "/settings" -> openSettings()
                "/health" -> showHealthCheck()
                else -> Log.d(TAG, "Unhandled deep link path: $path")
            }
            
            analyticsManager.logEvent("deep_link_opened", mapOf(
                "path" to path.toString()
            ))
            
        } catch (exception: Exception) {
            Log.e(TAG, "Error handling deep link", exception)
        }
    }

    /**
     * Display app status
     */
    private fun displayStatus() {
        try {
            val serviceState = coordinator.serviceState.value
            val componentHealth = coordinator.componentHealth.value
            
            val status = """
                Jarvis App Status
                Service State: ${serviceState.name}
                Overall Health: ${componentHealth.overallHealthy}
                Accessibility: ${componentHealth.accessibilityHealthy}
                Launcher: ${componentHealth.launcherHealthy}
                Self Healer: ${componentHealth.selfHealerHealthy}
                Brain: ${componentHealth.brainHealthy}
            """.trimIndent()
            
            Log.i(TAG, status)
            
            // In a real implementation, this would show a dialog or navigate to status screen
            
        } catch (exception: Exception) {
            Log.e(TAG, "Error displaying status", exception)
        }
    }

    /**
     * Open settings activity
     */
    private fun openSettings() {
        try {
            Log.d(TAG, "Opening settings")
            
            // In a real implementation, this would navigate to settings activity
            // startActivity(Intent(this, SettingsActivity::class.java))
            
        } catch (exception: Exception) {
            Log.e(TAG, "Error opening settings", exception)
        }
    }

    /**
     * Show health check results
     */
    private fun showHealthCheck() {
        try {
            Log.d(TAG, "Showing health check")
            
            // Trigger a health check
            applicationScope.launch {
                try {
                    val command = com.jarvis.app.services.JarvisCommand(
                        type = com.jarvis.app.services.CommandType.HEALTH_CHECK,
                        parameters = mapOf("component" to "all")
                    )
                    
                    val result = coordinator.routeCommand(command)
                    Log.i(TAG, "Health check result: $result")
                    
                } catch (exception: Exception) {
                    Log.e(TAG, "Health check failed", exception)
                }
            }
            
        } catch (exception: Exception) {
            Log.e(TAG, "Error showing health check", exception)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        Log.d(TAG, "Permission result - Code: $requestCode, Results: ${grantResults.contentToString()}")
        
        try {
            when (requestCode) {
                PERMISSION_REQUEST_CODE -> {
                    val allGranted = grantResults.isNotEmpty() && 
                                    grantResults.all { it == android.content.pm.PackageManager.PERMISSION_GRANTED }
                    
                    if (allGranted) {
                        Log.i(TAG, "All permissions granted")
                        initializeManagers()
                    } else {
                        Log.w(TAG, "Some permissions denied")
                        // Handle permission denial
                    }
                }
                else -> Log.d(TAG, "Unhandled permission request: $requestCode")
            }
            
        } catch (exception: Exception) {
            Log.e(TAG, "Error processing permission result", exception)
        }
    }

    companion object {
        private const val PERMISSION_REQUEST_CODE = 1001
    }
}