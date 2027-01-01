package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiAnnotationRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiAnnotationRepository {

    private val annotationSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Ringkasan padat 1-2 kalimat dalam Bahasa Indonesia"),
            "insight" to Schema.string(description = "Wawasan filosofis, sastra, atau makna tersembunyi dari kutipan"),
            "vocabulary" to Schema.array(
                items = Schema.string(),
                description = "2-4 kata atau konsep kunci beserta arti singkatnya"
            ),
            "reflectionQuestion" to Schema.string(description = "Satu pertanyaan reflektif yang mendalam untuk pembaca"),
            "suggestedColor" to Schema.enumeration(
                values = listOf("GOLD", "EMERALD", "AMBER", "SAPPHIRE", "ROSE"),
                description = "Warna sorotan paling cocok sesuai nuansa kutipan"
            )
        )
    )

    private val systemPrompt = content {
        text(
            "Anda adalah editor sastra dan kurator literasi kelas atas untuk aplikasi pembaca buku Noctis. " +
                "Buat anotasi otomatis yang elegan, cerdas, ringkas, dan mendalam sepenuhnya dalam Bahasa Indonesia. " +
                "Hindari bahasa kaku atau bertele-tele."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = annotationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private val summaryPrimaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = systemPrompt
        )
    }

    private val summaryFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateAutoAnnotation(
        bookTitle: String,
        chapterTitle: String,
        excerpt: String
    ): AiAnnotationResult {
        val prompt = """
            Analisis kutipan buku berikut untuk dibuatkan anotasi otomatis premium:
            Judul Buku: $bookTitle
            Bab: ${chapterTitle.ifBlank { "Umum" }}
            Kutipan:
            "$excerpt"
        """.trimIndent()

        val jsonText = runWithFallback(primaryModel, fallbackModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Model AI mengembalikan respons kosong.")
        }

        val json = JSONObject(jsonText)
        val vocabArray = json.optJSONArray("vocabulary")
        val vocabList = buildList {
            if (vocabArray != null) {
                for (i in 0 until vocabArray.length()) {
                    val item = vocabArray.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }
        val colorRaw = json.optString("suggestedColor", "GOLD")
        return AiAnnotationResult(
            summary = json.optString("summary").ifBlank { "Ringkasan tidak tersedia." },
            insight = json.optString("insight").ifBlank { "Wawasan belum dapat dirumuskan." },
            vocabulary = vocabList,
            reflectionQuestion = json.optString("reflectionQuestion")
                .ifBlank { "Apa makna pribadi yang Anda tangkap dari kutipan ini?" },
            suggestedColor = HighlightColorKey.fromRaw(colorRaw)
        )
    }

    suspend fun streamChapterSummary(
        bookTitle: String,
        chapterTitle: String,
        textBody: String,
        onChunk: (String) -> Unit
    ): String {
        val prompt = """
            Berikan ringkasan eksekutif yang elegan dalam Bahasa Indonesia (maksimal 3 poin bernomor yang padat dan jernih) untuk bab berikut:
            Buku: $bookTitle
            Bab: $chapterTitle
            Teks:
            ${textBody.take(6000)}
        """.trimIndent()

        return runWithFallback(summaryPrimaryModel, summaryFallbackModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }
}
