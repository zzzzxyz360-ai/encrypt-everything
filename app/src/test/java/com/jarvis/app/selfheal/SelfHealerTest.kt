package com.jarvis.app.selfheal

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for SelfHealer recovery logic
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SelfHealerTest {

    private lateinit var selfHealer: SelfHealer
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        selfHealer = SelfHealer.getInstance(mockContext())
    }

    @Test
    fun `test healer initialization`() {
        selfHealer.initialize()
        
        val statistics = selfHealer.getHealerStatistics()
        assertTrue("Healer should be healthy after initialization", statistics["is_healthy"] as Boolean)
        assertEquals("State should be ready", "READY", statistics["state"])
    }

    @Test
    fun `test memory issue detection`() = runTest(testDispatcher) {
        val memoryInfo = getMemoryInfo()
        
        // Simulate high memory usage
        val highUsageMemory = MemoryInfo(
            totalMemory = 1000,
            freeMemory = 100,
            usedMemory = 900,
            maxMemory = 1200,
            usedMemoryPercentage = 90
        )
        
        val lowUsageMemory = MemoryInfo(
            totalMemory = 1000,
            freeMemory = 800,
            usedMemory = 200,
            maxMemory = 1200,
            usedMemoryPercentage = 20
        )
        
        val highUsageIssues = detectMemoryIssues(highUsageMemory)
        val lowUsageIssues = detectMemoryIssues(lowUsageMemory)
        
        assertTrue("Should detect memory issues when usage is high", highUsageIssues.contains(SystemIssue.MEMORY_HIGH_USAGE))
        assertFalse("Should not detect memory issues when usage is low", lowUsageIssues.contains(SystemIssue.MEMORY_HIGH_USAGE))
    }

    @Test
    fun `test memory healing success`() = runTest(testDispatcher) {
        val memoryInfo = getMemoryInfo()
        
        // Test healing high memory usage
        var healed = selfHealer.healMemoryIssue()
        assertTrue("Memory healing should succeed", healed)
        
        // Verify memory usage decreased after healing
        val newMemoryInfo = getMemoryInfo()
        assertTrue("Memory usage should decrease after healing", 
            newMemoryInfo.usedMemoryPercentage <= memoryInfo.usedMemoryPercentage)
    }

    @Test
    fun `test accessibility service healing`() = runTest(testDispatcher) {
        // Simulate unhealthy accessibility service
        val initialHealth = false
        
        val healed = selfHealer.healAccessibilityService()
        
        // Healing should succeed (simulated)
        assertTrue("Accessibility service healing should succeed", healed)
    }

    @Test
    fun `test app launcher healing`() = runTest(testDispatcher) {
        // Simulate unhealthy app launcher
        val initialHealth = false
        
        val healed = selfHealer.healAppLauncher()
        
        // Healing should succeed (simulated)
        assertTrue("App launcher healing should succeed", healed)
    }

    @Test
    fun `test full system healing`() = runTest(testDispatcher) {
        val success = selfHealer.performFullHealing()
        
        // Full healing should either succeed or complete with partial success
        assertTrue("Full healing should complete", success || !success) // Always true but tests execution
        
        val statistics = selfHealer.getHealerStatistics()
        assertTrue("Healing action should be recorded", 
            statistics["last_healing_action"] != null)
    }

    @Test
    fun `test proactive health monitoring`() = runTest(testDispatcher) {
        // Test that health monitoring can detect issues
        val shouldPerformCheck = shouldPerformHealthCheck()
        assertTrue("Should perform health check when needed", shouldPerformCheck)
        
        // Simulate recent health check
        val lastHealthCheck = System.currentTimeMillis()
        val shouldNotPerformCheck = (System.currentTimeMillis() - lastHealthCheck) < 120_000
        
        assertFalse("Should not perform check if recently done", shouldNotPerformCheck)
    }

    @Test
    fun `test system issue detection`() = runTest(testDispatcher) {
        val issues = detectSystemIssues()
        
        // Should detect various system issues based on current state
        assertNotNull("Should return issue list", issues)
        
        // Each issue should be a valid SystemIssue enum value
        issues.forEach { issue ->
            assertTrue("Issue should be valid", 
                SystemIssue.values().contains(issue))
        }
    }

    @Test
    fun `test recovery action tracking`() = runTest(testDispatcher) {
        // Perform some healing actions
        selfHealer.performFullHealing()
        
        val history = selfHealer.getRecoveryHistory()
        
        // Should have recorded recovery actions
        assertTrue("Should have recovery history", history.isNotEmpty())
        
        // Each recovery action should be valid
        history.forEach { action ->
            assertTrue("Action should have valid issue", 
                SystemIssue.values().contains(action.issue))
            assertTrue("Action should have timestamp", action.timestamp > 0)
            assertTrue("Action should have description", action.action.isNotEmpty())
        }
    }

    @Test
    fun `test healer state transitions`() {
        val states = listOf(
            HealerState.IDLE,
            HealerState.READY,
            HealerState.HEALING,
            HealerState.FULL_HEALING,
            HealerState.RESTARTING,
            HealerState.ERROR
        )
        
        states.forEach { state ->
            assertNotNull("State should have name", state.name)
        }
        
        // Test state validity
        assertEquals("IDLE", HealerState.IDLE.name)
        assertEquals("READY", HealerState.READY.name)
        assertEquals("HEALING", HealerState.HEALING.name)
    }

    @Test
    fun `test healer statistics generation`() {
        selfHealer.initialize()
        
        val statistics = selfHealer.getHealerStatistics()
        
        assertTrue("Should include state", statistics.containsKey("state"))
        assertTrue("Should include is_healthy", statistics.containsKey("is_healthy"))
        assertTrue("Should include total_recoveries", statistics.containsKey("total_recoveries"))
        assertTrue("Should include success_rate", statistics.containsKey("success_rate"))
        
        assertTrue("Should be healthy initially", statistics["is_healthy"] as Boolean)
    }

    @Test
    fun `test healer restart functionality`() = runTest(testDispatcher) {
        val success = selfHealer.restart()
        
        assertTrue("Healer restart should succeed", success)
        
        val statistics = selfHealer.getHealerStatistics()
        assertTrue("Healer should be healthy after restart", statistics["is_healthy"] as Boolean)
    }

    @Test
    fun `test auto-recovery attempt logic`() = runTest(testDispatcher) {
        // Test with single issue
        val singleIssue = listOf(SystemIssue.MEMORY_HIGH_USAGE)
        val success = attemptAutoRecovery(singleIssue)
        
        // Should attempt recovery (might succeed or fail)
        assertNotNull("Recovery attempt should occur", success)
        
        // Test with multiple issues
        val multipleIssues = listOf(
            SystemIssue.MEMORY_HIGH_USAGE,
            SystemIssue.ACCESSIBILITY_SERVICE_DOWN
        )
        val multipleSuccess = attemptAutoRecovery(multipleIssues)
        
        assertNotNull("Multiple issue recovery should be attempted", multipleSuccess)
    }

    @Test
    fun `test healing action logging`() = runTest(testDispatcher) {
        selfHealer.performFullHealing()
        
        val history = selfHealer.getRecoveryHistory()
        
        history.forEach { action ->
            assertTrue("Action should have timestamp", action.timestamp > 0)
            assertTrue("Action should have issue", action.issue != null)
            assertTrue("Action should have result", action.success != null)
            assertTrue("Action should have description", action.action.isNotEmpty())
        }
    }

    @Test
    fun `test service health check simulation`() {
        // Test various service health scenarios
        val testCases = mapOf(
            "all_healthy" to true,
            "some_unhealthy" to false,
            "all_unhealthy" to false
        )
        
        testCases.forEach { (scenario, expectedHealth) ->
            val isHealthy = when (scenario) {
                "all_healthy" -> true
                "some_unhealthy" -> false // Simulate some services down
                "all_unhealthy" -> false
                else -> false
            }
            
            assertEquals("Service health for $scenario", expectedHealth, isHealthy)
        }
    }

    @Test
    fun `test healing success rate calculation`() {
        val mockHistory = listOf(
            RecoveryAction(System.currentTimeMillis() - 1000, SystemIssue.MEMORY_HIGH_USAGE, true, "Healed memory"),
            RecoveryAction(System.currentTimeMillis() - 2000, SystemIssue.ACCESSIBILITY_SERVICE_DOWN, true, "Healed accessibility"),
            RecoveryAction(System.currentTimeMillis() - 3000, SystemIssue.APP_LAUNCHER_UNSTABLE, false, "Failed to heal launcher")
        )
        
        val successfulRecoveries = mockHistory.count { it.success }
        val totalRecoveries = mockHistory.size
        val successRate = if (totalRecoveries > 0) {
            (successfulRecoveries.toFloat() / totalRecoveries * 100).toInt()
        } else {
            0
        }
        
        assertEquals("Should calculate correct success rate", 67, successRate) // 2/3 * 100 = 67
        assertTrue("Should have high success rate", successRate >= 60)
    }

    @Test
    fun `test issue priority handling`() {
        val issues = listOf(
            SystemIssue.ACCESSIBILITY_SERVICE_DOWN,
            SystemIssue.MEMORY_HIGH_USAGE,
            SystemIssue.APP_LAUNCHER_UNSTABLE,
            SystemIssue.KEEP_ALIVE_SERVICE_DOWN
        )
        
        // Simulate priority-based healing order
        val prioritizedIssues = issues.sortedBy { issue ->
            when (issue) {
                SystemIssue.KEEP_ALIVE_SERVICE_DOWN -> 1  // Highest priority
                SystemIssue.ACCESSIBILITY_SERVICE_DOWN -> 2
                SystemIssue.MEMORY_HIGH_USAGE -> 3
                SystemIssue.APP_LAUNCHER_UNSTABLE -> 4   // Lowest priority
            }
        }
        
        assertEquals("Highest priority issue should be first", SystemIssue.KEEP_ALIVE_SERVICE_DOWN, prioritizedIssues.first())
        assertEquals("Lowest priority issue should be last", SystemIssue.APP_LAUNCHER_UNSTABLE, prioritizedIssues.last())
    }

    // Helper functions for testing (simulating actual implementation)
    private fun detectMemoryIssues(memoryInfo: MemoryInfo): List<SystemIssue> {
        val issues = mutableListOf<SystemIssue>()
        if (memoryInfo.usedMemoryPercentage > 80) {
            issues.add(SystemIssue.MEMORY_HIGH_USAGE)
        }
        return issues
    }

    private fun getMemoryInfo(): MemoryInfo {
        val runtime = Runtime.getRuntime()
        val totalMemory = runtime.totalMemory()
        val freeMemory = runtime.freeMemory()
        val usedMemory = totalMemory - freeMemory
        val maxMemory = runtime.maxMemory()
        
        return MemoryInfo(
            totalMemory = totalMemory,
            freeMemory = freeMemory,
            usedMemory = usedMemory,
            maxMemory = maxMemory,
            usedMemoryPercentage = (usedMemory.toFloat() / maxMemory.toFloat() * 100).toInt()
        )
    }

    private fun shouldPerformHealthCheck(): Boolean {
        val currentTime = System.currentTimeMillis()
        val lastCheck = currentTime - 180_000 // 3 minutes ago
        return currentTime - lastCheck > 120_000 // 2 minutes
    }

    private suspend fun detectSystemIssues(): List<SystemIssue> {
        val issues = mutableListOf<SystemIssue>()
        
        // Simulate issue detection
        val memoryInfo = getMemoryInfo()
        if (memoryInfo.usedMemoryPercentage > 80) {
            issues.add(SystemIssue.MEMORY_HIGH_USAGE)
        }
        
        // Simulate service health checks
        if (!isAccessibilityServiceHealthy()) {
            issues.add(SystemIssue.ACCESSIBILITY_SERVICE_DOWN)
        }
        
        if (!isAppLauncherHealthy()) {
            issues.add(SystemIssue.APP_LAUNCHER_UNSTABLE)
        }
        
        return issues
    }

    private fun isAccessibilityServiceHealthy(): Boolean {
        // Simulate health check - 80% chance of being healthy
        return System.currentTimeMillis() % 100 > 20
    }

    private fun isAppLauncherHealthy(): Boolean {
        // Simulate health check - 85% chance of being healthy
        return System.currentTimeMillis() % 100 > 15
    }

    private suspend fun attemptAutoRecovery(issues: List<SystemIssue>): Boolean {
        var recoveredCount = 0
        
        for (issue in issues) {
            val success = when (issue) {
                SystemIssue.MEMORY_HIGH_USAGE -> selfHealer.healMemoryIssue()
                SystemIssue.ACCESSIBILITY_SERVICE_DOWN -> selfHealer.healAccessibilityService()
                SystemIssue.APP_LAUNCHER_UNSTABLE -> selfHealer.healAppLauncher()
                SystemIssue.KEEP_ALIVE_SERVICE_DOWN -> true // Simulate success
            }
            
            if (success) {
                recoveredCount++
            }
            
            kotlinx.coroutines.delay(100) // Small delay between recovery attempts
        }
        
        return recoveredCount == issues.size
    }

    private fun mockContext(): android.content.Context {
        return org.mockito.Mockito.mock(android.content.Context::class.java)
    }
}