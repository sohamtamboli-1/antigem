package ai.antigem.desktop.shell

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class HarnessAgent(
    val displayName: String,
    val badge: String,
    val cliBinary: String,
    val installHint: String,
    val description: String
) {
    ANTIGRAVITY(
        "Antigravity",
        "AG",
        "agy",
        "Use Gemini API key in Settings or install Antigravity CLI",
        "Default agent & cloud/design workflow"
    ),
    CLAUDE_CODE(
        "Claude Code",
        "CC",
        "claude",
        "npm install -g @anthropic-ai/claude-code",
        "Anthropic agentic coding CLI harness"
    ),
    OPENCODE(
        "OpenCode",
        "OC",
        "opencode",
        "npm install -g opencode-ai",
        "Open-source multi-provider coding harness"
    ),
    CODEX(
        "Codex",
        "CX",
        "codex",
        "npm install -g @openai/codex",
        "OpenAI coding CLI harness"
    ),
    DEEPSEEK(
        "DeepSeek Harness",
        "DS",
        "deepseek",
        "Configure DeepSeek OpenAI-compatible URL in Settings",
        "DeepSeek coding & reasoning agent"
    ),
    OLLAMA_LOCAL(
        "Local (Ollama)",
        "OL",
        "ollama",
        "winget install Ollama.Ollama",
        "Offline local LLM inference on Windows"
    )
}

data class HarnessStatus(
    val agent: HarnessAgent,
    val installed: Boolean,
    val path: String?
)

object WindowsCliRunner {

    suspend fun detectAll(): List<HarnessStatus> = withContext(Dispatchers.IO) {
        HarnessAgent.entries.map { agent ->
            val path = findBinary(agent.cliBinary)
            HarnessStatus(agent = agent, installed = path != null, path = path)
        }
    }

    private fun findBinary(binary: String): String? {
        return runCatching {
            val isWindows = System.getProperty("os.name").lowercase().contains("win")
            val cmd = if (isWindows) listOf("where.exe", binary) else listOf("which", binary)
            val proc = ProcessBuilder(cmd).redirectErrorStream(true).start()
            val out = proc.inputStream.bufferedReader().use { it.readText() }.trim()
            val code = proc.waitFor()
            if (code == 0 && out.isNotBlank()) out.lineSequence().first().trim() else null
        }.getOrNull()
    }

    suspend fun runShellCommand(
        command: String,
        workingDir: File
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val isWindows = System.getProperty("os.name").lowercase().contains("win")
            val cmd = if (isWindows) {
                listOf("powershell.exe", "-NoProfile", "-Command", command)
            } else {
                listOf("/bin/sh", "-c", command)
            }
            val proc = ProcessBuilder(cmd)
                .directory(workingDir.takeIf { it.exists() && it.isDirectory } ?: File(System.getProperty("user.home")))
                .redirectErrorStream(true)
                .start()
            val output = proc.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val exitCode = proc.waitFor()
            if (output.isBlank()) "(exit code $exitCode)" else output.trimEnd()
        }
    }

    suspend fun runHarnessPrompt(
        agent: HarnessAgent,
        prompt: String,
        workingDir: File
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val binaryPath = findBinary(agent.cliBinary)
                ?: error("${agent.displayName} CLI ('${agent.cliBinary}') not found. Install: ${agent.installHint}")
            val args = when (agent) {
                HarnessAgent.CLAUDE_CODE -> listOf(binaryPath, "-p", prompt)
                HarnessAgent.CODEX -> listOf(binaryPath, "exec", prompt)
                HarnessAgent.OPENCODE -> listOf(binaryPath, "run", prompt)
                HarnessAgent.OLLAMA_LOCAL -> listOf(binaryPath, "run", "llama3.2", prompt)
                else -> listOf(binaryPath, prompt)
            }
            val proc = ProcessBuilder(args)
                .directory(workingDir.takeIf { it.exists() && it.isDirectory } ?: File(System.getProperty("user.home")))
                .redirectErrorStream(true)
                .start()
            val output = proc.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val exitCode = proc.waitFor()
            if (exitCode != 0 && output.isBlank()) error("${agent.displayName} exited with code $exitCode")
            output.trimEnd().ifBlank { "(completed with exit code $exitCode)" }
        }
    }
}

object WindowsFilesHelper {

    fun listDir(dir: File): List<File> = runCatching {
        dir.listFiles()
            ?.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
            ?.take(200)
            .orEmpty()
    }.getOrDefault(emptyList())

    fun readTextSafe(file: File): String = runCatching {
        if (!file.exists() || !file.isFile) return ""
        if (file.length() > 512 * 1024) return "File too large to preview (>512 KB)."
        file.readText(Charsets.UTF_8)
    }.getOrElse { "Error reading file: ${it.message}" }

    fun writeTextSafe(file: File, content: String): Result<Unit> = runCatching {
        file.writeText(content, Charsets.UTF_8)
    }
}
