package com.jarvis.app.accessibility

import android.accessibilityservice.*
import android.content.Context
import android.graphics.Point
import android.graphics.Rect
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Jarvis Accessibility Service - Handles gesture automation and UI interaction
 */
class JarvisAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "JarvisAccessibilityService"
        
        @Volatile
        private var INSTANCE: JarvisAccessibilityService? = null
        
        fun getInstance(): JarvisAccessibilityService {
            return INSTANCE ?: throw IllegalStateException("AccessibilityService not initialized")
        }
    }

    private val _serviceState = MutableStateFlow(ServiceState.DISCONNECTED)
    val serviceState: StateFlow<ServiceState> = _serviceState.asStateFlow()

    private val _lastGesture = MutableStateFlow<String?>(null)
    val lastGesture: StateFlow<String?> = _lastGesture.asStateFlow()

    private var lastPerformTime = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.i(TAG, "Accessibility service connected")
        
        INSTANCE = this
        _serviceState.value = ServiceState.CONNECTED
        
        configureService()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event?.let {
            Log.d(TAG, "Accessibility event: ${it.eventType}")
            // Handle accessibility events if needed
        }
    }

    override fun onInterrupt() {
        Log.w(TAG, "Accessibility service interrupted")
        _serviceState.value = ServiceState.INTERRUPTED
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.i(TAG, "Accessibility service destroyed")
        _serviceState.value = ServiceState.DISCONNECTED
        INSTANCE = null
    }

    /**
     * Configure accessibility service
     */
    private fun configureService() {
        // Configure service settings
        val config = AccessibilityServiceInfo().apply {
            eventTypes = AccessibilityEvent.TYPE_VIEW_CLICKED or
                    AccessibilityEvent.TYPE_VIEW_FOCUSED or
                    AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
                    AccessibilityServiceInfo.FLAG_RETRIEVE_WINDOW_CONTENT
            notificationTimeout = 100
        }
        
        serviceInfo = config
        
        Log.d(TAG, "Accessibility service configured")
    }

    /**
     * Perform gesture automation
     */
    suspend fun performGesture(gestureType: String, coordinates: String): Boolean {
        if (_serviceState.value != ServiceState.CONNECTED) {
            Log.w(TAG, "Accessibility service not connected")
            return false
        }

        try {
            lastPerformTime = System.currentTimeMillis()
            
            val (x, y) = parseCoordinates(coordinates)
            
            when (gestureType.lowercase()) {
                "tap", "click" -> performTap(x, y)
                "long_press" -> performLongPress(x, y)
                "swipe_up" -> performSwipe(x, y, 0, -500)
                "swipe_down" -> performSwipe(x, y, 0, 500)
                "swipe_left" -> performSwipe(x, y, -500, 0)
                "swipe_right" -> performSwipe(x, y, 500, 0)
                "scroll_up" -> performScroll(x, y, -1)
                "scroll_down" -> performScroll(x, y, 1)
                else -> {
                    Log.w(TAG, "Unknown gesture type: $gestureType")
                    return false
                }
            }
            
            _lastGesture.value = "$gestureType at ($x, $y)"
            Log.d(TAG, "Performed gesture: $gestureType at ($x, $y)")
            
            return true
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to perform gesture", exception)
            return false
        }
    }

    /**
     * Parse coordinate string "x,y"
     */
    private fun parseCoordinates(coordinates: String): Pair<Int, Int> {
        val parts = coordinates.split(",")
        if (parts.size != 2) {
            throw IllegalArgumentException("Invalid coordinates format: $coordinates")
        }
        
        val x = parts[0].trim().toIntOrNull() 
            ?: throw IllegalArgumentException("Invalid x coordinate: ${parts[0]}")
        val y = parts[1].trim().toIntOrNull()
            ?: throw IllegalArgumentException("Invalid y coordinate: ${parts[1]}")
        
        return Pair(x, y)
    }

    /**
     * Perform tap gesture
     */
    private fun performTap(x: Int, y: Int) {
        val gestureDescription = GestureDescription.Builder()
            .addStroke(
                GestureDescription.StrokeDescription(
                    android.graphics.Path().apply {
                        moveTo(x.toFloat(), y.toFloat())
                    },
                    0,
                    100
                )
            )
            .build()
        
        dispatchGesture(gestureDescription, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                Log.d(TAG, "Tap gesture completed at ($x, $y)")
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                Log.w(TAG, "Tap gesture cancelled at ($x, $y)")
            }
        }, null)
    }

    /**
     * Perform long press gesture
     */
    private fun performLongPress(x: Int, y: Int) {
        val gestureDescription = GestureDescription.Builder()
            .addStroke(
                GestureDescription.StrokeDescription(
                    android.graphics.Path().apply {
                        moveTo(x.toFloat(), y.toFloat())
                    },
                    0,
                    1000 // Long press duration
                )
            )
            .build()
        
        dispatchGesture(gestureDescription, null, null)
    }

    /**
     * Perform swipe gesture
     */
    private fun performSwipe(startX: Int, startY: Int, deltaX: Int, deltaY: Int) {
        val gestureDescription = GestureDescription.Builder()
            .addStroke(
                GestureDescription.StrokeDescription(
                    android.graphics.Path().apply {
                        moveTo(startX.toFloat(), startY.toFloat())
                        lineTo((startX + deltaX).toFloat(), (startY + deltaY).toFloat())
                    },
                    0,
                    300
                )
            )
            .build()
        
        dispatchGesture(gestureDescription, null, null)
    }

    /**
     * Perform scroll gesture
     */
    private fun performScroll(x: Int, y: Int, direction: Int) {
        val scrollDistance = 500
        val deltaY = scrollDistance * direction
        
        performSwipe(x, y, 0, deltaY)
    }

    /**
     * Get current accessibility nodes
     */
    fun getAccessibleNodes(): List<AccessibilityNodeInfo> {
        return try {
            val rootNode = rootInActiveWindow
            if (rootNode != null) {
                val nodes = mutableListOf<AccessibilityNodeInfo>()
                collectNodes(rootNode, nodes)
                nodes
            } else {
                emptyList()
            }
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to get accessible nodes", exception)
            emptyList()
        }
    }

    /**
     * Recursively collect accessibility nodes
     */
    private fun collectNodes(node: AccessibilityNodeInfo, nodes: MutableList<AccessibilityNodeInfo>) {
        nodes.add(node)
        
        val childCount = node.childCount
        for (i in 0 until childCount) {
            val child = node.getChild(i)
            child?.let {
                collectNodes(it, nodes)
                it.recycle()
            }
        }
        
        node.recycle()
    }

    /**
     * Find node by text
     */
    fun findNodeByText(text: String): AccessibilityNodeInfo? {
        return try {
            val rootNode = rootInActiveWindow
            rootNode?.findAccessibilityNodeInfosByText(text)?.firstOrNull()
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to find node by text", exception)
            null
        }
    }

    /**
     * Check if service is healthy
     */
    fun isServiceHealthy(): Boolean {
        return _serviceState.value == ServiceState.CONNECTED && 
               rootInActiveWindow != null &&
               (System.currentTimeMillis() - lastPerformTime) < 60_000 // Active in last minute
    }

    /**
     * Restart accessibility service
     */
    suspend fun restartService(): Boolean {
        try {
            Log.i(TAG, "Restarting accessibility service...")
            
            // Disable and re-enable service
            // Note: This would require user interaction in real implementation
            
            _serviceState.value = ServiceState.CONNECTED
            Log.i(TAG, "Accessibility service restarted")
            
            return true
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to restart accessibility service", exception)
            return false
        }
    }

    /**
     * Get gesture history
     */
    fun getGestureHistory(): List<String> {
        // In real implementation, this would return recent gestures
        return listOf(_lastGesture.value).filterNotNull()
    }

    /**
     * Clear gesture history
     */
    fun clearGestureHistory() {
        _lastGesture.value = null
    }
}

// Service state enum
enum class ServiceState {
    DISCONNECTED,
    CONNECTED,
    INTERRUPTED,
    ERROR
}