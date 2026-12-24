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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.io.File

enum class WindowsPage(val label: String, val badge: String) {
    CHAT("Chat", "C"),
    PAGES("Pages", "P"),
    AGENTS("Agents", "A"),
    DESIGN("Design Canvas", "D"),
    RUN("Run / Terminal", "T"),
    FILES("Files", "F"),
    NOTES("Notes", "N"),
    RECENT("Saved", "R"),
    SETTINGS("Settings", "S"),
    CONNECTIONS("Bridge", "B")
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
 * Full Android-modeled AntiGem Windows App:
 * Follows Android's exact page & agent-harness workflow instead of upstream's bridge-only shell.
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
    var selectedAgent by remember { mutableStateOf(HarnessAgent.ANTIGRAVITY) }
    var harnessStatuses by remember { mutableStateOf<List<HarnessStatus>>(emptyList()) }
    var workspaceDir by remember { mutableStateOf(File(System.getProperty("user.home"))) }
    val scope = rememberCoroutineScope()

    val effectiveTheme = if (config.themeMode == "PITCH") DesignThemeMode.PITCH else DesignThemeMode.DARK
    val palette = shellPaletteFor(effectiveTheme)

    LaunchedEffect(Unit) {
        harnessStatuses = WindowsCliRunner.detectAll()
    }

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

        Row(modifier = Modifier.fillMaxSize().background(palette.bg)) {
            Column(
                modifier = Modifier
                    .width(210.dp)
                    .fillMaxHeight()
                    .background(palette.surface)
                    .border(1.dp, palette.border)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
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
                        Text("Windows Full", color = palette.textSecondary, fontSize = 11.sp)
                    }
                }

                HorizontalDivider(color = palette.border)
                Spacer(Modifier.height(2.dp))

                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    WindowsPage.entries.forEach { page ->
                        val selected = page == activePage
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.accent.copy(alpha = 0.22f) else Color.Transparent)
                                .border(
                                    width = if (selected) 1.dp else 0.dp,
                                    color = if (selected) palette.accent.copy(alpha = 0.55f) else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { activePage = page }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) palette.accent else palette.card),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    page.badge,
                                    color = if (selected) Color.White else palette.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                page.label,
                                color = if (selected) palette.textPrimary else palette.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Surface(
                    color = palette.card,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                        .clickable {
                            val next = if (config.themeMode == "PITCH") "DARK" else "PITCH"
                            val updated = config.copy(themeMode = next)
                            WindowsStorage.saveConfig(updated)
                            config = updated
                            designViewModel.toggleTheme()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Theme", color = palette.textSecondary, fontSize = 11.sp)
                        Text(effectiveTheme.label, color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                when (activePage) {
                    WindowsPage.CHAT -> WindowsChatPage(
                        config = config,
                        selectedAgent = selectedAgent,
                        harnessStatuses = harnessStatuses,
                        workspaceDir = workspaceDir,
                        palette = palette,
                        onSelectAgent = { selectedAgent = it },
                        onOpenDesign = { activePage = WindowsPage.DESIGN },
                        onOpenAgents = { activePage = WindowsPage.AGENTS }
                    )
                    WindowsPage.PAGES -> WindowsPagesOverview(
                        palette = palette,
                        nodeCount = designState.nodes.size,
                        canvasCount = designState.recentProjects.size,
                        installedAgents = harnessStatuses.count { it.installed },
                        onNavigate = { activePage = it }
                    )
                    WindowsPage.AGENTS -> WindowsAgentsPage(
                        statuses = harnessStatuses,
                        selectedAgent = selectedAgent,
                        palette = palette,
                        onRefresh = { scope.launch { harnessStatuses = WindowsCliRunner.detectAll() } },
                        onSelectAgent = {
                            selectedAgent = it
                            activePage = WindowsPage.CHAT
                        }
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
                                    placeholder = { Text("Describe UI or redesign selected elements...", fontSize = 11.sp) },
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
                                                    }.onFailure { aiError = it.message }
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
                                Text(aiError ?: "", color = Color(0xFFF87171), fontSize = 11.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                            }
                            DesignCanvasDesktopScreen(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                viewModel = designViewModel
                            )
                        }
                    }
                    WindowsPage.RUN -> WindowsTerminalPage(
                        workspaceDir = workspaceDir,
                        palette = palette,
                        onChangeDir = { workspaceDir = it }
                    )
                    WindowsPage.FILES -> WindowsFilesPage(
                        currentDir = workspaceDir,
                        palette = palette,
                        onChangeDir = { workspaceDir = it }
                    )
                    WindowsPage.NOTES -> WindowsNotesPage(palette = palette)
                    WindowsPage.RECENT -> WindowsSavedCanvasesPage(
                        designViewModel = designViewModel,
                        palette = palette,
                        onOpenCanvas = { activePage = WindowsPage.DESIGN }
                    )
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
                    WindowsPage.CONNECTIONS -> Box(modifier = Modifier.fillMaxSize()) {
                        originalContent()
                    }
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

    Box(modifier = Modifier.fillMaxSize().background(palette.bg), contentAlignment = Alignment.Center) {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.width(540.dp).border(1.dp, palette.border, RoundedCornerShape(24.dp)).padding(28.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Welcome to AntiGem", color = palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Android-parity setup for Windows — pick your theme and AI provider (or use local CLI agents like Claude Code, Codex, OpenCode, Ollama).", color = palette.textSecondary, fontSize = 13.sp)
                Text("Theme", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("DARK" to "Dark", "PITCH" to "Pitch Black").forEach { (id, label) ->
                        OutlinedButton(
                            onClick = { themeMode = id },
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = if (themeMode == id) palette.accent.copy(alpha = 0.25f) else Color.Transparent)
                        ) { Text(label, color = palette.textPrimary, fontSize = 12.sp) }
                    }
                }
                Text("Default Cloud AI Provider", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiProvider.entries.forEach { p ->
                        OutlinedButton(
                            onClick = { provider = p; baseUrl = p.defaultBaseUrl; model = p.defaultModel },
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = if (provider == p) palette.accent.copy(alpha = 0.25f) else Color.Transparent)
                        ) { Text(p.label, color = palette.textPrimary, fontSize = 11.sp) }
                    }
                }
                OutlinedTextField(value = apiKey, onValueChange = { apiKey = it }, label = { Text("API Key (optional)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it }, label = { Text("Base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onComplete(initialConfig.copy(themeMode = themeMode)) }) { Text("Skip for now", color = palette.textSecondary) }
                    Button(
                        onClick = { onComplete(initialConfig.copy(themeMode = themeMode, provider = provider, apiKey = apiKey, baseUrl = baseUrl, model = model)) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Finish Setup", color = Color.White) }
                }
            }
        }
    }
}

@Composable
private fun WindowsAgentsPage(
    statuses: List<HarnessStatus>,
    selectedAgent: HarnessAgent,
    palette: ShellPalette,
    onRefresh: () -> Unit,
    onSelectAgent: (HarnessAgent) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().background(palette.bg).padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Agent Harnesses", color = palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Runs locally installed Windows CLIs directly — no bridge needed.", color = palette.textSecondary, fontSize = 12.sp)
            }
            OutlinedButton(onClick = onRefresh) { Text("Rescan", color = palette.textPrimary, fontSize = 12.sp) }
        }

        val items = if (statuses.isEmpty()) HarnessAgent.entries.map { HarnessStatus(it, false, null) } else statuses
        items.forEach { st ->
            val isSelected = st.agent == selectedAgent
            Surface(
                color = palette.card,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, if (isSelected) palette.accent else palette.border, RoundedCornerShape(18.dp))
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(if (st.installed) Color(0xFF10B981).copy(alpha = 0.2f) else palette.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(st.agent.badge, color = if (st.installed) Color(0xFF34D399) else palette.textSecondary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(st.agent.displayName, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (st.installed) "Installed: ${st.path}" else "Not installed · ${st.agent.installHint}",
                            color = if (st.installed) Color(0xFF34D399) else palette.textSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { onSelectAgent(st.agent) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text(if (isSelected) "Active" else "Use in Chat", color = Color.White, fontSize = 11.sp) }
                }
            }
        }
    }
}

@Composable
private fun WindowsChatPage(
    config: WindowsAppConfig,
    selectedAgent: HarnessAgent,
    harnessStatuses: List<HarnessStatus>,
    workspaceDir: File,
    palette: ShellPalette,
    onSelectAgent: (HarnessAgent) -> Unit,
    onOpenDesign: () -> Unit,
    onOpenAgents: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var threads by remember { mutableStateOf(WindowsStorage.listChats()) }
    var activeChatId by remember { mutableStateOf(threads.firstOrNull()?.id ?: WindowsStorage.newChatId()) }
    val messages = remember(activeChatId) {
        mutableStateListOf<PersistedChatMessage>().apply {
            val loaded = WindowsStorage.loadChat(activeChatId)
            if (loaded.isEmpty()) add(PersistedChatMessage("assistant", "Agent: ${selectedAgent.displayName}. Ask anything, run a CLI agent, or switch to Design Canvas."))
            else addAll(loaded)
        }
    }
    var draft by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }

    val agentInstalled = harnessStatuses.find { it.agent == selectedAgent }?.installed == true

    Row(modifier = Modifier.fillMaxSize().background(palette.bg)) {
        Column(
            modifier = Modifier.width(196.dp).fillMaxHeight().background(palette.surface).border(1.dp, palette.border).padding(10.dp),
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (t.id == activeChatId) palette.accent.copy(alpha = 0.2f) else palette.card)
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

        Column(modifier = Modifier.weight(1f).fillMaxHeight().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HarnessAgent.entries.forEach { ag ->
                    val active = ag == selectedAgent
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) palette.accent else palette.card)
                            .clickable { onSelectAgent(ag) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(ag.displayName, color = if (active) Color.White else palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Spacer(Modifier.weight(1f))
                OutlinedButton(onClick = onOpenAgents, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Text("Agents", fontSize = 11.sp, color = palette.textPrimary)
                }
                Button(onClick = onOpenDesign, colors = ButtonDefaults.buttonColors(containerColor = palette.accent), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Text("Canvas", color = Color.White, fontSize = 11.sp)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(palette.surface).border(1.dp, palette.border, RoundedCornerShape(16.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages) { msg ->
                    val isUser = msg.role == "user"
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart) {
                        Surface(color = if (isUser) palette.accent else palette.card, shape = RoundedCornerShape(14.dp)) {
                            Text(msg.text, color = if (isUser) Color.White else palette.textPrimary, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Ask ${selectedAgent.displayName}...", color = palette.textSecondary) },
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
                                val res = if (agentInstalled && selectedAgent != HarnessAgent.ANTIGRAVITY) {
                                    WindowsCliRunner.runHarnessPrompt(selectedAgent, text, workspaceDir)
                                } else {
                                    WindowsAiClient.chat(config, messages.toList())
                                }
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
                ) { Text(if (sending) "..." else "Send", color = Color.White) }
            }
        }
    }
}

@Composable
private fun WindowsTerminalPage(
    workspaceDir: File,
    palette: ShellPalette,
    onChangeDir: (File) -> Unit
) {
    val scope = rememberCoroutineScope()
    var cmd by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("PowerShell ready in ${workspaceDir.absolutePath}\n") }
    var busy by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(palette.bg).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Run / Terminal", color = palette.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("Directory: ${workspaceDir.absolutePath}", color = palette.textSecondary, fontSize = 11.sp)
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF0A0C10)).border(1.dp, palette.border, RoundedCornerShape(14.dp)).padding(12.dp).verticalScroll(rememberScrollState())
        ) {
            Text(output, color = Color(0xFFE2E8F0), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = cmd,
                onValueChange = { cmd = it },
                placeholder = { Text("Enter PowerShell command (e.g. git status, dir, claude --version)...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                enabled = !busy,
                onClick = {
                    val c = cmd.trim()
                    if (c.isNotEmpty()) {
                        if (c.startsWith("cd ")) {
                            val target = File(c.removePrefix("cd ").trim().trim('"'))
                            val resolved = if (target.isAbsolute) target else File(workspaceDir, target.path)
                            if (resolved.exists() && resolved.isDirectory) {
                                onChangeDir(resolved.canonicalFile)
                                output += "\n> $c\nChanged to ${resolved.canonicalPath}\n"
                            } else {
                                output += "\n> $c\nDirectory not found.\n"
                            }
                            cmd = ""
                        } else {
                            busy = true
                            cmd = ""
                            scope.launch {
                                val res = WindowsCliRunner.runShellCommand(c, workspaceDir)
                                output += "\n> $c\n${res.getOrElse { "Error: ${it.message}" }}\n"
                                busy = false
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                shape = RoundedCornerShape(10.dp)
            ) { Text(if (busy) "Running..." else "Run", color = Color.White) }
        }
    }
}

@Composable
private fun WindowsFilesPage(
    currentDir: File,
    palette: ShellPalette,
    onChangeDir: (File) -> Unit
) {
    val entries = remember(currentDir) { WindowsFilesHelper.listDir(currentDir) }
    var selectedFile by remember { mutableStateOf<File?>(null) }
    var fileText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }

    Row(modifier = Modifier.fillMaxSize().background(palette.bg)) {
        Column(modifier = Modifier.width(290.dp).fillMaxHeight().background(palette.surface).border(1.dp, palette.border).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Files", color = palette.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = { currentDir.parentFile?.let(onChangeDir) }) { Text("↑ Up", color = palette.accent, fontSize = 11.sp) }
            }
            Text(currentDir.absolutePath, color = palette.textSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                items(entries, key = { it.absolutePath }) { f ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selectedFile == f) palette.accent.copy(alpha = 0.22f) else palette.card)
                            .clickable {
                                if (f.isDirectory) {
                                    onChangeDir(f)
                                    selectedFile = null
                                } else {
                                    selectedFile = f
                                    fileText = WindowsFilesHelper.readTextSafe(f)
                                    status = null
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (f.isDirectory) "[DIR]" else "[FILE]", color = if (f.isDirectory) palette.accent else palette.textSecondary, fontSize = 9.sp, modifier = Modifier.padding(end = 6.dp))
                        Text(f.name, color = palette.textPrimary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        Column(modifier = Modifier.weight(1f).fillMaxHeight().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(selectedFile?.name ?: "Select a file to view / edit", color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                if (selectedFile != null) {
                    Button(
                        onClick = {
                            val res = WindowsFilesHelper.writeTextSafe(selectedFile!!, fileText)
                            status = if (res.isSuccess) "Saved" else "Save failed"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("Save", color = Color.White, fontSize = 12.sp) }
                }
            }
            if (status != null) Text(status ?: "", color = Color(0xFF34D399), fontSize = 11.sp)
            OutlinedTextField(
                value = fileText,
                onValueChange = { fileText = it },
                enabled = selectedFile != null,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
}

@Composable
private fun WindowsPagesOverview(
    palette: ShellPalette,
    nodeCount: Int,
    canvasCount: Int,
    installedAgents: Int,
    onNavigate: (WindowsPage) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(palette.bg).padding(24.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Pages", color = palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Full Android AntiGem workflow running natively on Windows.", color = palette.textSecondary, fontSize = 13.sp)
        PageCard("Chat", "Multi-thread AI chat with agent switcher", "Open", palette) { onNavigate(WindowsPage.CHAT) }
        PageCard("Agents", "$installedAgents local CLI harnesses detected (Claude Code, OpenCode, Codex, Ollama)", "Manage", palette) { onNavigate(WindowsPage.AGENTS) }
        PageCard("Design Canvas", "$nodeCount elements · AI Generate + Figma shortcuts", "Open", palette) { onNavigate(WindowsPage.DESIGN) }
        PageCard("Run / Terminal", "Built-in Windows PowerShell runner", "Open", palette) { onNavigate(WindowsPage.RUN) }
        PageCard("Files", "Local workspace browser & text/code editor", "Open", palette) { onNavigate(WindowsPage.FILES) }
        PageCard("Notes", "Auto-saved local notes", "Open", palette) { onNavigate(WindowsPage.NOTES) }
        PageCard("Saved Canvases", "$canvasCount saved boards", "Browse", palette) { onNavigate(WindowsPage.RECENT) }
        PageCard("Settings", "AI keys, theme, grid & setup wizard", "Open", palette) { onNavigate(WindowsPage.SETTINGS) }
    }
}

@Composable
private fun WindowsSavedCanvasesPage(designViewModel: DesignCanvasViewModel, palette: ShellPalette, onOpenCanvas: () -> Unit) {
    val state by designViewModel.state.collectAsState()
    Column(modifier = Modifier.fillMaxSize().background(palette.bg).padding(24.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Saved Canvases", color = palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Button(onClick = { designViewModel.newCanvas(); onOpenCanvas() }, colors = ButtonDefaults.buttonColors(containerColor = palette.accent), shape = RoundedCornerShape(12.dp)) {
                Text("+ New Canvas", color = Color.White, fontSize = 12.sp)
            }
        }
        if (state.recentProjects.isEmpty()) Text("No saved canvases yet. Open Design Canvas and click Save (Ctrl+S).", color = palette.textSecondary, fontSize = 13.sp)
        else state.recentProjects.forEach { proj ->
            PageCard(proj.name, proj.filePath, "Open", palette) {
                designViewModel.loadProjectLocally(proj.filePath)
                onOpenCanvas()
            }
        }
    }
}

@Composable
private fun WindowsNotesPage(palette: ShellPalette) {
    var notes by remember { mutableStateOf(WindowsStorage.loadNotes()) }
    Column(modifier = Modifier.fillMaxSize().background(palette.bg).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Notes", color = palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Button(onClick = { WindowsStorage.saveNotes(notes) }, colors = ButtonDefaults.buttonColors(containerColor = palette.accent), shape = RoundedCornerShape(12.dp)) {
                Text("Save Notes", color = Color.White, fontSize = 12.sp)
            }
        }
        OutlinedTextField(value = notes, onValueChange = { notes = it; WindowsStorage.saveNotes(it) }, placeholder = { Text("Write notes, prompts, or specs...") }, modifier = Modifier.weight(1f).fillMaxWidth(), shape = RoundedCornerShape(16.dp))
    }
}

@Composable
private fun PageCard(title: String, subtitle: String, actionLabel: String, palette: ShellPalette, onClick: () -> Unit) {
    Surface(color = palette.card, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().border(1.dp, palette.border, RoundedCornerShape(18.dp)).clickable(onClick = onClick)) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = palette.textSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(12.dp))
            Button(onClick = onClick, colors = ButtonDefaults.buttonColors(containerColor = palette.accent), shape = RoundedCornerShape(10.dp)) {
                Text(actionLabel, color = Color.White, fontSize = 11.sp)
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

    Column(modifier = Modifier.fillMaxSize().background(palette.bg).padding(24.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Settings", color = palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Surface(color = palette.card, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().border(1.dp, palette.border, RoundedCornerShape(18.dp)).padding(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("AI Provider & Credentials", color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiProvider.entries.forEach { p ->
                        OutlinedButton(
                            onClick = { provider = p; baseUrl = p.defaultBaseUrl; model = p.defaultModel },
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = if (provider == p) palette.accent.copy(alpha = 0.25f) else Color.Transparent)
                        ) { Text(p.label, color = palette.textPrimary, fontSize = 11.sp) }
                    }
                }
                OutlinedTextField(value = apiKey, onValueChange = { apiKey = it }, label = { Text("API Key") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it }, label = { Text("Base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(onClick = { onSaveConfig(config.copy(provider = provider, apiKey = apiKey, baseUrl = baseUrl, model = model)) }, colors = ButtonDefaults.buttonColors(containerColor = palette.accent), shape = RoundedCornerShape(12.dp)) {
                    Text("Save AI Settings", color = Color.White, fontSize = 12.sp)
                }
            }
        }
        PageCard("Figma Pixel Grid", if (gridEnabled) "Visible" else "Hidden", "Toggle", palette, onToggleGrid)
        PageCard("Snap to Grid (8px)", if (snapEnabled) "Enabled" else "Freeform", "Toggle", palette, onToggleSnap)
        PageCard("Re-run Setup Wizard", "Theme & AI provider onboarding", "Open", palette, onRunSetup)
        PageCard("Optional Bridge Connections", "Attach upstream AntiGem bridge", "Open", palette, onOpenConnections)
    }
}
