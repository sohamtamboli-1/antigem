package ai.antigem.desktop.design

import ai.antigem.ui.design.AiDesignAction
import ai.antigem.ui.design.AlignAction
import ai.antigem.ui.design.CanvasThemeMode
import ai.antigem.ui.design.DesignCanvasState
import ai.antigem.ui.design.DesignCanvasViewModel
import ai.antigem.ui.design.DesignCodeExporter
import ai.antigem.ui.design.DesignComment
import ai.antigem.ui.design.DesignNode
import ai.antigem.ui.design.DesignNodeType
import ai.antigem.ui.design.DesignPalettePresets
import ai.antigem.ui.design.DesignTemplate
import ai.antigem.ui.design.DesignTemplates
import ai.antigem.ui.design.DesignTool
import ai.antigem.ui.design.DevicePreset
import ai.antigem.ui.design.DistributeAction
import ai.antigem.ui.design.ExportFormat
import ai.antigem.ui.design.LiveCallUiState
import ai.antigem.ui.design.QuickEditPreset
import ai.antigem.ui.design.parseHexColor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Redo
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed as pointerCtrlPressed
import androidx.compose.ui.input.pointer.isShiftPressed as pointerShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import kotlin.math.roundToInt

private val AccentTerracotta = Color(0xFFE88B4D)
private val SuccessGreen = Color(0xFF10B981)
private val DangerRed = Color(0xFFEF4444)
private val TextPrimary = Color(0xFFF5F2EC)
private val TextMuted = Color(0xFFA8A29E)

private enum class LeftTab(val label: String) { LAYERS("Layers"), INSERT("Insert"), PROJECTS("Projects") }
private enum class RightTab(val label: String) { INSPECT("Style"), AI("AI / Edit"), COMMENTS("Notes"), CODE("Export") }

/**
 * Full Figma-style Windows 10/11 Design Canvas with:
 * - Figma pixel grid (major/minor lines) + Dark/Pitch theme support
 * - Multi-select (Shift+Click), Group/Ungroup (Ctrl+G / Ctrl+Shift+G), Rotate, Resize
 * - Freehand Pen tool, Shapes (Rect, Circle, Line, Arrow), Sticky Notes, Images, Frames
 * - All Figma keyboard shortcuts (V, H, F, R, O, L, Shift+L, T, P, S, I, C, Ctrl+Z/Y/D/A/G/[, ], Shift+0/1)
 * - Mouse wheel pan (Shift+Wheel horizontal, Ctrl+Wheel zoom)
 * - Local Save / Open Recent / New Canvas + AI editable JSON import
 */
@Composable
fun DesignCanvasDesktopScreen(
    modifier: Modifier = Modifier,
    viewModel: DesignCanvasViewModel = remember { DesignCanvasViewModel() },
    onAskAi: ((String) -> Unit)? = null,
    onOpenInIde: ((filename: String, content: String) -> Unit)? = null,
    onStartLiveCall: (() -> Unit)? = null,
    onEndLiveCall: (() -> Unit)? = null
) {
    val state by viewModel.state.collectAsState()
    val isPitch = state.themeMode == CanvasThemeMode.PITCH
    val canvasBg = if (isPitch) Color(0xFF000000) else Color(0xFF141414)
    val panelBg = if (isPitch) Color(0xFF0A0A0A) else Color(0xFF1E1E1E)
    val panelBorder = if (isPitch) Color(0xFF222222) else Color(0xFF333333)
    val panelElevated = if (isPitch) Color(0xFF141414) else Color(0xFF262626)

    var leftTab by remember { mutableStateOf(LeftTab.LAYERS) }
    var rightTab by remember { mutableStateOf(RightTab.INSPECT) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var pendingCommentPin by remember { mutableStateOf<Offset?>(null) }
    var commentDraft by remember { mutableStateOf("") }
    var isShiftHeld by remember { mutableStateOf(false) }
    var isSpacePanHeld by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    fun notify(msg: String) { statusMessage = msg }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(canvasBg)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                isShiftHeld = event.isShiftPressed
                if (event.key == Key.Spacebar) {
                    isSpacePanHeld = event.type == KeyEventType.KeyDown
                    return@onPreviewKeyEvent false
                }
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when {
                    // Undo / Redo
                    event.isCtrlPressed && event.isShiftPressed && event.key == Key.Z -> { viewModel.redo(); true }
                    event.isCtrlPressed && event.key == Key.Z -> { viewModel.undo(); true }
                    event.isCtrlPressed && event.key == Key.Y -> { viewModel.redo(); true }
                    // Group / Ungroup / Select All / Duplicate / Delete / Save / Grid
                    event.isCtrlPressed && event.isShiftPressed && event.key == Key.G -> { viewModel.ungroupSelected(); notify("Ungrouped"); true }
                    event.isCtrlPressed && event.key == Key.G -> { viewModel.groupSelected(); notify("Grouped"); true }
                    event.isCtrlPressed && event.key == Key.D -> { viewModel.duplicateSelected(); notify("Duplicated"); true }
                    event.isCtrlPressed && event.key == Key.A -> { viewModel.selectAll(); true }
                    event.isCtrlPressed && event.key == Key.S -> { notify(if (viewModel.saveProjectLocally()) "Project saved" else "Save failed"); true }
                    event.isCtrlPressed && event.key == Key.Equals -> { viewModel.updateZoom(state.zoom + 0.15f); true }
                    event.isCtrlPressed && event.key == Key.Minus -> { viewModel.updateZoom(state.zoom - 0.15f); true }
                    event.isCtrlPressed && event.key == Key.Zero -> { viewModel.zoomTo100(); true }
                    // Layer ordering [ / ]
                    event.key == Key.RightBracket && !event.isCtrlPressed -> { viewModel.bringToFront(); true }
                    event.key == Key.LeftBracket && !event.isCtrlPressed -> { viewModel.sendToBack(); true }
                    event.key == Key.Delete -> { if (state.selectedNodeIds.isNotEmpty()) { viewModel.deleteSelected(); notify("Deleted"); true } else false }
                    event.key == Key.Escape -> { viewModel.selectNode(null); viewModel.selectTool(DesignTool.SELECT); true }
                    // Figma single-key tool shortcuts (when no Ctrl modifier)
                    !event.isCtrlPressed && event.isShiftPressed && event.key == Key.Zero -> { viewModel.zoomTo100(); true }
                    !event.isCtrlPressed && event.isShiftPressed && event.key == Key.One -> { viewModel.resetViewport(); true }
                    !event.isCtrlPressed && event.isShiftPressed && event.key == Key.L -> { viewModel.addNodeFromTool(DesignTool.ARROW); notify("Added Arrow"); true }
                    !event.isCtrlPressed && event.key == Key.V -> { viewModel.selectTool(DesignTool.SELECT); true }
                    !event.isCtrlPressed && event.key == Key.H -> { viewModel.selectTool(DesignTool.PAN); true }
                    !event.isCtrlPressed && event.key == Key.P -> { viewModel.selectTool(DesignTool.PEN); notify("Pen tool active"); true }
                    !event.isCtrlPressed && event.key == Key.C -> { viewModel.selectTool(DesignTool.COMMENT); true }
                    !event.isCtrlPressed && event.key == Key.F -> { viewModel.addNodeFromTool(DesignTool.FRAME); true }
                    !event.isCtrlPressed && event.key == Key.R -> { viewModel.addNodeFromTool(DesignTool.RECTANGLE); true }
                    !event.isCtrlPressed && event.key == Key.O -> { viewModel.addNodeFromTool(DesignTool.CIRCLE); true }
                    !event.isCtrlPressed && event.key == Key.L -> { viewModel.addNodeFromTool(DesignTool.LINE); true }
                    !event.isCtrlPressed && event.key == Key.T -> { viewModel.addNodeFromTool(DesignTool.TEXT); true }
                    !event.isCtrlPressed && event.key == Key.S -> { viewModel.addNodeFromTool(DesignTool.STICKY); true }
                    !event.isCtrlPressed && event.key == Key.I -> { viewModel.addNodeFromTool(DesignTool.IMAGE); true }
                    else -> false
                }
            }
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(panelBg)
                .border(1.dp, panelBorder)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(state.projectName, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(150.dp))
            IconButton(onClick = { viewModel.newCanvas(); notify("New canvas ready") }, modifier = Modifier.size(30.dp)) { Icon(Icons.Outlined.Add, "New", tint = TextMuted, modifier = Modifier.size(17.dp)) }
            IconButton(onClick = { notify(if (viewModel.saveProjectLocally()) "Saved locally" else "Save failed") }, modifier = Modifier.size(30.dp)) { Icon(Icons.Outlined.Save, "Save", tint = TextMuted, modifier = Modifier.size(17.dp)) }
            IconButton(onClick = viewModel::undo, enabled = state.canUndo, modifier = Modifier.size(30.dp)) { Icon(Icons.Outlined.Undo, "Undo", tint = if (state.canUndo) TextPrimary else TextMuted.copy(0.35f), modifier = Modifier.size(17.dp)) }
            IconButton(onClick = viewModel::redo, enabled = state.canRedo, modifier = Modifier.size(30.dp)) { Icon(Icons.Outlined.Redo, "Redo", tint = if (state.canRedo) TextPrimary else TextMuted.copy(0.35f), modifier = Modifier.size(17.dp)) }
            TextButton(onClick = { viewModel.updateZoom(state.zoom - 0.15f) }, contentPadding = PaddingValues(horizontal = 4.dp)) { Text("-", color = TextMuted) }
            Text("${(state.zoom * 100).roundToInt()}%", color = TextPrimary, fontSize = 11.sp, modifier = Modifier.clickable { viewModel.zoomTo100() }.padding(horizontal = 4.dp))
            TextButton(onClick = { viewModel.updateZoom(state.zoom + 0.15f) }, contentPadding = PaddingValues(horizontal = 4.dp)) { Text("+", color = TextMuted) }
            IconButton(onClick = viewModel::toggleGrid, modifier = Modifier.size(30.dp)) { Icon(Icons.Outlined.GridOn, "Grid", tint = if (state.showGrid) AccentTerracotta else TextMuted, modifier = Modifier.size(17.dp)) }
            TextButton(onClick = viewModel::toggleThemeMode, contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text(state.themeMode.label, color = TextMuted, fontSize = 11.sp)
            }
            Spacer(Modifier.weight(1f))
            if (statusMessage != null) Text(statusMessage!!, color = AccentTerracotta, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            OutlinedButton(onClick = viewModel::togglePreviewMode, contentPadding = PaddingValues(horizontal = 8.dp), modifier = Modifier.height(30.dp)) {
                Icon(if (state.previewMode) Icons.Outlined.Edit else Icons.Outlined.PlayArrow, null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (state.previewMode) "Edit" else "Preview", fontSize = 11.sp)
            }
            OutlinedButton(onClick = { viewModel.startOrStopLocalCall(onStartLiveCall, onEndLiveCall) }, contentPadding = PaddingValues(horizontal = 8.dp), modifier = Modifier.height(30.dp)) {
                Icon(if (state.liveCall.active) Icons.Outlined.CallEnd else Icons.Outlined.Call, null, tint = if (state.liveCall.active) SuccessGreen else AccentTerracotta, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (state.liveCall.active) "End" else "Call", fontSize = 11.sp)
            }
            Button(
                onClick = { rightTab = RightTab.CODE },
                colors = ButtonDefaults.buttonColors(containerColor = AccentTerracotta, contentColor = Color(0xFF1A1A1A)),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.height(30.dp)
            ) { Text("Export", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
        }

        // Live Agent Call Bar
        AnimatedVisibility(visible = state.liveCall.active && !state.previewMode) {
            DesktopLiveCallBar(
                liveCall = state.liveCall,
                selectedLabel = if (state.selectedNodeIds.size > 1) "${state.selectedNodeIds.size} items" else state.selectedNode?.name,
                onToggleMute = viewModel::toggleLiveCallMute,
                onSendContext = {
                    val prompt = state.selectedNode?.let { DesignCodeExporter.buildTargetedEditPrompt(it, "Discuss live edits") }
                        ?: DesignCodeExporter.buildAiRefinementPrompt(state.nodes, state.comments)
                    if (onAskAi != null) onAskAi(prompt) else copySystemClipboard(prompt)
                    viewModel.pushLiveCallCaption("Shared context with live agent.")
                },
                onEnd = { viewModel.startOrStopLocalCall(onStartLiveCall, onEndLiveCall) }
            )
        }

        Row(Modifier.weight(1f).fillMaxWidth()) {
            // Left Sidebar
            if (!state.previewMode) {
                Column(Modifier.width(240.dp).fillMaxHeight().background(panelBg).border(1.dp, panelBorder)) {
                    TabStrip(LeftTab.entries.map { it.label }, leftTab.ordinal) { leftTab = LeftTab.entries[it] }
                    HorizontalDivider(color = panelBorder)
                    when (leftTab) {
                        LeftTab.LAYERS -> LayersPane(state, viewModel, panelElevated)
                        LeftTab.INSERT -> InsertPane(panelElevated) { tool ->
                            if (tool == DesignTool.PEN || tool == DesignTool.COMMENT || tool == DesignTool.SELECT || tool == DesignTool.PAN) {
                                viewModel.selectTool(tool); notify("${tool.label} tool active")
                            } else {
                                viewModel.addNodeFromTool(tool); notify("Added ${tool.label}")
                            }
                        }
                        LeftTab.PROJECTS -> ProjectsPane(state, panelElevated,
                            onSave = { notify(if (viewModel.saveProjectLocally()) "Saved" else "Save failed") },
                            onNew = { viewModel.newCanvas(); notify("New canvas") },
                            onOpen = { id -> if (viewModel.openProject(id)) notify("Opened project") },
                            onTemplate = { tpl -> viewModel.applyTemplate(tpl); notify("Loaded ${tpl.name}") }
                        )
                    }
                }
            }

            // Center Infinite Figma-Style Canvas
            Box(Modifier.weight(1f).fillMaxHeight()) {
                FigmaCanvasViewport(
                    state = state,
                    canvasBg = canvasBg,
                    viewModel = viewModel,
                    isShiftHeld = isShiftHeld,
                    isSpacePanHeld = isSpacePanHeld,
                    onDropCommentPin = { pos -> pendingCommentPin = pos; commentDraft = "" },
                    onTapCommentPin = { cid -> viewModel.focusComment(cid); rightTab = RightTab.COMMENTS }
                )

                // Floating Bottom Tool Dock
                if (!state.previewMode) {
                    Surface(
                        color = panelBg.copy(alpha = 0.96f),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                            .border(1.dp, panelBorder, RoundedCornerShape(20.dp))
                    ) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                DesignTool.SELECT, DesignTool.PAN, DesignTool.PEN, DesignTool.FRAME,
                                DesignTool.RECTANGLE, DesignTool.CIRCLE, DesignTool.LINE, DesignTool.ARROW,
                                DesignTool.TEXT, DesignTool.STICKY, DesignTool.IMAGE, DesignTool.COMMENT
                            ).forEach { tool ->
                                val active = state.activeTool == tool
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) AccentTerracotta.copy(0.2f) else Color.Transparent)
                                        .clickable {
                                            if (tool == DesignTool.SELECT || tool == DesignTool.PAN || tool == DesignTool.PEN || tool == DesignTool.COMMENT) {
                                                viewModel.selectTool(tool)
                                            } else {
                                                viewModel.addNodeFromTool(tool)
                                            }
                                            focusRequester.requestFocus()
                                        }
                                        .padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(tool.label, color = if (active) AccentTerracotta else TextPrimary, fontSize = 11.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                                    if (tool.shortcut.isNotEmpty()) Text(tool.shortcut, color = TextMuted, fontSize = 9.sp)
                                }
                            }
                        }
                    }
                }

                // Inline Comment Pin Composer
                pendingCommentPin?.let { pin ->
                    Surface(
                        color = panelBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 68.dp).width(420.dp).border(1.dp, AccentTerracotta, RoundedCornerShape(14.dp))
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = commentDraft, onValueChange = { commentDraft = it }, placeholder = { Text("Pin sticky comment…", fontSize = 12.sp) }, modifier = Modifier.weight(1f), singleLine = true)
                            TextButton(onClick = { pendingCommentPin = null }) { Text("Cancel") }
                            Button(
                                onClick = {
                                    viewModel.addComment(pin.x, pin.y, commentDraft, state.selectedNodeId)
                                    pendingCommentPin = null
                                    rightTab = RightTab.COMMENTS
                                    notify("Comment pinned")
                                },
                                enabled = commentDraft.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentTerracotta, contentColor = Color(0xFF1A1A1A))
                            ) { Text("Pin") }
                        }
                    }
                }
            }

            // Right Sidebar
            if (!state.previewMode) {
                Column(Modifier.width(306.dp).fillMaxHeight().background(panelBg).border(1.dp, panelBorder)) {
                    TabStrip(
                        RightTab.entries.map { if (it == RightTab.COMMENTS && state.unresolvedCommentsCount > 0) "Notes(${state.unresolvedCommentsCount})" else it.label },
                        rightTab.ordinal
                    ) { rightTab = RightTab.entries[it] }
                    HorizontalDivider(color = panelBorder)
                    when (rightTab) {
                        RightTab.INSPECT -> InspectorPane(state, viewModel, panelBorder)
                        RightTab.AI -> AiAndEditPane(state, viewModel, panelBorder,
                            onSendPrompt = { p -> if (onAskAi != null) onAskAi(p) else { copySystemClipboard(p); notify("AI prompt copied") } },
                            onImported = { count -> notify("Imported $count editable elements") }
                        )
                        RightTab.COMMENTS -> CommentsPane(state, viewModel, panelElevated) { c ->
                            val target = state.nodes.firstOrNull { it.id == c.nodeId }
                            val p = DesignCodeExporter.buildCommentPrompt(c, target)
                            if (onAskAi != null) onAskAi(p) else { copySystemClipboard(p); notify("Comment prompt copied") }
                        }
                        RightTab.CODE -> ExportPane(state, viewModel, canvasBg, panelBorder,
                            onCopy = { code -> copySystemClipboard(code); notify("Copied ${state.exportFormat.label}") },
                            onOpenInIde = onOpenInIde
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FigmaCanvasViewport(
    state: DesignCanvasState,
    canvasBg: Color,
    viewModel: DesignCanvasViewModel,
    isShiftHeld: Boolean,
    isSpacePanHeld: Boolean,
    onDropCommentPin: (Offset) -> Unit,
    onTapCommentPin: (String) -> Unit
) {
    var liveStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            // Figma mouse wheel: pan vertically, Shift+Wheel horizontally, Ctrl+Wheel zoom
            .pointerInput(state.zoom) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Scroll) {
                            val delta = event.changes.firstOrNull()?.scrollDelta ?: continue
                            when {
                                event.keyboardModifiers.pointerCtrlPressed -> {
                                    val factor = if (delta.y < 0f) 1.1f else 0.9f
                                    viewModel.updateZoom(state.zoom * factor)
                                }
                                event.keyboardModifiers.pointerShiftPressed -> viewModel.panBy(-delta.y * 28f, 0f)
                                else -> viewModel.panBy(-delta.x * 24f, -delta.y * 28f)
                            }
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            }
            .pointerInput(state.activeTool, state.zoom, state.panX, state.panY, state.previewMode) {
                detectTapGestures { offset ->
                    if (state.previewMode) return@detectTapGestures
                    if (state.activeTool == DesignTool.COMMENT) {
                        onDropCommentPin(Offset((offset.x - state.panX) / state.zoom, (offset.y - state.panY) / state.zoom))
                    } else {
                        viewModel.selectNode(null)
                    }
                }
            }
            .pointerInput(state.activeTool, state.zoom, state.panX, state.panY, isSpacePanHeld) {
                if (state.activeTool == DesignTool.PEN && !isSpacePanHeld) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val cx = (start.x - state.panX) / state.zoom
                            val cy = (start.y - state.panY) / state.zoom
                            viewModel.startPenStroke(cx, cy)
                            liveStroke = listOf(start)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val p = change.position
                            viewModel.extendPenStroke((p.x - state.panX) / state.zoom, (p.y - state.panY) / state.zoom)
                            liveStroke = liveStroke + p
                        },
                        onDragEnd = { viewModel.finishPenStroke(); liveStroke = emptyList() },
                        onDragCancel = { liveStroke = emptyList() }
                    )
                } else {
                    detectDragGestures { change, drag ->
                        change.consume()
                        viewModel.panBy(drag.x, drag.y)
                    }
                }
            }
    ) {
        // Figma Pixel Grid + Smart Snap Guides + Live Pen Stroke
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (state.showGrid && !state.previewMode) {
                val minorStep = (16f * state.zoom).coerceAtLeast(8f)
                val majorStep = minorStep * 4f
                val minorColor = Color(0xFF222222)
                val majorColor = Color(0xFF2F2F2F)
                if (state.showPixelGrid) {
                    var x = ((state.panX % minorStep) + minorStep) % minorStep
                    while (x < size.width) {
                        drawLine(minorColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                        x += minorStep
                    }
                    var y = ((state.panY % minorStep) + minorStep) % minorStep
                    while (y < size.height) {
                        drawLine(minorColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += minorStep
                    }
                }
                var mx = ((state.panX % majorStep) + majorStep) % majorStep
                while (mx < size.width) {
                    drawLine(majorColor, Offset(mx, 0f), Offset(mx, size.height), strokeWidth = 1.2f)
                    mx += majorStep
                }
                var my = ((state.panY % majorStep) + majorStep) % majorStep
                while (my < size.height) {
                    drawLine(majorColor, Offset(0f, my), Offset(size.width, my), strokeWidth = 1.2f)
                    my += majorStep
                }
            }

            if (!state.previewMode) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                state.guides.forEach { g ->
                    if (g.isVertical) {
                        val sx = g.position * state.zoom + state.panX
                        drawLine(AccentTerracotta, Offset(sx, 0f), Offset(sx, size.height), 2f, pathEffect = dash)
                    } else {
                        val sy = g.position * state.zoom + state.panY
                        drawLine(AccentTerracotta, Offset(0f, sy), Offset(size.width, sy), 2f, pathEffect = dash)
                    }
                }
            }

            if (liveStroke.size > 1) {
                val path = Path().apply {
                    moveTo(liveStroke.first().x, liveStroke.first().y)
                    liveStroke.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(path, AccentTerracotta, style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }

        // Render Nodes
        state.nodes.filter { it.visible }.forEach { node ->
            val isSelected = !state.previewMode && node.id in state.selectedNodeIds
            val leftPx = (node.x * state.zoom + state.panX).roundToInt()
            val topPx = (node.y * state.zoom + state.panY).roundToInt()
            val shape = if (node.type == DesignNodeType.CIRCLE) CircleShape else RoundedCornerShape((node.cornerRadius * state.zoom).dp)

            if (node.type == DesignNodeType.PEN_STROKE && node.strokePoints.size > 1) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(node.id, isShiftHeld) {
                            detectTapGestures { viewModel.selectNode(node.id, additive = isShiftHeld) }
                        }
                ) {
                    val path = Path().apply {
                        val first = node.strokePoints.first()
                        moveTo(first.x * state.zoom + state.panX, first.y * state.zoom + state.panY)
                        node.strokePoints.drop(1).forEach { p ->
                            lineTo(p.x * state.zoom + state.panX, p.y * state.zoom + state.panY)
                        }
                    }
                    drawPath(path, parseHexColor(node.strokeHex, AccentTerracotta), style = Stroke(width = (node.strokeWidth * state.zoom).coerceAtLeast(1.5f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            } else {
                Box(
                    contentAlignment = if (node.type == DesignNodeType.TEXT) Alignment.CenterStart else Alignment.Center,
                    modifier = Modifier
                        .offset { IntOffset(leftPx, topPx) }
                        .size((node.width * state.zoom).dp, (node.height * state.zoom).coerceAtLeast(4f).dp)
                        .rotate(node.rotationDeg)
                        .alpha(node.opacity)
                        .then(
                            if (node.type == DesignNodeType.LINE || node.type == DesignNodeType.ARROW) Modifier
                            else Modifier
                                .clip(shape)
                                .background(parseHexColor(node.fillHex, Color.Transparent))
                                .then(if (node.strokeWidth > 0f && node.strokeHex != "#00000000") Modifier.border((node.strokeWidth * state.zoom).coerceAtLeast(1f).dp, parseHexColor(node.strokeHex), shape) else Modifier)
                        )
                        .then(if (isSelected) Modifier.border(2.dp, AccentTerracotta, if (node.type == DesignNodeType.LINE || node.type == DesignNodeType.ARROW) RoundedCornerShape(4.dp) else shape) else Modifier)
                        .pointerInput(node.id, state.activeTool, isShiftHeld, state.previewMode) {
                            if (state.previewMode) return@pointerInput
                            detectTapGestures { local ->
                                if (state.activeTool == DesignTool.COMMENT) {
                                    onDropCommentPin(Offset(node.x + local.x / state.zoom, node.y + local.y / state.zoom))
                                } else {
                                    viewModel.selectNode(node.id, additive = isShiftHeld)
                                }
                            }
                        }
                        .pointerInput(node.id, node.locked, state.zoom, state.previewMode) {
                            if (!node.locked && !state.previewMode) {
                                detectDragGestures(
                                    onDragStart = { if (node.id !in state.selectedNodeIds) viewModel.selectNode(node.id) },
                                    onDragEnd = { viewModel.clearGuides() },
                                    onDragCancel = { viewModel.clearGuides() },
                                    onDrag = { change, drag ->
                                        change.consume()
                                        viewModel.moveSelectedBy(drag.x / state.zoom, drag.y / state.zoom)
                                    }
                                )
                            }
                        }
                        .padding(horizontal = (6 * state.zoom).dp)
                ) {
                    when (node.type) {
                        DesignNodeType.LINE -> Box(Modifier.fillMaxWidth().height((node.strokeWidth * state.zoom).coerceAtLeast(2f).dp).background(parseHexColor(node.strokeHex, TextMuted)))
                        DesignNodeType.ARROW -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f).height((node.strokeWidth * state.zoom).coerceAtLeast(2f).dp).background(parseHexColor(node.strokeHex, AccentTerracotta)))
                            Text("▶", color = parseHexColor(node.strokeHex, AccentTerracotta), fontSize = (14 * state.zoom).coerceAtLeast(10f).sp)
                        }
                        else -> if (node.text.isNotBlank()) {
                            Text(
                                text = node.text,
                                color = parseHexColor(node.textColorHex, TextPrimary),
                                fontSize = (node.fontSize * state.zoom).coerceAtLeast(8f).sp,
                                fontWeight = if (node.fontBold) FontWeight.SemiBold else FontWeight.Normal,
                                textAlign = if (node.type == DesignNodeType.TEXT) TextAlign.Start else TextAlign.Center,
                                lineHeight = (node.fontSize * 1.3f * state.zoom).coerceAtLeast(10f).sp,
                                maxLines = 5,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Corner Resize Handle for single selected unlocked node
            if (isSelected && state.selectedNodeIds.size == 1 && !node.locked && node.type != DesignNodeType.PEN_STROKE) {
                val hx = ((node.x + node.width) * state.zoom + state.panX).roundToInt() - 8
                val hy = ((node.y + node.height) * state.zoom + state.panY).roundToInt() - 8
                Box(
                    modifier = Modifier
                        .offset { IntOffset(hx, hy) }
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(AccentTerracotta)
                        .border(2.dp, canvasBg, CircleShape)
                        .pointerInput(node.id, state.zoom) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                viewModel.resizeSelectedBy(drag.x / state.zoom, drag.y / state.zoom)
                            }
                        }
                )
            }
        }

        // Comment Pins
        if (state.showComments && !state.previewMode) {
            state.comments.forEachIndexed { idx, c ->
                val px = (c.x * state.zoom + state.panX).roundToInt() - 13
                val py = (c.y * state.zoom + state.panY).roundToInt() - 13
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset { IntOffset(px, py) }
                        .size(26.dp)
                        .clip(RoundedCornerShape(topStart = 13.dp, topEnd = 13.dp, bottomEnd = 13.dp, bottomStart = 4.dp))
                        .background(if (c.resolved) Color(0xFF3F3F3F) else AccentTerracotta)
                        .clickable { onTapCommentPin(c.id) }
                ) { Text("${idx + 1}", color = if (c.resolved) TextMuted else canvasBg, fontWeight = FontWeight.Bold, fontSize = 11.sp) }
            }
        }
    }
}

@Composable
private fun DesktopLiveCallBar(liveCall: LiveCallUiState, selectedLabel: String?, onToggleMute: () -> Unit, onSendContext: () -> Unit, onEnd: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().background(Color(0xFF1E2923)).border(1.dp, SuccessGreen.copy(0.5f)).padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(if (liveCall.muted) TextMuted else SuccessGreen))
        Text(liveCall.phase.statusLabel, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(liveCall.lastCaption, color = TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        TextButton(onClick = onSendContext) { Text("Share ${selectedLabel ?: "Canvas"}", color = AccentTerracotta, fontSize = 11.sp) }
        IconButton(onClick = onToggleMute, modifier = Modifier.size(28.dp)) { Icon(if (liveCall.muted) Icons.Outlined.MicOff else Icons.Outlined.Mic, null, tint = if (liveCall.muted) DangerRed else TextPrimary, modifier = Modifier.size(16.dp)) }
        IconButton(onClick = onEnd, modifier = Modifier.size(28.dp)) { Icon(Icons.Outlined.CallEnd, null, tint = DangerRed, modifier = Modifier.size(16.dp)) }
    }
}

@Composable
private fun TabStrip(items: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        items.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (selected) AccentTerracotta.copy(0.18f) else Color.Transparent).clickable { onSelect(idx) }.padding(vertical = 6.dp)
            ) { Text(label, color = if (selected) AccentTerracotta else TextMuted, fontSize = 11.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1) }
        }
    }
}

@Composable
private fun LayersPane(state: DesignCanvasState, viewModel: DesignCanvasViewModel, cardBg: Color) {
    Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("${state.nodes.size} layers", color = TextMuted, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            if (state.selectedNodeIds.size > 1) TextButton(onClick = viewModel::groupSelected, contentPadding = PaddingValues(horizontal = 4.dp)) { Text("Group", color = AccentTerracotta, fontSize = 11.sp) }
            TextButton(onClick = viewModel::clearCanvas, contentPadding = PaddingValues(horizontal = 4.dp)) { Text("Clear", color = DangerRed, fontSize = 11.sp) }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(state.nodes.reversed(), key = { it.id }) { n ->
                val active = n.id in state.selectedNodeIds
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (active) AccentTerracotta.copy(0.16f) else cardBg.copy(0.6f)).clickable { viewModel.selectNode(n.id) }.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(n.name, color = TextPrimary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (n.groupId != null) "${n.type.label} · Grouped" else n.type.label, color = TextMuted, fontSize = 10.sp)
                    }
                    IconButton(onClick = { viewModel.moveLayerUp(n.id) }, modifier = Modifier.size(22.dp)) { Icon(Icons.Outlined.ArrowUpward, null, tint = TextMuted, modifier = Modifier.size(13.dp)) }
                    IconButton(onClick = { viewModel.moveLayerDown(n.id) }, modifier = Modifier.size(22.dp)) { Icon(Icons.Outlined.ArrowDownward, null, tint = TextMuted, modifier = Modifier.size(13.dp)) }
                    IconButton(onClick = { viewModel.toggleLock(n.id) }, modifier = Modifier.size(22.dp)) { Icon(if (n.locked) Icons.Outlined.Lock else Icons.Outlined.LockOpen, null, tint = if (n.locked) AccentTerracotta else TextMuted, modifier = Modifier.size(13.dp)) }
                    IconButton(onClick = { viewModel.toggleVisibility(n.id) }, modifier = Modifier.size(22.dp)) { Icon(if (n.visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, null, tint = TextMuted, modifier = Modifier.size(13.dp)) }
                }
            }
        }
    }
}

@Composable
private fun InsertPane(cardBg: Color, onAdd: (DesignTool) -> Unit) {
    val tools = listOf(
        DesignTool.FRAME, DesignTool.RECTANGLE, DesignTool.CIRCLE, DesignTool.LINE, DesignTool.ARROW,
        DesignTool.TEXT, DesignTool.PEN, DesignTool.STICKY, DesignTool.IMAGE,
        DesignTool.BUTTON, DesignTool.CARD, DesignTool.INPUT, DesignTool.NAVBAR, DesignTool.BADGE
    )
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        tools.forEach { t ->
            Surface(color = cardBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().clickable { onAdd(t) }) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(t.label, color = TextPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    if (t.shortcut.isNotEmpty()) Text(t.shortcut, color = TextMuted, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun ProjectsPane(
    state: DesignCanvasState,
    cardBg: Color,
    onSave: () -> Unit,
    onNew: () -> Unit,
    onOpen: (String) -> Unit,
    onTemplate: (DesignTemplate) -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = onNew, colors = ButtonDefaults.buttonColors(containerColor = AccentTerracotta, contentColor = Color(0xFF1A1A1A)), modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 4.dp)) { Text("New Canvas", fontSize = 11.sp) }
            OutlinedButton(onClick = onSave, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 4.dp)) { Text("Save", fontSize = 11.sp) }
        }
        Text("Recent Projects", color = TextMuted, fontSize = 11.sp)
        if (state.recentProjects.isEmpty()) Text("No saved projects yet.", color = TextMuted, fontSize = 11.sp)
        state.recentProjects.forEach { p ->
            Surface(color = cardBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().clickable { onOpen(p.id) }) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.FolderOpen, null, tint = AccentTerracotta, modifier = Modifier.size(16.dp))
                    Column { Text(p.name, color = TextPrimary, fontSize = 12.sp); Text("${p.nodeCount} items · ${p.updatedAtLabel}", color = TextMuted, fontSize = 10.sp) }
                }
            }
        }
        HorizontalDivider(color = Color(0xFF333333))
        Text("Starter Templates", color = TextMuted, fontSize = 11.sp)
        DesignTemplates.all.forEach { tpl ->
            Surface(color = cardBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().clickable { onTemplate(tpl) }) {
                Column(Modifier.padding(10.dp)) { Text(tpl.name, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold); Text(tpl.description, color = TextMuted, fontSize = 10.sp) }
            }
        }
    }
}

@Composable
private fun InspectorPane(state: DesignCanvasState, viewModel: DesignCanvasViewModel, border: Color) {
    val node = state.selectedNode
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Pixel Grid", color = TextMuted, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Switch(checked = state.showPixelGrid, onCheckedChange = { viewModel.togglePixelGrid() })
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DevicePreset.entries.forEach { p -> FilterChip(selected = state.activePreset == p, onClick = { viewModel.applyDevicePreset(p) }, label = { Text(p.label, fontSize = 10.sp) }) }
        }
        if (node == null) {
            Text("Select elements (Shift+Click for multi-select) to edit properties, group, align, distribute, or rotate.", color = TextMuted, fontSize = 11.sp)
            return@Column
        }
        HorizontalDivider(color = border)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(if (state.selectedNodeIds.size > 1) "${state.selectedNodeIds.size} selected" else node.name, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
            IconButton(onClick = viewModel::duplicateSelected, modifier = Modifier.size(26.dp)) { Icon(Icons.Outlined.ContentCopy, null, tint = TextPrimary, modifier = Modifier.size(14.dp)) }
            IconButton(onClick = viewModel::deleteSelected, modifier = Modifier.size(26.dp)) { Icon(Icons.Outlined.DeleteOutline, null, tint = DangerRed, modifier = Modifier.size(15.dp)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = viewModel::bringToFront, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 2.dp)) { Text("Front ]", fontSize = 10.sp) }
            OutlinedButton(onClick = viewModel::sendToBack, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 2.dp)) { Text("Back [", fontSize = 10.sp) }
        }
        if (state.selectedNodeIds.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = viewModel::groupSelected, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 2.dp)) { Text("Group ^G", fontSize = 10.sp) }
                OutlinedButton(onClick = viewModel::ungroupSelected, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 2.dp)) { Text("Ungroup", fontSize = 10.sp) }
            }
            if (state.selectedNodeIds.size >= 3) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DistributeAction.entries.forEach { d -> OutlinedButton(onClick = { viewModel.distributeSelected(d) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 2.dp)) { Text(d.label, fontSize = 10.sp) } }
                }
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            AlignAction.entries.forEach { a -> FilterChip(selected = false, onClick = { viewModel.alignSelected(a) }, label = { Text(a.label, fontSize = 10.sp) }) }
        }
        OutlinedTextField(value = node.text, onValueChange = { t -> viewModel.updateSelected { it.copy(text = t) } }, label = { Text("Text") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
        Text("Rotation: ${node.rotationDeg.roundToInt()}° · Opacity: ${(node.opacity * 100).roundToInt()}%", color = TextMuted, fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Slider(value = node.rotationDeg, onValueChange = { r -> viewModel.updateSelected { it.copy(rotationDeg = r) } }, valueRange = -180f..180f, modifier = Modifier.weight(1f))
            Slider(value = node.opacity, onValueChange = { o -> viewModel.updateSelected { it.copy(opacity = o) } }, valueRange = 0.1f..1f, modifier = Modifier.weight(1f))
        }
        Text("Radius: ${node.cornerRadius.roundToInt()}dp · Font: ${node.fontSize.roundToInt()}sp", color = TextMuted, fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Slider(value = node.cornerRadius, onValueChange = { r -> viewModel.updateSelected { it.copy(cornerRadius = r) } }, valueRange = 0f..64f, modifier = Modifier.weight(1f))
            Slider(value = node.fontSize, onValueChange = { f -> viewModel.updateSelected { it.copy(fontSize = f) } }, valueRange = 10f..48f, modifier = Modifier.weight(1f))
        }
        SwatchRow("Fill", node.fillHex) { h -> viewModel.updateSelected { it.copy(fillHex = h) } }
        SwatchRow("Stroke", node.strokeHex) { h -> viewModel.updateSelected { it.copy(strokeHex = h, strokeWidth = if (h == "#00000000") 0f else it.strokeWidth.coerceAtLeast(1.5f)) } }
        SwatchRow("Text", node.textColorHex) { h -> viewModel.updateSelected { it.copy(textColorHex = h) } }
    }
}

@Composable
private fun SwatchRow(label: String, selected: String, onPick: (String) -> Unit) {
    Text(label, color = TextMuted, fontSize = 11.sp)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        DesignPalettePresets.swatches.forEach { hex ->
            Box(Modifier.size(20.dp).clip(CircleShape).background(parseHexColor(hex, Color.Transparent)).border(if (selected.equals(hex, true)) 2.dp else 1.dp, if (selected.equals(hex, true)) AccentTerracotta else Color(0xFF444444), CircleShape).clickable { onPick(hex) })
        }
    }
}

@Composable
private fun AiAndEditPane(
    state: DesignCanvasState,
    viewModel: DesignCanvasViewModel,
    border: Color,
    onSendPrompt: (String) -> Unit,
    onImported: (Int) -> Unit
) {
    var instruction by remember { mutableStateOf("") }
    var jsonPaste by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("AI Design Actions", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        AiDesignAction.entries.forEach { act ->
            OutlinedButton(
                onClick = {
                    val prompt = state.selectedNode?.let { DesignCodeExporter.buildTargetedEditPrompt(it, act.promptHint) }
                        ?: DesignCodeExporter.buildAiRefinementPrompt(state.nodes, state.comments, act.promptHint)
                    onSendPrompt(prompt)
                },
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) { Text(act.label, fontSize = 11.sp) }
        }
        HorizontalDivider(color = border)
        Text("One-tap Transforms", color = TextMuted, fontSize = 11.sp)
        QuickEditPreset.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                pair.forEach { p -> OutlinedButton(onClick = { viewModel.applyQuickStyle(p) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 2.dp)) { Text(p.label, fontSize = 10.sp) } }
            }
        }
        OutlinedTextField(value = instruction, onValueChange = { instruction = it }, label = { Text("Custom AI edit") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
        Button(
            onClick = {
                val p = state.selectedNode?.let { DesignCodeExporter.buildTargetedEditPrompt(it, instruction) }
                    ?: DesignCodeExporter.buildAiRefinementPrompt(state.nodes, state.comments, instruction)
                onSendPrompt(p); instruction = ""
            },
            enabled = instruction.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = AccentTerracotta, contentColor = Color(0xFF1A1A1A)),
            modifier = Modifier.fillMaxWidth()
        ) { Icon(Icons.Outlined.AutoAwesome, null, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(5.dp)); Text("Ask AI", fontSize = 12.sp) }
        HorizontalDivider(color = border)
        Text("Import Editable AI Elements (JSON)", color = TextMuted, fontSize = 11.sp)
        OutlinedTextField(value = jsonPaste, onValueChange = { jsonPaste = it }, placeholder = { Text("Paste JSON returned by AI…", fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
        OutlinedButton(onClick = { val c = viewModel.importAiJsonNodes(jsonPaste); if (c > 0) { onImported(c); jsonPaste = "" } }, enabled = jsonPaste.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Add Editable Elements to Canvas", fontSize = 11.sp) }
    }
}

@Composable
private fun CommentsPane(state: DesignCanvasState, viewModel: DesignCanvasViewModel, cardBg: Color, onSendToAi: (DesignComment) -> Unit) {
    var replyDraft by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Show pins", color = TextMuted, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Switch(checked = state.showComments, onCheckedChange = { viewModel.toggleCommentsVisible() })
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(state.comments, key = { it.id }) { c ->
                val target = state.nodes.firstOrNull { it.id == c.nodeId }?.name ?: "Canvas"
                Surface(color = cardBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().clickable { viewModel.focusComment(c.id) }) {
                    Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(target, color = if (c.resolved) TextMuted else AccentTerracotta, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { viewModel.toggleCommentResolved(c.id) }, modifier = Modifier.size(22.dp)) { Icon(Icons.Outlined.CheckCircle, null, tint = if (c.resolved) SuccessGreen else TextMuted, modifier = Modifier.size(14.dp)) }
                            IconButton(onClick = { onSendToAi(c) }, modifier = Modifier.size(22.dp)) { Icon(Icons.Outlined.AutoAwesome, null, tint = AccentTerracotta, modifier = Modifier.size(14.dp)) }
                            IconButton(onClick = { viewModel.deleteComment(c.id) }, modifier = Modifier.size(22.dp)) { Icon(Icons.Outlined.DeleteOutline, null, tint = DangerRed, modifier = Modifier.size(14.dp)) }
                        }
                        Text(c.text, color = if (c.resolved) TextMuted else TextPrimary, fontSize = 12.sp)
                        c.replies.forEach { r -> Text("↳ ${r.author}: ${r.text}", color = TextMuted, fontSize = 10.sp) }
                        if (c.id == state.activeCommentId) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(value = replyDraft, onValueChange = { replyDraft = it }, placeholder = { Text("Reply…", fontSize = 10.sp) }, modifier = Modifier.weight(1f), singleLine = true)
                                IconButton(onClick = { viewModel.addCommentReply(c.id, replyDraft); replyDraft = "" }) { Icon(Icons.Outlined.Send, null, tint = AccentTerracotta, modifier = Modifier.size(15.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportPane(state: DesignCanvasState, viewModel: DesignCanvasViewModel, codeBg: Color, border: Color, onCopy: (String) -> Unit, onOpenInIde: ((String, String) -> Unit)?) {
    val code = remember(state.nodes, state.exportFormat, state.projectName) {
        when (state.exportFormat) {
            ExportFormat.JSON_TOKENS -> DesignCodeExporter.exportJsonTokens(state.nodes, state.projectName)
            else -> DesignCodeExporter.export(state.nodes, state.exportFormat)
        }
    }
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ExportFormat.entries.forEach { fmt -> FilterChip(selected = state.exportFormat == fmt, onClick = { viewModel.setExportFormat(fmt) }, label = { Text(fmt.label, fontSize = 10.sp) }) }
        }
        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(codeBg).border(1.dp, border, RoundedCornerShape(10.dp)).verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(10.dp)) {
            Text(code, color = Color(0xFFE5E7EB), fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { onCopy(code) }, modifier = Modifier.weight(1f)) { Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp)); Text("Copy", fontSize = 11.sp) }
            if (onOpenInIde != null) {
                OutlinedButton(onClick = { onOpenInIde("DesignScreen.${state.exportFormat.extension}", code) }, modifier = Modifier.weight(1f)) { Icon(Icons.Outlined.Code, null, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp)); Text("IDE", fontSize = 11.sp) }
            }
        }
    }
}

private fun copySystemClipboard(text: String) {
    runCatching { Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null) }
}
