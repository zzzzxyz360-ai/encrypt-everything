package com.jarvis.app.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.Normalizer

/**
 * App Launcher - Handles app launching with fuzzy matching
 */
class AppLauncher private constructor(private val context: Context) {

    companion object {
        private const val TAG = "AppLauncher"
        
        @Volatile
        private var INSTANCE: AppLauncher? = null
        
        fun getInstance(context: Context): AppLauncher {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppLauncher(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val _launcherState = MutableStateFlow(LauncherState.IDLE)
    val launcherState: StateFlow<LauncherState> = _launcherState.asStateFlow()

    private val installedApps = mutableMapOf<String, AppInfo>()
    private var lastLaunchTime = 0L

    /**
     * Initialize app launcher
     */
    fun initialize() {
        Log.i(TAG, "Initializing App Launcher...")
        
        try {
            loadInstalledApps()
            _launcherState.value = LauncherState.READY
            
            Log.i(TAG, "App Launcher initialized with ${installedApps.size} apps")
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to initialize app launcher", exception)
            _launcherState.value = LauncherState.ERROR
        }
    }

    /**
     * Load installed applications
     */
    private fun loadInstalledApps() {
        val packageManager = context.packageManager
        
        try {
            val intent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            
            val resolveInfoList = packageManager.queryIntentActivities(intent, 0)
            
            installedApps.clear()
            
            resolveInfoList.forEach { resolveInfo ->
                val packageName = resolveInfo.activityInfo.packageName
                val appName = resolveInfo.loadLabel(packageManager).toString()
                val normalizedName = normalizeText(appName)
                val normalizedPackage = normalizeText(packageName)
                
                val appInfo = AppInfo(
                    packageName = packageName,
                    appName = appName,
                    normalizedName = normalizedName,
                    normalizedPackage = normalizedPackage,
                    icon = resolveInfo.activityInfo.loadIcon(packageManager)
                )
                
                installedApps[packageName] = appInfo
            }
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to load installed apps", exception)
            throw exception
        }
    }

    /**
     * Launch application with fuzzy matching
     */
    suspend fun launchApp(query: String): Boolean {
        if (_launcherState.value != LauncherState.READY) {
            Log.w(TAG, "App launcher not ready")
            return false
        }

        try {
            lastLaunchTime = System.currentTimeMillis()
            _launcherState.value = LauncherState.LAUNCHING
            
            val normalizedQuery = normalizeText(query)
            
            // Find best match
            val bestMatch = findBestMatch(normalizedQuery)
            
            if (bestMatch != null) {
                val success = launchAppIntent(bestMatch.packageName)
                
                if (success) {
                    _launcherState.value = LauncherState.READY
                    Log.i(TAG, "Launched app: ${bestMatch.appName} (${bestMatch.packageName})")
                    return true
                } else {
                    _launcherState.value = LauncherState.ERROR
                    Log.e(TAG, "Failed to launch app: ${bestMatch.appName}")
                    return false
                }
            } else {
                _launcherState.value = LauncherState.ERROR
                Log.w(TAG, "No app found for query: $query")
                return false
            }
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to launch app", exception)
            _launcherState.value = LauncherState.ERROR
            return false
        }
    }

    /**
     * Find best matching app using fuzzy matching
     */
    private fun findBestMatch(query: String): AppInfo? {
        if (query.isBlank()) return null
        
        // Exact match first
        installedApps.values.forEach { app ->
            if (app.normalizedName == query || app.normalizedPackage == query) {
                return app
            }
        }
        
        // Partial matches
        val partialMatches = installedApps.values.filter { app ->
            app.normalizedName.contains(query) || app.normalizedPackage.contains(query)
        }
        
        if (partialMatches.isNotEmpty()) {
            // Return the best partial match (longest match)
            return partialMatches.maxByOrNull { app ->
                maxOf(
                    app.normalizedName.length,
                    app.normalizedPackage.length
                )
            }
        }
        
        // Fuzzy matching using similarity algorithms
        return findBestFuzzyMatch(query)
    }

    /**
     * Find best fuzzy match using Levenshtein distance
     */
    private fun findBestFuzzyMatch(query: String): AppInfo? {
        var bestMatch: AppInfo? = null
        var bestScore = 0.0
        
        installedApps.values.forEach { app ->
            val nameSimilarity = calculateSimilarity(query, app.normalizedName)
            val packageSimilarity = calculateSimilarity(query, app.normalizedPackage)
            
            // Use the better of the two scores
            val score = maxOf(nameSimilarity, packageSimilarity)
            
            // Consider it a match if similarity is above threshold
            if (score > 0.6 && score > bestScore) {
                bestScore = score
                bestMatch = app
            }
        }
        
        return bestMatch
    }

    /**
     * Calculate text similarity using normalized Levenshtein distance
     */
    private fun calculateSimilarity(str1: String, str2: String): Double {
        val maxLength = maxOf(str1.length, str2.length)
        if (maxLength == 0) return 1.0
        
        val distance = levenshteinDistance(str1, str2)
        return (maxLength - distance) / maxLength.toDouble()
    }

    /**
     * Calculate Levenshtein distance
     */
    private fun levenshteinDistance(str1: String, str2: String): Int {
        val matrix = Array(str1.length + 1) { IntArray(str2.length + 1) }
        
        for (i in 0..str1.length) {
            matrix[i][0] = i
        }
        
        for (j in 0..str2.length) {
            matrix[0][j] = j
        }
        
        for (i in 1..str1.length) {
            for (j in 1..str2.length) {
                val cost = if (str1[i - 1] == str2[j - 1]) 0 else 1
                
                matrix[i][j] = minOf(
                    matrix[i - 1][j] + 1,      // deletion
                    matrix[i][j - 1] + 1,      // insertion
                    matrix[i - 1][j - 1] + cost // substitution
                )
            }
        }
        
        return matrix[str1.length][str2.length]
    }

    /**
     * Normalize text for comparison
     */
    private fun normalizeText(text: String): String {
        return Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}"), "") // Remove diacritics
            .replace(Regex("[^a-z0-9]"), "") // Keep only alphanumeric
    }

    /**
     * Launch app intent
     */
    private fun launchAppIntent(packageName: String): Boolean {
        return try {
            val packageManager = context.packageManager
            val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
            
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            } else {
                Log.w(TAG, "No launch intent found for package: $packageName")
                false
            }
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to launch intent for package: $packageName", exception)
            false
        }
    }

    /**
     * Search apps by query
     */
    fun searchApps(query: String): List<AppInfo> {
        val normalizedQuery = normalizeText(query)
        
        return installedApps.values.filter { app ->
            app.normalizedName.contains(normalizedQuery) ||
            app.normalizedPackage.contains(normalizedQuery) ||
            calculateSimilarity(normalizedQuery, app.normalizedName) > 0.3 ||
            calculateSimilarity(normalizedQuery, app.normalizedPackage) > 0.3
        }.sortedBy { app ->
            val nameSimilarity = calculateSimilarity(normalizedQuery, app.normalizedName)
            val packageSimilarity = calculateSimilarity(normalizedQuery, app.normalizedPackage)
            -maxOf(nameSimilarity, packageSimilarity) // Descending order
        }
    }

    /**
     * Get all installed apps
     */
    fun getAllInstalledApps(): List<AppInfo> {
        return installedApps.values.sortedBy { it.appName }
    }

    /**
     * Check if launcher is healthy
     */
    fun isLauncherHealthy(): Boolean {
        return _launcherState.value == LauncherState.READY &&
               installedApps.isNotEmpty() &&
               (System.currentTimeMillis() - lastLaunchTime) < 300_000 // Active in last 5 minutes
    }

    /**
     * Restart launcher
     */
    suspend fun restartLauncher(): Boolean {
        try {
            Log.i(TAG, "Restarting app launcher...")
            
            _launcherState.value = LauncherState.RESTARTING
            
            // Clear and reload apps
            installedApps.clear()
            loadInstalledApps()
            
            _launcherState.value = LauncherState.READY
            
            Log.i(TAG, "App launcher restarted successfully")
            return true
            
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to restart app launcher", exception)
            _launcherState.value = LauncherState.ERROR
            return false
        }
    }

    /**
     * Get app statistics
     */
    fun getLaunchStatistics(): Map<String, Any> {
        return mapOf(
            "total_apps" to installedApps.size,
            "last_launch_time" to lastLaunchTime,
            "state" to _launcherState.value.name,
            "healthy" to isLauncherHealthy()
        )
    }
}

/**
 * App Information Data Class
 */
data class AppInfo(
    val packageName: String,
    val appName: String,
    val normalizedName: String,
    val normalizedPackage: String,
    val icon: android.graphics.drawable.Drawable? = null
)

/**
 * Launcher State Enum
 */
enum class LauncherState {
    IDLE,
    INITIALIZING,
    READY,
    LAUNCHING,
    RESTARTING,
    ERROR
}