package com.voicecontrol.app

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MacroExecutor(
    private val context: Context,
    private val accessibilityService: AccessibilityService?
) {
    private val tag = "MacroExecutor"

    suspend fun executeAction(
        actionType: String,
        targetApp: String,
        targetContact: String = "",
        messageText: String = ""
    ): Boolean = withContext(Dispatchers.Default) {
        return@withContext try {
            when (actionType) {
                "OPEN_APP" -> openApp(targetApp)
                "SEND_MESSAGE" -> sendMessage(targetApp, targetContact, messageText)
                "OPEN_CONTACTS" -> openContacts()
                "SEND_EMAIL" -> sendEmail(targetContact, messageText)
                else -> {
                    Log.w(tag, "Unknown action type: $actionType")
                    false
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Error executing action: $actionType", e)
            false
        }
    }

    private fun openApp(packageName: String): Boolean {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                context.startActivity(intent)
                Log.d(tag, "Opened app: $packageName")
                true
            } else {
                Log.w(tag, "App not found: $packageName")
                false
            }
        } catch (e: Exception) {
            Log.e(tag, "Error opening app: $packageName", e)
            false
        }
    }

    private fun sendMessage(platform: String, contact: String, message: String): Boolean {
        return try {
            when (platform.lowercase()) {
                "whatsapp" -> sendWhatsAppMessage(contact, message)
                "messenger" -> sendMessengerMessage(contact, message)
                "sms" -> sendSmsMessage(contact, message)
                else -> false
            }
        } catch (e: Exception) {
            Log.e(tag, "Error sending message via $platform", e)
            false
        }
    }

    private fun sendWhatsAppMessage(contact: String, message: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = android.net.Uri.parse("https://api.whatsapp.com/send?phone=$contact&text=$message")
                setPackage("com.whatsapp")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            Log.d(tag, "Sent WhatsApp message to $contact")
            true
        } catch (e: Exception) {
            Log.e(tag, "Error sending WhatsApp message", e)
            false
        }
    }

    private fun sendMessengerMessage(contact: String, message: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = android.net.Uri.parse("https://m.me/$contact?text=$message")
                setPackage("com.facebook.orca")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            Log.d(tag, "Sent Messenger message to $contact")
            true
        } catch (e: Exception) {
            Log.e(tag, "Error sending Messenger message", e)
            false
        }
    }

    private fun sendSmsMessage(phoneNumber: String, message: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = android.net.Uri.parse("smsto:$phoneNumber")
                putExtra("sms_body", message)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            Log.d(tag, "Opened SMS composer for $phoneNumber")
            true
        } catch (e: Exception) {
            Log.e(tag, "Error sending SMS", e)
            false
        }
    }

    private fun sendEmail(email: String, message: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "message/rfc822"
                putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
                putExtra(Intent.EXTRA_SUBJECT, "Voice Command Email")
                putExtra(Intent.EXTRA_TEXT, message)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(Intent.createChooser(intent, "Send Email"))
            Log.d(tag, "Opened email composer for $email")
            true
        } catch (e: Exception) {
            Log.e(tag, "Error sending email", e)
            false
        }
    }

    private fun openContacts(): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = android.net.Uri.parse("content://com.android.contacts/")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            Log.d(tag, "Opened contacts")
            true
        } catch (e: Exception) {
            Log.e(tag, "Error opening contacts", e)
            false
        }
    }

    fun performTextInput(text: String): Boolean {
        return try {
            accessibilityService?.let { service ->
                val rootNode = service.rootInActiveWindow
                val node = findFocusedEditText(rootNode)

                if (node != null) {
                    val arguments = android.os.Bundle()
                    arguments.putCharSequence(
                        AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                        text
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
                    } else {
                        @Suppress("DEPRECATION")
                        node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
                    }

                    Log.d(tag, "Text input performed")
                    true
                } else {
                    Log.w(tag, "No focused edit text found")
                    false
                }
            } ?: false
        } catch (e: Exception) {
            Log.e(tag, "Error performing text input", e)
            false
        }
    }

    fun performClick(nodeDescription: String): Boolean {
        return try {
            accessibilityService?.let { service ->
                val rootNode = service.rootInActiveWindow
                val node = findNodeByDescription(rootNode, nodeDescription)

                if (node != null) {
                    node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    Log.d(tag, "Click performed on: $nodeDescription")
                    true
                } else {
                    Log.w(tag, "Node not found: $nodeDescription")
                    false
                }
            } ?: false
        } catch (e: Exception) {
            Log.e(tag, "Error performing click", e)
            false
        }
    }

    private fun findFocusedEditText(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null

        if (node.className == "android.widget.EditText" && node.isFocused) {
            return node
        }

        for (i in 0 until (node.childCount ?: 0)) {
            node.getChild(i)?.let { child ->
                val result = findFocusedEditText(child)
                if (result != null) return result
            }
        }

        return null
    }

    private fun findNodeByDescription(node: AccessibilityNodeInfo?, description: String): AccessibilityNodeInfo? {
        if (node == null) return null

        if (node.contentDescription?.contains(description, ignoreCase = true) == true) {
            return node
        }

        for (i in 0 until (node.childCount ?: 0)) {
            node.getChild(i)?.let { child ->
                val result = findNodeByDescription(child, description)
                if (result != null) return result
            }
        }

        return null
    }
}
