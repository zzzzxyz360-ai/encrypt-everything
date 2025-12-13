package com.jarvis.app.analytics

import android.content.Context
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*

/**
 * Analytics Manager - Handles app analytics and logging
 */
class AnalyticsManager private constructor(private val context: Context) {

    companion object {
        private const val TAG = "AnalyticsManager"
        
        @Volatile
        private var INSTANCE: AnalyticsManager? = null
        
        fun getInstance(context: Context): AnalyticsManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AnalyticsManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val analyticsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val analyticsBuffer = mutableListOf<AnalyticsEvent>()
    
    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()
    
    private var analyticsFile: File? = null
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    /**
     * Initialize analytics manager
     */
    fun initialize() {
        Log.i(TAG, "Initializing Analytics Manager...")
        
        try {
            // Create analytics directory
            val analyticsDir = File(context.filesDir, "analytics")
            if (!analyticsDir.exists()) {
                analyticsDir.mkdirs()
            }
            
            // Create analytics file
            analyticsFile = File(analyticsDir, "analytics.log")
            
            _isInitialized.value = true
            
            Log.i(TAG, "Analytics Manager initialized successfully")
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to initialize analytics manager", exception)
            _isInitialized.value = false
        }
    }

    /**
     * Log an event
     */
    fun logEvent(eventName: String, parameters: Map<String, Any>) {
        if (!_isInitialized.value) {
            Log.w(TAG, "Analytics not initialized, skipping event: $eventName")
            return
        }
        
        val event = AnalyticsEvent(
            timestamp = System.currentTimeMillis(),
            eventName = eventName,
            parameters = parameters
        )
        
        analyticsScope.launch {
            try {
                analyticsBuffer.add(event)
                
                // Flush buffer if it gets too large
                if (analyticsBuffer.size >= 50) {
                    flushAnalytics()
                }
                
            } catch (exception: Exception) {
                Log.e(TAG, "Failed to log event", exception)
            }
        }
    }

    /**
     * Flush analytics buffer to file
     */
    suspend fun flushAnalytics() {
        if (analyticsBuffer.isEmpty()) return
        
        try {
            val events = analyticsBuffer.toList()
            analyticsBuffer.clear()
            
            analyticsFile?.let { file ->
                withContext(Dispatchers.IO) {
                    FileWriter(file, true).use { writer ->
                        events.forEach { event ->
                            val jsonEvent = JSONObject().apply {
                                put("timestamp", event.timestamp)
                                put("event_name", event.eventName)
                                put("parameters", JSONObject(event.parameters))
                            }.toString()
                            
                            writer.appendLine(jsonEvent)
                        }
                    }
                }
            }
            
            Log.d(TAG, "Flushed ${events.size} analytics events")
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to flush analytics", exception)
        }
    }

    /**
     * Get analytics report
     */
    suspend fun getAnalyticsReport(startTime: Long, endTime: Long): AnalyticsReport {
        return withContext(Dispatchers.IO) {
            try {
                analyticsFile?.let { file ->
                    if (!file.exists()) {
                        return@withContext AnalyticsReport(0, emptyMap())
                    }
                    
                    val eventsByType = mutableMapOf<String, Int>()
                    var totalEvents = 0
                    
                    file.bufferedReader().useLines { lines ->
                        lines.forEach { line ->
                            try {
                                val jsonObject = JSONObject(line)
                                val timestamp = jsonObject.getLong("timestamp")
                                
                                if (timestamp in startTime..endTime) {
                                    val eventName = jsonObject.getString("event_name")
                                    eventsByType[eventName] = eventsByType.getOrDefault(eventName, 0) + 1
                                    totalEvents++
                                }
                            } catch (exception: Exception) {
                                Log.w(TAG, "Failed to parse analytics line", exception)
                            }
                        }
                    }
                    
                    AnalyticsReport(totalEvents, eventsByType)
                    
                } ?: AnalyticsReport(0, emptyMap())
                
            } catch (exception: Exception) {
                Log.e(TAG, "Failed to generate analytics report", exception)
                AnalyticsReport(0, emptyMap())
            }
        }
    }

    /**
     * Clear old analytics data
     */
    suspend fun clearOldAnalytics(maxAgeDays: Int = 30) {
        try {
            val cutoffTime = System.currentTimeMillis() - (maxAgeDays * 24 * 60 * 60 * 1000L)
            
            analyticsFile?.let { file ->
                if (file.exists()) {
                    val tempFile = File(file.absolutePath + ".tmp")
                    
                    file.bufferedReader().use { reader ->
                        tempFile.bufferedWriter().use { writer ->
                            reader.forEachLine { line ->
                                try {
                                    val jsonObject = JSONObject(line)
                                    val timestamp = jsonObject.getLong("timestamp")
                                    
                                    if (timestamp > cutoffTime) {
                                        writer.write(line + "\n")
                                    }
                                } catch (exception: Exception) {
                                    // Keep lines that can't be parsed
                                    writer.write(line + "\n")
                                }
                            }
                        }
                    }
                    
                    // Replace original file
                    tempFile.renameTo(file)
                }
            }
            
            Log.d(TAG, "Cleared analytics data older than $maxAgeDays days")
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to clear old analytics", exception)
        }
    }

    /**
     * Shutdown analytics manager
     */
    fun shutdown() {
        Log.i(TAG, "Shutting down Analytics Manager...")
        
        analyticsScope.launch {
            flushAnalytics()
        }
        
        analyticsScope.cancel()
        _isInitialized.value = false
        
        Log.i(TAG, "Analytics Manager shutdown complete")
    }

    /**
     * Get current buffer size
     */
    fun getBufferSize(): Int = analyticsBuffer.size
}

/**
 * Analytics Event Data Class
 */
data class AnalyticsEvent(
    val timestamp: Long,
    val eventName: String,
    val parameters: Map<String, Any>
)

/**
 * Analytics Report Data Class
 */
data class AnalyticsReport(
    val totalEvents: Int,
    val eventsByType: Map<String, Int>
)