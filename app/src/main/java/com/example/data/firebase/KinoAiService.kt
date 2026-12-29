package com.example.data.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "KinoAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded",
)

data class AiCaptionSuggestion(
    val caption: String,
    val description: String,
    val category: String,
    val hashtags: List<String>,
    val subtitleScript: String,
)

data class AiModerationResult(
    val flagged: Boolean,
    val severity: String,
    val reason: String,
    val recommendation: String,
)

class KinoAiService {

    private val captionSchema = Schema.obj(
        properties = mapOf(
            "caption" to Schema.string(description = "Punchy short-video caption under 140 chars"),
            "description" to Schema.string(description = "Engaging extended description under 280 chars"),
            "category" to Schema.string(description = "Best KINO category name"),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "5 to 8 concise lowercase hashtags without # symbol",
            ),
            "subtitleScript" to Schema.string(description = "Short timed subtitle draft for voiceover"),
        ),
    )

    private val moderationSchema = Schema.obj(
        properties = mapOf(
            "flagged" to Schema.boolean(description = "Whether the text may violate community guidelines"),
            "severity" to Schema.enumeration(listOf("NONE", "LOW", "MEDIUM", "HIGH"), description = "Potential risk level"),
            "reason" to Schema.string(description = "Brief explanation for human review"),
            "recommendation" to Schema.string(description = "Actionable advice or appeal-friendly note"),
        ),
    )

    private fun textModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
        )

    private fun jsonModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
        )

    private val primaryTextModel by lazy { textModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackTextModel by lazy { textModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val primaryCaptionModel by lazy { jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, captionSchema) }
    private val fallbackCaptionModel by lazy { jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, captionSchema) }

    private val primaryModerationModel by lazy { jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, moderationSchema) }
    private val fallbackModerationModel by lazy { jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, moderationSchema) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateCaptionBundle(topic: String, categoryHint: String): Result<AiCaptionSuggestion> {
        return try {
            val prompt = """
                You are KINO's creative studio assistant for short-form vertical videos.
                Generate a compelling caption, extended description, best category, hashtags (no # prefix), and a brief 2-line subtitle script for:
                Topic: $topic
                Category hint: $categoryHint
            """.trimIndent()
            val rawJson = runWithFallback(primaryCaptionModel, fallbackCaptionModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (rawJson.isBlank()) return Result.failure(IllegalStateException("AI returned an empty response."))
            val json = JSONObject(rawJson)
            val tagsArray = json.optJSONArray("hashtags")
            val tags = buildList {
                if (tagsArray != null) {
                    for (i in 0 until tagsArray.length()) {
                        val t = tagsArray.optString(i).trim().removePrefix("#").lowercase()
                        if (t.isNotBlank()) add(t)
                    }
                }
            }.take(8)
            Result.success(
                AiCaptionSuggestion(
                    caption = json.optString("caption"),
                    description = json.optString("description"),
                    category = json.optString("category", categoryHint),
                    hashtags = tags,
                    subtitleScript = json.optString("subtitleScript"),
                ),
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Caption generation timed out", e)
            Result.failure(Exception("AI caption generation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Caption generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun checkCommentSafety(commentText: String): Result<AiModerationResult> {
        return try {
            val prompt = """
                Review the following short-video social comment for spam, harassment, hate speech, or harmful content.
                This is an advisory check only — human moderation always reviews appeals.
                Comment: "$commentText"
            """.trimIndent()
            val rawJson = runWithFallback(primaryModerationModel, fallbackModerationModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (rawJson.isBlank()) return Result.failure(IllegalStateException("Empty moderation response."))
            val json = JSONObject(rawJson)
            Result.success(
                AiModerationResult(
                    flagged = json.optBoolean("flagged", false),
                    severity = json.optString("severity", "NONE"),
                    reason = json.optString("reason", ""),
                    recommendation = json.optString("recommendation", ""),
                ),
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(Exception("Safety check timed out. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Moderation check failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateDiscoveryAnswer(query: String, onStream: (String) -> Unit): Result<String> {
        return try {
            val prompt = "You are KINO Discover AI. Give concise, creative recommendations, trending angles, or hashtags for: \"$query\" (under 120 words, plain clean text)."
            val fullText = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onStream(buffer.toString())
                    }
                }
                buffer.toString()
            }
            if (fullText.isBlank()) Result.failure(IllegalStateException("AI returned an empty response."))
            else Result.success(fullText)
        } catch (e: TimeoutCancellationException) {
            Result.failure(Exception("AI search timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Discovery AI failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateCreatorIdeas(niche: String, onStream: (String) -> Unit): Result<String> {
        return try {
            val prompt = "Suggest 4 viral short-video content ideas for a KINO creator focused on \"$niche\". Include hook + shot tip for each. Keep concise and energetic."
            val fullText = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onStream(buffer.toString())
                    }
                }
                buffer.toString()
            }
            if (fullText.isBlank()) Result.failure(IllegalStateException("AI returned an empty response."))
            else Result.success(fullText)
        } catch (e: TimeoutCancellationException) {
            Result.failure(Exception("Creator ideas timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Creator ideas failed", e)
            Result.failure(e)
        }
    }
}
