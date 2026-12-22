package com.example.data.ai

enum class AiProviderId(
    val id: String,
    val displayName: String,
    val defaultBaseUrl: String,
    val defaultModels: List<String>,
    val isOpenAiCompatible: Boolean,
) {
    GEMINI(
        id = "gemini",
        displayName = "Google Gemini",
        defaultBaseUrl = "https://generativelanguage.googleapis.com",
        defaultModels = listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash"),
        isOpenAiCompatible = false,
    ),
    OPENAI(
        id = "openai",
        displayName = "OpenAI",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModels = listOf("gpt-4o-mini", "gpt-4o", "o3-mini"),
        isOpenAiCompatible = true,
    ),
    ANTHROPIC(
        id = "anthropic",
        displayName = "Anthropic Claude",
        defaultBaseUrl = "https://api.anthropic.com/v1",
        defaultModels = listOf("claude-3-5-haiku-latest", "claude-3-7-sonnet-latest"),
        isOpenAiCompatible = false,
    ),
    OPENROUTER(
        id = "openrouter",
        displayName = "OpenRouter",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModels = listOf("openai/gpt-4o-mini", "anthropic/claude-3.5-sonnet", "google/gemini-2.5-flash"),
        isOpenAiCompatible = true,
    ),
    DEEPSEEK(
        id = "deepseek",
        displayName = "DeepSeek",
        defaultBaseUrl = "https://api.deepseek.com/v1",
        defaultModels = listOf("deepseek-chat", "deepseek-reasoner"),
        isOpenAiCompatible = true,
    ),
    GROQ(
        id = "groq",
        displayName = "Groq",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultModels = listOf("llama-3.3-70b-versatile", "mixtral-8x7b-32768"),
        isOpenAiCompatible = true,
    ),
    MISTRAL(
        id = "mistral",
        displayName = "Mistral AI",
        defaultBaseUrl = "https://api.mistral.ai/v1",
        defaultModels = listOf("mistral-small-latest", "mistral-large-latest"),
        isOpenAiCompatible = true,
    ),
    XAI(
        id = "xai",
        displayName = "xAI / Grok",
        defaultBaseUrl = "https://api.x.ai/v1",
        defaultModels = listOf("grok-2-latest", "grok-beta"),
        isOpenAiCompatible = true,
    ),
    CUSTOM(
        id = "custom",
        displayName = "Custom OpenAI-Compatible",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModels = listOf("custom-model"),
        isOpenAiCompatible = true,
    );

    companion object {
        fun fromId(raw: String?): AiProviderId =
            entries.firstOrNull { it.id == raw } ?: GEMINI
    }
}

data class AiRequestConfig(
    val provider: AiProviderId,
    val apiKey: String,
    val model: String,
    val customBaseUrl: String = "",
)

data class AiChatTurn(
    val role: String, // user | assistant | system
    val content: String,
)

sealed interface AiCompletionResult {
    data class Success(val text: String, val proposedAction: AiProposedAction? = null) : AiCompletionResult
    data class Error(val message: String) : AiCompletionResult
}

data class AiProposedAction(
    val toolName: String,
    val summary: String,
    val argsJson: String,
    val requiresConfirmation: Boolean,
)
