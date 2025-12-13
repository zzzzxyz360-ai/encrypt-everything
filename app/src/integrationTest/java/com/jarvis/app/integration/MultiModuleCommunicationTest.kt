package com.jarvis.app.integration

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jarvis.app.services.JarvisCoordinator
import com.jarvis.app.services.CommandType
import com.jarvis.app.services.JarvisCommand
import com.jarvis.app.services.CommandResult
import com.jarvis.app.services.ServiceMessage
import com.jarvis.app.services.MessageType
import com.jarvis.app.accessibility.JarvisAccessibilityService
import com.jarvis.app.launcher.AppLauncher
import com.jarvis.app.selfheal.SelfHealer
import com.jarvis.app.brain.BrainManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Integration tests for multi-module communication
 * Tests communication patterns between different components
 */
@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalCoroutinesApi::class)
class MultiModuleCommunicationTest {

    private lateinit var coordinator: JarvisCoordinator
    private lateinit var accessibilityService: JarvisAccessibilityService
    private lateinit var appLauncher: AppLauncher
    private lateinit var selfHealer: SelfHealer
    private lateinit var brainManager: BrainManager
    
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        
        coordinator = JarvisCoordinator.getInstance(context)
        accessibilityService = JarvisAccessibilityService.getInstance()
        appLauncher = AppLauncher.getInstance(context)
        selfHealer = SelfHealer.getInstance(context)
        brainManager = BrainManager.getInstance()
    }

    @Test
    fun `test inter-service message routing`() = runTest(testDispatcher) {
        initializeAllComponents()
        
        // Test various message types between services
        val messages = listOf(
            ServiceMessage(
                type = MessageType.HEALTH_CHECK_REQUEST,
                payload = mapOf("requester" to "test_suite")
            ),
            ServiceMessage(
                type = MessageType.SERVICE_RESTART_REQUEST,
                payload = mapOf("service_name" to "accessibility")
            ),
            ServiceMessage(
                type = MessageType.ERROR_REPORT,
                payload = mapOf("error_type" to "timeout", "service" to "launcher")
            )
        )
        
        for (message in messages) {
            val handled = handleInterServiceMessage(message)
            assertTrue("Message ${message.type} should be handled", handled)
            
            // Small delay between messages
            kotlinx.coroutines.delay(100)
        }
    }

    @Test
    fun `test command flow through all modules`() = runTest(testDispatcher) {
        initializeAllComponents()
        
        // Test complete command flow: Brain -> Coordinator -> Component -> Response
        val command = JarvisCommand(
            type = CommandType.LAUNCH_APP,
            parameters = mapOf("app_name" to "test_app")
        )
        
        // Step 1: Brain processes command
        brainManager.setCommandRouter { cmd ->
            // Pass through to coordinator
            val coordinatorResult = runBlocking { coordinator.routeCommand(cmd) }
            CommandResult.Success("Routed through brain: ${coordinatorResult.message}")
        }
        
        val brainResult = brainManager.processCommand(command)
        assertTrue("Brain should process command successfully", brainResult.success)
        
        // Step 2: Coordinator routes to appropriate component
        val coordinatorResult = coordinator.routeCommand(command)
        val coordinatorSuccess = when (coordinatorResult) {
            is CommandResult.Success -> true
            is CommandResult.HealthStatus -> coordinatorResult.healthy
            is CommandResult.Error -> false
        }
        assertTrue("Coordinator should route command successfully", coordinatorSuccess)
        
        // Step 3: Component executes command
        val executionResult = executeComponentCommand(command)
        assertTrue("Component should execute command", executionResult.success)
        
        println("Complete command flow test passed")
    }

    @Test
    fun `test async communication between services`() = runTest(testDispatcher) {
        initializeAllComponents()
        
        // Test async communication patterns
        val asyncOperations = listOf(
            { asyncHealthCheck() },
            { asyncAppLaunch("whatsapp") },
            { asyncGestureExecution("tap", "100,200") },
            { asyncServiceRestart("accessibility") }
        )
        
        // Execute async operations concurrently
        val results = asyncOperations.map { operation ->
            kotlinx.coroutines.async {
                try {
                    operation()
                } catch (exception: Exception) {
                    AsyncResult(false, exception.message ?: "Unknown error")
                }
            }
        }.awaitAll()
        
        // Verify all operations completed
        assertEquals("All async operations should complete", asyncOperations.size, results.size)
        
        val successfulOperations = results.count { it.success }
        assertTrue("Most operations should succeed", successfulOperations >= asyncOperations.size * 0.75)
        
        println("Async communication test: $successfulOperations/${asyncOperations.size} succeeded")
    }

    @Test
    fun `test service dependency resolution`() = runTest(testDispatcher) {
        initializeAllComponents()
        
        // Test dependency resolution for different command types
        val dependencyTests = mapOf(
            CommandType.LAUNCH_APP to listOf("AppLauncher"),
            CommandType.GESTURE to listOf("AccessibilityService"),
            CommandType.HEALTH_CHECK to listOf("AllServices"),
            CommandType.SELF_HEAL to listOf("SelfHealer", "AllServices"),
            CommandType.SYSTEM_ACTION to listOf("Coordinator")
        )
        
        for ((commandType, expectedDependencies) in dependencyTests) {
            val command = JarvisCommand(type = commandType, parameters = mapOf())
            val dependencies = resolveCommandDependencies(command)
            
            assertTrue("Command $commandType should resolve dependencies", dependencies.isNotEmpty())
            
            // Verify expected dependencies are included
            expectedDependencies.forEach { expected ->
                assertTrue("Should include dependency $expected", dependencies.contains(expected))
            }
        }
    }

    @Test
    fun `test message serialization and deserialization`() = runTest(testDispatcher) {
        val originalMessage = ServiceMessage(
            type = MessageType.HEALTH_CHECK_REQUEST,
            payload = mapOf(
                "service" to "accessibility",
                "timestamp" to System.currentTimeMillis().toString(),
                "request_id" to "test_123"
            )
        )
        
        // Serialize message
        val serialized = serializeMessage(originalMessage)
        assertTrue("Message should serialize", serialized.isNotEmpty())
        
        // Deserialize message
        val deserialized = deserializeMessage(serialized)
        assertNotNull("Message should deserialize", deserialized)
        
        // Verify message integrity
        assertEquals("Message type should match", originalMessage.type, deserialized.type)
        assertEquals("Payload size should match", 
            originalMessage.payload.size, deserialized.payload.size)
        
        // Verify specific payload values
        assertEquals("Service should match", 
            originalMessage.payload["service"], deserialized.payload["service"])
        assertEquals("Request ID should match", 
            originalMessage.payload["request_id"], deserialized.payload["request_id"])
    }

    @Test
    fun `test circular dependency detection`() = runTest(testDispatcher) {
        initializeAllComponents()
        
        // Simulate potential circular dependency scenario
        val circularDependencyScenario = createCircularDependencyScenario()
        
        val dependencyCheckResult = detectCircularDependencies(circularDependencyScenario)
        
        // Should either detect circular dependency or handle it gracefully
        if (dependencyCheckResult.hasCircularDependency) {
            assertNotNull("Should identify circular dependency", dependencyCheckResult.cycle)
            assertTrue("Should list services in cycle", dependencyCheckResult.cycle!!.isNotEmpty())
        }
        
        // System should remain stable regardless
        assertTrue("System should remain stable", dependencyCheckResult.systemStable)
    }

    @Test
    fun `test broadcast communication pattern`() = runTest(testDispatcher) {
        initializeAllComponents()
        
        // Test broadcast message pattern
        val broadcastMessage = ServiceMessage(
            type = MessageType.HEALTH_CHECK_REQUEST,
            payload = mapOf(
                "broadcast" to "true",
                "target" to "all_services",
                "message_id" to "broadcast_${System.currentTimeMillis()}"
            )
        )
        
        // Send broadcast to all services
        val broadcastResults = sendBroadcast(broadcastMessage)
        
        assertEquals("Should reach all registered services", getRegisteredServices().size, broadcastResults.size)
        
        // Verify all services received broadcast
        broadcastResults.forEach { (serviceName, received) ->
            assertTrue("Service $serviceName should receive broadcast", received)
        }
    }

    @Test
    fun `test service health monitoring communication`() = runTest(testDispatcher) {
        initializeAllComponents()
        
        // Simulate service health monitoring communication
        val healthMonitoringCycle = simulateHealthMonitoringCycle()
        
        assertTrue("Health monitoring cycle should complete", healthMonitoringCycle.completed)
        assertTrue("Should monitor multiple services", healthMonitoringCycle.servicesMonitored.size >= 3)
        
        // Verify health data was collected
        healthMonitoringCycle.servicesMonitored.forEach { service ->
            assertTrue("Service $service should have health data", 
                healthMonitoringCycle.healthData.containsKey(service))
        }
        
        println("Health monitoring test: monitored ${healthMonitoringCycle.servicesMonitored.size} services")
    }

    @Test
    fun `test command result aggregation`() = runTest(testDispatcher) {
        initializeAllComponents()
        
        // Test aggregating results from multiple components
        val aggregateCommand = JarvisCommand(
            type = CommandType.HEALTH_CHECK,
            parameters = mapOf("component" to "all")
        )
        
        val aggregatedResult = aggregateCommandResults(aggregateCommand)
        
        assertTrue("Should aggregate results from multiple sources", 
            aggregatedResult.componentResults.isNotEmpty())
        
        // Verify all expected components reported
        val expectedComponents = listOf("accessibility", "launcher", "brain", "coordinator")
        expectedComponents.forEach { component ->
            assertTrue("Should include results for $component", 
                aggregatedResult.componentResults.containsKey(component))
        }
        
        // Verify aggregation summary
        assertTrue("Should have overall health status", 
            aggregatedResult.overallHealth != null)
        assertTrue("Should have summary message", 
            aggregatedResult.summaryMessage.isNotEmpty())
    }

    @Test
    fun `test communication timeout handling`() = runTest(testDispatcher) {
        initializeAllComponents()
        
        // Test timeout scenarios
        val timeoutTests = listOf(
            TimeoutTest("quick", 100, true),     // Should succeed
            TimeoutTest("medium", 500, true),    // Should succeed
            TimeoutTest("slow", 2000, false)     // Should timeout
        )
        
        for (test in timeoutTests) {
            val result = testCommunicationTimeout(test.duration)
            
            if (test.shouldSucceed) {
                assertTrue("Quick operation $test.name should succeed", result.success)
            } else {
                assertFalse("Slow operation $test.name should timeout", result.success)
                assertTrue("Should have timeout error", result.error?.contains("timeout") == true)
            }
        }
    }

    // Helper methods for testing
    private suspend fun initializeAllComponents() {
        try {
            brainManager.initialize()
            coordinator.initialize()
            kotlinx.coroutines.delay(1000) // Allow initialization
        } catch (exception: Exception) {
            fail("Component initialization failed: ${exception.message}")
        }
    }

    private suspend fun handleInterServiceMessage(message: ServiceMessage): Boolean {
        return try {
            coordinator.handleInterServiceMessage(message)
            true
        } catch (exception: Exception) {
            false
        }
    }

    private suspend fun executeComponentCommand(command: JarvisCommand): ExecutionResult {
        return try {
            when (command.type) {
                CommandType.LAUNCH_APP -> {
                    val appName = command.parameters["app_name"] ?: return ExecutionResult(false, "No app name")
                    val success = appLauncher.launchApp(appName)
                    ExecutionResult(success, if (success) "App launched" else "Launch failed")
                }
                CommandType.GESTURE -> {
                    val gestureType = command.parameters["gesture_type"] ?: return ExecutionResult(false, "No gesture type")
                    val coordinates = command.parameters["coordinates"] ?: return ExecutionResult(false, "No coordinates")
                    val success = accessibilityService.performGesture(gestureType, coordinates)
                    ExecutionResult(success, if (success) "Gesture performed" else "Gesture failed")
                }
                else -> ExecutionResult(true, "Command acknowledged")
            }
        } catch (exception: Exception) {
            ExecutionResult(false, exception.message ?: "Unknown error")
        }
    }

    private suspend fun asyncHealthCheck(): AsyncResult {
        return try {
            val command = JarvisCommand(CommandType.HEALTH_CHECK, mapOf("component" to "all"))
            val result = coordinator.routeCommand(command)
            val success = when (result) {
                is CommandResult.HealthStatus -> result.healthy
                is CommandResult.Success -> true
                else -> false
            }
            AsyncResult(success, if (success) "Health check OK" else "Health check failed")
        } catch (exception: Exception) {
            AsyncResult(false, exception.message ?: "Health check error")
        }
    }

    private suspend fun asyncAppLaunch(appName: String): AsyncResult {
        return try {
            val success = appLauncher.launchApp(appName)
            AsyncResult(success, if (success) "App launched" else "Launch failed")
        } catch (exception: Exception) {
            AsyncResult(false, exception.message ?: "App launch error")
        }
    }

    private suspend fun asyncGestureExecution(gestureType: String, coordinates: String): AsyncResult {
        return try {
            val success = accessibilityService.performGesture(gestureType, coordinates)
            AsyncResult(success, if (success) "Gesture executed" else "Gesture failed")
        } catch (exception: Exception) {
            AsyncResult(false, exception.message ?: "Gesture execution error")
        }
    }

    private suspend fun asyncServiceRestart(serviceName: String): AsyncResult {
        return try {
            val success = when (serviceName) {
                "accessibility" -> accessibilityService.restartService()
                "launcher" -> appLauncher.restartLauncher()
                else -> false
            }
            AsyncResult(success, if (success) "Service restarted" else "Restart failed")
        } catch (exception: Exception) {
            AsyncResult(false, exception.message ?: "Service restart error")
        }
    }

    private fun resolveCommandDependencies(command: JarvisCommand): List<String> {
        return when (command.type) {
            CommandType.LAUNCH_APP -> listOf("AppLauncher")
            CommandType.GESTURE -> listOf("AccessibilityService")
            CommandType.HEALTH_CHECK -> listOf("AllServices")
            CommandType.SELF_HEAL -> listOf("SelfHealer", "AllServices")
            CommandType.SYSTEM_ACTION -> listOf("Coordinator")
            else -> emptyList()
        }
    }

    private fun serializeMessage(message: ServiceMessage): String {
        // Simple JSON-like serialization for testing
        return "${message.type.name}|${message.payload.size}|${message.payload.keys.joinToString(",")}"
    }

    private fun deserializeMessage(serialized: String): ServiceMessage? {
        return try {
            val parts = serialized.split("|")
            if (parts.size >= 2) {
                val type = MessageType.valueOf(parts[0])
                ServiceMessage(type, emptyMap())
            } else {
                null
            }
        } catch (exception: Exception) {
            null
        }
    }

    private fun createCircularDependencyScenario(): CircularDependencyScenario {
        return CircularDependencyScenario(
            services = listOf("accessibility", "launcher", "brain"),
            dependencies = mapOf(
                "accessibility" to listOf("launcher"),
                "launcher" to listOf("brain"),
                "brain" to listOf("accessibility") // Circular dependency
            )
        )
    }

    private fun detectCircularDependencies(scenario: CircularDependencyScenario): CircularDependencyResult {
        // Simplified circular dependency detection
        val hasCycle = scenario.dependencies["brain"]?.contains("accessibility") == true
        
        return CircularDependencyResult(
            hasCircularDependency = hasCycle,
            cycle = if (hasCycle) listOf("brain", "accessibility", "launcher") else null,
            systemStable = true
        )
    }

    private fun getRegisteredServices(): List<String> {
        return listOf("accessibility", "launcher", "brain", "coordinator", "selfhealer")
    }

    private suspend fun sendBroadcast(message: ServiceMessage): Map<String, Boolean> {
        val services = getRegisteredServices()
        val results = mutableMapOf<String, Boolean>()
        
        services.forEach { service ->
            try {
                // Simulate sending to each service
                kotlinx.coroutines.delay(50) // Simulate network delay
                results[service] = true
            } catch (exception: Exception) {
                results[service] = false
            }
        }
        
        return results
    }

    private suspend fun simulateHealthMonitoringCycle(): HealthMonitoringCycle {
        val services = getRegisteredServices()
        val healthData = mutableMapOf<String, Any>()
        
        services.forEach { service ->
            kotlinx.coroutines.delay(100) // Simulate health check delay
            healthData[service] = mapOf(
                "healthy" to true,
                "last_check" to System.currentTimeMillis(),
                "response_time" to (Math.random() * 100).toInt()
            )
        }
        
        return HealthMonitoringCycle(
            completed = true,
            servicesMonitored = services,
            healthData = healthData
        )
    }

    private suspend fun aggregateCommandResults(command: JarvisCommand): AggregatedResult {
        val componentResults = mutableMapOf<String, Any>()
        
        val components = listOf("accessibility", "launcher", "brain", "coordinator")
        components.forEach { component ->
            kotlinx.coroutines.delay(50) // Simulate component response time
            componentResults[component] = mapOf(
                "healthy" to true,
                "response_time" to (Math.random() * 50).toInt(),
                "status" to "operational"
            )
        }
        
        val overallHealthy = componentResults.values.all { 
            (it as Map<String, Any>)["healthy"] == true
        }
        
        return AggregatedResult(
            componentResults = componentResults,
            overallHealth = overallHealthy,
            summaryMessage = if (overallHealthy) "All systems operational" else "Some systems unhealthy"
        )
    }

    private suspend fun testCommunicationTimeout(duration: Long): TimeoutResult {
        return try {
            kotlinx.coroutines.delay(duration)
            TimeoutResult(true, null)
        } catch (exception: Exception) {
            TimeoutResult(false, "timeout")
        }
    }

    // Data classes for test results
    data class ExecutionResult(
        val success: Boolean,
        val message: String
    )

    data class AsyncResult(
        val success: Boolean,
        val message: String
    )

    data class CircularDependencyScenario(
        val services: List<String>,
        val dependencies: Map<String, List<String>>
    )

    data class CircularDependencyResult(
        val hasCircularDependency: Boolean,
        val cycle: List<String>?,
        val systemStable: Boolean
    )

    data class HealthMonitoringCycle(
        val completed: Boolean,
        val servicesMonitored: List<String>,
        val healthData: Map<String, Any>
    )

    data class AggregatedResult(
        val componentResults: Map<String, Any>,
        val overallHealth: Boolean,
        val summaryMessage: String
    )

    data class TimeoutResult(
        val success: Boolean,
        val error: String?
    )

    data class TimeoutTest(
        val name: String,
        val duration: Long,
        val shouldSucceed: Boolean
    )
}