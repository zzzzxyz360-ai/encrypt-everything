package com.jarvis.automation

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import kotlin.math.min

data class AppInfo(
    val appName: String,
    val packageName: String
)

data class FuzzyMatchResult(
    val appInfo: AppInfo?,
    val similarity: Float,
    val alternatives: List<AppInfo> = emptyList()
)

class AppLauncher(private val context: Context) {
    private val packageManager = context.packageManager
    private var cachedAppList: List<AppInfo> = emptyList()
    private val SIMILARITY_THRESHOLD = 0.7f
    private val LAUNCH_TIMEOUT_MS = 5000L

    init {
        refreshAppCache()
    }

    fun refreshAppCache() {
        val installedApps = mutableListOf<AppInfo>()
        val packages = packageManager.getInstalledPackages(0)

        for (packageInfo in packages) {
            try {
                val appName = packageManager.getApplicationLabel(
                    packageManager.getApplicationInfo(packageInfo.packageName, 0)
                ).toString()
                installedApps.add(
                    AppInfo(
                        appName = appName.lowercase(),
                        packageName = packageInfo.packageName
                    )
                )
            } catch (e: PackageManager.NameNotFoundException) {
                continue
            }
        }

        cachedAppList = installedApps.sortedBy { it.appName }
    }

    fun fuzzyMatchApp(voiceCommand: String): FuzzyMatchResult {
        val query = voiceCommand.trim().lowercase()

        if (cachedAppList.isEmpty()) {
            refreshAppCache()
        }

        val results = mutableListOf<Pair<AppInfo, Float>>()

        for (app in cachedAppList) {
            val similarity = calculateSimilarity(query, app.appName)
            if (similarity > 0f) {
                results.add(app to similarity)
            }
        }

        if (results.isEmpty()) {
            return FuzzyMatchResult(appInfo = null, similarity = 0f)
        }

        results.sortByDescending { it.second }

        val bestMatch = results[0]
        val alternatives = results
            .filter { it.second >= SIMILARITY_THRESHOLD && it.first.packageName != bestMatch.first.packageName }
            .take(3)
            .map { it.first }

        return if (bestMatch.second >= SIMILARITY_THRESHOLD) {
            FuzzyMatchResult(
                appInfo = bestMatch.first,
                similarity = bestMatch.second,
                alternatives = alternatives
            )
        } else {
            FuzzyMatchResult(
                appInfo = null,
                similarity = bestMatch.second,
                alternatives = results.take(3).map { it.first }
            )
        }
    }

    fun launchApp(packageName: String, onSuccess: (() -> Unit)? = null, onFailure: ((String) -> Unit)? = null) {
        try {
            val intent = packageManager.getLaunchIntentForPackage(packageName)
                ?: throw IllegalArgumentException("App not found: $packageName")

            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK

            context.startActivity(intent)

            Handler(Looper.getMainLooper()).postDelayed({
                onSuccess?.invoke()
            }, LAUNCH_TIMEOUT_MS)

        } catch (e: Exception) {
            onFailure?.invoke(e.message ?: "Failed to launch app")
        }
    }

    fun launchAppWithVoiceCommand(
        voiceCommand: String,
        onSuccess: ((AppInfo) -> Unit)? = null,
        onFailure: ((String) -> Unit)? = null,
        onAmbiguous: ((List<AppInfo>) -> Unit)? = null
    ) {
        val result = fuzzyMatchApp(voiceCommand)

        when {
            result.appInfo != null -> {
                launchApp(
                    result.appInfo.packageName,
                    onSuccess = { onSuccess?.invoke(result.appInfo) },
                    onFailure = onFailure
                )
            }
            result.alternatives.isNotEmpty() -> {
                onAmbiguous?.invoke(result.alternatives)
            }
            else -> {
                onFailure?.invoke("No matching app found for '$voiceCommand'")
            }
        }
    }

    fun suggestAlternatives(voiceCommand: String, limit: Int = 3): List<AppInfo> {
        val result = fuzzyMatchApp(voiceCommand)
        return result.alternatives.take(limit)
    }

    fun getInstalledApps(): List<AppInfo> {
        return cachedAppList
    }
}

fun calculateLevenshteinDistance(s1: String, s2: String): Int {
    val s1Lower = s1.lowercase()
    val s2Lower = s2.lowercase()

    if (s1Lower.isEmpty()) return s2Lower.length
    if (s2Lower.isEmpty()) return s1Lower.length

    val matrix = Array(s1Lower.length + 1) { IntArray(s2Lower.length + 1) }

    for (i in 0..s1Lower.length) {
        matrix[i][0] = i
    }

    for (j in 0..s2Lower.length) {
        matrix[0][j] = j
    }

    for (i in 1..s1Lower.length) {
        for (j in 1..s2Lower.length) {
            val cost = if (s1Lower[i - 1] == s2Lower[j - 1]) 0 else 1
            matrix[i][j] = minOf(
                matrix[i - 1][j] + 1,
                matrix[i][j - 1] + 1,
                matrix[i - 1][j - 1] + cost
            )
        }
    }

    return matrix[s1Lower.length][s2Lower.length]
}

private fun calculateSimilarity(s1: String, s2: String): Float {
    val distance = calculateLevenshteinDistance(s1, s2)
    val maxLength = maxOf(s1.length, s2.length)

    if (maxLength == 0) return 1f

    val similarity = 1f - (distance.toFloat() / maxLength)

    return maxOf(0f, similarity)
}
