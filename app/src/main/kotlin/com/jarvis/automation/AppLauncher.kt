package com.jarvis.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Handler
import android.os.Looper
import java.io.Closeable
import java.text.Normalizer
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.max

data class AppInfo(
    val packageName: String,
    val displayName: String,
    val icon: Drawable?
)

data class AppMatchResult(
    val match: AppInfo?,
    val similarity: Float,
    val suggestions: List<AppInfo> = emptyList(),
    val cleanedQuery: String = ""
)

class AppLauncher(
    context: Context,
    private val includeSystemAppsByDefault: Boolean = false,
    private val similarityThreshold: Float = 0.7f,
    private val launchTimeoutMs: Long = 5_000L,
    private val cacheTtlMs: Long = 30 * 60 * 1_000L
) : Closeable {

    private val appContext: Context = context.applicationContext
    private val packageManager: PackageManager = appContext.packageManager

    @Volatile
    private var cachedApps: List<CachedApp> = emptyList()

    @Volatile
    private var lastCacheRefreshElapsedMs: Long = 0L

    private val mainHandler = Handler(Looper.getMainLooper())

    private var receiverRegistered = false
    private val packageChangedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshAppCache(force = true)
        }
    }

    private data class CachedApp(
        val appInfo: AppInfo,
        val normalizedDisplayName: String,
        val normalizedPackageName: String,
        val normalizedExtractedPackageName: String,
        val isSystemApp: Boolean
    )

    private val aliases: Map<String, String> = mapOf(
        "insta" to "instagram",
        "ig" to "instagram",
        "msgs" to "messenger",
        "msg" to "messenger",
        "wa" to "whatsapp",
        "yt" to "youtube",
        "gmap" to "maps",
        "g maps" to "maps",
        "play store" to "playstore"
    )

    init {
        refreshAppCache(force = true)
        registerPackageChangeReceiver()
    }

    fun refreshAppCache(force: Boolean = false) {
        val nowElapsed = android.os.SystemClock.elapsedRealtime()
        if (!force && cachedApps.isNotEmpty() && (nowElapsed - lastCacheRefreshElapsedMs) < cacheTtlMs) {
            return
        }

        val launchableIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val launchablePackages = packageManager
            .queryIntentActivities(launchableIntent, 0)
            .mapNotNull { it.activityInfo?.packageName }
            .toHashSet()

        val apps = mutableListOf<CachedApp>()
        val installedApps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)

        for (app in installedApps) {
            val packageName = app.packageName ?: continue
            if (!launchablePackages.contains(packageName)) continue

            val isSystemApp = isSystemApp(app)

            val displayName = try {
                packageManager.getApplicationLabel(app).toString()
            } catch (_: Exception) {
                extractAppName(packageName)
            }

            val icon = try {
                packageManager.getApplicationIcon(app)
            } catch (_: Exception) {
                null
            }

            val appInfo = AppInfo(
                packageName = packageName,
                displayName = displayName,
                icon = icon
            )

            apps += CachedApp(
                appInfo = appInfo,
                normalizedDisplayName = normalizeForMatch(displayName),
                normalizedPackageName = normalizeForMatch(packageName),
                normalizedExtractedPackageName = normalizeForMatch(extractAppName(packageName)),
                isSystemApp = isSystemApp
            )
        }

        cachedApps = apps
            .sortedWith(compareBy<CachedApp> { it.isSystemApp }.thenBy { it.appInfo.displayName.lowercase() })

        lastCacheRefreshElapsedMs = nowElapsed
    }

    fun getAllInstalledApps(includeSystemApps: Boolean = includeSystemAppsByDefault): List<AppInfo> {
        refreshAppCache()
        return cachedApps
            .asSequence()
            .filter { includeSystemApps || !it.isSystemApp }
            .map { it.appInfo }
            .toList()
    }

    fun findClosestMatch(input: String, apps: List<AppInfo>): AppInfo? {
        val normalizedInput = normalizeForMatch(input)
        val query = aliases[normalizedInput] ?: normalizedInput
        if (query.isBlank()) return null

        var best: ScoredApp? = null

        for (app in apps) {
            val cached = cachedApps.firstOrNull { it.appInfo.packageName == app.packageName }
            val display = cached?.normalizedDisplayName ?: normalizeForMatch(app.displayName)
            val pkg = cached?.normalizedPackageName ?: normalizeForMatch(app.packageName)
            val extractedPkg = cached?.normalizedExtractedPackageName ?: normalizeForMatch(extractAppName(app.packageName))

            val displayScore = calculateSimilarity(query, display)
            val pkgScore = calculateSimilarity(query, pkg) * 0.92f
            val extractedScore = calculateSimilarity(query, extractedPkg) * 0.95f

            var score = max(displayScore, max(pkgScore, extractedScore))

            val isSystem = cached?.isSystemApp ?: false
            if (isSystem) {
                score *= 0.98f
            }

            if (best == null || score > best.score) {
                best = ScoredApp(app, score)
            } else if (best != null && score == best.score) {
                val bestIsSystem = cachedApps.firstOrNull { it.appInfo.packageName == best.app.packageName }?.isSystemApp ?: false
                if (bestIsSystem && !isSystem) {
                    best = ScoredApp(app, score)
                }
            }
        }

        val bestScore = best?.score ?: 0f
        return if (bestScore >= similarityThreshold) best?.app else null
    }

    fun fuzzyMatchVoiceCommand(
        voiceCommand: String,
        includeSystemApps: Boolean = includeSystemAppsByDefault,
        suggestionsLimit: Int = 3
    ): AppMatchResult {
        refreshAppCache()

        val cleanedQuery = extractRequestedAppName(voiceCommand)
        if (cleanedQuery.isBlank()) {
            return AppMatchResult(match = null, similarity = 0f, cleanedQuery = cleanedQuery)
        }

        val normalizedQuery = normalizeForMatch(cleanedQuery)
        val query = aliases[normalizedQuery] ?: normalizedQuery

        val candidates = cachedApps
            .asSequence()
            .filter { includeSystemApps || !it.isSystemApp }
            .toList()

        val scored = candidates.map { cached ->
            val displayScore = calculateSimilarity(query, cached.normalizedDisplayName)
            val pkgScore = calculateSimilarity(query, cached.normalizedPackageName) * 0.92f
            val extractedScore = calculateSimilarity(query, cached.normalizedExtractedPackageName) * 0.95f
            var score = max(displayScore, max(pkgScore, extractedScore))

            if (cached.isSystemApp) score *= 0.98f

            ScoredApp(cached.appInfo, score)
        }.sortedWith(
            compareByDescending<ScoredApp> { it.score }
                .thenBy { cachedApps.firstOrNull { c -> c.appInfo.packageName == it.app.packageName }?.isSystemApp == true }
        )

        if (scored.isEmpty()) {
            return AppMatchResult(match = null, similarity = 0f, cleanedQuery = cleanedQuery)
        }

        val top = scored.first()
        val second = scored.getOrNull(1)
        val isClearWinner = second == null || (top.score - second.score) >= 0.05f

        val suggestions = scored
            .take(suggestionsLimit)
            .map { it.app }

        val match = if (top.score >= similarityThreshold && isClearWinner) top.app else null

        return AppMatchResult(
            match = match,
            similarity = top.score,
            suggestions = if (match != null) suggestions.drop(1) else suggestions,
            cleanedQuery = cleanedQuery
        )
    }

    fun launchApp(appInfo: AppInfo): Boolean {
        var attempt = 0

        while (attempt < 3) {
            attempt++

            val intent = packageManager.getLaunchIntentForPackage(appInfo.packageName)
                ?: return false

            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            if (safeClick(intent)) {
                return true
            }
        }

        return false
    }

    fun launchFromVoiceCommand(
        voiceCommand: String,
        includeSystemApps: Boolean = includeSystemAppsByDefault
    ): AppMatchResult {
        val match = fuzzyMatchVoiceCommand(voiceCommand, includeSystemApps = includeSystemApps)

        match.match?.let {
            val ok = launchApp(it)
            return if (ok) match else {
                AppMatchResult(
                    match = null,
                    similarity = match.similarity,
                    suggestions = if (match.suggestions.isNotEmpty()) match.suggestions else suggestAlternatives(match.cleanedQuery),
                    cleanedQuery = match.cleanedQuery
                )
            }
        }

        return match
    }

    fun suggestAlternatives(input: String, limit: Int = 3, includeSystemApps: Boolean = includeSystemAppsByDefault): List<AppInfo> {
        return fuzzyMatchVoiceCommand(
            voiceCommand = input,
            includeSystemApps = includeSystemApps,
            suggestionsLimit = limit
        ).suggestions.take(limit)
    }

    fun buildPlayStoreSearchIntent(query: String): Intent {
        val encoded = Uri.encode(query)

        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=$encoded&c=apps"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        return if (marketIntent.resolveActivity(packageManager) != null) {
            marketIntent
        } else {
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/search?q=$encoded&c=apps")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildPlayStoreDetailsIntent(packageName: String): Intent {
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        return if (marketIntent.resolveActivity(packageManager) != null) {
            marketIntent
        } else {
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun launchSystemAppSelector(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        return safeClick(Intent.createChooser(intent, "Select app"))
    }

    override fun close() {
        unregisterPackageChangeReceiver()
    }

    private fun registerPackageChangeReceiver() {
        if (receiverRegistered) return

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }

        try {
            appContext.registerReceiver(packageChangedReceiver, filter)
            receiverRegistered = true
        } catch (_: Exception) {
        }
    }

    private fun unregisterPackageChangeReceiver() {
        if (!receiverRegistered) return
        try {
            appContext.unregisterReceiver(packageChangedReceiver)
        } catch (_: Exception) {
        } finally {
            receiverRegistered = false
        }
    }

    private fun isSystemApp(app: ApplicationInfo): Boolean {
        val flags = app.flags
        val isSystem = (flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val isUpdatedSystem = (flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        return isSystem || isUpdatedSystem
    }

    private fun safeClick(intent: Intent): Boolean {
        if (intent.resolveActivity(packageManager) == null) return false

        if (Looper.myLooper() == Looper.getMainLooper()) {
            return try {
                appContext.startActivity(intent)
                true
            } catch (_: Exception) {
                false
            }
        }

        val latch = CountDownLatch(1)
        var started = false

        mainHandler.post {
            started = try {
                appContext.startActivity(intent)
                true
            } catch (_: Exception) {
                false
            } finally {
                latch.countDown()
            }
        }

        val completedInTime = try {
            latch.await(launchTimeoutMs, TimeUnit.MILLISECONDS)
        } catch (_: Exception) {
            true
        }

        return completedInTime && started
    }

    private data class ScoredApp(val app: AppInfo, val score: Float)
}

fun calculateLevenshteinDistance(s1: String, s2: String): Int {
    val a = s1.lowercase()
    val b = s2.lowercase()

    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length

    val costs = IntArray(b.length + 1) { it }

    for (i in a.indices) {
        var previousDiagonal = costs[0]
        costs[0] = i + 1
        for (j in b.indices) {
            val temp = costs[j + 1]
            val cost = if (a[i] == b[j]) 0 else 1
            costs[j + 1] = minOf(
                costs[j + 1] + 1,
                costs[j] + 1,
                previousDiagonal + cost
            )
            previousDiagonal = temp
        }
    }

    return costs[b.length]
}

fun extractAppName(packageName: String): String {
    val lastSegment = packageName.substringAfterLast('.')
    return lastSegment
        .replace('_', ' ')
        .replace('-', ' ')
        .trim()
}

private fun extractRequestedAppName(voiceCommand: String): String {
    var s = voiceCommand.trim()

    s = s.replace(Regex("(?i)^hey\\s+jarvis\\s*[, ]*"), "")
    s = s.replace(Regex("(?i)^jarvis\\s*[, ]*"), "")

    s = s.replace(Regex("(?i)^(please\\s+)?(open(\\s+up)?|launch|start|run|go\\s+to)\\s+"), "")

    s = s.replace(Regex("(?i)\\b(app|application)\\b"), "")
    s = s.replace(Regex("(?i)\\b(please|now)\\b"), "")
    s = s.replace(Regex("(?i)\\bfor\\s+me\\b"), "")
    s = s.replace(Regex("[\"'`]+"), "")

    return s.trim()
}

private fun normalizeForMatch(raw: String): String {
    val normalized = Normalizer.normalize(raw, Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")

    return normalized
        .lowercase()
        .replace("&", "and")
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()
        .replace(Regex("\\s+"), " ")
}

private fun calculateSimilarity(s1: String, s2: String): Float {
    val a = normalizeForMatch(s1)
    val b = normalizeForMatch(s2)

    val maxLen = max(a.length, b.length)
    if (maxLen == 0) return 1f

    val distance = calculateLevenshteinDistance(a, b)
    val similarity = 1f - (distance.toFloat() / maxLen.toFloat())
    return similarity.coerceIn(0f, 1f)
}
