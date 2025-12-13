package com.voicecontrol.app.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.os.Build
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import androidx.room.Room
import com.voicecontrol.app.ConfirmationUI
import com.voicecontrol.app.ContactManager
import com.voicecontrol.app.MacroExecutor
import com.voicecontrol.app.db.AppDatabase
import com.voicecontrol.app.db.ActionHistory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

class VoiceControlService : AccessibilityService() {
    private val tag = "VoiceControlService"
    private var speechRecognizer: SpeechRecognizer? = null
    private var macroExecutor: MacroExecutor? = null
    private var confirmationUI: ConfirmationUI? = null
    private var contactManager: ContactManager? = null
    private var database: AppDatabase? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main)
    private var isListening = false

    override fun onServiceConnected() {
        Log.d(tag, "Voice Control Service Connected")

        val info = AccessibilityServiceInfo().apply {
            eventTypes = AccessibilityEvent.TYPES_ALL_MASK
            feedbackType = AccessibilityServiceInfo.FEEDBACK_SPEAK
            flags = AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
            notificationTimeout = 100
        }
        serviceInfo = info

        initializeComponents()
    }

    private fun initializeComponents() {
        try {
            database = Room.databaseBuilder(
                applicationContext,
                AppDatabase::class.java,
                AppDatabase.DATABASE_NAME
            ).build()

            macroExecutor = MacroExecutor(this, this)
            confirmationUI = ConfirmationUI(this)
            contactManager = ContactManager(this)

            if (SpeechRecognizer.isRecognitionAvailable(this)) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
                speechRecognizer?.setRecognitionListener(VoiceRecognitionListener())
            } else {
                Log.w(tag, "Speech recognition not available on this device")
            }

            startVoiceListening()
            Log.d(tag, "Components initialized successfully")
        } catch (e: Exception) {
            Log.e(tag, "Error initializing components", e)
        }
    }

    private fun startVoiceListening() {
        try {
            if (speechRecognizer == null) {
                Log.w(tag, "Speech recognizer is null")
                return
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    putExtra(RecognizerIntent.EXTRA_USE_OFFLINE_SPEECH_RECOGNITION, true)
                }
            }

            speechRecognizer?.startListening(intent)
            isListening = true
            Log.d(tag, "Voice listening started")
        } catch (e: Exception) {
            Log.e(tag, "Error starting voice listening", e)
        }
    }

    private fun restartVoiceListening() {
        try {
            if (isListening) {
                speechRecognizer?.stopListening()
            }
            Thread.sleep(500)
            startVoiceListening()
        } catch (e: Exception) {
            Log.e(tag, "Error restarting voice listening", e)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event?.let {
            when (it.eventType) {
                AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                    Log.d(tag, "Window changed: ${it.packageName}")
                }
            }
        }
    }

    override fun onInterrupt() {
        Log.d(tag, "Accessibility service interrupted")
    }

    override fun onDestroy() {
        Log.d(tag, "Voice Control Service Destroyed")
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.e(tag, "Error destroying speech recognizer", e)
        }
        super.onDestroy()
    }

    private inner class VoiceRecognitionListener : RecognitionListener {
        override fun onReadyForSpeech(params: android.os.Bundle?) {
            Log.d(tag, "Ready for speech")
        }

        override fun onBeginningOfSpeech() {
            Log.d(tag, "Speech begun")
        }

        override fun onRmsChanged(rmsdB: Float) {
        }

        override fun onBufferReceived(buffer: ByteArray?) {
        }

        override fun onEndOfSpeech() {
            Log.d(tag, "End of speech")
        }

        override fun onError(error: Int) {
            Log.e(tag, "Speech recognition error: $error")
            restartVoiceListening()
        }

        override fun onResults(results: android.os.Bundle?) {
            results?.let {
                val matches = it.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val recognizedText = matches[0].lowercase()
                    Log.d(tag, "Recognized: $recognizedText")
                    processVoiceCommand(recognizedText)
                }
            }
            restartVoiceListening()
        }

        override fun onPartialResults(partialResults: android.os.Bundle?) {
        }

        override fun onEvent(eventType: Int, params: android.os.Bundle?) {
        }
    }

    private fun processVoiceCommand(voiceInput: String) {
        serviceScope.launch {
            try {
                val macro = database?.voiceMacroDao()?.getMacroByCommand("%$voiceInput%")

                if (macro != null && macro.isEnabled) {
                    showActionConfirmation(macro)
                } else {
                    parseGenericCommand(voiceInput)
                }
            } catch (e: Exception) {
                Log.e(tag, "Error processing voice command", e)
            }
        }
    }

    private suspend fun showActionConfirmation(macro: com.voicecontrol.app.db.VoiceMacro) {
        confirmationUI?.showActionConfirmation(
            macro.actionType,
            macro.targetApp,
            onConfirm = {
                executeConfirmedAction(macro)
            },
            onCancel = {
                logActionHistory("CANCELLED", macro.voiceCommand, "User cancelled action")
            }
        )
    }

    private fun executeConfirmedAction(macro: com.voicecontrol.app.db.VoiceMacro) {
        serviceScope.launch {
            try {
                val success = macroExecutor?.executeAction(
                    macro.actionType,
                    macro.targetApp,
                    macro.targetContact,
                    macro.messageText
                ) ?: false

                val status = if (success) "EXECUTED" else "FAILED"
                logActionHistory(status, macro.voiceCommand, macro.actionType)
            } catch (e: Exception) {
                Log.e(tag, "Error executing confirmed action", e)
                logActionHistory("ERROR", macro.voiceCommand, "Exception: ${e.message}")
            }
        }
    }

    private fun parseGenericCommand(voiceInput: String) {
        val lowerInput = voiceInput.lowercase()

        when {
            lowerInput.contains("open") && lowerInput.contains("whatsapp") -> {
                confirmAndExecute("OPEN_APP", "com.whatsapp", "", "", voiceInput)
            }
            lowerInput.contains("open") && lowerInput.contains("messenger") -> {
                confirmAndExecute("OPEN_APP", "com.facebook.orca", "", "", voiceInput)
            }
            lowerInput.contains("open") && lowerInput.contains("gmail") -> {
                confirmAndExecute("OPEN_APP", "com.google.android.gm", "", "", voiceInput)
            }
            lowerInput.contains("open") && lowerInput.contains("contacts") -> {
                confirmAndExecute("OPEN_CONTACTS", "", "", "", voiceInput)
            }
            else -> {
                Log.d(tag, "No matching command found for: $voiceInput")
                logActionHistory("UNMATCHED", voiceInput, "No matching macro found")
            }
        }
    }

    private fun confirmAndExecute(
        actionType: String,
        targetApp: String,
        targetContact: String,
        messageText: String,
        voiceCommand: String
    ) {
        confirmationUI?.showActionConfirmation(
            actionType,
            targetApp,
            onConfirm = {
                serviceScope.launch {
                    try {
                        val success = macroExecutor?.executeAction(
                            actionType,
                            targetApp,
                            targetContact,
                            messageText
                        ) ?: false

                        val status = if (success) "EXECUTED" else "FAILED"
                        logActionHistory(status, voiceCommand, actionType)
                    } catch (e: Exception) {
                        Log.e(tag, "Error in confirmAndExecute", e)
                        logActionHistory("ERROR", voiceCommand, e.message ?: "Unknown error")
                    }
                }
            },
            onCancel = {
                logActionHistory("CANCELLED", voiceCommand, "User cancelled")
            }
        )
    }

    private suspend fun logActionHistory(
        status: String,
        voiceCommand: String,
        actionType: String
    ) {
        try {
            val history = ActionHistory(
                voiceCommand = voiceCommand,
                actionType = actionType,
                status = status,
                details = "Timestamp: ${System.currentTimeMillis()}"
            )
            database?.actionHistoryDao()?.insertAction(history)
            Log.d(tag, "Action logged: $status - $voiceCommand")
        } catch (e: Exception) {
            Log.e(tag, "Error logging action history", e)
        }
    }
}
