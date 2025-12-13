package com.jarvis.app.brain

import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Brain Manager - Central routing and decision making component
 */
class BrainManager private constructor() {

    companion object {
        private const val TAG = "BrainManager"
        
        @Volatile
        private var INSTANCE: BrainManager? = null
        
        fun getInstance(): BrainManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: BrainManager().also { INSTANCE = it }
            }
        }
    }

    private val brainScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    private val _brainState = MutableStateFlow(BrainState.INACTIVE)
    val brainState: StateFlow<BrainState> = _brainState.asStateFlow()

    private val _processingQueue = MutableStateFlow<MutableList<ProcessingTask>>(mutableListOf())
    val processingQueue: StateFlow<List<ProcessingTask>> = _processingQueue.asStateFlow()

    private val _lastProcessedCommand = MutableStateFlow<CommandType?>(null)
    val lastProcessedCommand: StateFlow<CommandType?> = _lastProcessedCommand.asStateFlow()

    private var commandRouter: ((JarvisCommand) -> Unit)? = null
    private var learningEnabled = true
    private val commandHistory = mutableListOf<CommandHistory>()
    private var totalCommandsProcessed = 0L

    /**
     * Initialize brain manager
     */
    fun initialize() {
        Log.i(TAG, "Initializing Brain Manager...")
        
        try {
            _brainState.value = BrainState.INITIALIZING
            
            // Initialize routing table
            initializeRoutingTable()
            
            // Start command processing loop
            startCommandProcessing()
            
            _brainState.value = BrainState.ACTIVE
            
            Log.i(TAG, "Brain Manager initialized successfully")
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to initialize brain manager", exception)
            _brainState.value = BrainState.ERROR
            throw exception
        }
    }

    /**
     * Initialize routing table
     */
    private fun initializeRoutingTable() {
        Log.d(TAG, "Initializing command routing table...")
        
        // In a real implementation, this would set up more sophisticated routing rules
        // For now, we're using the coordinator's routing system
        
        Log.d(TAG, "Command routing table initialized")
    }

    /**
     * Set command router callback
     */
    fun setCommandRouter(router: (JarvisCommand) -> Unit) {
        this.commandRouter = router
        Log.d(TAG, "Command router set")
    }

    /**
     * Process command through brain
     */
    suspend fun processCommand(command: JarvisCommand): BrainResult {
        try {
            Log.d(TAG, "Processing command: ${command.type}")
            
            _brainState.value = BrainState.PROCESSING
            _lastProcessedCommand.value = command.type
            
            // Add to processing queue
            val task = ProcessingTask(
                id = generateTaskId(),
                command = command,
                timestamp = System.currentTimeMillis(),
                priority = getCommandPriority(command.type)
            )
            
            addToProcessingQueue(task)
            
            // Analyze command
            val analysis = analyzeCommand(command)
            
            // Route command
            val routeResult = routeCommand(command)
            
            // Learn from command
            if (learningEnabled) {
                learnFromCommand(command, analysis)
            }
            
            // Update statistics
            totalCommandsProcessed++
            
            _brainState.value = BrainState.ACTIVE
            
            return BrainResult(
                success = routeResult.success,
                message = routeResult.message,
                analysis = analysis,
                processingTime = System.currentTimeMillis() - task.timestamp
            )
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to process command", exception)
            _brainState.value = BrainState.ERROR
            
            return BrainResult(
                success = false,
                message = "Command processing failed: ${exception.message}",
                analysis = CommandAnalysis(command.type, false, "Processing error"),
                processingTime = 0
            )
        }
    }

    /**
     * Analyze command for routing optimization
     */
    private fun analyzeCommand(command: JarvisCommand): CommandAnalysis {
        val complexity = analyzeCommandComplexity(command)
        val urgency = analyzeCommandUrgency(command)
        val dependencies = analyzeDependencies(command)
        
        return CommandAnalysis(
            commandType = command.type,
            isValid = complexity.isValid,
            message = complexity.reason,
            complexity = complexity.complexity,
            urgency = urgency.urgency,
            dependencies = dependencies
        )
    }

    /**
     * Analyze command complexity
     */
    private fun analyzeCommandComplexity(command: JarvisCommand): ComplexityAnalysis {
        return when (command.type) {
            CommandType.LAUNCH_APP -> {
                ComplexityAnalysis(
                    isValid = command.parameters.isNotEmpty(),
                    complexity = Complexity.SIMPLE,
                    reason = if (command.parameters.isEmpty()) "Missing app name" else "Valid app launch command"
                )
            }
            CommandType.GESTURE -> {
                val hasType = command.parameters.containsKey("gesture_type")
                val hasCoords = command.parameters.containsKey("coordinates")
                ComplexityAnalysis(
                    isValid = hasType && hasCoords,
                    complexity = if (hasType && hasCoords) Complexity.MODERATE else Complexity.SIMPLE,
                    reason = when {
                        !hasType -> "Missing gesture type"
                        !hasCoords -> "Missing coordinates"
                        else -> "Valid gesture command"
                    }
                )
            }
            CommandType.HEALTH_CHECK -> {
                ComplexityAnalysis(
                    isValid = true,
                    complexity = Complexity.SIMPLE,
                    reason = "Valid health check command"
                )
            }
            CommandType.SELF_HEAL -> {
                ComplexityAnalysis(
                    isValid = true,
                    complexity = Complexity.COMPLEX,
                    reason = "Healing commands are complex operations"
                )
            }
            CommandType.SYSTEM_ACTION -> {
                ComplexityAnalysis(
                    isValid = command.parameters.containsKey("action"),
                    complexity = Complexity.MODERATE,
                    reason = if (!command.parameters.containsKey("action")) "Missing action parameter" else "Valid system action"
                )
            }
            else -> ComplexityAnalysis(
                isValid = false,
                complexity = Complexity.SIMPLE,
                reason = "Unknown command type"
            )
        }
    }

    /**
     * Analyze command urgency
     */
    private fun analyzeCommandUrgency(command: JarvisCommand): UrgencyAnalysis {
        return when (command.type) {
            CommandType.HEALTH_CHECK -> UrgencyAnalysis(Urgency.LOW, "Health checks are background operations")
            CommandType.SELF_HEAL -> UrgencyAnalysis(Urgency.HIGH, "Self-healing requires immediate attention")
            CommandType.GESTURE -> UrgencyAnalysis(Urgency.MEDIUM, "Gestures are user interaction dependent")
            CommandType.LAUNCH_APP -> UrgencyAnalysis(Urgency.MEDIUM, "App launches are user initiated")
            CommandType.SYSTEM_ACTION -> UrgencyAnalysis(Urgency.MEDIUM, "System actions vary by type")
            else -> UrgencyAnalysis(Urgency.LOW, "Unknown urgency")
        }
    }

    /**
     * Analyze command dependencies
     */
    private fun analyzeDependencies(command: JarvisCommand): List<ComponentDependency> {
        return when (command.type) {
            CommandType.LAUNCH_APP -> listOf(ComponentDependency("AppLauncher", "Required for launching apps"))
            CommandType.GESTURE -> listOf(ComponentDependency("AccessibilityService", "Required for UI interactions"))
            CommandType.HEALTH_CHECK -> listOf(ComponentDependency("AllServices", "Health checks all components"))
            CommandType.SELF_HEAL -> listOf(
                ComponentDependency("SelfHealer", "Self-healing component"),
                ComponentDependency("AllServices", "May require restarting services")
            )
            CommandType.SYSTEM_ACTION -> listOf(ComponentDependency("Coordinator", "System actions handled by coordinator"))
            else -> emptyList()
        }
    }

    /**
     * Route command to appropriate handler
     */
    private suspend fun routeCommand(command: JarvisCommand): RouteResult {
        return try {
            commandRouter?.invoke(command)?.let { result ->
                RouteResult(
                    success = when (result) {
                        is CommandResult.Success -> true
                        is CommandResult.HealthStatus -> true
                        is CommandResult.Error -> false
                    },
                    message = when (result) {
                        is CommandResult.Success -> result.message
                        is CommandResult.HealthStatus -> result.message
                        is CommandResult.Error -> result.message
                    }
                )
            } ?: RouteResult(
                success = false,
                message = "No router available"
            )
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to route command", exception)
            RouteResult(
                success = false,
                message = "Routing error: ${exception.message}"
            )
        }
    }

    /**
     * Learn from command execution
     */
    private fun learnFromCommand(command: JarvisCommand, analysis: CommandAnalysis) {
        try {
            val history = CommandHistory(
                commandType = command.type.name,
                parameters = command.parameters.toString(),
                timestamp = command.timestamp,
                success = analysis.isValid,
                executionTime = System.currentTimeMillis() - command.timestamp
            )
            
            commandHistory.add(history)
            
            // Limit history size
            if (commandHistory.size > 1000) {
                commandHistory.removeAt(0)
            }
            
            Log.d(TAG, "Learning from command: ${command.type}")
            
        } catch (exception: Exception) {
            Log.w(TAG, "Failed to learn from command", exception)
        }
    }

    /**
     * Get command priority
     */
    private fun getCommandPriority(commandType: CommandType): Int {
        return when (commandType) {
            CommandType.SELF_HEAL -> 1 // Highest priority
            CommandType.HEALTH_CHECK -> 4 // Lowest priority
            CommandType.GESTURE -> 2 // High priority for UI interactions
            CommandType.LAUNCH_APP -> 3 // Medium priority
            CommandType.SYSTEM_ACTION -> 2 // High priority for system actions
        }
    }

    /**
     * Generate unique task ID
     */
    private fun generateTaskId(): String = "task_${System.currentTimeMillis()}_${(Math.random() * 1000).toInt()}"

    /**
     * Add task to processing queue
     */
    private fun addToProcessingQueue(task: ProcessingTask) {
        val currentQueue = _processingQueue.value.toMutableList()
        currentQueue.add(task)
        
        // Sort by priority (lower number = higher priority)
        currentQueue.sortBy { it.priority }
        
        _processingQueue.value = currentQueue
    }

    /**
     * Start command processing loop
     */
    private fun startCommandProcessing() {
        brainScope.launch {
            while (isActive) {
                try {
                    val queue = _processingQueue.value
                    
                    if (queue.isNotEmpty()) {
                        // Process highest priority task
                        val task = queue.first()
                        processTask(task)
                        
                        // Remove from queue
                        val updatedQueue = queue.toMutableList()
                        updatedQueue.removeAt(0)
                        _processingQueue.value = updatedQueue
                    } else {
                        // No tasks, wait a bit
                        delay(100)
                    }
                    
                } catch (exception: Exception) {
                    Log.w(TAG, "Command processing loop error", exception)
                    delay(1000) // Back off on error
                }
            }
        }
    }

    /**
     * Process individual task
     */
    private suspend fun processTask(task: ProcessingTask) {
        Log.d(TAG, "Processing task: ${task.id}")
        
        try {
            // In a real implementation, this would handle more complex processing
            delay(50) // Simulate processing time
            
            Log.d(TAG, "Completed task: ${task.id}")
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to process task: ${task.id}", exception)
        }
    }

    /**
     * Get brain statistics
     */
    fun getBrainStatistics(): Map<String, Any> {
        val recentCommands = commandHistory.takeLast(10)
        val successRate = if (commandHistory.isNotEmpty()) {
            val successCount = commandHistory.count { it.success }
            (successCount.toFloat() / commandHistory.size * 100).toInt()
        } else {
            0
        }
        
        return mapOf(
            "state" to _brainState.value.name,
            "total_commands_processed" to totalCommandsProcessed,
            "last_processed_command" to _lastProcessedCommand.value?.name,
            "queue_size" to _processingQueue.value.size,
            "success_rate" to "$successRate%",
            "recent_commands" to recentCommands.map { it.commandType },
            "is_healthy" to isHealthy()
        )
    }

    /**
     * Check if brain is healthy
     */
    fun isHealthy(): Boolean {
        return _brainState.value in listOf(BrainState.ACTIVE, BrainState.PROCESSING) &&
               totalCommandsProcessed >= 0
    }

    /**
     * Restart brain manager
     */
    suspend fun restart(): Boolean {
        try {
            Log.i(TAG, "Restarting brain manager...")
            
            _brainState.value = BrainState.RESTARTING
            
            // Clear queues and history
            _processingQueue.value = mutableListOf()
            commandHistory.clear()
            
            // Cancel existing scope
            brainScope.cancel()
            
            // Create new scope
            val newScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            
            // Reinitialize
            initialize()
            
            Log.i(TAG, "Brain manager restarted successfully")
            return true
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to restart brain manager", exception)
            _brainState.value = BrainState.ERROR
            return false
        }
    }

    /**
     * Enable or disable learning
     */
    fun setLearningEnabled(enabled: Boolean) {
        learningEnabled = enabled
        Log.d(TAG, "Learning ${if (enabled) "enabled" else "disabled"}")
    }

    /**
     * Clear command history
     */
    fun clearCommandHistory() {
        commandHistory.clear()
        Log.d(TAG, "Command history cleared")
    }
}

// Data classes
data class BrainResult(
    val success: Boolean,
    val message: String,
    val analysis: CommandAnalysis,
    val processingTime: Long
)

data class CommandAnalysis(
    val commandType: CommandType,
    val isValid: Boolean,
    val message: String,
    val complexity: Complexity = Complexity.SIMPLE,
    val urgency: Urgency = Urgency.MEDIUM,
    val dependencies: List<ComponentDependency> = emptyList()
)

data class ProcessingTask(
    val id: String,
    val command: JarvisCommand,
    val timestamp: Long,
    val priority: Int
)

data class CommandHistory(
    val commandType: String,
    val parameters: String,
    val timestamp: Long,
    val success: Boolean,
    val executionTime: Long
)

data class ComplexityAnalysis(
    val isValid: Boolean,
    val complexity: Complexity,
    val reason: String
)

data class UrgencyAnalysis(
    val urgency: Urgency,
    val reason: String
)

data class RouteResult(
    val success: Boolean,
    val message: String
)

data class ComponentDependency(
    val componentName: String,
    val description: String
)

enum class BrainState {
    INACTIVE,
    INITIALIZING,
    ACTIVE,
    PROCESSING,
    RESTARTING,
    ERROR
}

enum class Complexity {
    SIMPLE,
    MODERATE,
    COMPLEX
}

enum class Urgency {
    LOW,
    MEDIUM,
    HIGH
}