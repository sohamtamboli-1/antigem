package ai.antigem.desktop.design

import ai.antigem.ui.design.AlignOption
import ai.antigem.ui.design.DesignCanvasState
import ai.antigem.ui.design.DesignCanvasViewModel
import ai.antigem.ui.design.DesignCodeExporter
import ai.antigem.ui.design.DesignComment
import ai.antigem.ui.design.DesignNode
import ai.antigem.ui.design.DesignNodeType
import ai.antigem.ui.design.DesignPalettePresets
import ai.antigem.ui.design.DesignPoint
import ai.antigem.ui.design.DesignTemplates
import ai.antigem.ui.design.DesignThemeMode
import ai.antigem.ui.design.DesignTool
import ai.antigem.ui.design.DistributeOption
import ai.antigem.ui.design.ExportFormat
import ai.antigem.ui.design.LiveCallStatus
import ai.antigem.ui.design.parseHexColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private data class DesktopPalette(
    val bg: Color,
    val panel: Color,
    val card: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val gridMinor: Color,
    val gridMajor: Color
)

private fun paletteFor(mode: DesignThemeMode): DesktopPalette = when (mode) {
    DesignThemeMode.PITCH -> DesktopPalette(
        bg = Color(0xFF000000),
        panel = Color(0xFF09090B),
        card = Color(0xFF141417),
        border = Color(0xFF27272A),
        textPrimary = Color(0xFFF4F4F5),
        textSecondary = Color(0xFFA1A1AA),
        accent = Color(0xFF818CF8),
        gridMinor = Color(0xFF18181B),
        gridMajor = Color(0xFF27272A)
    )
    DesignThemeMode.DARK -> DesktopPalette(
        bg = Color(0xFF0E1015),
        panel = Color(0xFF151922),
        card = Color(0xFF1E2330),
        border = Color(0xFF2D3548),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFF94A3B8),
        accent = Color(0xFF6366F1),
        gridMinor = Color(0xFF181D28),
        gridMajor = Color(0xFF242B3A)
    )
}

@Composable
fun DesignCanvasDesktopScreen(
    modifier: Modifier = Modifier,
    viewModel: DesignCanvasViewModel = remember { DesignCanvasViewModel() }
) {
    val state by viewModel.state.collectAsState()
    val palette = paletteFor(state.themeMode)
    val clipboard = LocalClipboardManager.current
    val focusRequester = remember { FocusRequester() }

    var showExportDialog by remember { mutableStateOf(false) }
    var showAiImportDialog by remember { mutableStateOf(false) }
    var showRecentDialog by remember { mutableStateOf(false) }
    var showCommentDialog by remember { mutableStateOf(false) }
    var pendingCommentPos by remember { mutableStateOf(Offset(200f, 160f)) }
    var commentDraft by remember { mutableStateOf("") }
    var exportFormat by remember { mutableStateOf(ExportFormat.HTML) }
    var aiJsonDraft by remember { mutableStateOf("") }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val activeStroke = remember { mutableStateListOf<DesignPoint>() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    LaunchedEffect(state.statusMessage) {
        if (state.statusMessage != null) {
            statusBanner = state.statusMessage
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val mod = ev.isCtrlPressed || ev.isMetaPressed
                when {
                    mod && ev.isShiftPressed && ev.key == Key.Z -> { viewModel.redo(); true }
                    mod && ev.key == Key.Z -> { viewModel.undo(); true }
                    mod && ev.key == Key.Y -> { viewModel.redo(); true }
                    mod && ev.key == Key.D -> { viewModel.duplicateSelected(); true }
                    mod && ev.key == Key.A -> { viewModel.selectAll(); true }
                    mod && ev.isShiftPressed && ev.key == Key.G -> { viewModel.ungroupSelected(); true }
                    mod && ev.key == Key.G -> { viewModel.groupSelected(); true }
                    mod && ev.key == Key.S -> { viewModel.saveProjectLocally(); true }
                    ev.isShiftPressed && ev.key == Key.Zero -> { viewModel.resetViewport(); true }
                    ev.isShiftPressed && ev.key == Key.One -> { viewModel.resetViewport(); true }
                    ev.isShiftPressed && ev.key == Key.L -> { viewModel.selectTool(DesignTool.ARROW); true }
                    ev.key == Key.V -> { viewModel.selectTool(DesignTool.SELECT); true }
                    ev.key == Key.H -> { viewModel.selectTool(DesignTool.HAND); true }
                    ev.key == Key.F -> { viewModel.selectTool(DesignTool.FRAME); true }
                    ev.key == Key.R -> { viewModel.selectTool(DesignTool.RECTANGLE); true }
                    ev.key == Key.O -> { viewModel.selectTool(DesignTool.CIRCLE); true }
                    ev.key == Key.L -> { viewModel.selectTool(DesignTool.LINE); true }
                    ev.key == Key.T -> { viewModel.selectTool(DesignTool.TEXT); true }
                    ev.key == Key.P -> { viewModel.selectTool(DesignTool.PEN); true }
                    ev.key == Key.S -> { viewModel.selectTool(DesignTool.STICKY_NOTE); true }
                    ev.key == Key.I -> { viewModel.selectTool(DesignTool.IMAGE); true }
                    ev.key == Key.C -> { viewModel.selectTool(DesignTool.COMMENT); true }
                    ev.key == Key.B -> { viewModel.selectTool(DesignTool.BUTTON); true }
                    ev.key == Key.LeftBracket -> { state.selectedNodeId?.let { viewModel.sendToBack(it) }; true }
                    ev.key == Key.RightBracket -> { state.selectedNodeId?.let { viewModel.bringToFront(it) }; true }
                    ev.key == Key.Delete || ev.key == Key.Backspace -> {
                        if (state.selectedNodeIds.isNotEmpty()) {
                            viewModel.deleteSelected()
                            true
                        } else false
                    }
                    else -> false
                }
            }
    ) {
        DesktopTopBar(
            state = state,
            palette = palette,
            onUndo = { viewModel.undo() },
            onRedo = { viewModel.redo() },
            onZoomOut = { viewModel.updateZoom(state.zoom - 0.15f) },
            onZoomIn = { viewModel.updateZoom(state.zoom + 0.15f) },
            onResetView = { viewModel.resetViewport() },
            onToggleGrid = { viewModel.toggleGrid() },
            onToggleTheme = { viewModel.toggleTheme() },
            onTogglePreview = { viewModel.togglePreviewMode() },
            onToggleCall = { viewModel.startOrStopLocalCall() },
            onNewCanvas = { viewModel.newCanvas() },
            onSaveLocal = { viewModel.saveProjectLocally() },
            onOpenRecent = { viewModel.refreshRecentProjects(); showRecentDialog = true },
            onAiImport = { showAiImportDialog = true },
            onExport = { showExportDialog = true }
        )

        if (state.liveCall.status != LiveCallStatus.IDLE && !state.previewMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.accent.copy(alpha = 0.18f))
                    .border(1.dp, palette.accent.copy(alpha = 0.4f))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF10B981))
                )
                Text(
                    text = "Live Call · ${state.liveCall.lastCaption.ifBlank { "Ready for voice guidance" }}",
                    color = palette.textPrimary,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                TextButton(onClick = { viewModel.toggleLiveCallMute() }) {
                    Text(if (state.liveCall.isMuted) "Unmute" else "Mute", color = palette.textPrimary, fontSize = 12.sp)
                }
                TextButton(onClick = { viewModel.startOrStopLocalCall() }) {
                    Text("End", color = Color(0xFFF87171), fontSize = 12.sp)
                }
            }
        }

        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (!state.previewMode) {
                DesktopLayersSidebar(
                    state = state,
                    palette = palette,
                    onSelect = { id -> viewModel.selectNode(id) },
                    onMoveUp = { id -> viewModel.moveLayerUp(id) },
                    onMoveDown = { id -> viewModel.moveLayerDown(id) },
                    onToggleLock = { id -> viewModel.toggleLock(id) },
                    onToggleVisible = { id -> viewModel.toggleVisibility(id) },
                    onTemplate = { t -> viewModel.applyTemplate(t) },
                    onClear = { viewModel.clearCanvas() }
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(palette.bg)
                    .pointerInput(state.activeTool, state.zoom) {
                        detectTapGestures { offset ->
                            val worldX = (offset.x - state.panX) / state.zoom
                            val worldY = (offset.y - state.panY) / state.zoom
                            when (state.activeTool) {
                                DesignTool.SELECT, DesignTool.HAND -> viewModel.selectNode(null)
                                DesignTool.COMMENT -> {
                                    pendingCommentPos = Offset(worldX, worldY)
                                    commentDraft = ""
                                    showCommentDialog = true
                                }
                                DesignTool.PEN -> Unit
                                else -> viewModel.addNodeFromTool(state.activeTool, worldX, worldY)
                            }
                        }
                    }
                    .pointerInput(state.activeTool, state.zoom) {
                        detectDragGestures(
                            onDragStart = { start ->
                                if (state.activeTool == DesignTool.PEN) {
                                    activeStroke.clear()
                                    activeStroke.add(
                                        DesignPoint(
                                            (start.x - state.panX) / state.zoom,
                                            (start.y - state.panY) / state.zoom
                                        )
                                    )
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                if (state.activeTool == DesignTool.PEN) {
                                    val pt = DesignPoint(
                                        (change.position.x - state.panX) / state.zoom,
                                        (change.position.y - state.panY) / state.zoom
                                    )
                                    activeStroke.add(pt)
                                } else if (state.activeTool == DesignTool.HAND) {
                                    viewModel.updatePan(dragAmount.x, dragAmount.y)
                                }
                            },
                            onDragEnd = {
                                if (state.activeTool == DesignTool.PEN && activeStroke.size > 1) {
                                    viewModel.addFreehandStroke(activeStroke.toList())
                                    activeStroke.clear()
                                }
                            }
                        )
                    }
            ) {
                if (state.showGrid) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val minor = (state.gridSize * 2f * state.zoom).coerceAtLeast(10f)
                        val major = minor * 5f
                        var x = state.panX % minor
                        while (x < size.width) {
                            drawLine(palette.gridMinor, Offset(x, 0f), Offset(x, size.height), 1f)
                            x += minor
                        }
                        var y = state.panY % minor
                        while (y < size.height) {
                            drawLine(palette.gridMinor, Offset(0f, y), Offset(size.width, y), 1f)
                            y += minor
                        }
                        var mx = state.panX % major
                        while (mx < size.width) {
                            drawLine(palette.gridMajor, Offset(mx, 0f), Offset(mx, size.height), 1f)
                            mx += major
                        }
                        var my = state.panY % major
                        while (my < size.height) {
                            drawLine(palette.gridMajor, Offset(0f, my), Offset(size.width, my), 1f)
                            my += major
                        }
                    }
                }

                // Render design nodes
                state.nodes.filter { it.isVisible }.forEach { node ->
                    val isSelected = node.id in state.selectedNodeIds
                    DesktopNodeView(
                        node = node,
                        isSelected = isSelected && !state.previewMode,
                        zoom = state.zoom,
                        panX = state.panX,
                        panY = state.panY,
                        accentColor = palette.accent,
                        onSelect = { additive -> viewModel.selectNode(node.id, additive) },
                        onDrag = { dx, dy -> viewModel.moveNode(node.id, dx / state.zoom, dy / state.zoom) },
                        onResize = { dw, dh ->
                            viewModel.resizeNode(node.id, node.width + dw / state.zoom, node.height + dh / state.zoom)
                        }
                    )
                }

                // Render live freehand pen stroke
                if (activeStroke.size > 1) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val path = Path().apply {
                            val first = activeStroke.first()
                            moveTo(first.x * state.zoom + state.panX, first.y * state.zoom + state.panY)
                            activeStroke.drop(1).forEach { p ->
                                lineTo(p.x * state.zoom + state.panX, p.y * state.zoom + state.panY)
                            }
                        }
                        drawPath(
                            path = path,
                            color = Color(0xFF38BDF8),
                            style = Stroke(width = 3f * state.zoom, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }

                // Render pinned review comments
                if (!state.previewMode) {
                    state.comments.forEachIndexed { index, comment ->
                        val sx = (comment.x * state.zoom + state.panX).roundToInt()
                        val sy = (comment.y * state.zoom + state.panY).roundToInt()
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(sx, sy) }
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (comment.resolved) Color(0xFF10B981) else palette.accent)
                                .border(2.dp, Color.White, CircleShape)
                                .clickable { viewModel.focusComment(comment.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${index + 1}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Floating bottom toolbar
                    DesktopFloatingToolbar(
                        activeTool = state.activeTool,
                        palette = palette,
                        onSelectTool = { viewModel.selectTool(it) },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                    )
                }

                if (statusBanner != null) {
                    Surface(
                        color = palette.card,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    ) {
                        Text(
                            text = statusBanner ?: "",
                            color = palette.textPrimary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (!state.previewMode) {
                DesktopInspectorSidebar(
                    state = state,
                    palette = palette,
                    onUpdateText = { id, t -> viewModel.updateNodeText(id, t) },
                    onUpdateColor = { id, hex -> viewModel.updateNodeColor(id, hex) },
                    onUpdateOpacity = { id, op -> viewModel.updateNodeOpacity(id, op) },
                    onUpdateRadius = { id, r -> viewModel.updateNodeCornerRadius(id, r) },
                    onUpdateRotation = { id, deg -> viewModel.updateNodeRotation(id, deg) },
                    onDuplicate = { viewModel.duplicateSelected() },
                    onDelete = { viewModel.deleteSelected() },
                    onGroup = { viewModel.groupSelected() },
                    onUngroup = { viewModel.ungroupSelected() },
                    onBringFront = { state.selectedNodeId?.let { viewModel.bringToFront(it) } },
                    onSendBack = { state.selectedNodeId?.let { viewModel.sendToBack(it) } },
                    onAlign = { opt -> viewModel.alignSelected(opt) },
                    onDistribute = { opt -> viewModel.distributeSelected(opt) },
                    onQuickEdit = { preset -> viewModel.applyQuickEdit(preset) },
                    onResolveComment = { id -> viewModel.resolveComment(id) },
                    onDeleteComment = { id -> viewModel.deleteComment(id) }
                )
            }
        }
    }

    if (showExportDialog) {
        val code = DesignCodeExporter.export(exportFormat, state.nodes, state.comments, state.projectName)
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = palette.panel,
            title = { Text("Export Design (${exportFormat.label})", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExportFormat.entries.forEach { fmt ->
                            val selected = fmt == exportFormat
                            OutlinedButton(
                                onClick = { exportFormat = fmt },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selected) palette.accent.copy(alpha = 0.25f) else Color.Transparent
                                )
                            ) {
                                Text(fmt.label, fontSize = 12.sp, color = palette.textPrimary)
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.bg)
                            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                            .padding(10.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(code, color = palette.textPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    clipboard.setText(AnnotatedString(code))
                    statusBanner = "Copied ${exportFormat.label} to clipboard"
                    showExportDialog = false
                }) { Text("Copy Code") }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text("Close", color = palette.textSecondary) }
            }
        )
    }

    if (showAiImportDialog) {
        AlertDialog(
            onDismissRequest = { showAiImportDialog = false },
            containerColor = palette.panel,
            title = { Text("Import AI Editable JSON", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Paste JSON elements generated by AI to add editable shapes, cards, buttons, and text onto the canvas.",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = aiJsonDraft,
                        onValueChange = { aiJsonDraft = it },
                        placeholder = { Text("[{\"type\":\"BUTTON\",\"text\":\"Get Started\",\"x\":240,\"y\":220,\"width\":160,\"height\":48,\"fillHex\":\"#6366F1\"}]", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth().height(180.dp)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.importNodesFromJson(aiJsonDraft)
                    aiJsonDraft = ""
                    showAiImportDialog = false
                }) { Text("Add to Canvas") }
            },
            dismissButton = {
                TextButton(onClick = { showAiImportDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            }
        )
    }

    if (showRecentDialog) {
        AlertDialog(
            onDismissRequest = { showRecentDialog = false },
            containerColor = palette.panel,
            title = { Text("Recent Local Canvases", color = palette.textPrimary) },
            text = {
                if (state.recentProjects.isEmpty()) {
                    Text("No saved projects yet. Click Save to store this canvas locally.", color = palette.textSecondary, fontSize = 13.sp)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.recentProjects.forEach { proj ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.card)
                                    .clickable {
                                        viewModel.loadProjectLocally(proj.filePath)
                                        showRecentDialog = false
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(proj.name, color = palette.textPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                Text("Open", color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRecentDialog = false }) { Text("Close", color = palette.textSecondary) }
            }
        )
    }

    if (showCommentDialog) {
        AlertDialog(
            onDismissRequest = { showCommentDialog = false },
            containerColor = palette.panel,
            title = { Text("Add Pinned Comment", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = commentDraft,
                    onValueChange = { commentDraft = it },
                    placeholder = { Text("Write a review note...") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addComment(commentDraft, pendingCommentPos.x, pendingCommentPos.y, state.selectedNodeId)
                    showCommentDialog = false
                }) { Text("Pin") }
            },
            dismissButton = {
                TextButton(onClick = { showCommentDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            }
        )
    }
}

@Composable
private fun DesktopTopBar(
    state: DesignCanvasState,
    palette: DesktopPalette,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onResetView: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleTheme: () -> Unit,
    onTogglePreview: () -> Unit,
    onToggleCall: () -> Unit,
    onNewCanvas: () -> Unit,
    onSaveLocal: () -> Unit,
    onOpenRecent: () -> Unit,
    onAiImport: () -> Unit,
    onExport: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(palette.panel)
            .border(1.dp, palette.border)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(state.projectName, color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Spacer(Modifier.width(6.dp))
        TopChip("New", palette, onClick = onNewCanvas)
        TopChip("Open", palette, onClick = onOpenRecent)
        TopChip("Save", palette, onClick = onSaveLocal)
        Spacer(Modifier.weight(1f))
        TopChip("Undo", palette, enabled = state.canUndo, onClick = onUndo)
        TopChip("Redo", palette, enabled = state.canRedo, onClick = onRedo)
        TopChip("-", palette, onClick = onZoomOut)
        TopChip("${(state.zoom * 100).roundToInt()}%", palette, onClick = onResetView)
        TopChip("+", palette, onClick = onZoomIn)
        TopChip(if (state.showGrid) "Grid On" else "Grid Off", palette, onClick = onToggleGrid)
        TopChip(state.themeMode.label, palette, onClick = onToggleTheme)
        TopChip(if (state.previewMode) "Edit" else "Preview", palette, onClick = onTogglePreview)
        TopChip(if (state.liveCall.status == LiveCallStatus.IDLE) "Call" else "End Call", palette, active = state.liveCall.status != LiveCallStatus.IDLE, onClick = onToggleCall)
        TopChip("AI JSON", palette, onClick = onAiImport)
        Button(
            onClick = onExport,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
        ) {
            Text("Export", fontSize = 12.sp, color = Color.White)
        }
    }
}

@Composable
private fun TopChip(
    label: String,
    palette: DesktopPalette,
    enabled: Boolean = true,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) palette.accent.copy(alpha = 0.28f) else palette.card)
            .border(1.dp, if (active) palette.accent else palette.border, RoundedCornerShape(8.dp))
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun DesktopFloatingToolbar(
    activeTool: DesignTool,
    palette: DesktopPalette,
    onSelectTool: (DesignTool) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = palette.panel.copy(alpha = 0.96f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(1.dp, palette.border, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DesignTool.entries.forEach { tool ->
                val selected = tool == activeTool
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) palette.accent else Color.Transparent)
                        .clickable { onSelectTool(tool) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tool.label,
                        color = if (selected) Color.White else palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun DesktopNodeView(
    node: DesignNode,
    isSelected: Boolean,
    zoom: Float,
    panX: Float,
    panY: Float,
    accentColor: Color,
    onSelect: (Boolean) -> Unit,
    onDrag: (Float, Float) -> Unit,
    onResize: (Float, Float) -> Unit
) {
    val sx = (node.x * zoom + panX).roundToInt()
    val sy = (node.y * zoom + panY).roundToInt()
    val sw = (node.width * zoom).coerceAtLeast(8f)
    val sh = (node.height * zoom).coerceAtLeast(4f)
    val shape = if (node.type == DesignNodeType.CIRCLE) CircleShape else RoundedCornerShape((node.cornerRadius * zoom).dp)
    val fill = parseHexColor(node.fillHex, Color.Transparent)
    val stroke = parseHexColor(node.strokeHex, Color.Transparent)

    Box(
        modifier = Modifier
            .offset { IntOffset(sx, sy) }
            .width(sw.dp)
            .height(sh.dp)
            .rotate(node.rotation)
            .alpha(node.opacity)
            .clip(shape)
            .background(fill)
            .then(
                if (isSelected) Modifier.border(2.dp, accentColor, shape)
                else if (node.strokeWidth > 0f && node.type != DesignNodeType.PEN_STROKE) {
                    Modifier.border((node.strokeWidth * zoom).coerceAtLeast(1f).dp, stroke, shape)
                } else Modifier
            )
            .clickable { onSelect(false) }
            .pointerInput(node.id, node.isLocked) {
                if (!node.isLocked) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        onDrag(drag.x, drag.y)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (node.type == DesignNodeType.PEN_STROKE && node.pathPoints.size > 1) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = Path().apply {
                    val f = node.pathPoints.first()
                    moveTo(f.x * zoom, f.y * zoom)
                    node.pathPoints.drop(1).forEach { pt -> lineTo(pt.x * zoom, pt.y * zoom) }
                }
                drawPath(
                    path = p,
                    color = parseHexColor(node.strokeHex, Color(0xFF38BDF8)),
                    style = Stroke(width = (node.strokeWidth * zoom).coerceAtLeast(1.5f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        } else if (node.text.isNotBlank()) {
            Text(
                text = node.text,
                color = parseHexColor(node.textColorHex, Color.White),
                fontSize = (node.fontSize * zoom).coerceAtLeast(8f).sp,
                fontWeight = FontWeight(node.fontWeight.coerceIn(100, 900)),
                modifier = Modifier.padding(6.dp)
            )
        }

        if (isSelected && !node.isLocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(accentColor)
                    .border(1.5.dp, Color.White, CircleShape)
                    .pointerInput(node.id) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            onResize(drag.x, drag.y)
                        }
                    }
            )
        }
    }
}

@Composable
private fun DesktopLayersSidebar(
    state: DesignCanvasState,
    palette: DesktopPalette,
    onSelect: (String) -> Unit,
    onMoveUp: (String) -> Unit,
    onMoveDown: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onToggleVisible: (String) -> Unit,
    onTemplate: (ai.antigem.ui.design.DesignTemplate) -> Unit,
    onClear: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(230.dp)
            .fillMaxHeight()
            .background(palette.panel)
            .border(1.dp, palette.border)
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Layers (${state.nodes.size})", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            TextButton(onClick = onClear, contentPadding = PaddingValues(4.dp)) {
                Text("Clear", color = palette.textSecondary, fontSize = 11.sp)
            }
        }
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(state.nodes.reversed(), key = { it.id }) { node ->
                val selected = node.id in state.selectedNodeIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) palette.accent.copy(alpha = 0.22f) else palette.card)
                        .clickable { onSelect(node.id) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = node.name,
                        color = palette.textPrimary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text("↑", color = palette.textSecondary, fontSize = 11.sp, modifier = Modifier.clickable { onMoveUp(node.id) }.padding(horizontal = 3.dp))
                    Text("↓", color = palette.textSecondary, fontSize = 11.sp, modifier = Modifier.clickable { onMoveDown(node.id) }.padding(horizontal = 3.dp))
                    Text(if (node.isLocked) "L" else "U", color = palette.textSecondary, fontSize = 10.sp, modifier = Modifier.clickable { onToggleLock(node.id) }.padding(horizontal = 3.dp))
                    Text(if (node.isVisible) "O" else "-", color = palette.textSecondary, fontSize = 10.sp, modifier = Modifier.clickable { onToggleVisible(node.id) }.padding(horizontal = 3.dp))
                }
            }
        }
        HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 8.dp))
        Text("Templates", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            DesignTemplates.all.forEach { tpl ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.card)
                        .clickable { onTemplate(tpl) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(tpl.name, color = palette.textPrimary, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun DesktopInspectorSidebar(
    state: DesignCanvasState,
    palette: DesktopPalette,
    onUpdateText: (String, String) -> Unit,
    onUpdateColor: (String, String) -> Unit,
    onUpdateOpacity: (String, Float) -> Unit,
    onUpdateRadius: (String, Float) -> Unit,
    onUpdateRotation: (String, Float) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onGroup: () -> Unit,
    onUngroup: () -> Unit,
    onBringFront: () -> Unit,
    onSendBack: () -> Unit,
    onAlign: (AlignOption) -> Unit,
    onDistribute: (DistributeOption) -> Unit,
    onQuickEdit: (ai.antigem.ui.design.QuickEditPreset) -> Unit,
    onResolveComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit
) {
    val node = state.selectedNode
    Column(
        modifier = Modifier
            .width(260.dp)
            .fillMaxHeight()
            .background(palette.panel)
            .border(1.dp, palette.border)
            .padding(12.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Inspector", color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)

        if (node == null) {
            Text("Select any element on the canvas to edit color, size, opacity, rotation, or text.", color = palette.textSecondary, fontSize = 12.sp)
        } else {
            Text("${node.name} (${node.type.name})", color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TopChip("Dup", palette, onClick = onDuplicate)
                TopChip("Del", palette, onClick = onDelete)
                TopChip("Front", palette, onClick = onBringFront)
                TopChip("Back", palette, onClick = onSendBack)
            }
            if (state.selectedNodeIds.size >= 2 || node.groupId != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (state.selectedNodeIds.size >= 2) TopChip("Group", palette, onClick = onGroup)
                    if (node.groupId != null) TopChip("Ungroup", palette, onClick = onUngroup)
                }
            }

            OutlinedTextField(
                value = node.text,
                onValueChange = { onUpdateText(node.id, it) },
                label = { Text("Text", fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth()
            )

            Text("Fill Color", color = palette.textSecondary, fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                DesignPalettePresets.swatches.take(6).forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(hex))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                            .clickable { onUpdateColor(node.id, hex) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                DesignPalettePresets.swatches.drop(6).forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(hex))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                            .clickable { onUpdateColor(node.id, hex) }
                    )
                }
            }

            Text("Opacity ${(node.opacity * 100).roundToInt()}%", color = palette.textSecondary, fontSize = 11.sp)
            Slider(value = node.opacity, onValueChange = { onUpdateOpacity(node.id, it) }, valueRange = 0.1f..1f)

            Text("Radius ${node.cornerRadius.roundToInt()}px", color = palette.textSecondary, fontSize = 11.sp)
            Slider(value = node.cornerRadius.coerceIn(0f, 64f), onValueChange = { onUpdateRadius(node.id, it) }, valueRange = 0f..64f)

            Text("Rotation ${node.rotation.roundToInt()}°", color = palette.textSecondary, fontSize = 11.sp)
            Slider(value = node.rotation, onValueChange = { onUpdateRotation(node.id, it) }, valueRange = 0f..360f)

            Text("Align", color = palette.textSecondary, fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TopChip("L", palette) { onAlign(AlignOption.LEFT) }
                TopChip("CH", palette) { onAlign(AlignOption.CENTER_H) }
                TopChip("R", palette) { onAlign(AlignOption.RIGHT) }
                TopChip("T", palette) { onAlign(AlignOption.TOP) }
                TopChip("CV", palette) { onAlign(AlignOption.CENTER_V) }
                TopChip("B", palette) { onAlign(AlignOption.BOTTOM) }
            }
            if (state.selectedNodeIds.size >= 3) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TopChip("Dist H", palette) { onDistribute(DistributeOption.HORIZONTAL) }
                    TopChip("Dist V", palette) { onDistribute(DistributeOption.VERTICAL) }
                }
            }

            Text("AI Quick Redesign", color = palette.textSecondary, fontSize = 11.sp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DesignPalettePresets.quickEdits.forEach { preset ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.card)
                            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                            .clickable { onQuickEdit(preset) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(preset.label, color = palette.textPrimary, fontSize = 11.sp)
                    }
                }
            }
        }

        if (state.comments.isNotEmpty()) {
            HorizontalDivider(color = palette.border)
            Text("Comments (${state.unresolvedCommentsCount})", color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            state.comments.forEachIndexed { idx, c: DesignComment ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.card)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("#${idx + 1} ${c.text}", color = palette.textPrimary, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (c.resolved) "Reopen" else "Resolve", color = palette.accent, fontSize = 10.sp, modifier = Modifier.clickable { onResolveComment(c.id) })
                        Text("Delete", color = Color(0xFFF87171), fontSize = 10.sp, modifier = Modifier.clickable { onDeleteComment(c.id) })
                    }
                }
            }
        }
    }
}
