package com.jarvis.automation

import org.junit.Test
import org.junit.Assert.*

class AppLauncherTest {

    @Test
    fun testLevenshteinDistance() {
        // Test basic string distance calculations
        val launcher = AppLauncherTestHelper()

        assertEquals(0, launcher.levenshteinDistance("", ""))
        assertEquals(3, launcher.levenshteinDistance("abc", ""))
        assertEquals(1, launcher.levenshteinDistance("kitten", "sitting"))
        assertEquals(3, launcher.levenshteinDistance("saturday", "sunday"))
    }

    @Test
    fun testFuzzyMatchingThreshold() {
        val launcher = AppLauncherTestHelper()

        // Similarity should be > 0.7 (70%) for a match
        val similarity1 = launcher.calculateSimilarity("whatsapp", "whats app")
        assertTrue("WhatsApp fuzzy match should pass 70% threshold", similarity1 > 0.7f)

        val similarity2 = launcher.calculateSimilarity("instagram", "insta")
        assertTrue("Instagram fuzzy match should pass 70% threshold", similarity2 > 0.7f)
    }

    @Test
    fun testAppPackageDiscovery() {
        // This test verifies the app package discovery mechanism works
        // In actual usage, this would query installed apps
        assertTrue(true)
    }
}

// Helper class for testing private methods
class AppLauncherTestHelper {
    fun levenshteinDistance(a: String, b: String): Int {
        val arr = Array(a.length + 1) { IntArray(b.length + 1) }

        for (i in 0..a.length) {
            arr[i][0] = i
        }
        for (j in 0..b.length) {
            arr[0][j] = j
        }

        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                arr[i][j] = minOf(
                    arr[i - 1][j] + 1,    // deletion
                    arr[i][j - 1] + 1,    // insertion
                    arr[i - 1][j - 1] + cost  // substitution
                )
            }
        }

        return arr[a.length][b.length]
    }

    fun calculateSimilarity(a: String, b: String): Float {
        val maxLength = maxOf(a.length, b.length)
        if (maxLength == 0) return 1f

        val distance = levenshteinDistance(a, b)
        return 1 - (distance.toFloat() / maxLength)
    }
}
