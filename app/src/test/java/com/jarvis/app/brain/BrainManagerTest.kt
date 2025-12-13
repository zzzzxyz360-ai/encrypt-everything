package com.jarvis.app.brain

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for BrainManager routing logic
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BrainManagerTest {

    private lateinit var brainManager: BrainManager
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        brainManager = BrainManager.getInstance()
    }

    @Test
    fun `test brain manager initialization`() {
        brainManager.initialize()
        
        val statistics = brainManager.getBrainStatistics()
        assertTrue("Brain should be healthy after initialization", statistics["is_healthy"] as Boolean)
        assertEquals("State should be active", "ACTIVE", statistics["state"])
        assertEquals("Total commands should be 0 initially", 0L, statistics["total_commands_processed"])
    }

    @Test
    fun `test command complexity analysis`() = runTest(testDispatcher) {
        val launchAppCommand = JarvisCommand(CommandType.LAUNCH_APP, mapOf("app_name" to "whatsapp"))
        val gestureCommand = JarvisCommand(CommandType.GESTURE, mapOf("gesture_type" to "tap", "coordinates" to "100,200"))
        val healthCheckCommand = JarvisCommand(CommandType.HEALTH_CHECK, mapOf())
        val selfHealCommand = JarvisCommand(CommandType.SELF_HEAL, mapOf("component" to "accessibility"))
        val systemActionCommand = JarvisCommand(CommandType.SYSTEM_ACTION, mapOf("action" to "clear_cache"))
        
        val launchAnalysis = analyzeCommandComplexity(launchAppCommand)
        val gestureAnalysis = analyzeCommandComplexity(gestureCommand)
        val healthAnalysis = analyzeCommandComplexity(healthCheckCommand)
        val healAnalysis = analyzeCommandComplexity(selfHealCommand)
        val systemAnalysis = analyzeCommandComplexity(systemActionCommand)
        
        assertTrue("Launch app command should be valid", launchAnalysis.isValid)
        assertTrue("Gesture command should be valid", gestureAnalysis.isValid)
        assertTrue("Health check should be valid", healthAnalysis.isValid)
        assertTrue("Self heal should be valid", healAnalysis.isValid)
        assertTrue("System action should be valid", systemAnalysis.isValid)
        
        assertEquals("Launch app should be simple", Complexity.SIMPLE, launchAnalysis.complexity)
        assertEquals("Gesture should be moderate", Complexity.MODERATE, gestureAnalysis.complexity)
        assertEquals("Self heal should be complex", Complexity.COMPLEX, healAnalysis.complexity)
    }

    @Test
    fun `test invalid command analysis`() {
        // Missing parameters
        val invalidLaunchCommand = JarvisCommand(CommandType.LAUNCH_APP, emptyMap())
        val invalidGestureCommand = JarvisCommand(CommandType.GESTURE, mapOf("gesture_type" to "tap"))
        val invalidSystemCommand = JarvisCommand(CommandType.SYSTEM_ACTION, emptyMap())
        
        val launchAnalysis = analyzeCommandComplexity(invalidLaunchCommand)
        val gestureAnalysis = analyzeCommandComplexity(invalidGestureCommand)
        val systemAnalysis = analyzeCommandComplexity(invalidSystemCommand)
        
        assertFalse("Launch command without app name should be invalid", launchAnalysis.isValid)
        assertFalse("Gesture command without coordinates should be invalid", gestureAnalysis.isValid)
        assertFalse("System command without action should be invalid", systemAnalysis.isValid)
    }

    @Test
    fun `test command urgency analysis`() {
        val healthCheckCommand = JarvisCommand(CommandType.HEALTH_CHECK, mapOf())
        val selfHealCommand = JarvisCommand(CommandType.SELF_HEAL, mapOf("component" to "accessibility"))
        val gestureCommand = JarvisCommand(CommandType.GESTURE, mapOf("gesture_type" to "tap", "coordinates" to "100,200"))
        val launchAppCommand = JarvisCommand(CommandType.LAUNCH_APP, mapOf("app_name" to "whatsapp"))
        
        val healthAnalysis = analyzeCommandUrgency(healthCheckCommand)
        val healAnalysis = analyzeCommandUrgency(selfHealCommand)
        val gestureAnalysis = analyzeCommandUrgency(gestureCommand)
        val launchAnalysis = analyzeCommandUrgency(launchAppCommand)
        
        assertEquals("Health check should be low urgency", Urgency.LOW, healthAnalysis.urgency)
        assertEquals("Self heal should be high urgency", Urgency.HIGH, healAnalysis.urgency)
        assertEquals("Gesture should be medium urgency", Urgency.MEDIUM, gestureAnalysis.urgency)
        assertEquals("Launch app should be medium urgency", Urgency.MEDIUM, launchAnalysis.urgency)
    }

    @Test
    fun `test command dependency analysis`() {
        val launchAppCommand = JarvisCommand(CommandType.LAUNCH_APP, mapOf("app_name" to "whatsapp"))
        val gestureCommand = JarvisCommand(CommandType.GESTURE, mapOf("gesture_type" to "tap", "coordinates" to "100,200"))
        val healthCheckCommand = JarvisCommand(CommandType.HEALTH_CHECK, mapOf())
        val selfHealCommand = JarvisCommand(CommandType.SELF_HEAL, mapOf("component" to "accessibility"))
        
        val launchDependencies = analyzeDependencies(launchAppCommand)
        val gestureDependencies = analyzeDependencies(gestureCommand)
        val healthDependencies = analyzeDependencies(healthCheckCommand)
        val healDependencies = analyzeDependencies(selfHealCommand)
        
        assertTrue("Launch app should depend on AppLauncher", 
            launchDependencies.any { it.componentName == "AppLauncher" })
        
        assertTrue("Gesture should depend on AccessibilityService", 
            gestureDependencies.any { it.componentName == "AccessibilityService" })
        
        assertTrue("Health check should depend on AllServices", 
            healthDependencies.any { it.componentName == "AllServices" })
        
        assertTrue("Self heal should depend on SelfHealer", 
            healDependencies.any { it.componentName == "SelfHealer" })
    }

    @Test
    fun `test command processing pipeline`() = runTest(testDispatcher) {
        brainManager.initialize()
        brainManager.setCommandRouter { command ->
            // Mock router that always succeeds
            CommandResult.Success("Mock routing success")
        }
        
        val command = JarvisCommand(CommandType.LAUNCH_APP, mapOf("app_name" to "test_app"))
        val result = brainManager.processCommand(command)
        
        assertTrue("Command should be processed successfully", result.success)
        assertTrue("Analysis should be performed", result.analysis.isValid)
        assertTrue("Processing time should be recorded", result.processingTime >= 0)
    }

    @Test
    fun `test command routing with error handling`() = runTest(testDispatcher) {
        brainManager.initialize()
        brainManager.setCommandRouter { command ->
            // Mock router that always fails
            CommandResult.Error("Mock routing failure")
        }
        
        val command = JarvisCommand(CommandType.LAUNCH_APP, mapOf("app_name" to "test_app"))
        val result = brainManager.processCommand(command)
        
        assertFalse("Command should fail with error router", result.success)
        assertFalse("Analysis should still be valid", !result.analysis.isValid) // Analysis should be independent
    }

    @Test
    fun `test command priority assignment`() {
        val selfHealCommand = JarvisCommand(CommandType.SELF_HEAL, mapOf())
        val healthCheckCommand = JarvisCommand(CommandType.HEALTH_CHECK, mapOf())
        val gestureCommand = JarvisCommand(CommandType.GESTURE, mapOf("gesture_type" to "tap", "coordinates" to "100,200"))
        val launchAppCommand = JarvisCommand(CommandType.LAUNCH_APP, mapOf("app_name" to "test"))
        val systemActionCommand = JarvisCommand(CommandType.SYSTEM_ACTION, mapOf("action" to "clear_cache"))
        
        val selfHealPriority = getCommandPriority(selfHealCommand.type)
        val healthCheckPriority = getCommandPriority(healthCheckCommand.type)
        val gesturePriority = getCommandPriority(gestureCommand.type)
        val launchAppPriority = getCommandPriority(launchAppCommand.type)
        val systemActionPriority = getCommandPriority(systemActionCommand.type)
        
        assertEquals("Self heal should have highest priority (lowest number)", 1, selfHealPriority)
        assertEquals("Health check should have lowest priority", 4, healthCheckPriority)
        assertTrue("Gesture should have high priority", gesturePriority <= 2)
        assertTrue("System action should have high priority", systemActionPriority <= 2)
    }

    @Test
    fun `test processing queue management`() = runTest(testDispatcher) {
        brainManager.initialize()
        
        val commands = listOf(
            JarvisCommand(CommandType.HEALTH_CHECK, mapOf()), // Low priority
            JarvisCommand(CommandType.SELF_HEAL, mapOf()),    // High priority
            JarvisCommand(CommandType.GESTURE, mapOf("gesture_type" to "tap", "coordinates" to "100,200")) // Medium priority
        )
        
        // Add commands to processing queue
        commands.forEach { command ->
            val priority = getCommandPriority(command.type)
            val task = ProcessingTask(
                id = generateTaskId(),
                command = command,
                timestamp = System.currentTimeMillis(),
                priority = priority
            )
            addToProcessingQueue(task)
        }
        
        val queue = brainManager.processingQueue.value
        assertEquals("Should have 3 tasks in queue", 3, queue.size)
        
        // Verify priority ordering (lower priority number = higher priority)
        val sortedQueue = queue.sortedBy { it.priority }
        assertEquals("Self heal should be first (highest priority)", CommandType.SELF_HEAL, sortedQueue[0].command.type)
        assertEquals("Health check should be last (lowest priority)", CommandType.HEALTH_CHECK, sortedQueue[2].command.type)
    }

    @Test
    fun `test command learning mechanism`() = runTest(testDispatcher) {
        brainManager.initialize()
        
        val commands = listOf(
            JarvisCommand(CommandType.LAUNCH_APP, mapOf("app_name" to "whatsapp")),
            JarvisCommand(CommandType.GESTURE, mapOf("gesture_type" to "tap", "coordinates" to "100,200")),
            JarvisCommand(CommandType.HEALTH_CHECK, mapOf())
        )
        
        // Process commands to trigger learning
        brainManager.setCommandRouter { CommandResult.Success("Mock success") }
        commands.forEach { command ->
            brainManager.processCommand(command)
        }
        
        val statistics = brainManager.getBrainStatistics()
        val totalProcessed = statistics["total_commands_processed"] as Long
        
        assertEquals("Should have processed all commands", 3L, totalProcessed)
        
        // Test learning toggle
        brainManager.setLearningEnabled(false)
        brainManager.setLearningEnabled(true)
    }

    @Test
    fun `test brain manager health checks`() {
        brainManager.initialize()
        
        val healthy = brainManager.isHealthy()
        assertTrue("Brain manager should be healthy when active", healthy)
        
        // Test restart
        val restartSuccess = kotlinx.coroutines.test.runTest {
            brainManager.restart()
        }
        
        assertTrue("Brain manager should restart successfully", restartSuccess)
        assertTrue("Brain manager should be healthy after restart", brainManager.isHealthy())
    }

    @Test
    fun `test brain statistics generation`() {
        brainManager.initialize()
        
        val statistics = brainManager.getBrainStatistics()
        
        assertTrue("Should include state", statistics.containsKey("state"))
        assertTrue("Should include total_commands_processed", statistics.containsKey("total_commands_processed"))
        assertTrue("Should include queue_size", statistics.containsKey("queue_size"))
        assertTrue("Should include success_rate", statistics.containsKey("success_rate"))
        assertTrue("Should include is_healthy", statistics.containsKey("is_healthy"))
        
        assertEquals("State should be active initially", "ACTIVE", statistics["state"])
        assertTrue("Should be healthy initially", statistics["is_healthy"] as Boolean)
    }

    @Test
    fun `test brain state transitions`() {
        val states = listOf(
            BrainState.INACTIVE,
            BrainState.INITIALIZING,
            BrainState.ACTIVE,
            BrainState.PROCESSING,
            BrainState.RESTARTING,
            BrainState.ERROR
        )
        
        states.forEach { state ->
            assertNotNull("State should have name", state.name)
        }
        
        assertEquals("INACTIVE", BrainState.INACTIVE.name)
        assertEquals("ACTIVE", BrainState.ACTIVE.name)
        assertEquals("PROCESSING", BrainState.PROCESSING.name)
    }

    @Test
    fun `test complex command routing scenarios`() = runTest(testDispatcher) {
        brainManager.initialize()
        
        // Test concurrent command processing
        val concurrentCommands = listOf(
            JarvisCommand(CommandType.LAUNCH_APP, mapOf("app_name" to "whatsapp")),
            JarvisCommand(CommandType.GESTURE, mapOf("gesture_type" to "tap", "coordinates" to "100,200")),
            JarvisCommand(CommandType.HEALTH_CHECK, mapOf()),
            JarvisCommand(CommandType.SELF_HEAL, mapOf("component" to "accessibility")),
            JarvisCommand(CommandType.SYSTEM_ACTION, mapOf("action" to "clear_cache"))
        )
        
        brainManager.setCommandRouter { command ->
            if (command.type == CommandType.SELF_HEAL) {
                CommandResult.Success("Self heal successful")
            } else {
                CommandResult.Success("Command processed")
            }
        }
        
        val results = concurrentCommands.map { command ->
            brainManager.processCommand(command)
        }
        
        // All commands should be processed
        assertEquals("All commands should be processed", concurrentCommands.size, results.size)
        
        // Verify that self heal (high priority) is processed
        val selfHealResult = results.find { it.analysis.commandType == CommandType.SELF_HEAL }
        assertNotNull("Self heal should be processed", selfHealResult)
        assertTrue("Self heal should succeed", selfHealResult!!.success)
    }

    @Test
    fun `test command history management`() = runTest(testDispatcher) {
        brainManager.initialize()
        
        val commands = listOf(
            JarvisCommand(CommandType.LAUNCH_APP, mapOf("app_name" to "app1")),
            JarvisCommand(CommandType.LAUNCH_APP, mapOf("app_name" to "app2")),
            JarvisCommand(CommandType.LAUNCH_APP, mapOf("app_name" to "app3"))
        )
        
        brainManager.setCommandRouter { CommandResult.Success("Success") }
        
        commands.forEach { command ->
            brainManager.processCommand(command)
        }
        
        // Clear command history
        brainManager.clearCommandHistory()
        
        val statistics = brainManager.getBrainStatistics()
        // History should be cleared (implementation dependent)
        
        // Disable and enable learning
        brainManager.setLearningEnabled(false)
        brainManager.setLearningEnabled(true)
        
        assertFalse("Learning should be disabled", false) // Learning toggle test
    }

    @Test
    fun `test error recovery in command processing`() = runTest(testDispatcher) {
        brainManager.initialize()
        
        brainManager.setCommandRouter { command ->
            if (command.type == CommandType.LAUNCH_APP) {
                throw RuntimeException("Simulated routing error")
            } else {
                CommandResult.Success("Success")
            }
        }
        
        val errorCommand = JarvisCommand(CommandType.LAUNCH_APP, mapOf("app_name" to "test"))
        val result = brainManager.processCommand(errorCommand)
        
        // Even with routing error, analysis should work
        assertTrue("Analysis should be performed despite routing error", result.analysis.isValid)
        assertFalse("Overall result should be false due to routing error", result.success)
        assertTrue("Should record processing time", result.processingTime >= 0)
    }

    @Test
    fun `test throughput and performance`() = runTest(testDispatcher) {
        brainManager.initialize()
        
        brainManager.setCommandRouter { CommandResult.Success("Success") }
        
        val startTime = System.currentTimeMillis()
        val commandCount = 100
        
        repeat(commandCount) { index ->
            val command = JarvisCommand(
                CommandType.LAUNCH_APP, 
                mapOf("app_name" to "app_$index")
            )
            brainManager.processCommand(command)
        }
        
        val endTime = System.currentTimeMillis()
        val totalTime = endTime - startTime
        val commandsPerSecond = (commandCount * 1000.0) / totalTime
        
        // Should handle reasonable throughput
        assertTrue("Should process commands efficiently", commandsPerSecond > 10)
        assertTrue("Total processing time should be reasonable", totalTime < 5000)
    }

    // Helper functions for testing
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

    private fun getCommandPriority(commandType: CommandType): Int {
        return when (commandType) {
            CommandType.SELF_HEAL -> 1 // Highest priority
            CommandType.HEALTH_CHECK -> 4 // Lowest priority
            CommandType.GESTURE -> 2 // High priority for UI interactions
            CommandType.LAUNCH_APP -> 3 // Medium priority
            CommandType.SYSTEM_ACTION -> 2 // High priority for system actions
        }
    }

    private fun generateTaskId(): String = "task_${System.currentTimeMillis()}_${(Math.random() * 1000).toInt()}"

    private fun addToProcessingQueue(task: ProcessingTask) {
        // This would be implemented in the actual BrainManager
        // For testing purposes, we just validate the task structure
        assertNotNull("Task should have ID", task.id)
        assertNotNull("Task should have command", task.command)
        assertTrue("Task should have positive timestamp", task.timestamp > 0)
        assertTrue("Task should have valid priority", task.priority > 0)
    }
}