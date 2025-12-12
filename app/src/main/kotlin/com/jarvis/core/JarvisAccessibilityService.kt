package com.jarvis.core

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Point
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.util.Log

class JarvisAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "JarvisAccessibilityService"
        private const val SAFE_CLICK_RETRY_DELAY = 500L
        private const val SAFE_CLICK_MAX_RETRIES = 3
        private const val GESTURE_DURATION_MS = 100L
        private const val SWIPE_DURATION_MS = 300L
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Handle accessibility events from the system
        when (event?.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                Log.d(TAG, "Window state changed: ${event.packageName}")
            }
        }
    }

    override fun onInterrupt() {
        // Handle service interruption
        Log.d(TAG, "Accessibility service interrupted")
    }

    /**
     * Get the current package name from the root node in active window
     */
    fun getCurrentPackage(): String {
        return try {
            rootInActiveWindow?.packageName?.toString() ?: ""
        } catch (e: Exception) {
            Log.e(TAG, "Error getting current package: ${e.message}")
            ""
        }
    }

    /**
     * Verify if a specific app is currently open
     */
    fun isAppOpen(packageName: String): Boolean {
        return try {
            val currentPackage = getCurrentPackage()
            currentPackage == packageName
        } catch (e: Exception) {
            Log.e(TAG, "Error checking if app is open: ${e.message}")
            false
        }
    }

    /**
     * Safe click handler with retry logic
     * Checks if current package matches expected package before clicking
     */
    fun safeClick(point: Point, expectedPackage: String) {
        var retries = 0
        while (retries < SAFE_CLICK_MAX_RETRIES) {
            if (isAppOpen(expectedPackage)) {
                tap(point)
                Log.d(TAG, "Safe click executed at ${point.x}, ${point.y}")
                return
            }

            if (retries < SAFE_CLICK_MAX_RETRIES - 1) {
                Log.d(TAG, "Package mismatch. Retrying safe click... (${retries + 1}/$SAFE_CLICK_MAX_RETRIES)")
                Thread.sleep(SAFE_CLICK_RETRY_DELAY)
            }
            retries++
        }

        Log.e(TAG, "Safe click failed after $SAFE_CLICK_MAX_RETRIES retries. Expected: $expectedPackage, Current: ${getCurrentPackage()}")
    }

    /**
     * Perform a tap gesture at the specified point
     */
    fun tap(point: Point) {
        val path = Path()
        path.moveTo(point.x.toFloat(), point.y.toFloat())

        val stroke = GestureDescription.StrokeDescription(path, 0, GESTURE_DURATION_MS)
        val gestureDescription = GestureDescription.Builder()
            .addStroke(stroke)
            .build()

        dispatchGesture(gestureDescription) { success ->
            if (success) {
                Log.d(TAG, "Tap gesture executed successfully at ${point.x}, ${point.y}")
            } else {
                Log.e(TAG, "Tap gesture failed at ${point.x}, ${point.y}")
            }
        }
    }

    /**
     * Perform a swipe up gesture
     */
    fun swipeUp(startPoint: Point, distance: Int = 500) {
        val endPoint = Point(startPoint.x, startPoint.y - distance)
        swipe(startPoint, endPoint)
    }

    /**
     * Perform a swipe down gesture
     */
    fun swipeDown(startPoint: Point, distance: Int = 500) {
        val endPoint = Point(startPoint.x, startPoint.y + distance)
        swipe(startPoint, endPoint)
    }

    /**
     * Generic swipe gesture from start point to end point
     */
    private fun swipe(startPoint: Point, endPoint: Point) {
        val path = Path()
        path.moveTo(startPoint.x.toFloat(), startPoint.y.toFloat())
        path.lineTo(endPoint.x.toFloat(), endPoint.y.toFloat())

        val stroke = GestureDescription.StrokeDescription(path, 0, SWIPE_DURATION_MS)
        val gestureDescription = GestureDescription.Builder()
            .addStroke(stroke)
            .build()

        dispatchGesture(gestureDescription) { success ->
            if (success) {
                Log.d(TAG, "Swipe gesture executed successfully from (${startPoint.x}, ${startPoint.y}) to (${endPoint.x}, ${endPoint.y})")
            } else {
                Log.e(TAG, "Swipe gesture failed from (${startPoint.x}, ${startPoint.y}) to (${endPoint.x}, ${endPoint.y})")
            }
        }
    }

    /**
     * Press the Home button
     */
    fun pressHome() {
        try {
            performGlobalAction(GLOBAL_ACTION_HOME)
            Log.d(TAG, "Home button pressed")
        } catch (e: Exception) {
            Log.e(TAG, "Error pressing Home button: ${e.message}")
        }
    }

    /**
     * Press the Back button
     */
    fun pressBack() {
        try {
            performGlobalAction(GLOBAL_ACTION_BACK)
            Log.d(TAG, "Back button pressed")
        } catch (e: Exception) {
            Log.e(TAG, "Error pressing Back button: ${e.message}")
        }
    }

    /**
     * Press the Recents button
     */
    fun pressRecents() {
        try {
            performGlobalAction(GLOBAL_ACTION_RECENTS)
            Log.d(TAG, "Recents button pressed")
        } catch (e: Exception) {
            Log.e(TAG, "Error pressing Recents button: ${e.message}")
        }
    }
}
