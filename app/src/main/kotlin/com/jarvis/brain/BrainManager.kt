package com.jarvis.brain

import android.content.Context
import android.util.Log
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.services.gmail.Gmail
import com.google.api.services.gmail.GmailScopes
import kotlinx.coroutines.*
import retrofit2.Call
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import com.google.gson.annotations.SerializedName
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

// ==================== Data Classes ====================

data class PersonalityProfile(
    val userId: String,
    val emailPatterns: List<String>,
    val styleTones: List<String>,
    val keyWords: List<String>,
    val lastUpdated: Long = System.currentTimeMillis()
)

data class LLMRequest(
    val model: String,
    val messages: List<Message>,
    val maxTokens: Int = 1024,
    val temperature: Double = 0.7
)

data class Message(
    val role: String,
    val content: String
)

data class LLMResponse(
    val id: String? = null,
    val model: String? = null,
    val choices: List<Choice>? = null,
    val content: String? = null,
    @SerializedName("usage")
    val usage: Usage? = null
)

data class Choice(
    val message: Message? = null,
    val text: String? = null,
    val index: Int? = null,
    val finishReason: String? = null
)

data class Usage(
    val promptTokens: Int? = null,
    val completionTokens: Int? = null,
    val totalTokens: Int? = null
)

data class RoutingDecision(
    val modelSelected: String,
    val complexity: CommandComplexity,
    val reason: String
)

enum class CommandComplexity {
    SIMPLE,
    MODERATE,
    COMPLEX
}

enum class LLMModel(val apiName: String) {
    GROQ("groq"),
    GEMINI("gemini-flash"),
    DEEPSEEK("deepseek")
}

// ==================== Retrofit API Interfaces ====================

interface GroqAPI {
    @POST("openai/v1/chat/completions")
    fun createChatCompletion(
        @Header("Authorization") authorization: String,
        @Body request: LLMRequest
    ): Call<LLMResponse>
}

interface GeminiAPI {
    @POST("v1beta/models/gemini-1.5-flash:generateContent")
    fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): Call<GeminiResponse>
}

interface DeepSeekAPI {
    @POST("chat/completions")
    fun createChatCompletion(
        @Header("Authorization") authorization: String,
        @Body request: LLMRequest
    ): Call<LLMResponse>
}

data class GeminiRequest(
    val contents: List<Content>
)

data class Content(
    val parts: List<Part>
)

data class Part(
    val text: String
)

data class GeminiResponse(
    val candidates: List<GeminiCandidate>? = null
)

data class GeminiCandidate(
    val content: GeminiContent? = null
)

data class GeminiContent(
    val parts: List<GeminiPart>? = null
)

data class GeminiPart(
    val text: String? = null
)

// ==================== BrainManager Core ====================

class BrainManager(
    private val context: Context,
    private val groqApiKey: String,
    private val geminiApiKey: String,
    private val deepseekApiKey: String
) {
    companion object {
        private const val TAG = "BrainManager"
        private const val PERSONALITY_CACHE_FILE = "personality_cache.txt"
        private const val PERSONALITY_CACHE_DURATION_MS = 24 * 60 * 60 * 1000L // 24 hours
        private const val RETRY_MAX_ATTEMPTS = 3
        private const val INITIAL_RETRY_DELAY_MS = 1000L
        private const val GROQ_BASE_URL = "https://api.groq.com/"
        private const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/"
        private const val DEEPSEEK_BASE_URL = "https://api.deepseek.com/"
    }

    private var personalityProfile: PersonalityProfile? = null
    private val scope = CoroutineScope(Dispatchers.Default + Job())

    // Retrofit instances
    private val groqRetrofit = Retrofit.Builder()
        .baseUrl(GROQ_BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val geminiRetrofit = Retrofit.Builder()
        .baseUrl(GEMINI_BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val deepseekRetrofit = Retrofit.Builder()
        .baseUrl(DEEPSEEK_BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    // API service instances
    private val groqService = groqRetrofit.create(GroqAPI::class.java)
    private val geminiService = geminiRetrofit.create(GeminiAPI::class.java)
    private val deepseekService = deepseekRetrofit.create(DeepSeekAPI::class.java)

    // ==================== Personality Engine ====================

    /**
     * Initialize personality profile from Gmail
     * Authenticates with Gmail API and fetches last 50 sent emails
     */
    suspend fun initializePersonality(credential: GoogleAccountCredential) {
        try {
            Log.d(TAG, "Initializing personality engine...")

            // Check if cached personality is still valid
            val cachedProfile = loadPersonalityCache()
            if (cachedProfile != null && System.currentTimeMillis() - cachedProfile.lastUpdated < PERSONALITY_CACHE_DURATION_MS) {
                Log.d(TAG, "Using cached personality profile")
                personalityProfile = cachedProfile
                return
            }

            // Build Gmail service
            credential.setSelectedScopes(listOf(GmailScopes.GMAIL_READONLY))
            val gmail = Gmail.Builder(
                com.google.api.client.http.javanet.NetHttpTransport(),
                com.google.api.client.json.jackson2.JacksonFactory.getDefaultInstance(),
                credential
            )
                .setApplicationName("Jarvis Brain")
                .build()

            // Fetch last 50 sent emails
            val profile = extractPersonalityFromEmails(gmail)
            personalityProfile = profile
            savePersonalityCache(profile)

            Log.d(TAG, "Personality engine initialized successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing personality: ${e.message}", e)
        }
    }

    /**
     * Extract personality patterns from sent emails
     */
    private suspend fun extractPersonalityFromEmails(gmail: Gmail): PersonalityProfile {
        return withContext(Dispatchers.IO) {
            try {
                val messages = gmail.users().messages().list("me")
                    .setQ("from:me")
                    .setMaxResults(50L)
                    .execute()
                    .messages ?: emptyList()

                val patterns = mutableListOf<String>()
                val tones = mutableListOf<String>()
                val keywords = mutableListOf<String>()

                for (message in messages) {
                    try {
                        val msg = gmail.users().messages().get("me", message.id).setFormat("full").execute()
                        val headers = msg.payload?.headers ?: continue
                        val bodyData = msg.payload?.parts?.firstOrNull()?.body?.data ?: msg.payload?.body?.data ?: ""

                        // Decode body and analyze
                        val decodedBody = decodeBase64(bodyData)
                        patterns.addAll(extractTextPatterns(decodedBody))
                        tones.addAll(detectWritingTone(decodedBody))
                        keywords.addAll(extractKeywords(decodedBody))
                    } catch (e: Exception) {
                        Log.d(TAG, "Error processing message: ${e.message}")
                    }
                }

                val userId = gmail.users().getProfile("me").execute().emailAddress ?: "unknown"

                PersonalityProfile(
                    userId = userId,
                    emailPatterns = patterns.distinct().take(20),
                    styleTones = tones.distinct().take(10),
                    keyWords = keywords.distinct().take(20)
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error extracting personality from emails: ${e.message}")
                PersonalityProfile(
                    userId = "unknown",
                    emailPatterns = emptyList(),
                    styleTones = emptyList(),
                    keyWords = emptyList()
                )
            }
        }
    }

    /**
     * Extract text patterns from email content
     */
    private fun extractTextPatterns(content: String): List<String> {
        val patterns = mutableListOf<String>()
        // Extract sentence patterns, common phrases, etc.
        val sentences = content.split("\\. |\\! |\\? ".toRegex())
        for (sentence in sentences.take(10)) {
            if (sentence.length > 10 && sentence.length < 200) {
                patterns.add(sentence.trim())
            }
        }
        return patterns
    }

    /**
     * Detect writing tone from content
     */
    private fun detectWritingTone(content: String): List<String> {
        val tones = mutableListOf<String>()

        when {
            content.contains(Regex("(!{2,}|\\?{2,})")) -> tones.add("emphatic")
            content.contains(Regex("(unfortunately|sad|sorry)")) -> tones.add("apologetic")
            content.contains(Regex("(great|excellent|awesome|wonderful)")) -> tones.add("positive")
            content.contains(Regex("(however|but|although)")) -> tones.add("analytical")
            content.contains(Regex("(please|kindly|would you)")) -> tones.add("polite")
        }

        if (content.contains(Regex("[A-Z]{2,}"))) tones.add("formal")
        if (content.lowercase() == content) tones.add("casual")

        return tones
    }

    /**
     * Extract keywords from content
     */
    private fun extractKeywords(content: String): List<String> {
        // Simple keyword extraction - can be enhanced with NLP
        val stopWords = setOf(
            "the", "a", "an", "and", "or", "but", "in", "on", "at", "to", "for",
            "of", "with", "by", "from", "is", "are", "was", "were", "be", "been"
        )

        return content.lowercase()
            .split(Regex("[^a-z]+"))
            .filter { it.length > 3 && !stopWords.contains(it) }
            .take(20)
    }

    /**
     * Decode Base64 encoded email body
     */
    private fun decodeBase64(encoded: String): String {
        return try {
            String(android.util.Base64.decode(encoded, android.util.Base64.DEFAULT))
        } catch (e: Exception) {
            encoded
        }
    }

    /**
     * Save personality profile to cache
     */
    private fun savePersonalityCache(profile: PersonalityProfile) {
        try {
            val file = File(context.filesDir, PERSONALITY_CACHE_FILE)
            file.writeText(profile.toString())
            Log.d(TAG, "Personality cache saved")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving personality cache: ${e.message}")
        }
    }

    /**
     * Load personality profile from cache
     */
    private fun loadPersonalityCache(): PersonalityProfile? {
        return try {
            val file = File(context.filesDir, PERSONALITY_CACHE_FILE)
            if (file.exists()) {
                val content = file.readText()
                Log.d(TAG, "Personality cache loaded")
                // Parse content - in production, use proper serialization
                return personalityProfile
            }
            null
        } catch (e: Exception) {
            Log.e(TAG, "Error loading personality cache: ${e.message}")
            null
        }
    }

    // ==================== Multi-LLM Router ====================

    /**
     * Analyze command complexity and determine routing
     */
    fun analyzeCommandComplexity(userCommand: String): RoutingDecision {
        val complexity = when {
            // Simple commands - use Groq for speed
            userCommand.length < 30 && !containsComplexKeywords(userCommand) -> {
                CommandComplexity.SIMPLE
            }
            // Moderate complexity - use Gemini for balanced performance
            userCommand.length < 150 && containsTechnicalTerms(userCommand) -> {
                CommandComplexity.MODERATE
            }
            // Complex commands - use DeepSeek
            else -> CommandComplexity.COMPLEX
        }

        val (modelSelected, reason) = when (complexity) {
            CommandComplexity.SIMPLE -> {
                Pair(LLMModel.GROQ, "Simple command - prioritizing speed with Groq Llama3")
            }
            CommandComplexity.MODERATE -> {
                Pair(LLMModel.GEMINI, "Moderate complexity - using Gemini Flash for balanced performance")
            }
            CommandComplexity.COMPLEX -> {
                Pair(LLMModel.DEEPSEEK, "Complex command - using DeepSeek for advanced reasoning")
            }
        }

        return RoutingDecision(
            modelSelected = modelSelected.apiName,
            complexity = complexity,
            reason = reason
        )
    }

    /**
     * Check if command contains complex keywords
     */
    private fun containsComplexKeywords(command: String): Boolean {
        val complexKeywords = listOf(
            "algorithm", "architecture", "design pattern", "optimization",
            "database", "security", "implementation", "technical"
        )
        return complexKeywords.any { command.lowercase().contains(it) }
    }

    /**
     * Check if command contains technical terms
     */
    private fun containsTechnicalTerms(command: String): Boolean {
        val technicalTerms = listOf(
            "code", "function", "variable", "class", "method", "api", "database",
            "debug", "error", "fix", "screenshot", "screen"
        )
        return technicalTerms.any { command.lowercase().contains(it) }
    }

    // ==================== LLM API Calls with Retry Logic ====================

    /**
     * Send request to appropriate LLM based on routing
     */
    suspend fun processVoiceCommand(userCommand: String): String {
        return withContext(Dispatchers.IO) {
            try {
                val routing = analyzeCommandComplexity(userCommand)
                Log.d(TAG, "Routing decision: ${routing.modelSelected} - ${routing.reason}")

                val response = when (routing.modelSelected) {
                    LLMModel.GROQ.apiName -> callGroqWithRetry(userCommand)
                    LLMModel.GEMINI.apiName -> callGeminiWithRetry(userCommand)
                    LLMModel.DEEPSEEK.apiName -> callDeepSeekWithRetry(userCommand)
                    else -> "Unable to process command: Unknown model"
                }

                applyPersonalityToResponse(response)
            } catch (e: Exception) {
                Log.e(TAG, "Error processing voice command: ${e.message}", e)
                "I encountered an error processing your request. Please try again."
            }
        }
    }

    /**
     * Call Groq API with exponential backoff retry
     */
    private suspend fun callGroqWithRetry(userCommand: String): String {
        return withRetry(RETRY_MAX_ATTEMPTS, INITIAL_RETRY_DELAY_MS) {
            val request = LLMRequest(
                model = "llama3-70b-8192",
                messages = listOf(
                    Message("system", "You are a helpful AI assistant."),
                    Message("user", userCommand)
                )
            )

            val call = groqService.createChatCompletion(
                "Bearer $groqApiKey",
                request
            )

            val response = call.execute()
            if (response.isSuccessful) {
                response.body()?.choices?.firstOrNull()?.message?.content
                    ?: "No response from Groq"
            } else {
                Log.e(TAG, "Groq API error: ${response.code()} ${response.message()}")
                throw Exception("Groq API error: ${response.code()}")
            }
        }
    }

    /**
     * Call Gemini API with exponential backoff retry
     */
    private suspend fun callGeminiWithRetry(userCommand: String): String {
        return withRetry(RETRY_MAX_ATTEMPTS, INITIAL_RETRY_DELAY_MS) {
            val request = GeminiRequest(
                contents = listOf(
                    Content(
                        parts = listOf(
                            Part(userCommand)
                        )
                    )
                )
            )

            val call = geminiService.generateContent(geminiApiKey, request)
            val response = call.execute()

            if (response.isSuccessful) {
                response.body()?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    ?: "No response from Gemini"
            } else {
                Log.e(TAG, "Gemini API error: ${response.code()} ${response.message()}")
                throw Exception("Gemini API error: ${response.code()}")
            }
        }
    }

    /**
     * Call DeepSeek API with exponential backoff retry
     */
    private suspend fun callDeepSeekWithRetry(userCommand: String): String {
        return withRetry(RETRY_MAX_ATTEMPTS, INITIAL_RETRY_DELAY_MS) {
            val request = LLMRequest(
                model = "deepseek-chat",
                messages = listOf(
                    Message("system", "You are a helpful AI assistant specialized in technical tasks."),
                    Message("user", userCommand)
                )
            )

            val call = deepseekService.createChatCompletion(
                "Bearer $deepseekApiKey",
                request
            )

            val response = call.execute()
            if (response.isSuccessful) {
                response.body()?.choices?.firstOrNull()?.message?.content
                    ?: "No response from DeepSeek"
            } else {
                Log.e(TAG, "DeepSeek API error: ${response.code()} ${response.message()}")
                throw Exception("DeepSeek API error: ${response.code()}")
            }
        }
    }

    /**
     * Generic retry logic with exponential backoff
     */
    private suspend inline fun <T> withRetry(
        maxAttempts: Int,
        initialDelayMs: Long,
        block: suspend () -> T
    ): T {
        var lastException: Exception? = null
        var delay = initialDelayMs

        for (attempt in 1..maxAttempts) {
            return try {
                block()
            } catch (e: Exception) {
                lastException = e
                Log.d(TAG, "Retry attempt $attempt/$maxAttempts failed: ${e.message}")

                if (attempt < maxAttempts) {
                    delay(delay)
                    delay *= 2 // Exponential backoff
                }
                continue
            }
        }

        throw lastException ?: Exception("Max retries exceeded")
    }

    // ==================== Response Personalization ====================

    /**
     * Apply user's personality to LLM response
     */
    private fun applyPersonalityToResponse(response: String): String {
        if (personalityProfile == null) {
            return response
        }

        val profile = personalityProfile ?: return response

        // Apply personality modifications based on extracted patterns
        var personalizedResponse = response

        // Apply tone adjustments
        if (profile.styleTones.contains("emphatic")) {
            personalizedResponse = personalizedResponse.replace(".", "!").replace("?", "!?")
        }

        if (profile.styleTones.contains("polite")) {
            personalizedResponse = "Please note: $personalizedResponse"
        }

        Log.d(TAG, "Applied personality to response")
        return personalizedResponse
    }

    /**
     * Shutdown the brain manager and cleanup resources
     */
    fun shutdown() {
        scope.cancel()
        Log.d(TAG, "BrainManager shutdown")
    }
}
