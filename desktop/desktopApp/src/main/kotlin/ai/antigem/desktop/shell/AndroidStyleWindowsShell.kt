package ai.antigem.desktop.shell

import ai.antigem.desktop.design.DesignCanvasDesktopScreen
import ai.antigem.ui.design.DesignCanvasViewModel
import ai.antigem.ui.design.DesignCodeExporter
import ai.antigem.ui.design.DesignThemeMode
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

enum class WindowsPage(val label: String, val badge: String) {
    CHAT("Chat", "C"),
    PAGES("Pages", "P"),
    DESIGN("Design Canvas", "D"),
    RECENT("Saved", "R"),
    NOTES("Notes", "N"),
    CONNECTIONS("Connections", "B"),
    SETTINGS("Settings", "S")
}

private data class ShellPalette(
    val bg: Color,
    val surface: Color,
    val card: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color
)

private fun shellPaletteFor(mode: DesignThemeMode): ShellPalette = when (mode) {
    DesignThemeMode.PITCH -> ShellPalette(
        bg = Color(0xFF000000),
        surface = Color(0xFF09090B),
        card = Color(0xFF141417),
        border = Color(0xFF27272A),
        textPrimary = Color(0xFFF4F4F5),
        textSecondary = Color(0xFFA1A1AA),
        accent = Color(0xFF818CF8)
    )
    DesignThemeMode.DARK -> ShellPalette(
        bg = Color(0xFF0E1015),
        surface = Color(0xFF151922),
        card = Color(0xFF1E2330),
        border = Color(0xFF2D3548),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFF94A3B8),
        accent = Color(0xFF6366F1)
    )
}

/**
 * Full standalone Android-style AntiGem Windows shell:
 * - First-launch setup flow (Theme + optional Gemini / OpenAI / Ollama endpoint)
 * - Multi-thread persistent AI Chat
 * - Pages overview matching Android workflow
 * - Design Canvas with live AI editable element generation
 * - Saved recent canvases & local Notes
 * - Original upstream DesktopShell / Bridge preserved under Connections
 */
@Composable
internal fun AndroidStyleWindowsShell(
    originalContent: @Composable () -> Unit
) {
    val designViewModel = remember { DesignCanvasViewModel() }
    val designState by designViewModel.state.collectAsState()
    var config by remember { mutableStateOf(WindowsStorage.loadConfig()) }
    var showSetup by remember { mutableStateOf(!config.setupComplete) }
    var activePage by remember { mutableStateOf(WindowsPage.CHAT) }
    val scope = rememberCoroutineScope()

    val effectiveTheme = if (config.themeMode == "PITCH") DesignThemeMode.PITCH else DesignThemeMode.DARK
    val palette = shellPaletteFor(effectiveTheme)

    val colorScheme = darkColorScheme(
        primary = palette.accent,
        background = palette.bg,
        surface = palette.surface,
        onBackground = palette.textPrimary,
        onSurface = palette.textPrimary
    )

    MaterialTheme(colorScheme = colorScheme) {
        if (showSetup) {
            WindowsSetupScreen(
                initialConfig = config,
                palette = palette,
                onComplete = { updated ->
                    val saved = updated.copy(setupComplete = true)
                    WindowsStorage.saveConfig(saved)
                    config = saved
                    showSetup = false
                    activePage = WindowsPage.CHAT
                }
            )
            return@MaterialTheme
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bg)
        ) {
            Column(
                modifier = Modifier
                    .width(214.dp)
                    .fillMaxHeight()
                    .background(palette.surface)
                    .border(1.dp, palette.border)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("AG", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Column {
                        Text("AntiGem", color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("Windows App", color = palette.textSecondary, fontSize = 11.sp)
                    }
                }

                HorizontalDivider(color = palette.border)
                Spacer(Modifier.height(4.dp))

                WindowsPage.entries.forEach { page ->
                    val selected = page == activePage
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) palette.accent.copy(alpha = 0.22f) else Color.Transparent)
                            .border(
                                width = if (selected) 1.dp else 0.dp,
                                color = if (selected) palette.accent.copy(alpha = 0.55f) else Color.Transparent,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { activePage = page }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (selected) palette.accent else palette.card),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                page.badge,
                                color = if (selected) Color.White else palette.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            page.label,
                            color = if (selected) palette.textPrimary else palette.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                Surface(
                    color = palette.card,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                        .clickable {
                            val next = if (config.themeMode == "PITCH") "DARK" else "PITCH"
                            val updated = config.copy(themeMode = next)
                            WindowsStorage.saveConfig(updated)
                            config = updated
                            designViewModel.toggleTheme()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Theme", color = palette.textSecondary, fontSize = 12.sp)
                        Text(effectiveTheme.label, color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                when (activePage) {
                    WindowsPage.CHAT -> WindowsChatPage(
                        config = config,
                        palette = palette,
                        onOpenDesign = { activePage = WindowsPage.DESIGN },
                        onOpenSettings = { activePage = WindowsPage.SETTINGS }
                    )
                    WindowsPage.PAGES -> WindowsPagesOverview(
                        palette = palette,
                        canvasCount = designState.recentProjects.size,
                        nodeCount = designState.nodes.size,
                        onNavigate = { activePage = it }
                    )
                    WindowsPage.DESIGN -> {
                        var aiPrompt by remember { mutableStateOf("") }
                        var aiBusy by remember { mutableStateOf(false) }
                        var aiError by remember { mutableStateOf<String?>(null) }

                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.surface)
                                    .border(1.dp, palette.border)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("AI Canvas", color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                OutlinedTextField(
                                    value = aiPrompt,
                                    onValueChange = { aiPrompt = it },
                                    placeholder = { Text("Describe a UI or redesign selected elements...", fontSize = 11.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                if (aiBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = palette.accent)
                                } else {
                                    Button(
                                        onClick = {
                                            val req = aiPrompt.trim()
                                            if (req.isNotEmpty()) {
                                                aiBusy = true
                                                aiError = null
                                                val selectedJson = if (designState.selectedNodes.isNotEmpty()) {
                                                    DesignCodeExporter.exportJson(designState.selectedNodes)
                                                } else ""
                                                scope.launch {
                                                    val res = WindowsAiClient.generateCanvasJson(config, req, selectedJson)
                                                    res.onSuccess { raw ->
                                                        val count = designViewModel.importNodesFromJson(raw)
                                                        if (count == 0) aiError = "AI returned no valid JSON nodes."
                                                        else aiPrompt = ""
                                                    }.onFailure { err ->
                                                        aiError = err.message
                                                    }
                                                    aiBusy = false
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                        shape = RoundedCornerShape(10.dp)
                                    ) { Text("Generate", color = Color.White, fontSize = 11.sp) }
                                }
                            }
                            if (aiError != null) {
                                Text(
                                    aiError ?: "",
                                    color = Color(0xFFF87171),
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                            DesignCanvasDesktopScreen(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                viewModel = designViewModel
                            )
                        }
                    }
                    WindowsPage.RECENT -> WindowsSavedCanvasesPage(
                        designViewModel = designViewModel,
                        palette = palette,
                        onOpenCanvas = { activePage = WindowsPage.DESIGN }
                    )
                    WindowsPage.NOTES -> WindowsNotesPage(palette = palette)
                    WindowsPage.CONNECTIONS -> Box(modifier = Modifier.fillMaxSize()) {
                        originalContent()
                    }
                    WindowsPage.SETTINGS -> WindowsSettingsPage(
                        config = config,
                        palette = palette,
                        gridEnabled = designState.showGrid,
                        snapEnabled = designState.snapToGrid,
                        onSaveConfig = { updated ->
                            WindowsStorage.saveConfig(updated)
                            config = updated
                        },
                        onToggleGrid = { designViewModel.toggleGrid() },
                        onToggleSnap = { designViewModel.toggleSnapToGrid() },
                        onRunSetup = { showSetup = true },
                        onOpenConnections = { activePage = WindowsPage.CONNECTIONS }
                    )
                }
            }
        }
    }
}

@Composable
private fun WindowsSetupScreen(
    initialConfig: WindowsAppConfig,
    palette: ShellPalette,
    onComplete: (WindowsAppConfig) -> Unit
) {
    var provider by remember { mutableStateOf(initialConfig.provider) }
    var apiKey by remember { mutableStateOf(initialConfig.apiKey) }
    var baseUrl by remember { mutableStateOf(initialConfig.baseUrl) }
    var model by remember { mutableStateOf(initialConfig.model) }
    var themeMode by remember { mutableStateOf(initialConfig.themeMode) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .width(520.dp)
                .border(1.dp, palette.border, RoundedCornerShape(24.dp))
                .padding(28.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Welcome to AntiGem", color = palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Same setup & workflow as Android — configure your AI provider once (or skip and use Design Canvas offline).",
                    color = palette.textSecondary,
                    fontSize = 13.sp
                )

                Text("Theme", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("DARK" to "Dark", "PITCH" to "Pitch Black").forEach { (id, label) ->
                        val selected = themeMode == id
                        OutlinedButton(
                            onClick = { themeMode = id },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selected) palette.accent.copy(alpha = 0.25f) else Color.Transparent
                            )
                        ) { Text(label, color = palette.textPrimary, fontSize = 12.sp) }
                    }
                }

                Text("AI Provider", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiProvider.entries.forEach { p ->
                        val selected = provider == p
                        OutlinedButton(
                            onClick = {
                                provider = p
                                baseUrl = p.defaultBaseUrl
                                model = p.defaultModel
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selected) palette.accent.copy(alpha = 0.25f) else Color.Transparent
                            )
                        ) { Text(p.label, color = palette.textPrimary, fontSize = 11.sp) }
                    }
                }

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key (optional for offline / Ollama)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("Base URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { onComplete(initialConfig.copy(themeMode = themeMode)) }) {
                        Text("Skip for now", color = palette.textSecondary)
                    }
                    Button(
                        onClick = {
                            onComplete(
                                initialConfig.copy(
                                    themeMode = themeMode,
                                    provider = provider,
                                    apiKey = apiKey,
                                    baseUrl = baseUrl,
                                    model = model
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Finish Setup", color = Color.White) }
                }
            }
        }
    }
}

@Composable
private fun WindowsChatPage(
    config: WindowsAppConfig,
    palette: ShellPalette,
    onOpenDesign: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var threads by remember { mutableStateOf(WindowsStorage.listChats()) }
    var activeChatId by remember { mutableStateOf(threads.firstOrNull()?.id ?: WindowsStorage.newChatId()) }
    val messages = remember(activeChatId) {
        mutableStateListOf<PersistedChatMessage>().apply {
            val loaded = WindowsStorage.loadChat(activeChatId)
            if (loaded.isEmpty()) {
                add(PersistedChatMessage("assistant", "Ready on Windows! Ask anything, or jump into Design Canvas."))
            } else {
                addAll(loaded)
            }
        }
    }
    var draft by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }

    Row(modifier = Modifier.fillMaxSize().background(palette.bg)) {
        Column(
            modifier = Modifier
                .width(200.dp)
                .fillMaxHeight()
                .background(palette.surface)
                .border(1.dp, palette.border)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = { activeChatId = WindowsStorage.newChatId() },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) { Text("+ New Chat", color = Color.White, fontSize = 12.sp) }

            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(threads, key = { it.id }) { t ->
                    val selected = t.id == activeChatId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) palette.accent.copy(alpha = 0.2f) else palette.card)
                            .clickable { activeChatId = t.id }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(t.title, color = palette.textPrimary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("×", color = palette.textSecondary, fontSize = 12.sp, modifier = Modifier.clickable {
                            WindowsStorage.deleteChat(t.id)
                            threads = WindowsStorage.listChats()
                            if (activeChatId == t.id) activeChatId = threads.firstOrNull()?.id ?: WindowsStorage.newChatId()
                        })
                    }
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxHeight().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Chat · ${config.model}", color = palette.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (config.apiKey.isNotBlank() || config.provider == AiProvider.OPENAI_COMPAT) config.provider.label else "Offline — add API key in Settings",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenSettings) { Text("API Setup", fontSize = 11.sp, color = palette.textPrimary) }
                    Button(onClick = onOpenDesign, colors = ButtonDefaults.buttonColors(containerColor = palette.accent)) {
                        Text("Open Canvas", color = Color.White, fontSize = 11.sp)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages) { msg ->
                    val isUser = msg.role == "user"
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Surface(
                            color = if (isUser) palette.accent else palette.card,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                msg.text,
                                color = if (isUser) Color.White else palette.textPrimary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Message AntiGem...", color = palette.textSecondary) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                Button(
                    enabled = !sending,
                    onClick = {
                        val text = draft.trim()
                        if (text.isNotEmpty()) {
                            messages.add(PersistedChatMessage("user", text))
                            WindowsStorage.saveChat(activeChatId, messages)
                            threads = WindowsStorage.listChats()
                            draft = ""
                            sending = true
                            scope.launch {
                                val res = WindowsAiClient.chat(config, messages.toList())
                                val reply = res.getOrElse { "Error: ${it.message}" }
                                messages.add(PersistedChatMessage("assistant", reply))
                                WindowsStorage.saveChat(activeChatId, messages)
                                threads = WindowsStorage.listChats()
                                sending = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Text(if (sending) "..." else "Send", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun WindowsPagesOverview(
    palette: ShellPalette,
    canvasCount: Int,
    nodeCount: Int,
    onNavigate: (WindowsPage) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Pages", color = palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Complete Android-parity workflow on Windows.", color = palette.textSecondary, fontSize = 13.sp)

        PageCard("Chat", "Multi-thread live AI chat (Gemini / OpenAI / Ollama)", "Open", palette) { onNavigate(WindowsPage.CHAT) }
        PageCard("Design Canvas", "$nodeCount elements · AI Generate + Figma shortcuts", "Open", palette) { onNavigate(WindowsPage.DESIGN) }
        PageCard("Saved Canvases", "$canvasCount local JSON projects stored on your laptop", "Browse", palette) { onNavigate(WindowsPage.RECENT) }
        PageCard("Notes", "Quick local notes saved automatically", "Open", palette) { onNavigate(WindowsPage.NOTES) }
        PageCard("Connections (Bridge)", "Optional upstream AntiGem 3.0.0-beta.5 bridge attach", "Configure", palette) { onNavigate(WindowsPage.CONNECTIONS) }
        PageCard("Settings", "AI provider, API key, model, theme, grid & setup wizard", "Open", palette) { onNavigate(WindowsPage.SETTINGS) }
    }
}

@Composable
private fun WindowsSavedCanvasesPage(
    designViewModel: DesignCanvasViewModel,
    palette: ShellPalette,
    onOpenCanvas: () -> Unit
) {
    val state by designViewModel.state.collectAsState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Saved Canvases", color = palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Button(
                onClick = { designViewModel.newCanvas(); onOpenCanvas() },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                shape = RoundedCornerShape(12.dp)
            ) { Text("+ New Canvas", color = Color.White, fontSize = 12.sp) }
        }
        if (state.recentProjects.isEmpty()) {
            Text("No saved canvases yet. Open Design Canvas and click Save (or Ctrl+S).", color = palette.textSecondary, fontSize = 13.sp)
        } else {
            state.recentProjects.forEach { proj ->
                PageCard(proj.name, proj.filePath, "Open", palette) {
                    designViewModel.loadProjectLocally(proj.filePath)
                    onOpenCanvas()
                }
            }
        }
    }
}

@Composable
private fun WindowsNotesPage(palette: ShellPalette) {
    var notes by remember { mutableStateOf(WindowsStorage.loadNotes()) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Notes", color = palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Button(
                onClick = { WindowsStorage.saveNotes(notes) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                shape = RoundedCornerShape(12.dp)
            ) { Text("Save Notes", color = Color.White, fontSize = 12.sp) }
        }
        OutlinedTextField(
            value = notes,
            onValueChange = {
                notes = it
                WindowsStorage.saveNotes(it)
            },
            placeholder = { Text("Write notes, prompts, or specs...", color = palette.textSecondary) },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        )
    }
}

@Composable
private fun PageCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    palette: ShellPalette,
    onClick: () -> Unit
) {
    Surface(
        color = palette.card,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, palette.border, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = palette.textSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(12.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(actionLabel, color = Color.White, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun WindowsSettingsPage(
    config: WindowsAppConfig,
    palette: ShellPalette,
    gridEnabled: Boolean,
    snapEnabled: Boolean,
    onSaveConfig: (WindowsAppConfig) -> Unit,
    onToggleGrid: () -> Unit,
    onToggleSnap: () -> Unit,
    onRunSetup: () -> Unit,
    onOpenConnections: () -> Unit
) {
    var apiKey by remember(config.apiKey) { mutableStateOf(config.apiKey) }
    var baseUrl by remember(config.baseUrl) { mutableStateOf(config.baseUrl) }
    var model by remember(config.model) { mutableStateOf(config.model) }
    var provider by remember(config.provider) { mutableStateOf(config.provider) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Settings", color = palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)

        Surface(
            color = palette.card,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, palette.border, RoundedCornerShape(18.dp)).padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("AI Provider & Credentials", color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiProvider.entries.forEach { p ->
                        val selected = provider == p
                        OutlinedButton(
                            onClick = { provider = p; baseUrl = p.defaultBaseUrl; model = p.defaultModel },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selected) palette.accent.copy(alpha = 0.25f) else Color.Transparent
                            )
                        ) { Text(p.label, color = palette.textPrimary, fontSize = 11.sp) }
                    }
                }
                OutlinedTextField(value = apiKey, onValueChange = { apiKey = it }, label = { Text("API Key") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it }, label = { Text("Base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = { onSaveConfig(config.copy(provider = provider, apiKey = apiKey, baseUrl = baseUrl, model = model)) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Save AI Settings", color = Color.White, fontSize = 12.sp) }
            }
        }

        PageCard("Figma Pixel Grid", if (gridEnabled) "Visible on canvas" else "Hidden on canvas", "Toggle", palette, onToggleGrid)
        PageCard("Snap to Grid (8px)", if (snapEnabled) "Enabled" else "Freeform placement", "Toggle", palette, onToggleSnap)
        PageCard("Re-run Setup Wizard", "Walk through theme & AI provider onboarding again", "Open", palette, onRunSetup)
        PageCard("Local Bridge Connections", "Attach upstream AntiGem 3.0.0-beta.5 bridge or verified peer", "Open", palette, onOpenConnections)
    }
}
