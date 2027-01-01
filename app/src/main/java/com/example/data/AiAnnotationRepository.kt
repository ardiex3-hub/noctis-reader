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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "AiAnnotationRepo"
private const val PRIMARY_TIMEOUT_MS = 12_000L
private const val FALLBACK_TIMEOUT_MS = 18_000L
private const val GEMINI_REST_BASE = "https://generativelanguage.googleapis.com/v1beta/models"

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

class AiAnnotationRepository(
    private val customApiKeyProvider: () -> String = { "" }
) {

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

    private val systemPromptText =
        "Anda adalah editor sastra dan kurator literasi kelas atas untuk aplikasi pembaca buku Noctis. " +
            "Buat anotasi otomatis yang elegan, cerdas, ringkas, dan mendalam sepenuhnya dalam Bahasa Indonesia. " +
            "Hindari bahasa kaku atau bertele-tele."

    private val systemPrompt = content { text(systemPromptText) }

    @Volatile
    private var preferredRestModel: String? = null

    private fun buildConfig(level: ThinkingLevel, maxTokens: Int) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = annotationSchema
        maxOutputTokens = maxTokens
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    // Fast interactive primary model (minimal thinking = ~1-2s latency)
    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL, maxTokens = 1024),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW, maxTokens = 2048),
            systemInstruction = systemPrompt
        )
    }

    private val summaryPrimaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 768
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = systemPrompt
        )
    }

    private val summaryFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                maxOutputTokens = 1536
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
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

    suspend fun testUserApiKey(apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        val clean = apiKey.trim()
        if (clean.length < 16) {
            return@withContext Result.failure(IllegalArgumentException("Format kunci API Gemini tidak valid."))
        }
        val modelsToTry = listOf("gemini-3.5-flash-lite", "gemini-3.8-flash")
        var lastError = "Tidak dapat terhubung ke API Gemini."
        for (model in modelsToTry) {
            try {
                val payload = JSONObject().apply {
                    put("contents", JSONArray().put(JSONObject().apply {
                        put("parts", JSONArray().put(JSONObject().put("text", "Balas satu kata: OK")))
                    }))
                }
                val text = executeGeminiRestCall(clean, model, payload)
                if (text.isNotBlank()) {
                    return@withContext Result.success("Terhubung ke $model")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e.localizedMessage ?: lastError
            }
        }
        Result.failure(IllegalStateException(lastError))
    }

    suspend fun generateAutoAnnotation(
        bookTitle: String,
        chapterTitle: String,
        excerpt: String
    ): AiAnnotationResult {
        val prompt = """
            Buat anotasi singkat & tajam untuk kutipan buku berikut:
            Judul: $bookTitle | Bab: ${chapterTitle.ifBlank { "Umum" }}
            Kutipan:
            "${excerpt.take(1600)}"
        """.trimIndent()

        val userKey = customApiKeyProvider().trim()
        val jsonText = if (userKey.isNotEmpty()) {
            generateAnnotationViaUserKey(userKey, prompt)
        } else {
            try {
                runWithFallback(primaryModel, fallbackModel) { model ->
                    model.generateContent(prompt).text.orEmpty()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage.orEmpty()
                if (msg.contains("403") || msg.contains("app check", ignoreCase = true) ||
                    msg.contains("attestation", ignoreCase = true)
                ) {
                    throw IllegalStateException(
                        "Akses AI cloud default ditolak (App Check / HTTP 403). Tambahkan Kunci API Gemini pribadi di Pengaturan → Kunci API Gemini Pribadi untuk langsung mengaktifkan anotasi AI."
                    )
                }
                throw e
            }
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Model AI mengembalikan respons kosong.")
        }

        val stripped = jsonText.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val firstBrace = stripped.indexOf('{')
        val lastBrace = stripped.lastIndexOf('}')
        val cleanedJson = if (firstBrace >= 0 && lastBrace > firstBrace) {
            stripped.substring(firstBrace, lastBrace + 1)
        } else {
            stripped
        }
        val json = JSONObject(cleanedJson)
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
            Berikan ringkasan eksekutif dalam Bahasa Indonesia (maksimal 3 poin bernomor yang padat dan jernih):
            Buku: $bookTitle | Bab: $chapterTitle
            Teks:
            ${textBody.take(3600)}
        """.trimIndent()

        val userKey = customApiKeyProvider().trim()
        if (userKey.isNotEmpty()) {
            val result = generateSummaryViaUserKey(userKey, prompt)
            onChunk(result)
            return result
        }

        return try {
            runWithFallback(summaryPrimaryModel, summaryFallbackModel) { model ->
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
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.localizedMessage.orEmpty()
            if (msg.contains("403") || msg.contains("app check", ignoreCase = true) ||
                msg.contains("attestation", ignoreCase = true)
            ) {
                throw IllegalStateException(
                    "Akses AI cloud default ditolak (HTTP 403). Tambahkan Kunci API Gemini pribadi di Pengaturan → Kunci API Gemini Pribadi."
                )
            }
            throw e
        }
    }

    private suspend fun generateAnnotationViaUserKey(apiKey: String, prompt: String): String =
        withContext(Dispatchers.IO) {
            val schemaJson = JSONObject().apply {
                put("type", "OBJECT")
                put("properties", JSONObject().apply {
                    put("summary", JSONObject().put("type", "STRING").put("description", "Ringkasan padat 1-2 kalimat dalam Bahasa Indonesia"))
                    put("insight", JSONObject().put("type", "STRING").put("description", "Wawasan filosofis, sastra, atau makna tersembunyi"))
                    put("vocabulary", JSONObject().put("type", "ARRAY").put("items", JSONObject().put("type", "STRING")).put("description", "2-4 kata kunci beserta artinya"))
                    put("reflectionQuestion", JSONObject().put("type", "STRING").put("description", "Satu pertanyaan reflektif"))
                    put("suggestedColor", JSONObject().put("type", "STRING").put("enum", JSONArray(listOf("GOLD", "EMERALD", "AMBER", "SAPPHIRE", "ROSE"))))
                })
                put("required", JSONArray(listOf("summary", "insight", "vocabulary", "reflectionQuestion", "suggestedColor")))
            }
            val payload = JSONObject().apply {
                put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPromptText))))
                put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
                put("generationConfig", JSONObject().apply {
                    put("responseMimeType", "application/json")
                    put("responseSchema", schemaJson)
                    put("maxOutputTokens", 900)
                })
            }
            callUserKeyWithFallback(apiKey, payload)
        }

    private suspend fun generateSummaryViaUserKey(apiKey: String, prompt: String): String =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().apply {
                put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPromptText))))
                put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
                put("generationConfig", JSONObject().put("maxOutputTokens", 650))
            }
            callUserKeyWithFallback(apiKey, payload)
        }

    private suspend fun callUserKeyWithFallback(apiKey: String, payload: JSONObject): String {
        val defaultOrder = listOf("gemini-3.5-flash-lite", "gemini-3.8-flash")
        val cached = preferredRestModel
        val models = if (cached != null && cached in defaultOrder) {
            listOf(cached) + defaultOrder.filterNot { it == cached }
        } else {
            defaultOrder
        }
        var lastException: Exception? = null
        for ((idx, model) in models.withIndex()) {
            val timeoutMs = if (idx == 0) PRIMARY_TIMEOUT_MS else FALLBACK_TIMEOUT_MS
            try {
                val res = withTimeout(timeoutMs) {
                    executeGeminiRestCall(apiKey, model, payload)
                }
                preferredRestModel = model
                return res
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastException = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastException = e
                val lower = e.message.orEmpty().lowercase()
                if (lower.contains("401") || lower.contains("api_key_invalid") || lower.contains("api key not valid")) {
                    throw IllegalStateException("Kunci API Gemini tidak valid. Periksa kembali di Pengaturan.")
                }
            }
        }
        throw lastException ?: IllegalStateException("Gagal menghubungi Gemini API.")
    }

    private fun executeGeminiRestCall(apiKey: String, model: String, payload: JSONObject): String {
        val endpoint = "$GEMINI_REST_BASE/$model:generateContent"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8_000
            readTimeout = 14_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("x-goog-api-key", apiKey)
        }
        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() }
            }.orEmpty()
            if (code !in 200..299) {
                val errMsg = try {
                    JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
                } catch (_: Exception) {
                    ""
                }.ifBlank { "HTTP $code" }
                throw IllegalStateException("Gemini API ($code): $errMsg")
            }
            val root = JSONObject(body)
            val candidates = root.optJSONArray("candidates") ?: throw IllegalStateException("Tidak ada respons kandidat dari Gemini.")
            val first = candidates.optJSONObject(0) ?: throw IllegalStateException("Respons Gemini kosong.")
            val parts = first.optJSONObject("content")?.optJSONArray("parts")
                ?: throw IllegalStateException("Teks respons Gemini kosong.")
            val out = StringBuilder()
            for (i in 0 until parts.length()) {
                val t = parts.optJSONObject(i)?.optString("text").orEmpty()
                if (t.isNotEmpty()) out.append(t)
            }
            return out.toString()
        } finally {
            conn.disconnect()
        }
    }
}
