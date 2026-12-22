package com.example.data.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Provider-agnostic OkHttp AI client using the user's own API key.
 * - Keys are sent solely in provider auth headers over HTTPS.
 * - Keys are never logged, never echoed in errors, and never persisted remotely.
 */
class TasheelAiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build(),
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun complete(
        config: AiRequestConfig,
        systemPrompt: String,
        turns: List<AiChatTurn>,
    ): AiCompletionResult = withContext(Dispatchers.IO) {
        val key = config.apiKey.trim()
        if (key.isEmpty()) {
            return@withContext AiCompletionResult.Error("API key is required. Configure it in AI Settings.")
        }
        val baseUrl = config.customBaseUrl.trim().trimEnd('/').ifBlank { config.provider.defaultBaseUrl }
        if (!baseUrl.startsWith("https://")) {
            return@withContext AiCompletionResult.Error("Endpoint URL must start with https://")
        }
        return@withContext try {
            val rawText = when (config.provider) {
                AiProviderId.GEMINI -> callGemini(baseUrl, config.model, key, systemPrompt, turns)
                AiProviderId.ANTHROPIC -> callAnthropic(baseUrl, config.model, key, systemPrompt, turns)
                else -> callOpenAiCompatible(baseUrl, config.model, key, systemPrompt, turns, config.provider)
            }
            val parsedAction = extractProposedAction(rawText)
            val cleanedText = stripActionBlock(rawText)
            AiCompletionResult.Success(
                text = cleanedText.ifBlank { parsedAction?.summary ?: rawText },
                proposedAction = parsedAction,
            )
        } catch (e: Exception) {
            // Scrub potential accidental key reflection in exception messages
            val safeMessage = (e.message ?: "Request failed").replace(key, "[REDACTED]")
            AiCompletionResult.Error(safeMessage)
        }
    }

    private fun callOpenAiCompatible(
        baseUrl: String,
        model: String,
        apiKey: String,
        systemPrompt: String,
        turns: List<AiChatTurn>,
        provider: AiProviderId,
    ): String {
        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            turns.forEach { t ->
                put(JSONObject().put("role", t.role).put("content", t.content))
            }
        }
        val body = JSONObject()
            .put("model", model.ifBlank { provider.defaultModels.first() })
            .put("messages", messages)
            .put("temperature", 0.4)
            .toString()

        val reqBuilder = Request.Builder()
            .url("$baseUrl/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(body.toRequestBody(jsonMediaType))

        if (provider == AiProviderId.OPENROUTER) {
            reqBuilder.header("X-Title", "Tasheel")
        }

        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Provider error (${resp.code}): ${extractErrorMessage(raw)}")
            }
            val json = JSONObject(raw)
            val choices = json.optJSONArray("choices") ?: throw IllegalStateException("Empty AI response")
            return choices.getJSONObject(0).getJSONObject("message").optString("content", "")
        }
    }

    private fun callGemini(
        baseUrl: String,
        model: String,
        apiKey: String,
        systemPrompt: String,
        turns: List<AiChatTurn>,
    ): String {
        val targetModel = model.ifBlank { AiProviderId.GEMINI.defaultModels.first() }
        val contents = JSONArray().apply {
            turns.forEach { t ->
                val geminiRole = if (t.role == "assistant") "model" else "user"
                put(
                    JSONObject()
                        .put("role", geminiRole)
                        .put("parts", JSONArray().put(JSONObject().put("text", t.content)))
                )
            }
        }
        val body = JSONObject()
            .put(
                "system_instruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))),
            )
            .put("contents", contents)
            .toString()

        val request = Request.Builder()
            .url("$baseUrl/v1beta/models/$targetModel:generateContent")
            .header("x-goog-api-key", apiKey)
            .header("Content-Type", "application/json")
            .post(body.toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Gemini error (${resp.code}): ${extractErrorMessage(raw)}")
            }
            val json = JSONObject(raw)
            val candidates = json.optJSONArray("candidates") ?: throw IllegalStateException("Empty Gemini response")
            val parts = candidates.getJSONObject(0).getJSONObject("content").optJSONArray("parts")
            return parts?.optJSONObject(0)?.optString("text", "").orEmpty()
        }
    }

    private fun callAnthropic(
        baseUrl: String,
        model: String,
        apiKey: String,
        systemPrompt: String,
        turns: List<AiChatTurn>,
    ): String {
        val messages = JSONArray().apply {
            turns.filter { it.role == "user" || it.role == "assistant" }.forEach { t ->
                put(JSONObject().put("role", t.role).put("content", t.content))
            }
        }
        val body = JSONObject()
            .put("model", model.ifBlank { AiProviderId.ANTHROPIC.defaultModels.first() })
            .put("max_tokens", 1024)
            .put("system", systemPrompt)
            .put("messages", messages)
            .toString()

        val request = Request.Builder()
            .url("$baseUrl/messages")
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .header("Content-Type", "application/json")
            .post(body.toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Anthropic error (${resp.code}): ${extractErrorMessage(raw)}")
            }
            val json = JSONObject(raw)
            val contentArr = json.optJSONArray("content") ?: throw IllegalStateException("Empty Anthropic response")
            return contentArr.optJSONObject(0)?.optString("text", "").orEmpty()
        }
    }

    private fun extractErrorMessage(raw: String): String = runCatching {
        val json = JSONObject(raw)
        json.optJSONObject("error")?.optString("message")
            ?: json.optString("message")
            ?: "HTTP request failed"
    }.getOrDefault("HTTP request failed").take(180)

    companion object {
        private val ACTION_REGEX = Regex("""<tasheel_action>\s*(\{.*?\})\s*</tasheel_action>""", RegexOption.DOT_MATCHES_ALL)

        fun extractProposedAction(rawText: String): AiProposedAction? {
            val match = ACTION_REGEX.find(rawText) ?: return null
            val json = runCatching { JSONObject(match.groupValues[1]) }.getOrNull() ?: return null
            val toolName = json.optString("tool").takeIf { it.isNotBlank() } ?: return null
            val toolSpec = TasheelToolRegistry.find(toolName) ?: return null
            val args = json.optJSONObject("args") ?: JSONObject()
            val summary = json.optString("summary").ifBlank { toolSpec.description }
            return AiProposedAction(
                toolName = toolName,
                summary = summary.take(240),
                argsJson = args.toString(),
                requiresConfirmation = toolSpec.requiresConfirmation,
            )
        }

        fun stripActionBlock(rawText: String): String =
            ACTION_REGEX.replace(rawText, "").trim()
    }
}
