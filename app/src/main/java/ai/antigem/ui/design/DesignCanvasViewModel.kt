package ai.antigem.ui.design

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure-Kotlin state holder for the Figma-style Design Canvas:
 * - Multi-select, Group / Ungroup, Rotation, Resize, Z-order Front/Back
 * - Freehand Pen strokes, Shapes (Rect, Circle, Line, Arrow), Sticky Notes, Images
 * - Align & Distribute tools, Smart snap guides, Figma pixel grid toggle
 * - Local project save / Open Recent / New Canvas (pure java.io.File JSON)
 * - AI JSON import (turns AI output into live editable elements on canvas!)
 * - Pinned comments, targeted edits, live voice call bar, 50-step Undo/Redo
 */
class DesignCanvasViewModel(
    private val storageDir: File? = File(System.getProperty("user.home", "."), ".antigem/design_projects")
) {
    private val undoStack = ArrayDeque<List<DesignNode>>()
    private val redoStack = ArrayDeque<List<DesignNode>>()
    private val maxHistory = 50
    private var activeStrokePoints = mutableListOf<StrokePoint>()

    private val initialNodes = DesignTemplates.all.first().buildNodes()
    private val _state = MutableStateFlow(
        DesignCanvasState(
            projectName = "Mobile Login Concept",
            nodes = initialNodes,
            selectedNodeIds = setOfNotNull(initialNodes.firstOrNull()?.id),
            comments = listOf(
                DesignComment(
                    id = "c_welcome",
                    nodeId = "login_cta",
                    x = 340f,
                    y = 468f,
                    author = "Design Review",
                    text = "Try pill shape (26dp radius) or bump contrast slightly on this CTA."
                )
            ),
            recentProjects = loadRecentSummaries()
        )
    )
    val state: StateFlow<DesignCanvasState> = _state.asStateFlow()

    private fun pushHistory(snapshot: List<DesignNode>) {
        if (undoStack.size >= maxHistory) undoStack.removeFirst()
        undoStack.addLast(snapshot)
        redoStack.clear()
    }

    fun renameProject(name: String) {
        _state.update { it.copy(projectName = name.ifBlank { "Untitled Canvas" }) }
    }

    fun toggleThemeMode() {
        _state.update {
            it.copy(themeMode = if (it.themeMode == CanvasThemeMode.DARK) CanvasThemeMode.PITCH else CanvasThemeMode.DARK)
        }
    }

    fun selectTool(tool: DesignTool) {
        _state.update { it.copy(activeTool = tool) }
    }

    fun selectNode(id: String?, additive: Boolean = false) {
        _state.update { s ->
            if (id == null) {
                s.copy(selectedNodeIds = emptySet(), guides = emptyList())
            } else {
                val target = s.nodes.firstOrNull { it.id == id }
                val groupMembers = target?.groupId?.let { gid ->
                    s.nodes.filter { it.groupId == gid }.map { it.id }.toSet()
                } ?: setOf(id)
                val next = if (additive) {
                    if (groupMembers.all { it in s.selectedNodeIds }) s.selectedNodeIds - groupMembers
                    else s.selectedNodeIds + groupMembers
                } else groupMembers
                s.copy(selectedNodeIds = next, guides = emptyList())
            }
        }
    }

    fun selectAll() {
        _state.update { s ->
            s.copy(selectedNodeIds = s.nodes.filter { it.visible && !it.locked }.map { it.id }.toSet())
        }
    }

    fun groupSelected() {
        val current = _state.value
        if (current.selectedNodeIds.size < 2) return
        val gid = "grp_${UUID.randomUUID().toString().take(5)}"
        pushHistory(current.nodes)
        _state.update { s ->
            s.copy(
                nodes = s.nodes.map { n -> if (n.id in s.selectedNodeIds) n.copy(groupId = gid) else n },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun ungroupSelected() {
        val current = _state.value
        if (current.selectedNodeIds.isEmpty()) return
        pushHistory(current.nodes)
        _state.update { s ->
            s.copy(
                nodes = s.nodes.map { n -> if (n.id in s.selectedNodeIds) n.copy(groupId = null) else n },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun toggleGrid() {
        _state.update { it.copy(showGrid = !it.showGrid) }
    }

    fun togglePixelGrid() {
        _state.update { it.copy(showPixelGrid = !it.showPixelGrid) }
    }

    fun toggleSnapToGrid() {
        _state.update { it.copy(snapToGrid = !it.snapToGrid) }
    }

    fun toggleCommentsVisible() {
        _state.update { it.copy(showComments = !it.showComments) }
    }

    fun togglePreviewMode() {
        _state.update { it.copy(previewMode = !it.previewMode, guides = emptyList()) }
    }

    fun setExportFormat(format: ExportFormat) {
        _state.update { it.copy(exportFormat = format) }
    }

    fun updateZoom(newZoom: Float) {
        _state.update { it.copy(zoom = newZoom.coerceIn(0.2f, 4.0f)) }
    }

    fun zoomTo100() {
        _state.update { it.copy(zoom = 1.0f) }
    }

    fun panBy(dx: Float, dy: Float) {
        _state.update { it.copy(panX = it.panX + dx, panY = it.panY + dy) }
    }

    fun resetViewport() {
        _state.update { it.copy(zoom = 0.85f, panX = 64f, panY = 64f, guides = emptyList()) }
    }

    // ---- Freehand Pen Drawing ----

    fun startPenStroke(canvasX: Float, canvasY: Float) {
        activeStrokePoints = mutableListOf(StrokePoint(canvasX, canvasY))
    }

    fun extendPenStroke(canvasX: Float, canvasY: Float) {
        if (activeStrokePoints.isEmpty()) return
        val last = activeStrokePoints.last()
        if (abs(canvasX - last.x) + abs(canvasY - last.y) >= 2f) {
            activeStrokePoints.add(StrokePoint(canvasX, canvasY))
        }
    }

    fun finishPenStroke(strokeHex: String = "#E88B4D", strokeWidth: Float = 3f) {
        if (activeStrokePoints.size < 2) {
            activeStrokePoints.clear()
            return
        }
        val pts = activeStrokePoints.toList()
        activeStrokePoints.clear()
        val minX = pts.minOf { it.x }
        val minY = pts.minOf { it.y }
        val maxX = pts.maxOf { it.x }
        val maxY = pts.maxOf { it.y }
        val node = DesignNode(
            id = "pen_${UUID.randomUUID().toString().take(6)}",
            type = DesignNodeType.PEN_STROKE,
            name = "Drawing",
            x = minX,
            y = minY,
            width = max(12f, maxX - minX),
            height = max(12f, maxY - minY),
            fillHex = "#00000000",
            strokeHex = strokeHex,
            strokeWidth = strokeWidth,
            strokePoints = pts
        )
        pushHistory(_state.value.nodes)
        _state.update {
            it.copy(
                nodes = it.nodes + node,
                selectedNodeIds = setOf(node.id),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    // ---- Live Agent Call Controls ----

    fun startOrStopLocalCall(onStartExternal: (() -> Unit)?, onEndExternal: (() -> Unit)?) {
        val current = _state.value.liveCall
        if (current.active) {
            onEndExternal?.invoke()
            _state.update { it.copy(liveCall = LiveCallUiState()) }
        } else {
            onStartExternal?.invoke()
            _state.update {
                it.copy(
                    liveCall = LiveCallUiState(
                        active = true,
                        phase = LiveCallPhase.LISTENING,
                        lastCaption = "Live with design agent — select any element and speak your edit."
                    )
                )
            }
        }
    }

    fun toggleLiveCallMute() {
        _state.update { s -> s.copy(liveCall = s.liveCall.copy(muted = !s.liveCall.muted)) }
    }

    fun pushLiveCallCaption(text: String) {
        _state.update { s -> s.copy(liveCall = s.liveCall.copy(lastCaption = text)) }
    }

    // ---- Comments ----

    fun addComment(canvasX: Float, canvasY: Float, text: String, nodeId: String? = null) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val comment = DesignComment(
            id = "c_${UUID.randomUUID().toString().take(6)}",
            nodeId = nodeId,
            x = canvasX,
            y = canvasY,
            text = clean
        )
        _state.update {
            it.copy(
                comments = it.comments + comment,
                activeCommentId = comment.id,
                showComments = true,
                activeTool = DesignTool.SELECT
            )
        }
    }

    fun addCommentReply(commentId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val reply = DesignCommentReply(id = "r_${UUID.randomUUID().toString().take(5)}", text = clean)
        _state.update { s ->
            s.copy(comments = s.comments.map { c -> if (c.id == commentId) c.copy(replies = c.replies + reply) else c })
        }
    }

    fun toggleCommentResolved(commentId: String) {
        _state.update { s ->
            s.copy(comments = s.comments.map { c -> if (c.id == commentId) c.copy(resolved = !c.resolved) else c })
        }
    }

    fun deleteComment(commentId: String) {
        _state.update { s ->
            s.copy(
                comments = s.comments.filterNot { it.id == commentId },
                activeCommentId = if (s.activeCommentId == commentId) null else s.activeCommentId
            )
        }
    }

    fun focusComment(commentId: String) {
        val c = _state.value.comments.firstOrNull { it.id == commentId } ?: return
        _state.update {
            it.copy(
                activeCommentId = commentId,
                selectedNodeIds = c.nodeId?.let { nid -> setOf(nid) } ?: it.selectedNodeIds
            )
        }
    }

    // ---- Element Creation ----

    fun addNodeFromTool(tool: DesignTool, canvasX: Float = 64f, canvasY: Float = 120f) {
        val current = _state.value
        val sx = snap(canvasX, current)
        val sy = snap(canvasY, current)
        val id = "node_${UUID.randomUUID().toString().take(6)}"
        val node = when (tool) {
            DesignTool.FRAME -> DesignNode(id = id, type = DesignNodeType.FRAME, name = "Frame", x = sx, y = sy, width = current.activePreset.width, height = current.activePreset.height, fillHex = "#1A1A1A", strokeHex = "#3F3F3F", cornerRadius = 28f)
            DesignTool.CIRCLE -> DesignNode(id = id, type = DesignNodeType.CIRCLE, name = "Circle", x = sx, y = sy, width = 100f, height = 100f, fillHex = "#E88B4D", strokeWidth = 0f, cornerRadius = 50f)
            DesignTool.LINE -> DesignNode(id = id, type = DesignNodeType.LINE, name = "Line", x = sx, y = sy, width = 180f, height = 8f, fillHex = "#00000000", strokeHex = "#A8A29E", strokeWidth = 2.5f)
            DesignTool.ARROW -> DesignNode(id = id, type = DesignNodeType.ARROW, name = "Arrow", x = sx, y = sy, width = 160f, height = 24f, fillHex = "#00000000", strokeHex = "#E88B4D", strokeWidth = 3f)
            DesignTool.STICKY -> DesignNode(id = id, type = DesignNodeType.STICKY_NOTE, name = "Sticky Note", x = sx, y = sy, width = 180f, height = 150f, fillHex = "#FDE047", strokeWidth = 0f, cornerRadius = 10f, text = "Write a note…", textColorHex = "#1A1A1A", fontSize = 14f, fontBold = true)
            DesignTool.IMAGE -> DesignNode(id = id, type = DesignNodeType.IMAGE, name = "Image", x = sx, y = sy, width = 220f, height = 150f, fillHex = "#2E2E2E", strokeHex = "#4B5563", cornerRadius = 14f, text = "Image Slot\n(Drop or AI Generate)", textColorHex = "#A8A29E", fontSize = 12f)
            DesignTool.TEXT -> DesignNode(id = id, type = DesignNodeType.TEXT, name = "Text", x = sx, y = sy, width = 200f, height = 36f, fillHex = "#00000000", strokeWidth = 0f, text = "Double-edit text", textColorHex = "#F5F2EC", fontSize = 20f, fontBold = true)
            DesignTool.BUTTON -> DesignNode(id = id, type = DesignNodeType.BUTTON, name = "Button", x = sx, y = sy, width = 180f, height = 48f, fillHex = "#E88B4D", strokeWidth = 0f, cornerRadius = 14f, text = "Continue", textColorHex = "#1A1A1A", fontSize = 15f, fontBold = true)
            DesignTool.CARD -> DesignNode(id = id, type = DesignNodeType.CARD, name = "Card", x = sx, y = sy, width = 220f, height = 140f, fillHex = "#242424", strokeHex = "#3F3F3F", cornerRadius = 18f, text = "Card content", textColorHex = "#F5F2EC", fontSize = 14f)
            DesignTool.INPUT -> DesignNode(id = id, type = DesignNodeType.INPUT, name = "Input", x = sx, y = sy, width = 240f, height = 48f, fillHex = "#242424", strokeHex = "#3F3F3F", cornerRadius = 12f, text = "Placeholder…", textColorHex = "#A8A29E", fontSize = 14f)
            DesignTool.NAVBAR -> DesignNode(id = id, type = DesignNodeType.NAVBAR, name = "Navbar", x = sx, y = sy, width = 342f, height = 48f, fillHex = "#242424", strokeHex = "#333333", cornerRadius = 14f, text = "Screen Title", textColorHex = "#F5F2EC", fontSize = 16f, fontBold = true)
            DesignTool.BADGE -> DesignNode(id = id, type = DesignNodeType.BADGE, name = "Badge", x = sx, y = sy, width = 96f, height = 28f, fillHex = "#3A271B", strokeHex = "#E88B4D", cornerRadius = 14f, text = "NEW", textColorHex = "#E88B4D", fontSize = 11f, fontBold = true)
            DesignTool.DIVIDER -> DesignNode(id = id, type = DesignNodeType.DIVIDER, name = "Divider", x = sx, y = sy, width = 260f, height = 2f, fillHex = "#3F3F3F", strokeWidth = 0f, cornerRadius = 1f)
            else -> DesignNode(id = id, type = DesignNodeType.RECTANGLE, name = "Rectangle", x = sx, y = sy, width = 140f, height = 100f, fillHex = "#2E2E2E", strokeHex = "#4B5563", cornerRadius = 12f)
        }
        pushHistory(current.nodes)
        _state.update {
            it.copy(
                nodes = it.nodes + node,
                selectedNodeIds = setOf(node.id),
                activeTool = DesignTool.SELECT,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    /** Imports editable AI-generated nodes from JSON directly onto the canvas. */
    fun importAiJsonNodes(rawJson: String, replaceSelected: Boolean = false): Int {
        val parsed = DesignCodeExporter.parseNodesFromJson(rawJson)
        if (parsed.isEmpty()) return 0
        val current = _state.value
        pushHistory(current.nodes)
        val remaining = if (replaceSelected) current.nodes.filterNot { it.id in current.selectedNodeIds } else current.nodes
        _state.update {
            it.copy(
                nodes = remaining + parsed,
                selectedNodeIds = parsed.map { n -> n.id }.toSet(),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        return parsed.size
    }

    // ---- Move / Resize / Rotate / Align / Distribute ----

    fun moveSelectedBy(dx: Float, dy: Float) {
        val current = _state.value
        if (current.selectedNodeIds.isEmpty()) return
        val guides = mutableListOf<AlignmentGuide>()
        val primary = current.selectedNode
        var snappedDx = dx
        var snappedDy = dy

        if (primary != null && !primary.locked && current.selectedNodeIds.size == 1) {
            val nx = primary.x + dx
            val ny = primary.y + dy
            val cx = nx + primary.width / 2f
            val cy = ny + primary.height / 2f
            val threshold = 6f
            current.nodes.filter { it.id != primary.id && it.visible }.forEach { other ->
                val ocx = other.x + other.width / 2f
                val ocy = other.y + other.height / 2f
                if (abs(cx - ocx) < threshold) {
                    snappedDx = (ocx - primary.width / 2f) - primary.x
                    guides.add(AlignmentGuide(true, ocx))
                } else if (abs(nx - other.x) < threshold) {
                    snappedDx = other.x - primary.x
                    guides.add(AlignmentGuide(true, other.x))
                }
                if (abs(cy - ocy) < threshold) {
                    snappedDy = (ocy - primary.height / 2f) - primary.y
                    guides.add(AlignmentGuide(false, ocy))
                } else if (abs(ny - other.y) < threshold) {
                    snappedDy = other.y - primary.y
                    guides.add(AlignmentGuide(false, other.y))
                }
            }
        }

        _state.update { s ->
            s.copy(
                nodes = s.nodes.map { n ->
                    if (n.id in s.selectedNodeIds && !n.locked) {
                        val movedPts = if (n.strokePoints.isNotEmpty()) {
                            n.strokePoints.map { StrokePoint(it.x + snappedDx, it.y + snappedDy) }
                        } else n.strokePoints
                        n.copy(x = n.x + snappedDx, y = n.y + snappedDy, strokePoints = movedPts)
                    } else n
                },
                guides = guides
            )
        }
    }

    fun resizeSelectedBy(dw: Float, dh: Float) {
        val id = _state.value.selectedNodeId ?: return
        _state.update { s ->
            s.copy(
                nodes = s.nodes.map { n ->
                    if (n.id == id && !n.locked) {
                        n.copy(
                            width = (n.width + dw).coerceIn(20f, 1600f),
                            height = (n.height + dh).coerceIn(4f, 1600f)
                        )
                    } else n
                }
            )
        }
    }

    fun alignSelected(action: AlignAction) {
        val current = _state.value
        val selected = current.selectedNodes.filter { !it.locked }
        if (selected.isEmpty()) return
        val ref = current.nodes.firstOrNull { it.id == selected.first().parentId }
            ?: current.nodes.firstOrNull { it.type == DesignNodeType.FRAME && it.id !in current.selectedNodeIds }
            ?: DesignNode("_vp", DesignNodeType.FRAME, "Frame", 0f, 0f, current.activePreset.width, current.activePreset.height)
        pushHistory(current.nodes)
        _state.update { s ->
            s.copy(
                nodes = s.nodes.map { n ->
                    if (n.id !in s.selectedNodeIds || n.locked) return@map n
                    val (nx, ny) = when (action) {
                        AlignAction.LEFT -> (ref.x + 24f) to n.y
                        AlignAction.CENTER_H -> (ref.x + (ref.width - n.width) / 2f) to n.y
                        AlignAction.RIGHT -> (ref.x + ref.width - n.width - 24f) to n.y
                        AlignAction.TOP -> n.x to (ref.y + 24f)
                        AlignAction.CENTER_V -> n.x to (ref.y + (ref.height - n.height) / 2f)
                        AlignAction.BOTTOM -> n.x to (ref.y + ref.height - n.height - 24f)
                        AlignAction.CENTER_FRAME -> (ref.x + (ref.width - n.width) / 2f) to (ref.y + (ref.height - n.height) / 2f)
                    }
                    n.copy(x = nx, y = ny)
                },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun distributeSelected(action: DistributeAction) {
        val current = _state.value
        val selected = current.selectedNodes.filter { !it.locked }
        if (selected.size < 3) return
        pushHistory(current.nodes)
        val updates = mutableMapOf<String, Pair<Float, Float>>()
        if (action == DistributeAction.HORIZONTAL) {
            val sorted = selected.sortedBy { it.x }
            val minX = sorted.first().x
            val maxX = sorted.last().x
            val step = (maxX - minX) / (sorted.size - 1)
            sorted.forEachIndexed { i, n -> updates[n.id] = (minX + step * i) to n.y }
        } else {
            val sorted = selected.sortedBy { it.y }
            val minY = sorted.first().y
            val maxY = sorted.last().y
            val step = (maxY - minY) / (sorted.size - 1)
            sorted.forEachIndexed { i, n -> updates[n.id] = n.x to (minY + step * i) }
        }
        _state.update { s ->
            s.copy(
                nodes = s.nodes.map { n -> updates[n.id]?.let { (nx, ny) -> n.copy(x = nx, y = ny) } ?: n },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun bringToFront() {
        val current = _state.value
        if (current.selectedNodeIds.isEmpty()) return
        pushHistory(current.nodes)
        val rest = current.nodes.filterNot { it.id in current.selectedNodeIds }
        val sel = current.nodes.filter { it.id in current.selectedNodeIds }
        _state.update { it.copy(nodes = rest + sel, canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty()) }
    }

    fun sendToBack() {
        val current = _state.value
        if (current.selectedNodeIds.isEmpty()) return
        pushHistory(current.nodes)
        val sel = current.nodes.filter { it.id in current.selectedNodeIds }
        val rest = current.nodes.filterNot { it.id in current.selectedNodeIds }
        _state.update { it.copy(nodes = sel + rest, canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty()) }
    }

    fun applyQuickStyle(preset: QuickEditPreset) {
        updateSelected { n ->
            when (preset) {
                QuickEditPreset.PILL -> n.copy(cornerRadius = (n.height / 2f).coerceAtMost(48f))
                QuickEditPreset.ACCENT -> n.copy(fillHex = "#E88B4D", strokeWidth = 0f, textColorHex = "#1A1A1A", fontBold = true)
                QuickEditPreset.OUTLINE -> n.copy(fillHex = "#00000000", strokeHex = "#E88B4D", strokeWidth = 1.5f, textColorHex = "#E88B4D")
                QuickEditPreset.ELEVATED -> n.copy(fillHex = "#282828", strokeHex = "#3F3F3F", strokeWidth = 1f, cornerRadius = 20f)
                QuickEditPreset.BOLD_TITLE -> n.copy(fontSize = 24f, fontBold = true, textColorHex = "#F5F2EC")
                QuickEditPreset.COMPACT -> n.copy(height = (n.height * 0.8f).coerceAtLeast(32f), fontSize = (n.fontSize - 1f).coerceAtLeast(11f))
                QuickEditPreset.ROTATE_15 -> n.copy(rotationDeg = (n.rotationDeg + 15f) % 360f)
                QuickEditPreset.RESET_ROTATE -> n.copy(rotationDeg = 0f)
            }
        }
    }

    fun applyDevicePreset(preset: DevicePreset) {
        val current = _state.value
        val frame = current.nodes.firstOrNull { it.type == DesignNodeType.FRAME }
        pushHistory(current.nodes)
        _state.update { s ->
            val updated = if (frame != null) s.nodes.map { if (it.id == frame.id) it.copy(width = preset.width, height = preset.height) else it } else s.nodes
            s.copy(activePreset = preset, nodes = updated, canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
        }
    }

    fun clearGuides() {
        _state.update { it.copy(guides = emptyList()) }
    }

    fun updateSelected(transform: (DesignNode) -> DesignNode) {
        val current = _state.value
        if (current.selectedNodeIds.isEmpty()) return
        pushHistory(current.nodes)
        _state.update { s ->
            s.copy(
                nodes = s.nodes.map { n -> if (n.id in s.selectedNodeIds) transform(n) else n },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun duplicateSelected() {
        val current = _state.value
        val targets = current.selectedNodes
        if (targets.isEmpty()) return
        pushHistory(current.nodes)
        val copies = targets.map { t ->
            t.copy(
                id = "node_${UUID.randomUUID().toString().take(6)}",
                name = "${t.name} Copy",
                x = t.x + 24f,
                y = t.y + 24f,
                strokePoints = t.strokePoints.map { StrokePoint(it.x + 24f, it.y + 24f) }
            )
        }
        _state.update {
            it.copy(
                nodes = it.nodes + copies,
                selectedNodeIds = copies.map { c -> c.id }.toSet(),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun deleteSelected() {
        val current = _state.value
        if (current.selectedNodeIds.isEmpty()) return
        pushHistory(current.nodes)
        _state.update { s ->
            val remaining = s.nodes.filterNot { it.id in s.selectedNodeIds }
            s.copy(
                nodes = remaining,
                selectedNodeIds = emptySet(),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun toggleVisibility(id: String) {
        _state.update { s -> s.copy(nodes = s.nodes.map { n -> if (n.id == id) n.copy(visible = !n.visible) else n }) }
    }

    fun toggleLock(id: String) {
        _state.update { s -> s.copy(nodes = s.nodes.map { n -> if (n.id == id) n.copy(locked = !n.locked) else n }) }
    }

    fun moveLayerUp(id: String) {
        val list = _state.value.nodes.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx in 0 until list.lastIndex) {
            pushHistory(_state.value.nodes)
            val tmp = list[idx]; list[idx] = list[idx + 1]; list[idx + 1] = tmp
            _state.update { it.copy(nodes = list, canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty()) }
        }
    }

    fun moveLayerDown(id: String) {
        val list = _state.value.nodes.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx > 0) {
            pushHistory(_state.value.nodes)
            val tmp = list[idx]; list[idx] = list[idx - 1]; list[idx - 1] = tmp
            _state.update { it.copy(nodes = list, canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty()) }
        }
    }

    fun applyTemplate(template: DesignTemplate) {
        val current = _state.value
        pushHistory(current.nodes)
        val built = template.buildNodes()
        _state.update {
            it.copy(
                projectName = template.name,
                nodes = built,
                activePreset = template.preset,
                selectedNodeIds = setOfNotNull(built.firstOrNull()?.id),
                zoom = 0.85f,
                panX = 64f,
                panY = 64f,
                guides = emptyList(),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun newCanvas(name: String = "Untitled Canvas") {
        undoStack.clear()
        redoStack.clear()
        _state.update {
            DesignCanvasState(
                projectId = "proj_${UUID.randomUUID().toString().take(6)}",
                projectName = name,
                recentProjects = loadRecentSummaries(),
                themeMode = it.themeMode
            )
        }
    }

    fun saveProjectLocally(): Boolean {
        val dir = storageDir ?: return false
        return runCatching {
            dir.mkdirs()
            val s = _state.value
            val file = File(dir, "${s.projectId}.json")
            file.writeText(DesignCodeExporter.exportJsonTokens(s.nodes, s.projectName))
            _state.update { it.copy(recentProjects = loadRecentSummaries()) }
            true
        }.getOrDefault(false)
    }

    fun openProject(projectId: String): Boolean {
        val dir = storageDir ?: return false
        return runCatching {
            val file = File(dir, "$projectId.json")
            if (!file.exists()) return false
            val raw = file.readText()
            val name = Regex("\"projectName\"\\s*:\\s*\"([^\"]+)\"").find(raw)?.groupValues?.get(1) ?: "Untitled Canvas"
            val parsed = DesignCodeExporter.parseNodesFromJson(raw)
            undoStack.clear()
            redoStack.clear()
            _state.update {
                it.copy(
                    projectId = projectId,
                    projectName = name,
                    nodes = parsed,
                    selectedNodeIds = emptySet(),
                    recentProjects = loadRecentSummaries(),
                    canUndo = false,
                    canRedo = false
                )
            }
            true
        }.getOrDefault(false)
    }

    private fun loadRecentSummaries(): List<DesignProjectSummary> {
        val dir = storageDir ?: return emptyList()
        if (!dir.exists()) return emptyList()
        val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
        return dir.listFiles { f -> f.extension == "json" }
            ?.sortedByDescending { it.lastModified() }
            ?.take(12)
            ?.map { f ->
                val raw = runCatching { f.readText() }.getOrDefault("")
                val name = Regex("\"projectName\"\\s*:\\s*\"([^\"]+)\"").find(raw)?.groupValues?.get(1) ?: f.nameWithoutExtension
                val count = Regex("\"type\"").findAll(raw).count()
                DesignProjectSummary(f.nameWithoutExtension, name, fmt.format(Date(f.lastModified())), count)
            } ?: emptyList()
    }

    fun clearCanvas() {
        val current = _state.value
        if (current.nodes.isEmpty()) return
        pushHistory(current.nodes)
        _state.update { it.copy(nodes = emptyList(), selectedNodeIds = emptySet(), guides = emptyList(), canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty()) }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val current = _state.value.nodes
        val previous = undoStack.removeLast()
        redoStack.addLast(current)
        _state.update { s ->
            val validIds = previous.map { it.id }.toSet()
            s.copy(nodes = previous, selectedNodeIds = s.selectedNodeIds.intersect(validIds), canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
        }
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val current = _state.value.nodes
        val next = redoStack.removeLast()
        undoStack.addLast(current)
        _state.update { s ->
            val validIds = next.map { it.id }.toSet()
            s.copy(nodes = next, selectedNodeIds = s.selectedNodeIds.intersect(validIds), canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
        }
    }

    private fun snap(value: Float, state: DesignCanvasState): Float {
        if (!state.snapToGrid) return value
        val g = state.gridSize.coerceAtLeast(1f)
        return (value / g).roundToInt() * g
    }
}
