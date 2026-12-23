package com.dschat.app.net

import android.util.Base64
import com.dschat.app.data.AiProvider
import com.dschat.app.data.ChatMessage
import com.dschat.app.data.FileMeta
import com.dschat.app.data.ModelOption
import com.dschat.app.data.ProviderProtocol
import com.dschat.app.data.ReplyBlock
import com.dschat.app.data.SearchResult
import com.dschat.app.data.ThinkingLevels
import com.dschat.app.util.AppLog
import com.dschat.app.util.ImageResize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * 非 DeepSeek 服务商的统一客户端。
 *
 * - 小米 MiMo / OpenRouter / Vercel AI Gateway / OpenCode Go / OpenCode Zen：
 *   OpenAI Chat Completions（/chat/completions，SSE）。
 * - 自定义服务商：OpenAI Responses API（/responses，SSE）。
 * - Command Code：非 Claude 模型走 Chat Completions；Claude 模型按其文档走 Anthropic
 *   Messages（/messages，SSE，并携带必填的 CommandCode-Session-Id）。
 *
 * 所有流式响应都被转换成与 DeepSeekClient 相同的 [StreamEvent]，复用聊天状态机。
 */
object ProviderClient {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(300, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private const val MAX_INLINE_TEXT = 120_000
    private const val MAX_IMAGE_BYTES = 8 * 1024 * 1024

    private const val GENERIC_SYSTEM = "你是一个乐于助人、知识渊博的 AI 助手。请准确、清晰地回答用户，默认使用中文，除非用户使用其他语言或另有要求。"

    const val SEARCH_TOOL_NAME = "deepseek_web_search"

    /** 联网搜索是真正提供给第三方模型的 function tool；此提示词随系统消息自动载入。 */
    private val SEARCH_SYSTEM_PROMPT = """
你可以使用名为 deepseek_web_search 的工具进行联网搜索。当用户询问实时信息、最新动态、事实核查或你不确定的问题时，应先调用该工具，而不是凭记忆猜测。
调用方式：在 API 的 tools/function calling 中调用 deepseek_web_search，参数 JSON 为 {"query":"要搜索的关键词或问题"}。该工具会实际执行 DeepSeek 联网搜索，并返回搜索结果 JSON 数组；数组元素包含 title、url、snippet 字段，snippet 是网页摘要。请仔细阅读返回内容，必要时可以换关键词多次调用，再结合结果回答。
最终回答中引用搜索到的信息时请附上来源链接；不要编造搜索结果或 URL。若工具返回空结果或失败，请如实说明并基于已知信息回答。
""".trimIndent()

    private val TEXT_EXTS = setOf(
        "txt", "md", "markdown", "csv", "tsv", "json", "xml", "yaml", "yml", "ini", "conf",
        "log", "html", "htm", "css", "js", "ts", "tsx", "jsx", "py", "java", "kt", "kts", "c",
        "cpp", "cc", "h", "hpp", "cs", "go", "rs", "rb", "php", "swift", "sh", "bat", "sql",
        "gradle", "properties", "toml", "lua", "dart", "vue", "svelte", "tex", "r", "m", "pl",
    )

    fun cleanBaseUrl(provider: AiProvider, raw: String): String {
        if (provider != AiProvider.CUSTOM) return provider.defaultBaseUrl
        var s = raw.trim().trimEnd('/')
        // 容错：用户可能粘贴了完整端点，而不是 /v1 根地址。
        val suffixes = listOf("/responses", "/chat/completions", "/models")
        for (suffix in suffixes) {
            if (s.endsWith(suffix, ignoreCase = true)) {
                s = s.dropLast(suffix.length).trimEnd('/')
                break
            }
        }
        return s
    }

    fun modelsUrl(provider: AiProvider, customBaseUrl: String): String =
        if (provider == AiProvider.CUSTOM) cleanBaseUrl(provider, customBaseUrl) + "/models" else provider.modelsUrl

    private fun requireBaseUrl(provider: AiProvider, customBaseUrl: String): String {
        val base = cleanBaseUrl(provider, customBaseUrl)
        if (base.isBlank()) throw ApiError(ApiErrorKind.PROTOCOL, "请先填写自定义 API 地址（例如 https://api.openai.com/v1）")
        if (!base.startsWith("https://") && !base.startsWith("http://")) {
            throw ApiError(ApiErrorKind.PROTOCOL, "自定义 API 地址需以 https:// 或 http:// 开头")
        }
        return base
    }

    private fun errorFromBody(text: String, fallback: String, status: Int?, kind: ApiErrorKind): ApiError {
        var message = text.ifBlank { fallback }
        runCatching {
            val obj = json.parseToJsonElement(text).jsonObject
            val err = obj["error"]
            val m = when (err) {
                is JsonObject -> err.str("message") ?: err.str("type") ?: err.str("code")
                is JsonPrimitive -> err.content
                else -> obj.str("message") ?: obj.str("detail")
            }
            if (!m.isNullOrBlank()) message = m
        }
        if (message.length > 800) message = message.take(800) + "…"
        return ApiError(kind, message, status)
    }

    private suspend fun executeChecked(request: Request): Response =
        suspendCancellableCoroutine { cont ->
            val call = client.newCall(request)
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : okhttp3.Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isCancelled) return
                    cont.resumeWithException(ApiError(ApiErrorKind.NETWORK, e.message ?: "network error"))
                }

                override fun onResponse(call: Call, response: Response) {
                    if (!response.isSuccessful) {
                        val body = runCatching { response.body?.string() ?: "" }.getOrDefault("")
                        response.close()
                        cont.resumeWithException(
                            errorFromBody(body, response.message, response.code, ApiErrorKind.HTTP),
                        )
                        return
                    }
                    cont.resume(response) { _, value, _ -> value.close() }
                }
            })
        }

    // ------------------------------------------------------------------ 模型列表 / Key 校验

    /**
     * 用服务商的 /models 获取可选模型；连接异常、401 等以 [ApiError] 抛出。
     * OpenRouter 的模型列表是公开的，因此另外用 /key 校验 Key。
     */
    suspend fun fetchModels(
        provider: AiProvider,
        apiKey: String,
        customBaseUrl: String = "",
    ): List<ModelOption> {
        if (apiKey.isBlank()) throw ApiError(ApiErrorKind.HTTP, "API Key 为空", 401)
        if (provider == AiProvider.OPENROUTER) {
            try {
                val keyReq = Request.Builder()
                    .url("https://openrouter.ai/api/v1/key")
                    .header("Authorization", "Bearer $apiKey")
                    .header("Accept", "application/json")
                    .get().build()
                executeChecked(keyReq).use { it.body?.string() }
            } catch (e: ApiError) {
                // OpenRouter 对无效 Key 返回的是含糊的 "Missing Authentication header"。
                if (e.status == 401) {
                    throw ApiError(ApiErrorKind.HTTP, "OpenRouter API Key 无效，请检查后重试", 401)
                }
                throw e
            }
        }
        val url = if (provider == AiProvider.CUSTOM) {
            val base = requireBaseUrl(provider, customBaseUrl)
            "$base/models"
        } else {
            provider.modelsUrl
        }
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $apiKey")
            .header("Accept", "application/json")
            .header("User-Agent", "DeepSeek3rd/Android")
            .get().build()
        val text = executeChecked(request).use { response ->
            val body = response.body?.string() ?: ""
            if (body.isBlank()) throw ApiError(ApiErrorKind.PROTOCOL, "模型列表为空")
            body
        }
        val root = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull()
            ?: throw ApiError(ApiErrorKind.PROTOCOL, "模型列表响应格式无效")
        root["error"]?.let { err ->
            val msg = (err as? JsonObject)?.str("message") ?: err.toString()
            throw ApiError(ApiErrorKind.PROTOCOL, msg)
        }
        val models = parseModels(provider, root)
        AppLog.log("provider", "models ${provider.id} count=${models.size} url=$url")
        return models
    }

    private fun parseModels(provider: AiProvider, root: JsonObject): List<ModelOption> {
        val arr = (root["data"] as? JsonArray) ?: (root["models"] as? JsonArray) ?: return emptyList()
        val out = ArrayList<ModelOption>()
        for (el in arr) {
            val o = el as? JsonObject ?: continue
            val id = o.str("id") ?: o.str("model") ?: continue
            if (id.isBlank()) continue
            // 语音合成 / 语音识别模型不是聊天模型；所有服务商的列表都过滤掉。
            val normalizedId = id.lowercase()
            if ("asr" in normalizedId || "tts" in normalizedId) continue
            val endpoints = (o["supported_endpoints"] as? JsonArray)?.mapNotNull {
                (it as? JsonPrimitive)?.contentOrNullSafe()
            } ?: emptyList()
            if (provider == AiProvider.OPENROUTER) {
                val arch = o["architecture"] as? JsonObject
                val outs = (arch?.get("output_modalities") as? JsonArray)?.mapNotNull {
                    (it as? JsonPrimitive)?.contentOrNullSafe()
                }
                if (outs != null && "text" !in outs) continue
                if (id.startsWith("~")) continue
            }
            if (provider == AiProvider.VERCEL) {
                val type = o.str("type")
                if (!type.isNullOrBlank() && type != "language") continue
                val outputs = ((o["modalities"] as? JsonObject)?.get("output") as? JsonArray)?.mapNotNull {
                    (it as? JsonPrimitive)?.contentOrNullSafe()
                }
                if (outputs != null && outputs.isNotEmpty() && "text" !in outputs) continue
            }
            if (provider == AiProvider.OPENCODE_GO || provider == AiProvider.OPENCODE_ZEN) {
                val type = o.str("type")
                if (!type.isNullOrBlank() && type != "chat") continue
            }
            if (provider == AiProvider.COMMAND_CODE) {
                val supported = endpoints.any { it == "/chat/completions" || it == "/responses" || it == "/messages" }
                if (endpoints.isNotEmpty() && !supported) continue
            }
            val name = o.str("name") ?: o.str("display_name") ?: id
            val reasoning: Boolean? = when (provider) {
                AiProvider.DEEPSEEK -> true
                AiProvider.XIAOMI -> if (id.startsWith("mimo", ignoreCase = true)) true else null
                AiProvider.OPENROUTER -> {
                    val params = (o["supported_parameters"] as? JsonArray)?.mapNotNull {
                        (it as? JsonPrimitive)?.contentOrNullSafe()
                    } ?: emptyList()
                    val r = o["reasoning"]
                    when {
                        "reasoning" in params || "reasoning_effort" in params -> true
                        r is JsonObject -> true
                        r is JsonPrimitive && r.content == "true" -> true
                        r != null && r !is JsonNull -> false
                        else -> null
                    }
                }
                AiProvider.VERCEL -> {
                    val ro = o["reasoning_options"] as? JsonArray
                    val params = (o["supported_parameters"] as? JsonArray)?.mapNotNull {
                        (it as? JsonPrimitive)?.contentOrNullSafe()
                    } ?: emptyList()
                    when {
                        ro != null && ro.isNotEmpty() -> true
                        "reasoning" in params || "reasoning_effort" in params -> true
                        else -> false
                    }
                }
                AiProvider.OPENCODE_GO, AiProvider.OPENCODE_ZEN -> {
                    val caps = o["capabilities"] as? JsonObject
                    val r = caps?.get("reasoning") as? JsonObject
                    (r?.get("supported") as? JsonPrimitive)?.booleanOrNull
                }
                AiProvider.COMMAND_CODE, AiProvider.CUSTOM -> null
            }
            val context = intOf(o["context_length"]) ?: intOf(o["context_window"])
                ?: ((o["limit"] as? JsonObject)?.get("context")?.let { intOf(it) })
            out += ModelOption(id, name, reasoning, context, endpoints)
        }
        return out.distinctBy { it.id }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.ifBlank { it.id } })
    }

    private fun intOf(el: JsonElement?): Int? = when (el) {
        is JsonPrimitive -> el.contentOrNullSafe()?.toIntOrNull()
        else -> null
    }

    private fun JsonPrimitive.contentOrNullSafe(): String? = if (this is JsonNull) null else content

    // ------------------------------------------------------------------ 流式请求统一入口

    fun stream(
        provider: AiProvider,
        apiKey: String,
        customBaseUrl: String,
        model: String,
        level: String,
        history: List<ChatMessage>,
        question: ChatMessage,
        prefix: ChatMessage?,
        summary: String?,
        sessionId: String,
        loadAttachment: (String) -> ByteArray?,
        searchEnabled: Boolean = false,
        searchTool: (suspend (String) -> List<SearchResult>)? = null,
    ): Flow<StreamEvent> = flow {
        if (apiKey.isBlank()) throw ApiError(ApiErrorKind.HTTP, "API Key 为空", 401)
        val activeModel = model.ifBlank { provider.defaultModel }
        if (activeModel.isBlank()) throw ApiError(ApiErrorKind.PROTOCOL, "请先在聊天页选择模型")
        val normalizedLevel = ThinkingLevels.normalize(provider, level)
        when (provider.protocol) {
            ProviderProtocol.OPENAI_CHAT -> collectOpenAiChat(
                provider, apiKey, customBaseUrl, activeModel, normalizedLevel,
                history, question, prefix, summary, loadAttachment, sessionId,
                searchEnabled, searchTool,
            )
            ProviderProtocol.RESPONSES -> collectOpenAiResponses(
                provider, apiKey, customBaseUrl, activeModel, normalizedLevel,
                history, question, prefix, summary, loadAttachment,
            )
            ProviderProtocol.COMMAND_CODE -> {
                if (activeModel.startsWith("claude", ignoreCase = true)) {
                    collectAnthropicMessages(
                        provider, apiKey, customBaseUrl, activeModel, normalizedLevel,
                        history, question, prefix, summary, sessionId, loadAttachment,
                    )
                } else {
                    collectOpenAiChat(
                        provider, apiKey, customBaseUrl, activeModel, normalizedLevel,
                        history, question, prefix, summary, loadAttachment, sessionId,
                        searchEnabled, searchTool,
                    )
                }
            }
            ProviderProtocol.DEEPSEEK -> throw ApiError(ApiErrorKind.PROTOCOL, "DeepSeek 原生请求不走此客户端")
        }
    }.flowOn(Dispatchers.IO)

    private fun genericSystem(summary: String?): String =
        if (summary.isNullOrBlank()) GENERIC_SYSTEM
        else GENERIC_SYSTEM + "\n\n" + summary.trim()

    private fun genericSystem(summary: String?, searchEnabled: Boolean): String =
        genericSystem(summary) + if (searchEnabled) "\n\n" + SEARCH_SYSTEM_PROMPT else ""

    private fun searchToolParameters(): JsonObject = buildJsonObject {
        put("type", "object")
        putJsonObject("properties") {
            putJsonObject("query") {
                put("type", "string")
                put("description", "要搜索的关键词或完整问题；简洁、具体，可换关键词多次搜索。")
            }
        }
        putJsonArray("required") { add(JsonPrimitive("query")) }
    }

    private fun searchToolDefChat(): JsonObject = buildJsonObject {
        put("type", "function")
        putJsonObject("function") {
            put("name", SEARCH_TOOL_NAME)
            put("description", "使用 DeepSeek 联网搜索实时或需要核实的信息。返回网页结果的标题、URL 和摘要。")
            put("parameters", searchToolParameters())
        }
    }

    private fun searchResultsJson(results: List<SearchResult>): String =
        JsonArray(
            results.map { r ->
                buildJsonObject {
                    put("title", r.title)
                    put("url", r.url)
                    put("snippet", r.snippet)
                    r.siteName?.takeIf { it.isNotBlank() }?.let { put("site", it) }
                }
            },
        ).toString()

    private fun searchQueryFromArgs(args: String): String {
        val obj = runCatching { json.parseToJsonElement(args).jsonObject }.getOrNull()
        val fromQuery = (obj?.get("query") as? JsonPrimitive)?.contentOrNullSafe()
        val fromQueries = (obj?.get("queries") as? JsonArray)?.firstOrNull()
            ?.let { runCatching { (it as JsonPrimitive).content }.getOrNull() }
        return (fromQuery ?: fromQueries)?.trim()?.takeIf { it.isNotBlank() }
            ?: args.trim().take(300).ifBlank { "联网搜索" }
    }

    /**
     * 把第三方模型的 function call 变成界面上已有的“搜索到 N 个网页”步骤。
     * 成功/失败都返回给模型，让模型可以继续作答或如实说明失败。
     */
    private suspend fun FlowCollector<StreamEvent>.executeSearchToolCall(
        query: String,
        nextIndex: () -> Int,
        searchTool: (suspend (String) -> List<SearchResult>)?,
    ): List<SearchResult> {
        emit(
            StreamEvent.BlockStart(
                nextIndex(),
                buildJsonObject {
                    put("type", "server_tool_use")
                    put("kind", "search")
                    put("id", "call_" + java.util.UUID.randomUUID())
                    put("name", SEARCH_TOOL_NAME)
                    put("input", buildJsonObject { putJsonArray("queries") { add(query) } })
                },
            ),
        )
        var results: List<SearchResult> = emptyList()
        val failed = try {
            results = searchTool?.invoke(query) ?: emptyList()
            false
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            AppLog.log("search", "provider tool search failed ${e.javaClass.simpleName}: ${e.message}")
            true
        }
        emit(
            StreamEvent.BlockStart(
                nextIndex(),
                buildJsonObject {
                    put("type", "web_search_tool_result")
                    put("tool_use_id", "call_" + java.util.UUID.randomUUID())
                    putJsonArray("content") {
                        if (failed) {
                            addJsonObject {
                                put("type", "web_search_tool_result_error")
                                put("error_code", "unavailable")
                            }
                        } else {
                            for (r in results) {
                                addJsonObject {
                                    put("type", "web_search_result")
                                    put("title", r.title)
                                    put("url", r.url)
                                    put("snippet", r.snippet)
                                    r.siteName?.takeIf { it.isNotBlank() }?.let { put("site_name", it) }
                                }
                            }
                        }
                    }
                },
            ),
        )
        return if (failed) emptyList() else results
    }

    private fun pairs(history: List<ChatMessage>): List<Pair<ChatMessage, ChatMessage>> {
        val out = ArrayList<Pair<ChatMessage, ChatMessage>>()
        var i = 0
        while (i + 1 < history.size) {
            val user = history[i]
            val reply = history[i + 1]
            if (user.role == "user" && reply.isUsableReply) {
                if (user.content.isNotBlank() || user.files.isNotEmpty()) {
                    out += user to reply
                    i += 2
                    continue
                }
            }
            i++
        }
        return out
    }

    private fun readAttachment(path: String?, load: (String) -> ByteArray?): ByteArray? {
        if (path.isNullOrBlank()) return null
        return runCatching { load(path) }.getOrNull()
    }

    private fun isTextFile(f: FileMeta): Boolean {
        val ext = f.name.substringAfterLast('.', "").lowercase()
        val mime = f.mimeType.lowercase()
        return ext in TEXT_EXTS || mime.startsWith("text/") ||
            mime in setOf("application/json", "application/xml", "application/javascript", "application/x-yaml")
    }

    private fun inlineText(f: FileMeta, bytes: ByteArray): String? {
        if (!isTextFile(f) || bytes.isEmpty()) return null
        if (bytes.any { it == 0.toByte() }) return null
        val text = runCatching { bytes.toString(Charsets.UTF_8) }.getOrNull() ?: return null
        return if (text.length > MAX_INLINE_TEXT) text.take(MAX_INLINE_TEXT) + "\n…（附件过长，已截断）" else text
    }

    /** 所有协议共用的图片 → data URL；超大图片先缩到 ≤4096。 */
    private fun imagePart(f: FileMeta, load: (String) -> ByteArray?): ImageData? {
        val bytes = readAttachment(f.localPath, load) ?: return null
        if (!f.isImage && !f.mimeType.startsWith("image/")) return null
        val (shrunk, mime0) = runCatching { ImageResize.maybeShrink(bytes, f.mimeType) }.getOrNull()
            ?: (bytes to f.mimeType)
        if (shrunk.size > MAX_IMAGE_BYTES) return null
        val mime = mime0.ifBlank { "image/png" }
        val data = Base64.encodeToString(shrunk, Base64.NO_WRAP)
        return ImageData(mime, data, "data:$mime;base64,$data")
    }

    private data class ImageData(val mime: String, val base64: String, val dataUrl: String)

    // ------------------------------------------------------------------ OpenAI Chat Completions

    private fun openAiUserContent(msg: ChatMessage, load: (String) -> ByteArray?): JsonElement {
        val parts = ArrayList<JsonObject>()
        for (f in msg.files) {
            if (f.localPath.isNullOrBlank()) continue
            val image = imagePart(f, load)
            if (image != null) {
                parts += buildJsonObject {
                    put("type", "image_url")
                    putJsonObject("image_url") { put("url", image.dataUrl) }
                }
                continue
            }
            val bytes = readAttachment(f.localPath, load)
            val txt = if (bytes != null) inlineText(f, bytes) else null
            val note = if (txt != null) "[附件：${f.name}]\n$txt"
            else "[附件：${f.name}${if (f.mimeType.isNotBlank()) "（${f.mimeType}）" else ""} 未随本次请求发送：当前服务商仅支持图片和文本类附件。]"
            parts += buildJsonObject { put("type", "text"); put("text", note) }
        }
        if (msg.content.isNotEmpty()) parts += buildJsonObject { put("type", "text"); put("text", msg.content) }
        if (parts.isEmpty()) return JsonPrimitive("")
        if (parts.size == 1 && parts[0]["type"]?.jsonPrimitive?.content == "text") {
            return JsonPrimitive(parts[0]["text"]?.jsonPrimitive?.content ?: "")
        }
        return JsonArray(parts)
    }

    private fun buildOpenAiChatBody(
        provider: AiProvider,
        model: String,
        level: String,
        summary: String?,
        history: List<ChatMessage>,
        question: ChatMessage,
        prefix: ChatMessage?,
        load: (String) -> ByteArray?,
        searchEnabled: Boolean = false,
    ): JsonObject = buildJsonObject {
        put("model", model)
        put("stream", true)
        put("messages", buildJsonArray {
            addJsonObject { put("role", "system"); put("content", genericSystem(summary, searchEnabled)) }
            for ((user, reply) in pairs(history)) {
                addJsonObject { put("role", "user"); put("content", openAiUserContent(user, load)) }
                addJsonObject { put("role", "assistant"); put("content", reply.replyText) }
            }
            addJsonObject { put("role", "user"); put("content", openAiUserContent(question, load)) }
            if (prefix != null && prefix.replyText.isNotBlank()) {
                addJsonObject { put("role", "assistant"); put("content", prefix.replyText) }
            }
        })
        if (searchEnabled) {
            putJsonArray("tools") { add(searchToolDefChat()) }
        }
        if (level != ThinkingLevels.AUTO) {
            if (provider == AiProvider.OPENROUTER) {
                putJsonObject("reasoning") {
                    if (level == ThinkingLevels.OFF) put("enabled", false) else put("effort", level)
                }
            } else {
                put("reasoning_effort", if (level == ThinkingLevels.OFF) "none" else level)
            }
        }
    }

    private suspend fun FlowCollector<StreamEvent>.collectOpenAiChat(
        provider: AiProvider,
        apiKey: String,
        customBaseUrl: String,
        model: String,
        level: String,
        history: List<ChatMessage>,
        question: ChatMessage,
        prefix: ChatMessage?,
        summary: String?,
        load: (String) -> ByteArray?,
        sessionId: String,
        searchEnabled: Boolean = false,
        searchTool: (suspend (String) -> List<SearchResult>)? = null,
    ) {
        val base = requireBaseUrl(provider, customBaseUrl)
        val initialBody = buildOpenAiChatBody(provider, model, level, summary, history, question, prefix, load, searchEnabled)
        val messages = ((initialBody["messages"] as? JsonArray) ?: JsonArray(emptyList())).toMutableList()

        fun buildRequest(body: JsonObject): Request {
            val builder = Request.Builder()
                .url(base + "/chat/completions")
                .header("Authorization", "Bearer $apiKey")
                .header("Content-Type", "application/json")
                .header("Accept", "text/event-stream")
                .header("User-Agent", "DeepSeek3rd/Android")
                .post(json.encodeToString(JsonObject.serializer(), body).toRequestBody("application/json".toMediaType()))
            if (provider == AiProvider.OPENROUTER) {
                builder.header("HTTP-Referer", "https://ds.imikufans.com").header("X-Title", "DeepSeek(3rd)")
            }
            if (provider == AiProvider.COMMAND_CODE) {
                // Command Code 要求同一会话稳定携带此头部；用本地会话 id（UUID），不同对话互相隔离。
                builder.header("CommandCode-Session-Id", sessionId.ifBlank { java.util.UUID.randomUUID().toString() }.take(256))
            }
            return builder.build()
        }

        class ToolDraft {
            var id: String = ""
            var name: String = ""
            val arguments = StringBuilder()
        }

        var began = false
        var nextIdx = 0
        var lastUsage: JsonObject? = null
        suspend fun begin() {
            if (!began) { began = true; emit(StreamEvent.MessageStart(null)) }
        }
        var rounds = 0
        var done = false
        while (rounds < 8 && !done) {
            rounds++
            val requestBody = if (rounds == 1) initialBody else JsonObject(
                initialBody.toMutableMap().apply { put("messages", JsonArray(messages)) },
            )
            val response = executeChecked(buildRequest(requestBody))
            val contentType = response.header("Content-Type") ?: ""
            if (!contentType.contains("text/event-stream")) {
                val text = runCatching { response.body?.string() ?: "" }.getOrDefault("")
                response.close()
                throw errorFromBody(text, "服务商没有返回流式响应", response.code, ApiErrorKind.PROTOCOL)
            }
            var roundThinking: Int? = null
            var roundText: Int? = null
            var roundGotFinish = false
            var roundFinish: String? = null
            var endedByDone = false
            val textThisRound = StringBuilder()
            val toolCalls = LinkedHashMap<Int, ToolDraft>()

            response.use { resp ->
                endedByDone = readSse(resp) { _, payload ->
                    if (payload == "[DONE]") return@readSse true
                    val obj = runCatching { json.parseToJsonElement(payload).jsonObject }.getOrNull() ?: return@readSse false
                    obj["error"]?.let { err ->
                        val msg = (err as? JsonObject)?.str("message") ?: err.toString()
                        throw ApiError(ApiErrorKind.STREAM, msg)
                    }
                    begin()
                    val choice = (obj["choices"] as? JsonArray)?.firstOrNull() as? JsonObject
                    val delta = choice?.get("delta") as? JsonObject
                    val reasoning = delta?.str("reasoning_content") ?: delta?.str("reasoning") ?: delta?.str("reasoning_text")
                    if (!reasoning.isNullOrEmpty()) {
                        if (roundThinking == null) {
                            roundThinking = nextIdx++
                            emit(StreamEvent.BlockStart(roundThinking!!, buildJsonObject { put("type", "thinking") }))
                        }
                        emit(StreamEvent.BlockDelta(roundThinking!!, buildJsonObject {
                            put("type", "thinking_delta"); put("thinking", reasoning)
                        }))
                    }
                    // 部分 OpenRouter 模型把思考放在 reasoning_details 数组。
                    val details = delta?.get("reasoning_details") as? JsonArray
                    if (!details.isNullOrEmpty() && reasoning.isNullOrEmpty()) {
                        val s = details.mapNotNull { d ->
                            (d as? JsonObject)?.str("text") ?: (d as? JsonObject)?.str("summary")
                        }.joinToString("")
                        if (s.isNotEmpty()) {
                            if (roundThinking == null) {
                                roundThinking = nextIdx++
                                emit(StreamEvent.BlockStart(roundThinking!!, buildJsonObject { put("type", "thinking") }))
                            }
                            emit(StreamEvent.BlockDelta(roundThinking!!, buildJsonObject {
                                put("type", "thinking_delta"); put("thinking", s)
                            }))
                        }
                    }
                    val content = delta?.str("content")
                    if (!content.isNullOrEmpty()) {
                        if (roundThinking != null && roundText == null) emit(StreamEvent.BlockStop(roundThinking!!))
                        if (roundText == null) {
                            roundText = nextIdx++
                            emit(StreamEvent.BlockStart(roundText!!, buildJsonObject { put("type", "text"); put("text", "") }))
                        }
                        textThisRound.append(content)
                        emit(StreamEvent.BlockDelta(roundText!!, buildJsonObject {
                            put("type", "text_delta"); put("text", content)
                        }))
                    }
                    // OpenAI Chat 流式 tool_calls：按 index 累积 id/name/arguments 分片。
                    val calls = delta?.get("tool_calls") as? JsonArray
                    if (calls != null) {
                        for (el in calls) {
                            val o = el as? JsonObject ?: continue
                            val callIndex = intOf(o["index"]) ?: toolCalls.size
                            val draft = toolCalls.getOrPut(callIndex) { ToolDraft() }
                            o.str("id")?.takeIf { it.isNotBlank() }?.let { draft.id = it }
                            val fn = o["function"] as? JsonObject
                            fn?.str("name")?.takeIf { it.isNotBlank() }?.let { draft.name = it }
                            fn?.str("arguments")?.let { draft.arguments.append(it) }
                        }
                    }
                    val finish = choice?.str("finish_reason")
                    if (!finish.isNullOrBlank()) {
                        roundFinish = finish
                        roundGotFinish = true
                        lastUsage = chatUsage(obj) ?: lastUsage
                    } else {
                        lastUsage = chatUsage(obj) ?: lastUsage
                    }
                    if (choice == null && obj["usage"] != null) {
                        lastUsage = chatUsage(obj) ?: lastUsage
                    }
                    false
                }
            }
            if (roundThinking != null) emit(StreamEvent.BlockStop(roundThinking!!))
            if (!endedByDone && !roundGotFinish) throw ApiError(ApiErrorKind.INTERRUPTED, "流式响应已中断")

            val calls = toolCalls.values.filter { it.id.isNotBlank() && it.name.isNotBlank() }
            if (calls.isNotEmpty()) {
                AppLog.log("search", "provider=${provider.id} round=$rounds got ${calls.size} tool_calls: ${calls.joinToString(",") { it.name }}")
            }
            if (searchEnabled && searchTool != null && calls.isNotEmpty()) {
                val content = textThisRound.toString()
                messages.add(
                    buildJsonObject {
                        put("role", "assistant")
                        if (content.isNotBlank()) put("content", content) else put("content", JsonNull)
                        putJsonArray("tool_calls") {
                            for (c in calls) {
                                addJsonObject {
                                    put("id", c.id)
                                    put("type", "function")
                                    putJsonObject("function") {
                                        put("name", c.name)
                                        put("arguments", c.arguments.toString())
                                    }
                                }
                            }
                        }
                    },
                )
                for (c in calls) {
                    val args = c.arguments.toString()
                    val query = searchQueryFromArgs(args)
                    val results = executeSearchToolCall(query, { nextIdx++ }, searchTool)
                    AppLog.log("search", "provider=${provider.id} tool query=[${query.take(160)}] results=${results.size} round=$rounds")
                    val resultText = searchResultsJson(results).let {
                        if (results.isEmpty()) "$it\n（没有获取到搜索结果或搜索失败；请如实说明，不要编造。）" else it
                    }
                    messages.add(
                        buildJsonObject {
                            put("role", "tool")
                            put("tool_call_id", c.id)
                            put("content", resultText)
                        },
                    )
                }
                continue
            }
            begin()
            emit(StreamEvent.MessageDelta(mapOpenAiFinish(roundFinish ?: "stop"), null, lastUsage))
            emit(StreamEvent.MessageStop)
            done = true
        }
        if (!done) {
            begin()
            emit(StreamEvent.MessageDelta("end_turn", null, lastUsage))
            emit(StreamEvent.MessageStop)
        }
    }

    private fun mapOpenAiFinish(reason: String): String = when (reason) {
        "stop" -> "end_turn"
        "length" -> "max_tokens"
        "content_filter" -> "refusal"
        "tool_calls", "function_call" -> "end_turn"
        else -> "end_turn"
    }

    private fun chatUsage(obj: JsonObject): JsonObject? {
        val usage = obj["usage"] as? JsonObject ?: return null
        val prompt = intOf(usage["prompt_tokens"]) ?: intOf(usage["input_tokens"])
        val completion = intOf(usage["completion_tokens"]) ?: intOf(usage["output_tokens"])
        if (prompt == null && completion == null) return null
        val details = usage["prompt_tokens_details"] as? JsonObject
        val cached = intOf(details?.get("cached_tokens")) ?: intOf(usage["prompt_cache_hit_tokens"]) ?: 0
        return buildJsonObject {
            put("input_tokens", maxOf(0, (prompt ?: 0) - cached))
            put("output_tokens", completion ?: 0)
            put("cache_read_input_tokens", cached)
        }
    }

    // ------------------------------------------------------------------ OpenAI Responses API

    private fun responsesContent(msg: ChatMessage, load: (String) -> ByteArray?): JsonElement {
        val parts = ArrayList<JsonObject>()
        var hasImage = false
        for (f in msg.files) {
            if (f.localPath.isNullOrBlank()) continue
            val image = imagePart(f, load)
            if (image != null) {
                hasImage = true
                parts += buildJsonObject {
                    put("type", "input_image")
                    put("image_url", image.dataUrl)
                }
                continue
            }
            val bytes = readAttachment(f.localPath, load)
            val txt = if (bytes != null) inlineText(f, bytes) else null
            val note = if (txt != null) "[附件：${f.name}]\n$txt"
            else "[附件：${f.name} 未随本次请求发送：自定义 Responses 接口仅支持图片和文本类附件。]"
            parts += buildJsonObject { put("type", "input_text"); put("text", note) }
        }
        if (msg.content.isNotEmpty()) {
            if (!hasImage && parts.all { it["type"]?.jsonPrimitive?.content == "input_text" } ) {
                val joined = parts.joinToString("\n\n") { it["text"]?.jsonPrimitive?.content ?: "" }
                return JsonPrimitive(if (joined.isBlank()) msg.content else joined + "\n\n" + msg.content)
            }
            parts += buildJsonObject { put("type", "input_text"); put("text", msg.content) }
        }
        if (parts.isEmpty()) return JsonPrimitive("")
        if (!hasImage) return JsonPrimitive(parts.joinToString("\n\n") { it["text"]?.jsonPrimitive?.content ?: "" })
        return JsonArray(parts)
    }

    private fun buildResponsesBody(
        model: String,
        level: String,
        summary: String?,
        history: List<ChatMessage>,
        question: ChatMessage,
        prefix: ChatMessage?,
        load: (String) -> ByteArray?,
    ): JsonObject = buildJsonObject {
        put("model", model)
        put("instructions", genericSystem(summary))
        put("stream", true)
        put("store", false)
        put("input", buildJsonArray {
            for ((user, reply) in pairs(history)) {
                addJsonObject { put("role", "user"); put("content", responsesContent(user, load)) }
                addJsonObject { put("role", "assistant"); put("content", reply.replyText) }
            }
            addJsonObject { put("role", "user"); put("content", responsesContent(question, load)) }
            if (prefix != null && prefix.replyText.isNotBlank()) {
                addJsonObject { put("role", "assistant"); put("content", prefix.replyText) }
            }
        })
        if (level == ThinkingLevels.LOW || level == ThinkingLevels.MEDIUM || level == ThinkingLevels.HIGH) {
            putJsonObject("reasoning") { put("effort", level) }
        } else if (level == ThinkingLevels.OFF) {
            // Responses API 用 none 显式关闭支持关闭的模型；不支持时会由服务商提示。
            putJsonObject("reasoning") { put("effort", "none") }
        }
    }

    private suspend fun FlowCollector<StreamEvent>.collectOpenAiResponses(
        provider: AiProvider,
        apiKey: String,
        customBaseUrl: String,
        model: String,
        level: String,
        history: List<ChatMessage>,
        question: ChatMessage,
        prefix: ChatMessage?,
        summary: String?,
        load: (String) -> ByteArray?,
    ) {
        val base = requireBaseUrl(provider, customBaseUrl)
        val body = buildResponsesBody(model, level, summary, history, question, prefix, load)
        val request = Request.Builder()
            .url(base + "/responses")
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .header("Accept", "text/event-stream")
            .header("User-Agent", "DeepSeek3rd/Android")
            .post(json.encodeToString(JsonObject.serializer(), body).toRequestBody("application/json".toMediaType()))
            .build()
        val response = executeChecked(request)
        val contentType = response.header("Content-Type") ?: ""
        if (!contentType.contains("text/event-stream")) {
            val text = runCatching { response.body?.string() ?: "" }.getOrDefault("")
            response.close()
            throw errorFromBody(text, "服务商没有返回流式响应", response.code, ApiErrorKind.PROTOCOL)
        }
        response.use { resp ->
            var began = false
            var thinkingIdx: Int? = null
            var textIdx: Int? = null
            var nextIdx = 0
            var terminal = false
            var lastUsage: JsonObject? = null
            suspend fun begin() { if (!began) { began = true; emit(StreamEvent.MessageStart(null)) } }
            suspend fun ensureThinking() {
                begin()
                if (thinkingIdx == null) {
                    thinkingIdx = nextIdx++
                    emit(StreamEvent.BlockStart(thinkingIdx!!, buildJsonObject { put("type", "thinking") }))
                }
            }
            suspend fun ensureText() {
                begin()
                if (textIdx == null) {
                    textIdx = nextIdx++
                    emit(StreamEvent.BlockStart(textIdx!!, buildJsonObject { put("type", "text"); put("text", "") }))
                }
            }
            readSse(resp) { eventName, payload ->
                if (payload == "[DONE]") {
                    if (!terminal) {
                        begin()
                        emit(StreamEvent.MessageDelta("end_turn", null, lastUsage))
                        emit(StreamEvent.MessageStop)
                        terminal = true
                    }
                    return@readSse true
                }
                val obj = runCatching { json.parseToJsonElement(payload).jsonObject }.getOrNull() ?: return@readSse false
                val type = obj.str("type") ?: eventName
                when (type) {
                    "response.created", "response.in_progress" -> begin()
                    "response.reasoning_summary_text.delta", "response.reasoning_text.delta",
                    "response.reasoning_summary_part.delta" -> {
                        val delta = obj.str("delta") ?: ""
                        if (delta.isNotEmpty()) {
                            ensureThinking()
                            emit(StreamEvent.BlockDelta(thinkingIdx!!, buildJsonObject {
                                put("type", "thinking_delta"); put("thinking", delta)
                            }))
                        }
                    }
                    "response.output_text.delta" -> {
                        val delta = obj.str("delta") ?: ""
                        if (delta.isNotEmpty()) {
                            if (thinkingIdx != null && textIdx == null) emit(StreamEvent.BlockStop(thinkingIdx!!))
                            ensureText()
                            emit(StreamEvent.BlockDelta(textIdx!!, buildJsonObject {
                                put("type", "text_delta"); put("text", delta)
                            }))
                        }
                    }
                    "response.output_text.done", "response.reasoning_summary_text.done", "response.reasoning_text.done" -> {
                        // 容错：少数兼容实现只给最终全文，没有逐字 delta。
                        if (textIdx == null && type == "response.output_text.done") {
                            val text = obj.str("text") ?: ""
                            if (text.isNotEmpty()) {
                                ensureText()
                                emit(StreamEvent.BlockDelta(textIdx!!, buildJsonObject {
                                    put("type", "text_delta"); put("text", text)
                                }))
                            }
                        } else if (thinkingIdx == null && type != "response.output_text.done") {
                            val t = obj.str("text") ?: ""
                            if (t.isNotEmpty()) {
                                ensureThinking()
                                emit(StreamEvent.BlockDelta(thinkingIdx!!, buildJsonObject {
                                    put("type", "thinking_delta"); put("thinking", t)
                                }))
                            }
                        }
                    }
                    "response.refusal.delta" -> {
                        val delta = obj.str("delta") ?: ""
                        if (delta.isNotEmpty()) {
                            ensureText()
                            emit(StreamEvent.BlockDelta(textIdx!!, buildJsonObject {
                                put("type", "text_delta"); put("text", delta)
                            }))
                        }
                    }
                    "response.completed", "response.incomplete" -> {
                        val r = obj["response"] as? JsonObject
                        lastUsage = responsesUsage(r) ?: lastUsage
                        val incomplete = type == "response.incomplete" ||
                            (r?.str("status") == "incomplete")
                        val stop = if (incomplete) "max_tokens" else "end_turn"
                        begin()
                        emit(StreamEvent.MessageDelta(stop, null, lastUsage))
                        emit(StreamEvent.MessageStop)
                        terminal = true
                        return@readSse true
                    }
                    "response.failed" -> {
                        val r = obj["response"] as? JsonObject
                        val err = r?.get("error") as? JsonObject ?: obj["error"] as? JsonObject
                        throw ApiError(ApiErrorKind.STREAM, err?.str("message") ?: "Responses 请求失败")
                    }
                    "error" -> {
                        val err = obj["error"] as? JsonObject
                        throw ApiError(ApiErrorKind.STREAM, err?.str("message") ?: obj.str("message") ?: payload)
                    }
                    else -> {}
                }
                false
            }
            if (!terminal) throw ApiError(ApiErrorKind.INTERRUPTED, "Responses 流式响应已中断")
        }
    }

    private fun responsesUsage(response: JsonObject?): JsonObject? {
        val usage = response?.get("usage") as? JsonObject ?: return null
        val input = intOf(usage["input_tokens"]) ?: intOf(usage["prompt_tokens"]) ?: 0
        val output = intOf(usage["output_tokens"]) ?: intOf(usage["completion_tokens"]) ?: 0
        val cached = intOf((usage["input_tokens_details"] as? JsonObject)?.get("cached_tokens"))
            ?: intOf((usage["prompt_tokens_details"] as? JsonObject)?.get("cached_tokens")) ?: 0
        return buildJsonObject {
            put("input_tokens", maxOf(0, input - cached))
            put("output_tokens", output)
            put("cache_read_input_tokens", cached)
        }
    }

    // ------------------------------------------------------------------ Command Code Claude（Anthropic Messages）

    private fun anthropicContent(msg: ChatMessage, load: (String) -> ByteArray?): JsonElement {
        val parts = ArrayList<JsonObject>()
        for (f in msg.files) {
            if (f.localPath.isNullOrBlank()) continue
            val image = imagePart(f, load)
            if (image != null) {
                parts += buildJsonObject {
                    put("type", "image")
                    putJsonObject("source") {
                        put("type", "base64"); put("media_type", image.mime); put("data", image.base64)
                    }
                }
                continue
            }
            val bytes = readAttachment(f.localPath, load)
            val txt = if (bytes != null) inlineText(f, bytes) else null
            val note = if (txt != null) "[附件：${f.name}]\n$txt"
            else "[附件：${f.name} 未随本次请求发送：该接口仅支持图片和文本类附件。]"
            parts += buildJsonObject { put("type", "text"); put("text", note) }
        }
        if (msg.content.isNotEmpty()) parts += buildJsonObject { put("type", "text"); put("text", msg.content) }
        if (parts.isEmpty()) return JsonPrimitive("")
        if (parts.size == 1 && parts[0]["type"]?.jsonPrimitive?.content == "text") {
            return JsonPrimitive(parts[0]["text"]?.jsonPrimitive?.content ?: "")
        }
        return JsonArray(parts)
    }

    private fun buildAnthropicCommandCodeBody(
        model: String,
        level: String,
        summary: String?,
        history: List<ChatMessage>,
        question: ChatMessage,
        prefix: ChatMessage?,
        load: (String) -> ByteArray?,
    ): JsonObject {
        val budget = when (level) {
            ThinkingLevels.LOW -> 1024
            ThinkingLevels.MEDIUM -> 4096
            ThinkingLevels.HIGH -> 8192
            else -> 0
        }
        val maxTokens = 8192 + budget
        return buildJsonObject {
            put("model", model)
            put("max_tokens", maxTokens)
            put("system", genericSystem(summary))
            put("stream", true)
            put("messages", buildJsonArray {
                for ((user, reply) in pairs(history)) {
                    addJsonObject { put("role", "user"); put("content", anthropicContent(user, load)) }
                    addJsonObject { put("role", "assistant"); put("content", ReplyBlock.Text(reply.replyText).text) }
                }
                addJsonObject { put("role", "user"); put("content", anthropicContent(question, load)) }
                if (prefix != null && prefix.replyText.isNotBlank() && budget == 0) {
                    addJsonObject { put("role", "assistant"); put("content", prefix.replyText) }
                }
            })
            if (budget > 0) {
                putJsonObject("thinking") { put("type", "enabled"); put("budget_tokens", budget) }
            }
        }
    }

    private suspend fun FlowCollector<StreamEvent>.collectAnthropicMessages(
        provider: AiProvider,
        apiKey: String,
        customBaseUrl: String,
        model: String,
        level: String,
        history: List<ChatMessage>,
        question: ChatMessage,
        prefix: ChatMessage?,
        summary: String?,
        sessionId: String,
        load: (String) -> ByteArray?,
    ) {
        val base = requireBaseUrl(provider, customBaseUrl)
        val body = buildAnthropicCommandCodeBody(model, level, summary, history, question, prefix, load)
        val request = Request.Builder()
            .url(base + "/messages")
            .header("Authorization", "Bearer $apiKey")
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .header("CommandCode-Session-Id", sessionId.take(256))
            .header("Content-Type", "application/json")
            .header("Accept", "text/event-stream")
            .header("User-Agent", "DeepSeek3rd/Android")
            .post(json.encodeToString(JsonObject.serializer(), body).toRequestBody("application/json".toMediaType()))
            .build()
        val response = executeChecked(request)
        val contentType = response.header("Content-Type") ?: ""
        if (!contentType.contains("text/event-stream")) {
            val text = runCatching { response.body?.string() ?: "" }.getOrDefault("")
            response.close()
            throw errorFromBody(text, "服务商没有返回流式响应", response.code, ApiErrorKind.PROTOCOL)
        }
        response.use { resp ->
            var terminal = false
            readSse(resp) { _, payload ->
                var obj: JsonObject? = null
                runCatching { obj = json.parseToJsonElement(payload).jsonObject }
                val o = obj ?: return@readSse false
                val type = o.str("type") ?: ""
                when (type) {
                    "message_start" -> {
                        val usage = (o["message"] as? JsonObject)?.get("usage") as? JsonObject
                        emit(StreamEvent.MessageStart(usage))
                    }
                    "content_block_start" -> {
                        val index = o["index"]?.jsonPrimitive?.content?.toIntOrNull() ?: return@readSse false
                        val block = o["content_block"] as? JsonObject ?: return@readSse false
                        emit(StreamEvent.BlockStart(index, block))
                    }
                    "content_block_delta" -> {
                        val index = o["index"]?.jsonPrimitive?.content?.toIntOrNull() ?: return@readSse false
                        val delta = o["delta"] as? JsonObject ?: return@readSse false
                        emit(StreamEvent.BlockDelta(index, delta))
                    }
                    "content_block_stop" -> {
                        val index = o["index"]?.jsonPrimitive?.content?.toIntOrNull() ?: return@readSse false
                        emit(StreamEvent.BlockStop(index))
                    }
                    "message_delta" -> {
                        val delta = o["delta"] as? JsonObject
                        emit(StreamEvent.MessageDelta(
                            stopReason = delta?.str("stop_reason"),
                            title = null,
                            usage = o["usage"] as? JsonObject,
                        ))
                    }
                    "message_stop" -> {
                        emit(StreamEvent.MessageStop)
                        terminal = true
                        return@readSse true
                    }
                    "error" -> {
                        val err = o["error"] as? JsonObject
                        throw ApiError(ApiErrorKind.STREAM, err?.str("message") ?: payload)
                    }
                    else -> {}
                }
                false
            }
            if (!terminal) throw ApiError(ApiErrorKind.INTERRUPTED, "Anthropic 流式响应已中断")
        }
    }

    // ------------------------------------------------------------------ SSE 读取

    /**
     * 按 SSE 规范读取 event/data 帧；注释、空行保活、data 多行均处理。
     * [onEvent] 返回 true 时立即停止读取。读到 EOF 时若还有未分派的 data 也会派发一次。
     */
    private suspend fun readSse(response: Response, onEvent: suspend (eventName: String, payload: String) -> Boolean): Boolean {
        val source = response.body?.source() ?: throw ApiError(ApiErrorKind.PROTOCOL, "empty body")
        var eventName = ""
        val data = StringBuilder()
        var hasData = false
        suspend fun dispatch(): Boolean {
            if (!hasData) { eventName = ""; return false }
            val payload = data.toString()
            data.setLength(0)
            hasData = false
            val name = eventName
            eventName = ""
            return onEvent(name, payload)
        }
        while (true) {
            val line = source.readUtf8Line() ?: break
            when {
                line.isEmpty() -> if (dispatch()) return true
                line.startsWith(":") -> Unit
                else -> {
                    val colon = line.indexOf(':')
                    val field = if (colon == -1) line else line.substring(0, colon)
                    var value = if (colon == -1) "" else line.substring(colon + 1)
                    if (value.startsWith(" ")) value = value.substring(1)
                    when (field) {
                        "event" -> eventName = value
                        "data" -> {
                            if (hasData) data.append('\n')
                            data.append(value)
                            hasData = true
                        }
                    }
                }
            }
        }
        if (hasData) return dispatch()
        return false
    }

    private fun JsonObject.str(key: String): String? {
        val el = this[key] ?: return null
        if (el is JsonNull) return null
        return (el as? JsonPrimitive)?.content
    }
}
