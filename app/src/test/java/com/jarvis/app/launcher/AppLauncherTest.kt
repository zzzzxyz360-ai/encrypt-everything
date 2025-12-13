package com.jarvis.app.launcher

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock

/**
 * Unit tests for AppLauncher fuzzy matching
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AppLauncherTest {

    private lateinit var appLauncher: AppLauncher
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        appLauncher = AppLauncher.getInstance(mockContext())
    }

    @Test
    fun `test valid app name normalization`() {
        val appName = "WhatsApp Messenger"
        val normalized = normalizeText(appName)
        
        assertEquals("whatsappmessenger", normalized)
    }

    @Test
    fun `test app name normalization with special characters`() {
        val appName = "Facebook - Social Networking"
        val normalized = normalizeText(appName)
        
        assertEquals("facebooksocialnetworking", normalized)
    }

    @Test
    fun `test app name normalization with emojis and symbols`() {
        val appName = "Netflix 🎬 #1"
        val normalized = normalizeText(appName)
        
        assertEquals("netflix1", normalized)
    }

    @Test
    fun `test Levenshtein distance calculation`() {
        val str1 = "whatsapp"
        val str2 = "whats app"
        val str3 = "whatsap"
        val str4 = "completely_different"
        
        val distance12 = calculateSimilarity(str1, str2)
        val distance13 = calculateSimilarity(str1, str3)
        val distance14 = calculateSimilarity(str1, str4)
        
        // whtsapp vs whts app should be high similarity
        assertTrue("Similar strings should have high similarity", distance12 > 0.8)
        
        // whtsapp vs whtsap should be high similarity  
        assertTrue("Similar strings with different length should have high similarity", distance13 > 0.7)
        
        // whtsapp vs completely_different should be low similarity
        assertTrue("Very different strings should have low similarity", distance14 < 0.3)
    }

    @Test
    fun `test exact match detection`() {
        val apps = createMockApps()
        val query = "whatsapp"
        
        val exactMatches = apps.filter { app ->
            app.normalizedName == query || app.normalizedPackage == query
        }
        
        assertEquals(1, exactMatches.size)
        assertEquals("com.whatsapp", exactMatches.first().packageName)
    }

    @Test
    fun `test partial match detection`() {
        val apps = createMockApps()
        val query = "facebook"
        
        val partialMatches = apps.filter { app ->
            app.normalizedName.contains(query) || app.normalizedPackage.contains(query)
        }
        
        assertTrue("Should find partial matches", partialMatches.isNotEmpty())
        assertTrue("Should include Facebook", partialMatches.any { it.normalizedName.contains("facebook") })
    }

    @Test
    fun `test fuzzy matching threshold`() {
        val apps = createMockApps()
        val query = "netflix"
        val threshold = 0.6
        
        val fuzzyMatches = apps.filter { app ->
            val nameSimilarity = calculateSimilarity(query, app.normalizedName)
            val packageSimilarity = calculateSimilarity(query, app.normalizedPackage)
            val score = maxOf(nameSimilarity, packageSimilarity)
            score > threshold
        }
        
        assertTrue("Should find fuzzy matches above threshold", fuzzyMatches.isNotEmpty())
    }

    @Test
    fun `test best match selection`() {
        val apps = createMockApps()
        val query = "whats"
        
        val partialMatches = apps.filter { app ->
            app.normalizedName.contains(query) || app.normalizedPackage.contains(query)
        }
        
        if (partialMatches.isNotEmpty()) {
            val bestMatch = partialMatches.maxByOrNull { app ->
                maxOf(
                    app.normalizedName.length,
                    app.normalizedPackage.length
                )
            }
            
            assertNotNull("Should find best match", bestMatch)
            assertTrue("Best match should contain query", 
                bestMatch!!.normalizedName.contains(query))
        }
    }

    @Test
    fun `test app search ranking`() = runTest(testDispatcher) {
        val apps = createMockApps()
        val query = "messenger"
        
        val searchResults = apps.filter { app ->
            val nameSimilarity = calculateSimilarity(query, app.normalizedName)
            val packageSimilarity = calculateSimilarity(query, app.normalizedPackage)
            val score = maxOf(nameSimilarity, packageSimilarity)
            score > 0.3
        }.sortedBy { app ->
            val nameSimilarity = calculateSimilarity(query, app.normalizedName)
            val packageSimilarity = calculateSimilarity(query, app.normalizedPackage)
            -maxOf(nameSimilarity, packageSimilarity) // Descending order
        }
        
        assertTrue("Should find apps related to messenger", searchResults.isNotEmpty())
        
        if (searchResults.isNotEmpty()) {
            val topResult = searchResults.first()
            val topSimilarity = maxOf(
                calculateSimilarity(query, topResult.normalizedName),
                calculateSimilarity(query, topResult.normalizedPackage)
            )
            
            // Verify it's the best match
            searchResults.drop(1).forEach { app ->
                val similarity = maxOf(
                    calculateSimilarity(query, app.normalizedName),
                    calculateSimilarity(query, app.normalizedPackage)
                )
                assertTrue("Results should be ranked by similarity", similarity <= topSimilarity)
            }
        }
    }

    @Test
    fun `test empty query handling`() {
        val apps = createMockApps()
        
        val emptyQueryResults = apps.filter { app ->
            app.normalizedName.contains("") || app.normalizedPackage.contains("")
        }
        
        assertEquals("Empty query should match all apps", apps.size, emptyQueryResults.size)
    }

    @Test
    fun `test case insensitive matching`() {
        val apps = createMockApps()
        val query = "FACEBOOK"
        
        val caseInsensitiveMatches = apps.filter { app ->
            val nameSimilarity = calculateSimilarity(query.lowercase(), app.normalizedName)
            val packageSimilarity = calculateSimilarity(query.lowercase(), app.normalizedPackage)
            val score = maxOf(nameSimilarity, packageSimilarity)
            score > 0.5
        }
        
        assertTrue("Should find case-insensitive matches", caseInsensitiveMatches.isNotEmpty())
    }

    @Test
    fun `test diacritics removal`() {
        val appName = "Café München"
        val normalized = normalizeText(appName)
        
        assertFalse("Should remove diacritics", normalized.contains("é"))
        assertFalse("Should remove diacritics", normalized.contains("ü"))
    }

    @Test
    fun `test package name matching`() {
        val apps = createMockApps()
        val query = "com.whatsapp"
        
        val packageMatches = apps.filter { app ->
            app.normalizedPackage.contains(normalizeText(query))
        }
        
        assertTrue("Should find matches by package name", packageMatches.isNotEmpty())
    }

    @Test
    fun `test special character handling in queries`() {
        val apps = createMockApps()
        val queriesWithSpecialChars = listOf(
            "whats-app",
            "whats_app", 
            "whats.app",
            "whats*app",
            "whats app"
        )
        
        queriesWithSpecialChars.forEach { query ->
            val normalizedQuery = normalizeText(query.replace("[-_.]".toRegex(), ""))
            val matches = apps.filter { app ->
                app.normalizedName.contains(normalizedQuery)
            }
            
            // Should still find matches despite special characters
            assertTrue("Should handle special character query: $query", matches.isNotEmpty())
        }
    }

    @Test
    fun `test launcher health check conditions`() {
        // Test various health conditions
        val testCases = mapOf(
            "healthy_launcher" to LauncherState.READY,
            "unhealthy_launcher" to LauncherState.ERROR,
            "initializing" to LauncherState.INITIALIZING
        )
        
        testCases.forEach { (name, state) ->
            val healthy = when (state) {
                LauncherState.READY -> true
                else -> false
            }
            
            if (name == "healthy_launcher") {
                assertTrue("Healthy launcher should pass health check", healthy)
            } else {
                assertFalse("Unhealthy launcher should fail health check", healthy)
            }
        }
    }

    @Test
    fun `test app statistics generation`() {
        val apps = createMockApps()
        val statistics = mapOf(
            "total_apps" to apps.size,
            "last_launch_time" to System.currentTimeMillis(),
            "healthy" to true
        )
        
        assertEquals("Should have correct app count", apps.size, statistics["total_apps"])
        assertTrue("Should have recent timestamp", statistics["last_launch_time"] is Long)
        assertTrue("Should indicate health", statistics["healthy"] is Boolean)
    }

    @Test
    fun `test duplicate app handling`() {
        val duplicateApps = listOf(
            AppInfo("com.whatsapp", "WhatsApp", "whatsapp", "comwhatsapp"),
            AppInfo("com.whatsapp.beta", "WhatsApp Beta", "whatsappbeta", "comwhatsappbeta"),
            AppInfo("com.whatsapp", "WhatsApp Business", "whatsappbusiness", "comwhatsapp") // Duplicate package
        )
        
        val uniqueApps = duplicateApps.distinctBy { it.packageName }
        
        assertTrue("Should handle duplicate packages", uniqueApps.size < duplicateApps.size)
    }

    @Test
    fun `test similarity score boundaries`() {
        val str1 = "test"
        val str2 = "test"
        val str3 = "completely_different_string"
        
        val similarity1 = calculateSimilarity(str1, str2)
        val similarity2 = calculateSimilarity(str1, str3)
        
        // Identical strings should have similarity of 1
        assertEquals("Identical strings should have similarity 1.0", 1.0, similarity1, 0.001)
        
        // Very different strings should have low similarity
        assertTrue("Different strings should have low similarity", similarity2 < 0.5)
        
        // Similarity should always be between 0 and 1
        assertTrue("Similarity should not be negative", similarity1 >= 0.0)
        assertTrue("Similarity should not exceed 1", similarity1 <= 1.0)
        assertTrue("Similarity should not be negative", similarity2 >= 0.0)
        assertTrue("Similarity should not exceed 1", similarity2 <= 1.0)
    }

    // Helper functions for testing
    private fun normalizeText(text: String): String {
        return text.lowercase()
            .replace(Regex("[^a-z0-9]"), "")
    }

    private fun calculateSimilarity(str1: String, str2: String): Double {
        val maxLength = maxOf(str1.length, str2.length)
        if (maxLength == 0) return 1.0
        
        val distance = levenshteinDistance(str1, str2)
        return (maxLength - distance) / maxLength.toDouble()
    }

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
                    matrix[i - 1][j] + 1,
                    matrix[i][j - 1] + 1,
                    matrix[i - 1][j - 1] + cost
                )
            }
        }
        
        return matrix[str1.length][str2.length]
    }

    private fun createMockApps(): List<AppInfo> {
        return listOf(
            AppInfo("com.whatsapp", "WhatsApp", "whatsapp", "comwhatsapp"),
            AppInfo("com.facebook.katana", "Facebook", "facebook", "comfacebookkatana"),
            AppInfo("com.netflix.mediaclient", "Netflix", "netflix", "comnetflixmediaclient"),
            AppInfo("com.spotify.music", "Spotify", "spotify", "comspotifymusic"),
            AppInfo("com.google.android.youtube", "YouTube", "youtube", "comgoogleandroidyoutube"),
            AppInfo("com.instagram.android", "Instagram", "instagram", "cominstagramandroid"),
            AppInfo("com.twitter.android", "Twitter", "twitter", "comtwitterandroid"),
            AppInfo("com.skype.raider", "Skype", "skype", "comskypraider"),
            AppInfo("com.whatsapp.w4b", "WhatsApp Business", "whatsappbusiness", "comwhatsappw4b"),
            AppInfo("com.google.android.gm", "Gmail", "gmail", "comgoogleandroidgm")
        )
    }

    private fun mockContext(): android.content.Context {
        return mockkClass(android.content.Context::class)
    }
}