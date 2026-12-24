package ai.antigem.desktop.design

import ai.antigem.ui.design.AlignAction
import ai.antigem.ui.design.DesignCanvasState
import ai.antigem.ui.design.DesignCanvasViewModel
import ai.antigem.ui.design.DesignCodeExporter
import ai.antigem.ui.design.DesignComment
import ai.antigem.ui.design.DesignNode
import ai.antigem.ui.design.DesignNodeType
import ai.antigem.ui.design.DesignPalettePresets
import ai.antigem.ui.design.DesignTemplates
import ai.antigem.ui.design.DesignTool
import ai.antigem.ui.design.DevicePreset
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
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Redo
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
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

private val CanvasBg = Color(0xFF141414)
private val PanelBg = Color(0xFF1E1E1E)
private val PanelElevated = Color(0xFF262626)
private val PanelBorder = Color(0xFF333333)
private val AccentTerracotta = Color(0xFFE88B4D)
private val SuccessGreen = Color(0xFF10B981)
private val DangerRed = Color(0xFFEF4444)
private val TextPrimary = Color(0xFFF5F2EC)
private val TextMuted = Color(0xFFA8A29E)

private enum class LeftTab(val label: String) {
    LAYERS("Layers"),
    INSERT("Insert"),
    TEMPLATES("Templates")
}

private enum class RightTab(val label: String) {
    INSPECT("Style"),
    CHANGE("Change"),
    COMMENTS("Comments"),
    CODE("Code")
}

/**
 * Windows 10/11 & Desktop 3-pane Design Canvas powered by the shared
 * [DesignCanvasViewModel] and [DesignCodeExporter].
 *
 * Keyboard shortcuts:
 * - Ctrl+Z / Ctrl+Y (or Ctrl+Shift+Z): Undo / Redo
 * - Ctrl+D: Duplicate selected node
 * - Delete / Backspace: Delete selected node
 * - Ctrl+G: Toggle dot grid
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
    var leftTab by remember { mutableStateOf(LeftTab.LAYERS) }
    var rightTab by remember { mutableStateOf(RightTab.INSPECT) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var pendingCommentPin by remember { mutableStateOf<Offset?>(null) }
    var newCommentDraft by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    fun notify(msg: String) {
        statusMessage = msg
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CanvasBg)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when {
                    event.isCtrlPressed && event.isShiftPressed && event.key == Key.Z -> {
                        viewModel.redo(); true
                    }
                    event.isCtrlPressed && event.key == Key.Z -> {
                        viewModel.undo(); true
                    }
                    event.isCtrlPressed && event.key == Key.Y -> {
                        viewModel.redo(); true
                    }
                    event.isCtrlPressed && event.key == Key.D -> {
                        viewModel.duplicateSelected(); notify("Duplicated element"); true
                    }
                    event.isCtrlPressed && event.key == Key.G -> {
                        viewModel.toggleGrid(); true
                    }
                    event.key == Key.Delete -> {
                        if (state.selectedNodeId != null) {
                            viewModel.deleteSelected(); notify("Deleted element"); true
                        } else false
                    }
                    else -> false
                }
            }
    ) {
        // Top desktop toolbar
        DesktopTopBar(
            state = state,
            statusMessage = statusMessage,
            onUndo = viewModel::undo,
            onRedo = viewModel::redo,
            onZoomIn = { viewModel.updateZoom(state.zoom + 0.1f) },
            onZoomOut = { viewModel.updateZoom(state.zoom - 0.1f) },
            onResetZoom = viewModel::resetViewport,
            onToggleGrid = viewModel::toggleGrid,
            onToggleCommentTool = {
                val next = if (state.activeTool == DesignTool.COMMENT) DesignTool.SELECT else DesignTool.COMMENT
                viewModel.selectTool(next)
            },
            onTogglePreview = viewModel::togglePreviewMode,
            onToggleLiveCall = { viewModel.startOrStopLocalCall(onStartLiveCall, onEndLiveCall) },
            onAskAi = {
                val prompt = DesignCodeExporter.buildAiRefinementPrompt(state.nodes, state.comments)
                if (onAskAi != null) onAskAi(prompt)
                else {
                    copySystemClipboard(prompt)
                    notify("AI refinement prompt copied to clipboard")
                }
            }
        )

        // Optional live agent voice call strip
        AnimatedVisibility(visible = state.liveCall.active && !state.previewMode) {
            DesktopLiveCallBar(
                liveCall = state.liveCall,
                selectedNodeName = state.selectedNode?.name,
                onToggleMute = viewModel::toggleLiveCallMute,
                onSendContext = {
                    val node = state.selectedNode
                    val prompt = if (node != null) {
                        DesignCodeExporter.buildTargetedEditPrompt(node, "Discuss live improvements for this element")
                    } else {
                        DesignCodeExporter.buildAiRefinementPrompt(state.nodes, state.comments)
                    }
                    if (onAskAi != null) onAskAi(prompt) else copySystemClipboard(prompt)
                    viewModel.pushLiveCallCaption("Shared ${node?.name ?: "full canvas"} with live agent.")
                },
                onEnd = { viewModel.startOrStopLocalCall(onStartLiveCall, onEndLiveCall) }
            )
        }

        // Main 3-pane workspace (or clean full-screen Preview Mode)
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (!state.previewMode) {
                // LEFT SIDEBAR: Layers / Insert / Templates
                Column(
                    modifier = Modifier
                        .width(248.dp)
                        .fillMaxHeight()
                        .background(PanelBg)
                        .border(width = 1.dp, color = PanelBorder)
                ) {
                    TabStrip(
                        items = LeftTab.entries.map { it.label },
                        selectedIndex = leftTab.ordinal,
                        onSelect = { leftTab = LeftTab.entries[it] }
                    )
                    HorizontalDivider(color = PanelBorder)
                    when (leftTab) {
                        LeftTab.LAYERS -> LayersPane(
                            nodes = state.nodes,
                            selectedId = state.selectedNodeId,
                            onSelect = {
                                viewModel.selectNode(it)
                                focusRequester.requestFocus()
                            },
                            onMoveUp = viewModel::moveLayerUp,
                            onMoveDown = viewModel::moveLayerDown,
                            onToggleLock = viewModel::toggleLock,
                            onToggleVisible = viewModel::toggleVisibility,
                            onClear = viewModel::clearCanvas
                        )
                        LeftTab.INSERT -> InsertPane(
                            onAdd = { tool ->
                                viewModel.addNodeFromTool(tool, canvasX = 48f, canvasY = 120f)
                                notify("Added ${tool.label}")
                            }
                        )
                        LeftTab.TEMPLATES -> TemplatesPane(
                            onPick = { tpl ->
                                viewModel.applyTemplate(tpl)
                                notify("Loaded ${tpl.name}")
                            }
                        )
                    }
                }
            }

            // CENTER: Infinite dot-grid canvas
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                DesktopCanvasViewport(
                    state = state,
                    viewModel = viewModel,
                    onDropCommentPin = { pos ->
                        pendingCommentPin = pos
                        newCommentDraft = ""
                    },
                    onTapCommentPin = { cid ->
                        viewModel.focusComment(cid)
                        rightTab = RightTab.COMMENTS
                    }
                )

                // Inline pin comment composer overlay
                pendingCommentPin?.let { pin ->
                    Surface(
                        color = PanelBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(16.dp)
                            .width(420.dp)
                            .border(1.dp, AccentTerracotta, RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newCommentDraft,
                                onValueChange = { newCommentDraft = it },
                                placeholder = { Text("Pin review note…", fontSize = 12.sp) },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            TextButton(onClick = { pendingCommentPin = null }) { Text("Cancel") }
                            Button(
                                onClick = {
                                    viewModel.addComment(pin.x, pin.y, newCommentDraft, state.selectedNodeId)
                                    pendingCommentPin = null
                                    rightTab = RightTab.COMMENTS
                                    notify("Comment pinned")
                                },
                                enabled = newCommentDraft.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentTerracotta, contentColor = Color(0xFF1A1A1A))
                            ) {
                                Text("Pin")
                            }
                        }
                    }
                }
            }

            if (!state.previewMode) {
                // RIGHT SIDEBAR: Style / Change This / Comments / Code Export
                Column(
                    modifier = Modifier
                        .width(310.dp)
                        .fillMaxHeight()
                        .background(PanelBg)
                        .border(width = 1.dp, color = PanelBorder)
                ) {
                    TabStrip(
                        items = RightTab.entries.map { tab ->
                            if (tab == RightTab.COMMENTS && state.unresolvedCommentsCount > 0) {
                                "Notes(${state.unresolvedCommentsCount})"
                            } else tab.label
                        },
                        selectedIndex = rightTab.ordinal,
                        onSelect = { rightTab = RightTab.entries[it] }
                    )
                    HorizontalDivider(color = PanelBorder)
                    when (rightTab) {
                        RightTab.INSPECT -> InspectorPane(
                            state = state,
                            onToggleSnap = viewModel::toggleSnapToGrid,
                            onAlign = viewModel::alignSelected,
                            onDevicePreset = viewModel::applyDevicePreset,
                            onUpdate = viewModel::updateSelected,
                            onDuplicate = viewModel::duplicateSelected,
                            onDelete = viewModel::deleteSelected
                        )
                        RightTab.CHANGE -> TargetedEditPane(
                            node = state.selectedNode,
                            onApplyPreset = {
                                viewModel.applyQuickStyle(it)
                                notify("Applied ${it.label}")
                            },
                            onSendAiEdit = { instruction ->
                                val node = state.selectedNode ?: return@TargetedEditPane
                                val prompt = DesignCodeExporter.buildTargetedEditPrompt(node, instruction)
                                if (onAskAi != null) onAskAi(prompt)
                                else {
                                    copySystemClipboard(prompt)
                                    notify("Surgical edit prompt copied")
                                }
                            }
                        )
                        RightTab.COMMENTS -> CommentsPane(
                            state = state,
                            onToggleVisible = viewModel::toggleCommentsVisible,
                            onFocus = viewModel::focusComment,
                            onResolve = viewModel::toggleCommentResolved,
                            onDelete = viewModel::deleteComment,
                            onReply = viewModel::addCommentReply,
                            onSendToAi = { c ->
                                val node = state.nodes.firstOrNull { it.id == c.nodeId }
                                val prompt = DesignCodeExporter.buildCommentPrompt(c, node)
                                if (onAskAi != null) onAskAi(prompt)
                                else {
                                    copySystemClipboard(prompt)
                                    notify("Comment prompt copied")
                                }
                            }
                        )
                        RightTab.CODE -> ExportPane(
                            state = state,
                            onSelectFormat = viewModel::setExportFormat,
                            onCopy = { code ->
                                copySystemClipboard(code)
                                notify("Copied ${state.exportFormat.label}")
                            },
                            onOpenInIde = onOpenInIde
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopTopBar(
    state: DesignCanvasState,
    statusMessage: String?,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetZoom: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleCommentTool: () -> Unit,
    onTogglePreview: () -> Unit,
    onToggleLiveCall: () -> Unit,
    onAskAi: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(PanelBg)
            .border(1.dp, PanelBorder)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("Design Canvas", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Text("Desktop", color = AccentTerracotta, fontSize = 11.sp, modifier = Modifier.padding(end = 8.dp))
        IconButton(onClick = onUndo, enabled = state.canUndo, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Outlined.Undo, contentDescription = "Undo", tint = if (state.canUndo) TextPrimary else TextMuted.copy(0.4f), modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onRedo, enabled = state.canRedo, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Outlined.Redo, contentDescription = "Redo", tint = if (state.canRedo) TextPrimary else TextMuted.copy(0.4f), modifier = Modifier.size(18.dp))
        }
        TextButton(onClick = onZoomOut, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("-", color = TextMuted) }
        Text(
            "${(state.zoom * 100).roundToInt()}%",
            color = TextPrimary,
            fontSize = 12.sp,
            modifier = Modifier.clickable(onClick = onResetZoom).padding(horizontal = 4.dp)
        )
        TextButton(onClick = onZoomIn, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("+", color = TextMuted) }
        IconButton(onClick = onToggleGrid, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Outlined.GridOn, contentDescription = "Grid", tint = if (state.showGrid) AccentTerracotta else TextMuted, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onToggleCommentTool, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Outlined.AddComment,
                contentDescription = "Pin Comment",
                tint = if (state.activeTool == DesignTool.COMMENT) AccentTerracotta else TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.weight(1f))
        if (statusMessage != null) {
            Text(statusMessage, color = TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        OutlinedButton(onClick = onTogglePreview, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp), modifier = Modifier.height(32.dp)) {
            Icon(if (state.previewMode) Icons.Outlined.Edit else Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (state.previewMode) "Edit" else "Preview", fontSize = 12.sp)
        }
        OutlinedButton(onClick = onToggleLiveCall, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp), modifier = Modifier.height(32.dp)) {
            Icon(
                if (state.liveCall.active) Icons.Outlined.CallEnd else Icons.Outlined.Call,
                contentDescription = null,
                tint = if (state.liveCall.active) SuccessGreen else AccentTerracotta,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(if (state.liveCall.active) "End Call" else "Live Call", fontSize = 12.sp)
        }
        Button(
            onClick = onAskAi,
            colors = ButtonDefaults.buttonColors(containerColor = AccentTerracotta, contentColor = Color(0xFF1A1A1A)),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
            modifier = Modifier.height(32.dp)
        ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text("Ask AI", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun DesktopLiveCallBar(
    liveCall: LiveCallUiState,
    selectedNodeName: String?,
    onToggleMute: () -> Unit,
    onSendContext: () -> Unit,
    onEnd: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1E2923))
            .border(1.dp, SuccessGreen.copy(alpha = 0.5f))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(if (liveCall.muted) TextMuted else SuccessGreen))
        Text(liveCall.phase.statusLabel, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        if (liveCall.lastCaption.isNotBlank()) {
            Text(liveCall.lastCaption, color = TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        } else {
            Spacer(Modifier.weight(1f))
        }
        TextButton(onClick = onSendContext) {
            Text("Share ${selectedNodeName ?: "Canvas"}", color = AccentTerracotta, fontSize = 11.sp)
        }
        IconButton(onClick = onToggleMute, modifier = Modifier.size(28.dp)) {
            Icon(if (liveCall.muted) Icons.Outlined.MicOff else Icons.Outlined.Mic, contentDescription = "Mute", tint = if (liveCall.muted) DangerRed else TextPrimary, modifier = Modifier.size(16.dp))
        }
        IconButton(onClick = onEnd, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Outlined.CallEnd, contentDescription = "End", tint = DangerRed, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun DesktopCanvasViewport(
    state: DesignCanvasState,
    viewModel: DesignCanvasViewModel,
    onDropCommentPin: (Offset) -> Unit,
    onTapCommentPin: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBg)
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
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    viewModel.panBy(drag.x, drag.y)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (state.showGrid && !state.previewMode) {
                val spacing = (24f * state.zoom).coerceAtLeast(10f)
                val startX = ((state.panX % spacing) + spacing) % spacing
                val startY = ((state.panY % spacing) + spacing) % spacing
                var x = startX
                while (x < size.width) {
                    var y = startY
                    while (y < size.height) {
                        drawCircle(Color(0xFF2B2B2B), radius = 1.5f, center = Offset(x, y))
                        y += spacing
                    }
                    x += spacing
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
        }

        state.nodes.filter { it.visible }.forEach { node ->
            val isSelected = !state.previewMode && node.id == state.selectedNodeId
            val shape = RoundedCornerShape((node.cornerRadius * state.zoom).dp)
            val leftPx = (node.x * state.zoom + state.panX).roundToInt()
            val topPx = (node.y * state.zoom + state.panY).roundToInt()

            Box(
                contentAlignment = if (node.type == DesignNodeType.TEXT) Alignment.CenterStart else Alignment.Center,
                modifier = Modifier
                    .offset { IntOffset(leftPx, topPx) }
                    .size((node.width * state.zoom).dp, (node.height * state.zoom).coerceAtLeast(2f).dp)
                    .alpha(node.opacity)
                    .clip(shape)
                    .background(parseHexColor(node.fillHex, Color.Transparent))
                    .then(
                        if (node.strokeWidth > 0f && node.strokeHex != "#00000000") {
                            Modifier.border((node.strokeWidth * state.zoom).coerceAtLeast(1f).dp, parseHexColor(node.strokeHex), shape)
                        } else Modifier
                    )
                    .then(if (isSelected) Modifier.border(2.dp, AccentTerracotta, shape) else Modifier)
                    .pointerInput(node.id, state.activeTool, state.previewMode) {
                        if (state.previewMode) return@pointerInput
                        detectTapGestures { local ->
                            if (state.activeTool == DesignTool.COMMENT) {
                                onDropCommentPin(Offset(node.x + local.x / state.zoom, node.y + local.y / state.zoom))
                            } else {
                                viewModel.selectNode(node.id)
                            }
                        }
                    }
                    .pointerInput(node.id, node.locked, state.zoom, state.previewMode) {
                        if (!node.locked && !state.previewMode) {
                            detectDragGestures(
                                onDragStart = { viewModel.selectNode(node.id) },
                                onDragEnd = { viewModel.clearGuides() },
                                onDragCancel = { viewModel.clearGuides() },
                                onDrag = { change, drag ->
                                    change.consume()
                                    viewModel.moveSelectedBy(drag.x / state.zoom, drag.y / state.zoom)
                                }
                            )
                        }
                    }
                    .padding(horizontal = (8 * state.zoom).dp)
            ) {
                if (node.text.isNotBlank()) {
                    Text(
                        text = node.text,
                        color = parseHexColor(node.textColorHex, TextPrimary),
                        fontSize = (node.fontSize * state.zoom).coerceAtLeast(8f).sp,
                        fontWeight = if (node.fontBold) FontWeight.SemiBold else FontWeight.Normal,
                        textAlign = if (node.type == DesignNodeType.TEXT) TextAlign.Start else TextAlign.Center,
                        lineHeight = (node.fontSize * 1.3f * state.zoom).coerceAtLeast(10f).sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isSelected && !node.locked) {
                val hx = ((node.x + node.width) * state.zoom + state.panX).roundToInt() - 10
                val hy = ((node.y + node.height) * state.zoom + state.panY).roundToInt() - 10
                Box(
                    modifier = Modifier
                        .offset { IntOffset(hx, hy) }
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(AccentTerracotta)
                        .border(2.dp, CanvasBg, CircleShape)
                        .pointerInput(node.id, state.zoom) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                viewModel.resizeSelectedBy(drag.x / state.zoom, drag.y / state.zoom)
                            }
                        }
                )
            }
        }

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
                ) {
                    Text("${idx + 1}", color = if (c.resolved) TextMuted else CanvasBg, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun TabStrip(items: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        items.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) AccentTerracotta.copy(alpha = 0.18f) else Color.Transparent)
                    .clickable { onSelect(idx) }
                    .padding(vertical = 6.dp)
            ) {
                Text(label, color = if (selected) AccentTerracotta else TextMuted, fontSize = 11.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
            }
        }
    }
}

@Composable
private fun LayersPane(
    nodes: List<DesignNode>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onMoveUp: (String) -> Unit,
    onMoveDown: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onToggleVisible: (String) -> Unit,
    onClear: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("${nodes.size} layers", color = TextMuted, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onClear, contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text("Clear", color = DangerRed, fontSize = 11.sp)
            }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(nodes.reversed(), key = { it.id }) { n ->
                val active = n.id == selectedId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) AccentTerracotta.copy(alpha = 0.16f) else PanelElevated.copy(alpha = 0.5f))
                        .clickable { onSelect(n.id) }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(n.name, color = TextPrimary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(n.type.label, color = TextMuted, fontSize = 10.sp)
                    }
                    IconButton(onClick = { onMoveUp(n.id) }, modifier = Modifier.size(24.dp)) { Icon(Icons.Outlined.ArrowUpward, null, tint = TextMuted, modifier = Modifier.size(14.dp)) }
                    IconButton(onClick = { onMoveDown(n.id) }, modifier = Modifier.size(24.dp)) { Icon(Icons.Outlined.ArrowDownward, null, tint = TextMuted, modifier = Modifier.size(14.dp)) }
                    IconButton(onClick = { onToggleLock(n.id) }, modifier = Modifier.size(24.dp)) { Icon(if (n.locked) Icons.Outlined.Lock else Icons.Outlined.LockOpen, null, tint = if (n.locked) AccentTerracotta else TextMuted, modifier = Modifier.size(14.dp)) }
                    IconButton(onClick = { onToggleVisible(n.id) }, modifier = Modifier.size(24.dp)) { Icon(if (n.visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, null, tint = TextMuted, modifier = Modifier.size(14.dp)) }
                }
            }
        }
    }
}

@Composable
private fun InsertPane(onAdd: (DesignTool) -> Unit) {
    val items = listOf(DesignTool.FRAME, DesignTool.TEXT, DesignTool.BUTTON, DesignTool.CARD, DesignTool.INPUT, DesignTool.NAVBAR, DesignTool.BADGE, DesignTool.DIVIDER, DesignTool.RECTANGLE)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Add Component", color = TextMuted, fontSize = 11.sp)
        items.forEach { tool ->
            Surface(color = PanelElevated, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().clickable { onAdd(tool) }) {
                Text(tool.label, color = TextPrimary, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
            }
        }
    }
}

@Composable
private fun TemplatesPane(onPick: (ai.antigem.ui.design.DesignTemplate) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DesignTemplates.all.forEach { tpl ->
            Surface(color = PanelElevated, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().clickable { onPick(tpl) }) {
                Column(Modifier.padding(12.dp)) {
                    Text(tpl.name, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(tpl.description, color = TextMuted, fontSize = 11.sp)
                    Text(tpl.preset.label, color = AccentTerracotta, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun InspectorPane(
    state: DesignCanvasState,
    onToggleSnap: () -> Unit,
    onAlign: (AlignAction) -> Unit,
    onDevicePreset: (DevicePreset) -> Unit,
    onUpdate: ((DesignNode) -> DesignNode) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val node = state.selectedNode
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("8dp Grid Snap", color = TextMuted, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Switch(checked = state.snapToGrid, onCheckedChange = { onToggleSnap() })
        }
        Text("Device Frame", color = TextMuted, fontSize = 11.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DevicePreset.entries.forEach { p ->
                FilterChip(selected = state.activePreset == p, onClick = { onDevicePreset(p) }, label = { Text(p.label, fontSize = 10.sp) })
            }
        }
        if (node == null) {
            Text("Select any element on the canvas to inspect and edit it.", color = TextMuted, fontSize = 12.sp)
            return@Column
        }
        HorizontalDivider(color = PanelBorder)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(node.name, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
            IconButton(onClick = onDuplicate, modifier = Modifier.size(28.dp)) { Icon(Icons.Outlined.ContentCopy, "Duplicate", tint = TextPrimary, modifier = Modifier.size(15.dp)) }
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) { Icon(Icons.Outlined.DeleteOutline, "Delete", tint = DangerRed, modifier = Modifier.size(16.dp)) }
        }
        Text("Align in Frame", color = TextMuted, fontSize = 11.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            AlignAction.entries.forEach { a ->
                FilterChip(selected = false, onClick = { onAlign(a) }, label = { Text(a.label, fontSize = 10.sp) })
            }
        }
        OutlinedTextField(value = node.text, onValueChange = { t -> onUpdate { it.copy(text = t) } }, label = { Text("Text") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
        Text("Font ${node.fontSize.roundToInt()}sp", color = TextMuted, fontSize = 11.sp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Slider(value = node.fontSize, onValueChange = { f -> onUpdate { it.copy(fontSize = f) } }, valueRange = 10f..40f, modifier = Modifier.weight(1f))
            FilterChip(selected = node.fontBold, onClick = { onUpdate { it.copy(fontBold = !it.fontBold) } }, label = { Text("B", fontWeight = FontWeight.Bold) })
        }
        Text("Size ${node.width.roundToInt()} × ${node.height.roundToInt()}  |  X ${node.x.roundToInt()} Y ${node.y.roundToInt()}", color = TextMuted, fontSize = 11.sp)
        Slider(value = node.cornerRadius, onValueChange = { r -> onUpdate { it.copy(cornerRadius = r) } }, valueRange = 0f..48f)
        Text("Corner Radius: ${node.cornerRadius.roundToInt()}dp · Opacity ${(node.opacity * 100).roundToInt()}%", color = TextMuted, fontSize = 11.sp)
        Slider(value = node.opacity, onValueChange = { o -> onUpdate { it.copy(opacity = o) } }, valueRange = 0.1f..1f)
        DesktopSwatchRow("Fill", node.fillHex) { h -> onUpdate { it.copy(fillHex = h) } }
        DesktopSwatchRow("Border", node.strokeHex) { h -> onUpdate { it.copy(strokeHex = h, strokeWidth = if (h == "#00000000") 0f else it.strokeWidth.coerceAtLeast(1f)) } }
        DesktopSwatchRow("Text", node.textColorHex) { h -> onUpdate { it.copy(textColorHex = h) } }
    }
}

@Composable
private fun DesktopSwatchRow(label: String, selected: String, onPick: (String) -> Unit) {
    Text(label, color = TextMuted, fontSize = 11.sp)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DesignPalettePresets.swatches.forEach { hex ->
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(parseHexColor(hex, Color.Transparent))
                    .border(if (selected.equals(hex, true)) 2.dp else 1.dp, if (selected.equals(hex, true)) AccentTerracotta else PanelBorder, CircleShape)
                    .clickable { onPick(hex) }
            )
        }
    }
}

@Composable
private fun TargetedEditPane(
    node: DesignNode?,
    onApplyPreset: (QuickEditPreset) -> Unit,
    onSendAiEdit: (String) -> Unit
) {
    var instruction by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Change This: ${node?.name ?: "None"}", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        if (node == null) {
            Text("Select any element on the canvas to apply instant presets or ask AI for a surgical change.", color = TextMuted, fontSize = 12.sp)
            return@Column
        }
        Text("One-tap transforms", color = TextMuted, fontSize = 11.sp)
        QuickEditPreset.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                pair.forEach { preset ->
                    OutlinedButton(onClick = { onApplyPreset(preset) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
                        Text(preset.label, fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }
        HorizontalDivider(color = PanelBorder)
        OutlinedTextField(
            value = instruction,
            onValueChange = { instruction = it },
            label = { Text("Custom AI change") },
            placeholder = { Text("Make this pill-shaped with stronger contrast") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 4
        )
        Button(
            onClick = { onSendAiEdit(instruction); instruction = "" },
            enabled = instruction.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = AccentTerracotta, contentColor = Color(0xFF1A1A1A)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Outlined.AutoAwesome, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Send Surgical Edit")
        }
    }
}

@Composable
private fun CommentsPane(
    state: DesignCanvasState,
    onToggleVisible: () -> Unit,
    onFocus: (String) -> Unit,
    onResolve: (String) -> Unit,
    onDelete: (String) -> Unit,
    onReply: (String, String) -> Unit,
    onSendToAi: (DesignComment) -> Unit
) {
    var replyDraft by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Show pins", color = TextMuted, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Switch(checked = state.showComments, onCheckedChange = { onToggleVisible() })
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.comments, key = { it.id }) { c ->
                val target = state.nodes.firstOrNull { it.id == c.nodeId }?.name ?: "Canvas"
                Surface(color = PanelElevated, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().clickable { onFocus(c.id) }) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(target, color = if (c.resolved) TextMuted else AccentTerracotta, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { onResolve(c.id) }, modifier = Modifier.size(24.dp)) { Icon(Icons.Outlined.CheckCircle, null, tint = if (c.resolved) SuccessGreen else TextMuted, modifier = Modifier.size(14.dp)) }
                            IconButton(onClick = { onSendToAi(c) }, modifier = Modifier.size(24.dp)) { Icon(Icons.Outlined.AutoAwesome, null, tint = AccentTerracotta, modifier = Modifier.size(14.dp)) }
                            IconButton(onClick = { onDelete(c.id) }, modifier = Modifier.size(24.dp)) { Icon(Icons.Outlined.DeleteOutline, null, tint = DangerRed, modifier = Modifier.size(14.dp)) }
                        }
                        Text(c.text, color = if (c.resolved) TextMuted else TextPrimary, fontSize = 12.sp)
                        c.replies.forEach { r -> Text("↳ ${r.author}: ${r.text}", color = TextMuted, fontSize = 11.sp) }
                        if (c.id == state.activeCommentId) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(value = replyDraft, onValueChange = { replyDraft = it }, placeholder = { Text("Reply…", fontSize = 11.sp) }, modifier = Modifier.weight(1f), singleLine = true)
                                IconButton(onClick = { onReply(c.id, replyDraft); replyDraft = "" }) { Icon(Icons.Outlined.Send, null, tint = AccentTerracotta, modifier = Modifier.size(16.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportPane(
    state: DesignCanvasState,
    onSelectFormat: (ExportFormat) -> Unit,
    onCopy: (String) -> Unit,
    onOpenInIde: ((String, String) -> Unit)?
) {
    val code = remember(state.nodes, state.exportFormat) {
        DesignCodeExporter.export(state.nodes, state.exportFormat)
    }
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ExportFormat.entries.forEach { fmt ->
                FilterChip(selected = state.exportFormat == fmt, onClick = { onSelectFormat(fmt) }, label = { Text(fmt.label, fontSize = 10.sp) })
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(CanvasBg)
                .border(1.dp, PanelBorder, RoundedCornerShape(10.dp))
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState())
                .padding(10.dp)
        ) {
            Text(code, color = Color(0xFFE5E7EB), fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 16.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onCopy(code) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Copy", fontSize = 12.sp)
            }
            if (onOpenInIde != null) {
                OutlinedButton(onClick = { onOpenInIde("DesignScreen.${state.exportFormat.extension}", code) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Code, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Open in IDE", fontSize = 12.sp)
                }
            }
        }
    }
}

private fun copySystemClipboard(text: String) {
    runCatching {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
    }
}
