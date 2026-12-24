package ai.antigem.desktop.shell

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Properties
import java.util.UUID

enum class AiProvider(val label: String, val defaultModel: String, val defaultBaseUrl: String) {
    GEMINI("Gemini API", "gemini-2.5-flash", "https://generativelanguage.googleapis.com/v1beta"),
    OPENAI_COMPAT("OpenAI / OpenRouter / Ollama", "gpt-4o-mini", "https://api.openai.com/v1")
}

data class WindowsAppConfig(
    val setupComplete: Boolean = false,
    val themeMode: String = "DARK",
    val provider: AiProvider = AiProvider.GEMINI,
    val apiKey: String = "",
    val baseUrl: String = AiProvider.GEMINI.defaultBaseUrl,
    val model: String = AiProvider.GEMINI.defaultModel
)

data class ChatThreadSummary(
    val id: String,
    val title: String,
    val updatedAtMs: Long
)

data class PersistedChatMessage(
    val role: String,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
)

object WindowsStorage {
    val rootDir: File
        get() = File(System.getProperty("user.home"), ".antigem").apply { mkdirs() }

    private val configFile: File
        get() = File(rootDir, "windows_config.properties")

    private val chatsDir: File
        get() = File(rootDir, "windows_chats").apply { mkdirs() }

    private val notesFile: File
        get() = File(rootDir, "windows_notes.txt")

    fun loadConfig(): WindowsAppConfig {
        if (!configFile.exists()) return WindowsAppConfig()
        val props = Properties()
        return runCatching {
            configFile.inputStream().use { props.load(it) }
            val provider = runCatching {
                AiProvider.valueOf(props.getProperty("provider", AiProvider.GEMINI.name))
            }.getOrDefault(AiProvider.GEMINI)
            WindowsAppConfig(
                setupComplete = props.getProperty("setupComplete", "false").toBoolean(),
                themeMode = props.getProperty("themeMode", "DARK"),
                provider = provider,
                apiKey = props.getProperty("apiKey", ""),
                baseUrl = props.getProperty("baseUrl", provider.defaultBaseUrl),
                model = props.getProperty("model", provider.defaultModel)
            )
        }.getOrDefault(WindowsAppConfig())
    }

    fun saveConfig(cfg: WindowsAppConfig) {
        val props = Properties().apply {
            setProperty("setupComplete", cfg.setupComplete.toString())
            setProperty("themeMode", cfg.themeMode)
            setProperty("provider", cfg.provider.name)
            setProperty("apiKey", cfg.apiKey)
            setProperty("baseUrl", cfg.baseUrl)
            setProperty("model", cfg.model)
        }
        runCatching {
            configFile.outputStream().use { props.store(it, "AntiGem Windows Config") }
        }
    }

    fun listChats(): List<ChatThreadSummary> = runCatching {
        chatsDir.listFiles { f -> f.isFile && f.extension == "txt" }
            ?.sortedByDescending { it.lastModified() }
            ?.map { f ->
                val firstLine = f.useLines { it.firstOrNull() } ?: "New Chat"
                val title = firstLine.substringAfter("|", "New Chat").take(36)
                ChatThreadSummary(id = f.nameWithoutExtension, title = title, updatedAtMs = f.lastModified())
            }
            .orEmpty()
    }.getOrDefault(emptyList())

    fun loadChat(id: String): List<PersistedChatMessage> {
        val file = File(chatsDir, "$id.txt")
        if (!file.exists()) return emptyList()
        return runCatching {
            file.readLines().mapNotNull { line ->
                val idx = line.indexOf('|')
                if (idx <= 0) null
                else {
                    val role = line.substring(0, idx)
                    val text = line.substring(idx + 1).replace("\\n", "\n")
                    PersistedChatMessage(role = role, text = text)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveChat(id: String, messages: List<PersistedChatMessage>) {
        val file = File(chatsDir, "$id.txt")
        runCatching {
            file.writeText(
                messages.joinToString("\n") { m ->
                    "${m.role}|${m.text.replace("\n", "\\n").replace("\r", "")}"
                }
            )
        }
    }

    fun deleteChat(id: String) {
        runCatching { File(chatsDir, "$id.txt").delete() }
    }

    fun newChatId(): String = "chat-" + UUID.randomUUID().toString().take(8)

    fun loadNotes(): String = runCatching {
        if (notesFile.exists()) notesFile.readText() else ""
    }.getOrDefault("")

    fun saveNotes(text: String) {
        runCatching { notesFile.writeText(text) }
    }
}

object WindowsAiClient {

    suspend fun chat(
        config: WindowsAppConfig,
        history: List<PersistedChatMessage>,
        systemPrompt: String = "You are AntiGem, a concise, practical AI assistant running on Windows."
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmedBase = config.baseUrl.trimEnd('/')
            val model = config.model.ifBlank { config.provider.defaultModel }
            when (config.provider) {
                AiProvider.GEMINI -> callGemini(trimmedBase, model, config.apiKey, history, systemPrompt)
                AiProvider.OPENAI_COMPAT -> callOpenAiCompat(trimmedBase, model, config.apiKey, history, systemPrompt)
            }
        }
    }

    suspend fun generateCanvasJson(
        config: WindowsAppConfig,
        userRequest: String,
        selectedNodesJson: String
    ): Result<String> {
        val sys = """
            You are a UI design generator for AntiGem Design Canvas.
            Respond ONLY with a valid JSON array of editable elements.
            Each object must have keys:
            type (FRAME, RECTANGLE, CIRCLE, LINE, ARROW, TEXT, BUTTON, STICKY_NOTE, CARD, INPUT),
            name, x, y, width, height, fillHex, strokeHex, strokeWidth, textColorHex, text, fontSize, fontWeight, cornerRadius, opacity.
            Do NOT wrap in markdown explanations.
        """.trimIndent()
        val prompt = if (selectedNodesJson.isNotBlank()) {
            "User request: $userRequest\n\nExisting selected elements:\n$selectedNodesJson"
        } else {
            "User request: $userRequest"
        }
        return chat(
            config = config,
            history = listOf(PersistedChatMessage("user", prompt)),
            systemPrompt = sys
        )
    }

    private fun callGemini(
        baseUrl: String,
        model: String,
        apiKey: String,
        history: List<PersistedChatMessage>,
        systemPrompt: String
    ): String {
        require(apiKey.isNotBlank()) { "Add your Gemini API key in Settings to use live AI chat." }
        val url = URL("$baseUrl/models/$model:generateContent?key=${apiKey.trim()}")
        val contents = history.joinToString(",") { msg ->
            val role = if (msg.role == "user") "user" else "model"
            "{\"role\":\"$role\",\"parts\":[{\"text\":\"${escapeJson(msg.text)}\"}]}"
        }
        val body = buildString {
            append("{")
            append("\"system_instruction\":{\"parts\":[{\"text\":\"${escapeJson(systemPrompt)}\"}]},")
            append("\"contents\":[$contents]")
            append("}")
        }
        val raw = postJson(url, body, emptyMap())
        val textMatch = Regex("\"text\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"").find(raw)
            ?: error("Unexpected Gemini response: ${raw.take(240)}")
        return unescapeJson(textMatch.groupValues[1])
    }

    private fun callOpenAiCompat(
        baseUrl: String,
        model: String,
        apiKey: String,
        history: List<PersistedChatMessage>,
        systemPrompt: String
    ): String {
        val url = URL("$baseUrl/chat/completions")
        val msgs = buildList {
            add("{\"role\":\"system\",\"content\":\"${escapeJson(systemPrompt)}\"}")
            history.forEach { msg ->
                val role = if (msg.role == "user") "user" else "assistant"
                add("{\"role\":\"$role\",\"content\":\"${escapeJson(msg.text)}\"}")
            }
        }.joinToString(",")
        val body = "{\"model\":\"${escapeJson(model)}\",\"messages\":[$msgs]}"
        val headers = if (apiKey.isNotBlank()) mapOf("Authorization" to "Bearer ${apiKey.trim()}") else emptyMap()
        val raw = postJson(url, body, headers)
        val contentMatch = Regex("\"content\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"").find(raw)
            ?: error("Unexpected API response: ${raw.take(240)}")
        return unescapeJson(contentMatch.groupValues[1])
    }

    private fun postJson(url: URL, body: String, extraHeaders: Map<String, String>): String {
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 45000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        if (code !in 200..299) {
            error("HTTP $code: ${response.take(240)}")
        }
        return response
    }

    private fun escapeJson(s: String): String = s
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "")
        .replace("\t", "\\t")

    private fun unescapeJson(s: String): String = s
        .replace("\\n", "\n")
        .replace("\\r", "")
        .replace("\\t", "\t")
        .replace("\\\"", "\"")
        .replace("\\\\", "\\")
}
