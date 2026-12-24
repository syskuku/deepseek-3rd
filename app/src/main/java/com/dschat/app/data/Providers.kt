package com.dschat.app.data

/** 支持的模型服务商。所有非 DeepSeek 服务商都需要额外填写各自的 API Key。 */
enum class AiProvider(
    val id: String,
    val label: String,
    /** OpenAI 兼容接口的根地址；DeepSeek 沿用官方 Anthropic 兼容接口。 */
    val defaultBaseUrl: String,
    val modelsUrl: String,
    val docsUrl: String,
    val defaultModel: String,
    val protocol: ProviderProtocol,
    val hint: String,
) {
    DEEPSEEK(
        "deepseek", "DeepSeek", "https://api.deepseek.com", "https://api.deepseek.com/models",
        "https://platform.deepseek.com/api_keys", "deepseek-flash", ProviderProtocol.DEEPSEEK,
        "DeepSeek 原生接口 · 支持联网搜索、语音输入与朗读",
    ),
    XIAOMI(
        "xiaomi", "小米 MiMo", "https://api.xiaomimimo.com/v1", "https://api.xiaomimimo.com/v1/models",
        "https://mimo.mi.com/platform/console/api-keys", "mimo-v2.6-flash", ProviderProtocol.OPENAI_CHAT,
        "OpenAI 兼容接口 · 小米官方开放平台",
    ),
    OPENROUTER(
        "openrouter", "OpenRouter", "https://openrouter.ai/api/v1", "https://openrouter.ai/api/v1/models",
        "https://openrouter.ai/keys", "deepseek/deepseek-v4.1-flash", ProviderProtocol.OPENAI_CHAT,
        "OpenAI 兼容接口 · 聚合多家模型",
    ),
    VERCEL(
        "vercel", "Vercel AI Gateway", "https://ai-gateway.vercel.sh/v1",
        "https://ai-gateway.vercel.sh/v1/models", "https://vercel.com/docs/ai-gateway",
        "openai/gpt-5.4", ProviderProtocol.OPENAI_CHAT, "OpenAI 兼容接口 · Vercel 模型网关",
    ),
    OPENCODE_GO(
        "opencode_go", "OpenCode Go", "https://opencode.ai/inference/go/openai/v1",
        "https://opencode.ai/inference/go/v1/models", "https://opencode.ai/console",
        "deepseek-v4.1-flash", ProviderProtocol.OPENAI_CHAT, "OpenAI 兼容接口 · OpenCode Go 订阅",
    ),
    OPENCODE_ZEN(
        "opencode_zen", "OpenCode Zen", "https://opencode.ai/inference/openai/v1",
        "https://opencode.ai/inference/v1/models", "https://opencode.ai/console",
        "deepseek-v4.1-flash", ProviderProtocol.OPENAI_CHAT, "OpenAI 兼容接口 · OpenCode Zen 按量计费",
    ),
    COMMAND_CODE(
        "command_code", "Command Code", "https://api.commandcode.ai/provider/v1",
        "https://api.commandcode.ai/provider/v1/models", "https://commandcode.ai/zh/studio",
        "deepseek/deepseek-v4-flash", ProviderProtocol.COMMAND_CODE,
        "OpenAI / Responses / Anthropic 兼容接口 · Claude 走 Messages",
    ),
    CUSTOM(
        "custom", "自定义 OpenAI Responses API", "", "",
        "https://platform.openai.com/docs/api-reference/responses", "", ProviderProtocol.RESPONSES,
        "填写兼容 OpenAI Responses API 的地址（如 https://api.openai.com/v1）",
    );

    val requiresDeepSeekKey: Boolean get() = this != DEEPSEEK
    val supportsWebSearch: Boolean get() = this == DEEPSEEK
    val isCustom: Boolean get() = this == CUSTOM

    companion object {
        fun fromId(id: String?): AiProvider = entries.firstOrNull { it.id == id } ?: DEEPSEEK

        /** API Key 页的展示顺序：DeepSeek 在最前，自定义 Responses 在最后。 */
        val selectable: List<AiProvider> = entries.toList()
    }
}

enum class ProviderProtocol { DEEPSEEK, OPENAI_CHAT, RESPONSES, COMMAND_CODE }

/** 服务商 /models 返回的模型条目（只保留聊天需要的元数据）。 */
data class ModelOption(
    val id: String,
    val displayName: String = id,
    val supportsReasoning: Boolean? = null,
    val contextLength: Int? = null,
    val endpoints: List<String> = emptyList(),
) {
    val title: String get() = displayName.ifBlank { id }
}

/**
 * 思考等级。DeepSeek 原生接口支持完整的 `thinking` + `output_config.effort`
 * （low / high / max）；其余 OpenAI 兼容服务商支持各自的 effort 档位。
 * AUTO 表示不传字段，交给服务商与模型的默认策略。
 */
object ThinkingLevels {
    const val AUTO = "auto"
    const val OFF = "off"
    const val LOW = "low"
    const val MEDIUM = "medium"
    const val HIGH = "high"
    const val MAX = "max"

    fun options(provider: AiProvider): List<Pair<String, String>> =
        if (provider == AiProvider.DEEPSEEK) {
            listOf(OFF to "关闭", LOW to "低", HIGH to "高", MAX to "最高")
        } else {
            listOf(AUTO to "自动", OFF to "关闭", LOW to "低", MEDIUM to "中", HIGH to "高")
        }

    fun normalize(provider: AiProvider, level: String): String {
        val opts = options(provider).map { it.first }
        if (level in opts) return level
        return if (provider == AiProvider.DEEPSEEK) {
            when (level.lowercase()) {
                "minimal" -> LOW
                "medium", "xhigh", "auto", "on" -> HIGH
                "ultra" -> MAX
                else -> OFF
            }
        } else AUTO
    }

    fun label(provider: AiProvider, level: String): String =
        options(provider).firstOrNull { it.first == normalize(provider, level) }?.second ?: "自动"

    /** 是否要求展示“思考”状态。AUTO 也可能返回思考块，但不用强制标记。 */
    fun isRequestedThinking(level: String): Boolean = level == LOW || level == MEDIUM || level == HIGH || level == MAX

    /** DeepSeek 原生接口的 thinking.type。 */
    fun deepSeekEnabled(level: String): Boolean = level != OFF

    /** DeepSeek 官方 reasoning effort：low / high / max（仅 thinking 开启时有效）。 */
    fun deepSeekEffort(level: String): String? = when (level) {
        LOW -> "low"
        HIGH -> "high"
        MAX -> "max"
        else -> null
    }
}
