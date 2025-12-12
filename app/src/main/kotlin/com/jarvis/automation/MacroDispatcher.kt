package com.jarvis.automation

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.os.PowerManager
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.*

class MacroDispatcher(private val service: AccessibilityService) {

    companion object {
        // Screen dimensions (assuming standard FHD display - adjust as needed)
        private const val SCREEN_WIDTH = 1080
        private const val SCREEN_HEIGHT = 1920

        // Lock screen swipe coordinates
        private val LOCK_SWIPE_START = Pair(SCREEN_WIDTH / 2, SCREEN_HEIGHT * 4 / 5)
        private val LOCK_SWIPE_END = Pair(SCREEN_WIDTH / 2, SCREEN_HEIGHT / 4)

        // WhatsApp UI element coordinates (adjust based on device)
        private val WP_SEARCH_ICON = Pair(950, 150)
        private val WP_FIRST_RESULT = Pair(SCREEN_WIDTH / 2, 400)
        private val WP_INPUT_BAR = Pair(SCREEN_WIDTH / 2, SCREEN_HEIGHT - 200)
        private val KEYBOARD_SEND_BUTTON = Pair(SCREEN_WIDTH - 100, SCREEN_HEIGHT - 100)

        // Timing constants
        private const val UNLOCK_TIMEOUT = 3000L
        private const val LAUNCH_TIMEOUT = 5000L
        private const val ACTION_DELAY = 500L
        private const val VERIFICATION_DELAY = 100L
        
        // Package names
        private const val WHATSAPP_PACKAGE = "com.whatsapp"
    }

    private var wakeLock: PowerManager.WakeLock? = null
    private val coroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    /**
     * Execute WhatsApp Zero-Touch Messaging Macro
     */
    fun executeMacroA(contactName: String, message: String, onResult: (Boolean, String) -> Unit) {
        coroutineScope.launch {
            try {
                val result = executeWhatsAppMacro(contactName, message)
                onResult(result.first, result.second)
            } catch (e: Exception) {
                onResult(false, "Macro execution failed: ${e.message}")
            } finally {
                cleanup()
            }
        }
    }

    /**
     * Main WhatsApp macro execution flow
     */
    private suspend fun executeWhatsAppMacro(contactName: String, message: String): Pair<Boolean, String> {
        // Phase 1: Wake
        if (!wakePhase()) {
            return Pair(false, "Wake phase failed")
        }

        // Phase 2: Unlock
        if (!unlockPhase()) {
            return Pair(false, "Unlock phase failed")
        }

        // Phase 3: Launch
        if (!launchPhase()) {
            return Pair(false, "Launch phase failed")
        }

        // Phase 4: Verification
        if (!verificationPhase()) {
            return Pair(false, "Verification phase failed - WhatsApp not opened")
        }

        // Phase 5: Action
        val actionResult = actionPhase(contactName, message)
        if (!actionResult.first) {
            return actionResult
        }

        // Phase 6: Close
        if (!closePhase()) {
            return Pair(false, "Close phase failed")
        }

        return Pair(true, "WhatsApp message sent successfully")
    }

    /**
     * Phase 1: Wake the device
     */
    private suspend fun wakePhase(): Boolean = withContext(Dispatchers.Main) {
        try {
            val powerManager = service.getSystemService(Context.POWER_SERVICE) as PowerManager
            
            // Acquire WakeLock
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "Jarvis:MacroWakeLock"
            ).apply {
                acquire(30000) // 30 seconds timeout
            }

            // Turn screen on
            val keyguardManager = service.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            if (!powerManager.isInteractive) {
                // Request screen on through accessibility service
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
                delay(500)
            }

            delay(500)
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Phase 2: Unlock the device
     */
    private suspend fun unlockPhase(): Boolean = withContext(Dispatchers.Main) {
        try {
            val keyguardManager = service.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            
            if (!keyguardManager.isKeyguardLocked) {
                return@withContext true
            }

            // Perform swipe up gesture to unlock
            val path = Path().apply {
                moveTo(LOCK_SWIPE_START.first.toFloat(), LOCK_SWIPE_START.second.toFloat())
                lineTo(LOCK_SWIPE_END.first.toFloat(), LOCK_SWIPE_END.second.toFloat())
            }

            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0, 300))
                .build()

            var unlocked = false
            service.dispatchGesture(gesture, object : AccessibilityService.GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    unlocked = true
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    unlocked = false
                }
            }, null)

            // Wait for unlock confirmation
            withTimeoutOrNull(UNLOCK_TIMEOUT) {
                while (keyguardManager.isKeyguardLocked) {
                    delay(VERIFICATION_DELAY)
                }
            } ?: return@withContext false

            delay(500)
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Phase 3: Launch WhatsApp
     */
    private suspend fun launchPhase(): Boolean = withContext(Dispatchers.Main) {
        try {
            val intent = service.packageManager.getLaunchIntentForPackage(WHATSAPP_PACKAGE)
                ?: return@withContext false

            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            service.startActivity(intent)
            
            delay(1000)
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Phase 4: Verify WhatsApp is open
     */
    private suspend fun verificationPhase(): Boolean = withContext(Dispatchers.Main) {
        try {
            withTimeoutOrNull(LAUNCH_TIMEOUT) {
                while (true) {
                    val rootNode = service.rootInActiveWindow
                    if (rootNode?.packageName == WHATSAPP_PACKAGE) {
                        rootNode.recycle()
                        return@withTimeoutOrNull true
                    }
                    rootNode?.recycle()
                    delay(VERIFICATION_DELAY)
                }
                false
            } ?: false
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Phase 5: Execute WhatsApp actions
     */
    private suspend fun actionPhase(contactName: String, message: String): Pair<Boolean, String> = withContext(Dispatchers.Main) {
        try {
            // Step 1: Click search icon
            if (!safeClick(WP_SEARCH_ICON, WHATSAPP_PACKAGE)) {
                return@withContext Pair(false, "Failed to click search icon")
            }
            delay(ACTION_DELAY)

            // Step 2: Inject contact name
            if (!injectText(contactName)) {
                return@withContext Pair(false, "Failed to inject contact name")
            }
            delay(ACTION_DELAY)

            // Step 3: Click first result
            if (!safeClick(WP_FIRST_RESULT, WHATSAPP_PACKAGE)) {
                return@withContext Pair(false, "Failed to click first result")
            }
            delay(ACTION_DELAY * 2)

            // Step 4: Click input bar
            if (!safeClick(WP_INPUT_BAR, WHATSAPP_PACKAGE)) {
                return@withContext Pair(false, "Failed to click input bar")
            }
            delay(ACTION_DELAY)

            // Step 5: Inject message
            if (!injectText(message)) {
                return@withContext Pair(false, "Failed to inject message")
            }
            delay(ACTION_DELAY)

            // Step 6: Click send button
            if (!safeClick(KEYBOARD_SEND_BUTTON, WHATSAPP_PACKAGE)) {
                return@withContext Pair(false, "Failed to click send button")
            }
            delay(ACTION_DELAY)

            Pair(true, "Actions completed successfully")
        } catch (e: Exception) {
            Pair(false, "Action phase error: ${e.message}")
        }
    }

    /**
     * Phase 6: Close and lock device
     */
    private suspend fun closePhase(): Boolean = withContext(Dispatchers.Main) {
        try {
            // Press home button
            service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            delay(500)

            // Lock screen
            service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
            delay(500)

            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Safely click at coordinates with package verification
     */
    private suspend fun safeClick(coordinates: Pair<Int, Int>, expectedPackage: String): Boolean = withContext(Dispatchers.Main) {
        try {
            // Verify we're in the correct app
            val rootNode = service.rootInActiveWindow
            if (rootNode?.packageName != expectedPackage) {
                rootNode?.recycle()
                return@withContext false
            }
            rootNode.recycle()

            // Perform click gesture
            val path = Path().apply {
                moveTo(coordinates.first.toFloat(), coordinates.second.toFloat())
            }

            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0, 50))
                .build()

            var clicked = false
            service.dispatchGesture(gesture, object : AccessibilityService.GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    clicked = true
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    clicked = false
                }
            }, null)

            // Wait for gesture completion
            delay(300)
            clicked
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Inject text into focused input field
     */
    private suspend fun injectText(text: String): Boolean = withContext(Dispatchers.Main) {
        try {
            val rootNode = service.rootInActiveWindow ?: return@withContext false
            
            val editText = findEditTextNode(rootNode)
            if (editText != null) {
                val arguments = android.os.Bundle().apply {
                    putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
                }
                val result = editText.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
                editText.recycle()
                rootNode.recycle()
                return@withContext result
            }
            
            rootNode.recycle()
            false
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Find EditText node in the hierarchy
     */
    private fun findEditTextNode(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.className == "android.widget.EditText" && node.isEditable) {
            return node
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val result = findEditTextNode(child)
            if (result != null) {
                child.recycle()
                return result
            }
            child.recycle()
        }

        return null
    }

    /**
     * Clean up resources
     */
    private fun cleanup() {
        try {
            wakeLock?.let {
                if (it.isHeld) {
                    it.release()
                }
            }
            wakeLock = null
        } catch (e: Exception) {
            // Silently handle cleanup errors
        }
    }

    /**
     * Cancel all running operations
     */
    fun cancel() {
        coroutineScope.cancel()
        cleanup()
    }
}
