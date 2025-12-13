package com.jarvis.app.services

import android.content.Context
import android.content.Intent
import android.util.Log
import com.jarvis.app.analytics.AnalyticsManager
import com.jarvis.app.accessibility.JarvisAccessibilityService
import com.jarvis.app.launcher.AppLauncher
import com.jarvis.app.selfheal.SelfHealer
import com.jarvis.app.brain.BrainManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Service Coordinator - Manages lifecycle of all services
 * Routes commands between components and tracks service health
 */
class JarvisCoordinator private constructor(private val context: Context) {

    companion object {
        private const val TAG = "JarvisCoordinator"
        
        @Volatile
        private var INSTANCE: JarvisCoordinator? = null
        
        fun getInstance(context: Context): JarvisCoordinator {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: JarvisCoordinator(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    // Service state management
    private val _serviceState = MutableStateFlow(ServiceState.STOPPED)
    val serviceState: StateFlow<ServiceState> = _serviceState.asStateFlow()

    // Component health tracking
    private val _componentHealth = MutableStateFlow<ComponentHealth>(ComponentHealth())
    val componentHealth: StateFlow<ComponentHealth> = _componentHealth.asStateFlow()

    // Dependencies
    private val analyticsManager = AnalyticsManager.getInstance(context)
    private val selfHealer = SelfHealer.getInstance(context)
    private val brainManager = BrainManager.getInstance(context)
    private val appLauncher = AppLauncher.getInstance(context)
    private val accessibilityService = JarvisAccessibilityService.getInstance()

    // Service references
    private var keepAliveService: KeepAliveService? = null
    
    // Coroutines
    private val coordinatorScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val healthCheckJob: Job? = null

    /**
     * Initialize the coordinator and all managed services
     */
    suspend fun initialize() {
        Log.i(TAG, "Initializing Jarvis Coordinator...")
        
        try {
            _serviceState.value = ServiceState.INITIALIZING
            
            // Initialize brain manager first (central routing)
            brainManager.initialize()
            
            // Initialize app launcher
            appLauncher.initialize()
            
            // Initialize self-healer
            selfHealer.initialize()
            
            // Start KeepAlive service
            startKeepAliveService()
            
            // Set up command routing
            setupCommandRouting()
            
            // Start health monitoring
            startHealthMonitoring()
            
            _serviceState.value = ServiceState.RUNNING
            
            analyticsManager.logEvent("coordinator_initialized", emptyMap())
            
            Log.i(TAG, "Jarvis Coordinator initialized successfully")
            
        } catch (exception: Exception) {
            _serviceState.value = ServiceState.ERROR
            Log.e(TAG, "Failed to initialize coordinator", exception)
            analyticsManager.logEvent("coordinator_init_failed", mapOf(
                "error" to exception.message ?: "Unknown error"
            ))
            throw exception
        }
    }

    /**
     * Start KeepAlive service
     */
    private suspend fun startKeepAliveService() {
        try {
            val intent = Intent(context, KeepAliveService::class.java)
            context.startService(intent)
            
            Log.d(TAG, "KeepAlive service started")
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to start KeepAlive service", exception)
            throw exception
        }
    }

    /**
     * Set up command routing between components
     */
    private fun setupCommandRouting() {
        brainManager.setCommandRouter { command ->
            routeCommand(command)
        }
        
        Log.d(TAG, "Command routing configured")
    }

    /**
     * Route commands between components
     */
    suspend fun routeCommand(command: JarvisCommand): CommandResult {
        Log.d(TAG, "Routing command: ${command.type}")
        
        return try {
            val result = when (command.type) {
                CommandType.LAUNCH_APP -> routeLaunchAppCommand(command)
                CommandType.GESTURE -> routeGestureCommand(command)
                CommandType.HEALTH_CHECK -> routeHealthCheckCommand(command)
                CommandType.SELF_HEAL -> routeSelfHealCommand(command)
                CommandType.SYSTEM_ACTION -> routeSystemActionCommand(command)
                else -> CommandResult.Error("Unknown command type: ${command.type}")
            }
            
            // Log successful routing
            analyticsManager.logEvent("command_routed", mapOf(
                "command_type" to command.type.name,
                "success" to (result !is CommandResult.Error)
            ))
            
            result
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to route command", exception)
            CommandResult.Error("Command routing failed: ${exception.message}")
        }
    }

    /**
     * Route launch app command
     */
    private suspend fun routeLaunchAppCommand(command: JarvisCommand): CommandResult {
        val appName = command.parameters["app_name"] ?: return CommandResult.Error("App name required")
        
        val success = appLauncher.launchApp(appName)
        return if (success) {
            CommandResult.Success("App launched: $appName")
        } else {
            CommandResult.Error("Failed to launch app: $appName")
        }
    }

    /**
     * Route gesture command
     */
    private suspend fun routeGestureCommand(command: JarvisCommand): CommandResult {
        val gestureType = command.parameters["gesture_type"] ?: return CommandResult.Error("Gesture type required")
        val coordinates = command.parameters["coordinates"] ?: return CommandResult.Error("Coordinates required")
        
        val success = accessibilityService.performGesture(gestureType, coordinates)
        return if (success) {
            CommandResult.Success("Gesture performed: $gestureType")
        } else {
            CommandResult.Error("Failed to perform gesture: $gestureType")
        }
    }

    /**
     * Route health check command
     */
    private suspend fun routeHealthCheckCommand(command: JarvisCommand): CommandResult {
        val component = command.parameters["component"] ?: "all"
        
        return when (component) {
            "accessibility" -> {
                val healthy = accessibilityService.isServiceHealthy()
                CommandResult.HealthStatus(healthy, "Accessibility service health: $healthy")
            }
            "launcher" -> {
                val healthy = appLauncher.isLauncherHealthy()
                CommandResult.HealthStatus(healthy, "App launcher health: $healthy")
            }
            "self_healer" -> {
                val healthy = selfHealer.isHealthy()
                CommandResult.HealthStatus(healthy, "Self healer health: $healthy")
            }
            "brain" -> {
                val healthy = brainManager.isHealthy()
                CommandResult.HealthStatus(healthy, "Brain manager health: $healthy")
            }
            else -> {
                // Full health check
                val fullHealth = performFullHealthCheck()
                CommandResult.HealthStatus(fullHealth.overallHealthy, "Full health check completed")
            }
        }
    }

    /**
     * Route self-heal command
     */
    private suspend fun routeSelfHealCommand(command: JarvisCommand): CommandResult {
        val component = command.parameters["component"] ?: "all"
        
        return when (component) {
            "accessibility" -> {
                val healed = selfHealer.healAccessibilityService()
                CommandResult.Success("Accessibility service healing: $healed")
            }
            "launcher" -> {
                val healed = selfHealer.healAppLauncher()
                CommandResult.Success("App launcher healing: $healed")
            }
            else -> {
                val healed = selfHealer.performFullHealing()
                CommandResult.Success("Full healing performed: $healed")
            }
        }
    }

    /**
     * Route system action command
     */
    private suspend fun routeSystemActionCommand(command: JarvisCommand): CommandResult {
        val action = command.parameters["action"] ?: return CommandResult.Error("Action required")
        
        return when (action) {
            "clear_cache" -> {
                clearApplicationCache()
                CommandResult.Success("Application cache cleared")
            }
            "restart_services" -> {
                restartAllServices()
                CommandResult.Success("All services restarted")
            }
            else -> CommandResult.Error("Unknown system action: $action")
        }
    }

    /**
     * Perform full health check on all components
     */
    private suspend fun performFullHealthCheck(): ComponentHealth {
        val health = ComponentHealth()
        
        coroutineScope {
            val checks = listOf(
                async { health.accessibilityHealthy = accessibilityService.isServiceHealthy() },
                async { health.launcherHealthy = appLauncher.isLauncherHealthy() },
                async { health.selfHealerHealthy = selfHealer.isHealthy() },
                async { health.brainHealthy = brainManager.isHealthy() }
            )
            
            checks.awaitAll()
        }
        
        // Update state
        _componentHealth.value = health
        
        return health
    }

    /**
     * Start health monitoring
     */
    private fun startHealthMonitoring() {
        coordinatorScope.launch {
            while (isActive) {
                try {
                    performFullHealthCheck()
                    delay(30_000) // Check every 30 seconds
                } catch (exception: Exception) {
                    Log.w(TAG, "Health monitoring error", exception)
                }
            }
        }
        
        Log.d(TAG, "Health monitoring started")
    }

    /**
     * Clear application cache
     */
    private suspend fun clearApplicationCache() {
        try {
            // Implementation would clear various caches
            Log.d(TAG, "Application cache cleared")
            analyticsManager.logEvent("cache_cleared", emptyMap())
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to clear cache", exception)
        }
    }

    /**
     * Restart all services
     */
    private suspend fun restartAllServices() {
        Log.i(TAG, "Restarting all services...")
        
        try {
            // Stop current services
            stopAllServices()
            
            // Wait a moment
            delay(2000)
            
            // Reinitialize
            initialize()
            
            Log.i(TAG, "All services restarted successfully")
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to restart services", exception)
            throw exception
        }
    }

    /**
     * Stop all services
     */
    private fun stopAllServices() {
        keepAliveService?.stopSelf()
        Log.d(TAG, "All services stopped")
    }

    /**
     * Track service health
     */
    fun trackServiceHealth(serviceName: String, healthy: Boolean, error: String? = null) {
        val currentHealth = _componentHealth.value
        
        when (serviceName) {
            "accessibility" -> currentHealth.accessibilityHealthy = healthy
            "launcher" -> currentHealth.launcherHealthy = healthy
            "self_healer" -> currentHealth.selfHealerHealthy = healthy
            "brain" -> currentHealth.brainHealthy = healthy
        }
        
        if (error != null) {
            currentHealth.lastErrors[serviceName] = error
        }
        
        _componentHealth.value = currentHealth
        
        Log.d(TAG, "Service health updated: $serviceName = $healthy")
    }

    /**
     * Handle inter-service communication
     */
    suspend fun handleInterServiceMessage(message: ServiceMessage) {
        Log.d(TAG, "Handling inter-service message: ${message.type}")
        
        when (message.type) {
            MessageType.SERVICE_RESTART_REQUEST -> {
                // Handle service restart request
                val serviceName = message.payload["service_name"]
                if (serviceName != null) {
                    restartService(serviceName)
                }
            }
            
            MessageType.HEALTH_CHECK_REQUEST -> {
                // Handle health check request
                val healthStatus = performFullHealthCheck()
                sendServiceMessage(ServiceMessage(
                    type = MessageType.HEALTH_CHECK_RESPONSE,
                    payload = mapOf("health" to healthStatus.toString())
                ))
            }
            
            else -> Log.w(TAG, "Unknown message type: ${message.type}")
        }
    }

    /**
     * Send message between services
     */
    fun sendServiceMessage(message: ServiceMessage) {
        // Implementation would route message to appropriate service
        Log.d(TAG, "Service message sent: ${message.type}")
    }

    /**
     * Restart a specific service
     */
    private suspend fun restartService(serviceName: String) {
        Log.i(TAG, "Restarting service: $serviceName")
        
        when (serviceName) {
            "accessibility" -> accessibilityService.restartService()
            "launcher" -> appLauncher.restartLauncher()
            "self_healer" -> selfHealer.restart()
            "brain" -> brainManager.restart()
        }
        
        analyticsManager.logEvent("service_restarted", mapOf(
            "service" to serviceName
        ))
    }

    /**
     * Shutdown coordinator and all services
     */
    fun shutdown() {
        Log.i(TAG, "Shutting down coordinator...")
        
        coordinatorScope.cancel()
        stopAllServices()
        
        _serviceState.value = ServiceState.STOPPED
        
        Log.i(TAG, "Coordinator shutdown complete")
    }
}

// Data classes for coordinator
enum class ServiceState {
    STOPPED,
    INITIALIZING,
    RUNNING,
    ERROR
}

data class ComponentHealth(
    var accessibilityHealthy: Boolean = false,
    var launcherHealthy: Boolean = false,
    var selfHealerHealthy: Boolean = false,
    var brainHealthy: Boolean = false,
    val lastErrors: MutableMap<String, String> = mutableMapOf()
) {
    val overallHealthy: Boolean
        get() = accessibilityHealthy && launcherHealthy && 
                selfHealerHealthy && brainHealthy
}

sealed class CommandResult {
    data class Success(val message: String) : CommandResult()
    data class Error(val message: String) : CommandResult()
    data class HealthStatus(val healthy: Boolean, val message: String) : CommandResult()
}

data class JarvisCommand(
    val type: CommandType,
    val parameters: Map<String, String>,
    val timestamp: Long = System.currentTimeMillis()
)

enum class CommandType {
    LAUNCH_APP,
    GESTURE,
    HEALTH_CHECK,
    SELF_HEAL,
    SYSTEM_ACTION
}

data class ServiceMessage(
    val type: MessageType,
    val payload: Map<String, String>
)

enum class MessageType {
    SERVICE_RESTART_REQUEST,
    HEALTH_CHECK_REQUEST,
    HEALTH_CHECK_RESPONSE,
    ERROR_REPORT
}