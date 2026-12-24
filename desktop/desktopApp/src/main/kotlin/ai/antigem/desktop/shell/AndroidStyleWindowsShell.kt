package ai.antigem.desktop.shell

import ai.antigem.desktop.design.DesignCanvasDesktopScreen
import ai.antigem.ui.design.DesignCanvasViewModel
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class WindowsPage(val label: String, val badge: String) {
    CHAT("Chat", "C"),
    PAGES("Pages", "P"),
    DESIGN("Design Canvas", "D"),
    CONNECTIONS("Connections", "B"),
    SETTINGS("Settings", "S")
}

private data class LocalChatMessage(
    val isUser: Boolean,
    val text: String
)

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
 * Android-style AntiGem Windows shell that opens immediately without blocking on a local bridge.
 * Keeps the existing upstream [DesktopShell] available via the Connections page.
 */
@Composable
internal fun AndroidStyleWindowsShell(
    originalContent: @Composable () -> Unit
) {
    val designViewModel = remember { DesignCanvasViewModel() }
    val designState by designViewModel.state.collectAsState()
    val palette = shellPaletteFor(designState.themeMode)
    var activePage by remember { mutableStateOf(WindowsPage.DESIGN) }

    val colorScheme = darkColorScheme(
        primary = palette.accent,
        background = palette.bg,
        surface = palette.surface,
        onBackground = palette.textPrimary,
        onSurface = palette.textPrimary
    )

    MaterialTheme(colorScheme = colorScheme) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bg)
        ) {
            // Android-style Pages navigation rail
            Column(
                modifier = Modifier
                    .width(210.dp)
                    .fillMaxHeight()
                    .background(palette.surface)
                    .border(1.dp, palette.border)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        Text("Windows Studio", color = palette.textSecondary, fontSize = 11.sp)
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
                            .padding(horizontal = 12.dp, vertical = 10.dp),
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
                        .clickable { designViewModel.toggleTheme() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Theme", color = palette.textSecondary, fontSize = 12.sp)
                        Text(designState.themeMode.label, color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Main content area
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                when (activePage) {
                    WindowsPage.CHAT -> WindowsChatPage(
                        palette = palette,
                        onOpenDesign = { activePage = WindowsPage.DESIGN },
                        onOpenConnections = { activePage = WindowsPage.CONNECTIONS }
                    )
                    WindowsPage.PAGES -> WindowsPagesOverview(
                        palette = palette,
                        canvasCount = designState.recentProjects.size,
                        nodeCount = designState.nodes.size,
                        onNavigate = { activePage = it }
                    )
                    WindowsPage.DESIGN -> DesignCanvasDesktopScreen(
                        modifier = Modifier.fillMaxSize(),
                        viewModel = designViewModel
                    )
                    WindowsPage.CONNECTIONS -> Box(modifier = Modifier.fillMaxSize()) {
                        originalContent()
                    }
                    WindowsPage.SETTINGS -> WindowsSettingsPage(
                        palette = palette,
                        themeLabel = designState.themeMode.label,
                        gridEnabled = designState.showGrid,
                        snapEnabled = designState.snapToGrid,
                        onToggleTheme = { designViewModel.toggleTheme() },
                        onToggleGrid = { designViewModel.toggleGrid() },
                        onToggleSnap = { designViewModel.toggleSnapToGrid() },
                        onOpenConnections = { activePage = WindowsPage.CONNECTIONS }
                    )
                }
            }
        }
    }
}

@Composable
private fun WindowsChatPage(
    palette: ShellPalette,
    onOpenDesign: () -> Unit,
    onOpenConnections: () -> Unit
) {
    val messages = remember {
        mutableStateListOf(
            LocalChatMessage(
                isUser = false,
                text = "Welcome to AntiGem Windows. Use Design Canvas right away offline, or attach a local bridge in Connections for live agent chats."
            )
        )
    }
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Chat", color = palette.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Android-style workspace ready offline", color = palette.textSecondary, fontSize = 12.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onOpenDesign,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Open Canvas", color = Color.White, fontSize = 12.sp) }
                Button(
                    onClick = onOpenConnections,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.card),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Bridge Setup", color = palette.textPrimary, fontSize = 12.sp) }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.surface)
                .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages) { msg ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Surface(
                        color = if (msg.isUser) palette.accent else palette.card,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            msg.text,
                            color = if (msg.isUser) Color.White else palette.textPrimary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Ask or type a design note...", color = palette.textSecondary) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            )
            Button(
                onClick = {
                    val text = draft.trim()
                    if (text.isNotEmpty()) {
                        messages.add(LocalChatMessage(true, text))
                        messages.add(
                            LocalChatMessage(
                                false,
                                "Local note saved in session. To run live AI models, connect a local bridge in Connections — or switch to Design Canvas to build editable UI directly."
                            )
                        )
                        draft = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Text("Send", color = Color.White, fontSize = 13.sp)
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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Pages", color = palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Same workflow as AntiGem Android — jump directly into any workspace.", color = palette.textSecondary, fontSize = 13.sp)

        PageCard("Design Canvas", "$nodeCount elements on active board · $canvasCount saved locally", "Open", palette) {
            onNavigate(WindowsPage.DESIGN)
        }
        PageCard("Chat", "Local workspace chat and quick handoff to Design Canvas", "Open", palette) {
            onNavigate(WindowsPage.CHAT)
        }
        PageCard("Connections (Bridge)", "Optional: attach to a running AntiGem 3.0.0-beta.5 bridge or verified peer", "Configure", palette) {
            onNavigate(WindowsPage.CONNECTIONS)
        }
        PageCard("Settings", "Dark / Pitch theme, pixel grid, snap-to-grid defaults", "Open", palette) {
            onNavigate(WindowsPage.SETTINGS)
        }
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
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = palette.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = palette.textSecondary, fontSize = 12.sp)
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
    palette: ShellPalette,
    themeLabel: String,
    gridEnabled: Boolean,
    snapEnabled: Boolean,
    onToggleTheme: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleSnap: () -> Unit,
    onOpenConnections: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Settings", color = palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        PageCard("Appearance Theme", "Current: $themeLabel (switch between Dark and Pitch Black)", "Toggle", palette, onToggleTheme)
        PageCard("Figma Pixel Grid", if (gridEnabled) "Visible on canvas" else "Hidden on canvas", "Toggle", palette, onToggleGrid)
        PageCard("Snap to Grid (8px)", if (snapEnabled) "Enabled for shapes & frames" else "Freeform placement", "Toggle", palette, onToggleSnap)
        PageCard("Local Bridge Connections", "Attach AntiGem Desktop to a live bridge or peer", "Open", palette, onOpenConnections)
    }
}
