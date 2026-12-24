package ai.antigem.ui.design

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

class DesignCanvasViewModel {
    private val _state = MutableStateFlow(
        DesignCanvasState(
            nodes = DesignTemplates.all.first { it.id == "dashboard-wire" }.nodes
        )
    )
    val state: StateFlow<DesignCanvasState> = _state.asStateFlow()

    private val undoStack = ArrayDeque<List<DesignNode>>()
    private val redoStack = ArrayDeque<List<DesignNode>>()
    private val maxHistory = 60

    private val storageDir: File
        get() = File(System.getProperty("user.home"), ".antigem/design_canvas").apply { mkdirs() }

    init {
        refreshRecentProjects()
    }

    private fun pushHistory(previous: List<DesignNode>) {
        if (undoStack.size >= maxHistory) undoStack.removeFirst()
        undoStack.addLast(previous)
        redoStack.clear()
    }

    private fun snap(value: Float): Float {
        val s = _state.value
        if (!s.snapToGrid || s.gridSize <= 0f) return value
        return (value / s.gridSize).roundToInt() * s.gridSize
    }

    fun selectTool(tool: DesignTool) {
        _state.update { it.copy(activeTool = tool) }
    }

    fun selectNode(id: String?, additive: Boolean = false) {
        _state.update { current ->
            if (id == null) {
                current.copy(selectedNodeIds = emptySet())
            } else {
                val target = current.nodes.find { it.id == id }
                val groupMembers = if (target?.groupId != null) {
                    current.nodes.filter { it.groupId == target.groupId }.map { it.id }.toSet()
                } else {
                    setOf(id)
                }
                val next = if (additive) {
                    if (id in current.selectedNodeIds) current.selectedNodeIds - groupMembers
                    else current.selectedNodeIds + groupMembers
                } else {
                    groupMembers
                }
                current.copy(selectedNodeIds = next)
            }
        }
    }

    fun selectAll() {
        _state.update { current ->
            current.copy(selectedNodeIds = current.nodes.filter { it.isVisible && !it.isLocked }.map { it.id }.toSet())
        }
    }

    fun groupSelected() {
        val ids = _state.value.selectedNodeIds
        if (ids.size < 2) return
        val groupId = "grp-" + UUID.randomUUID().toString().take(6)
        _state.update { current ->
            pushHistory(current.nodes)
            current.copy(
                nodes = current.nodes.map { if (it.id in ids) it.copy(groupId = groupId) else it },
                canUndo = undoStack.isNotEmpty(),
                canRedo = false,
                statusMessage = "Grouped ${ids.size} elements"
            )
        }
    }

    fun ungroupSelected() {
        val ids = _state.value.selectedNodeIds
        if (ids.isEmpty()) return
        _state.update { current ->
            pushHistory(current.nodes)
            current.copy(
                nodes = current.nodes.map { if (it.id in ids) it.copy(groupId = null) else it },
                canUndo = undoStack.isNotEmpty(),
                canRedo = false,
                statusMessage = "Ungrouped selection"
            )
        }
    }

    fun addNodeFromTool(tool: DesignTool, x: Float = 260f, y: Float = 180f) {
        val node = when (tool) {
            DesignTool.FRAME -> DesignNode(type = DesignNodeType.FRAME, name = "Frame", x = snap(x), y = snap(y), width = 420f, height = 300f, fillHex = "#181B22", strokeHex = "#334155", cornerRadius = 16f)
            DesignTool.RECTANGLE -> DesignNode(type = DesignNodeType.RECTANGLE, name = "Rectangle", x = snap(x), y = snap(y), width = 180f, height = 110f, fillHex = "#2B313C", strokeHex = "#475569", cornerRadius = 12f)
            DesignTool.CIRCLE -> DesignNode(type = DesignNodeType.CIRCLE, name = "Ellipse", x = snap(x), y = snap(y), width = 120f, height = 120f, fillHex = "#6366F1", strokeHex = "#818CF8", strokeWidth = 0f, cornerRadius = 999f)
            DesignTool.LINE -> DesignNode(type = DesignNodeType.LINE, name = "Line", x = snap(x), y = snap(y), width = 180f, height = 4f, fillHex = "#94A3B8", strokeHex = "#94A3B8", strokeWidth = 0f, cornerRadius = 2f)
            DesignTool.ARROW -> DesignNode(type = DesignNodeType.ARROW, name = "Arrow", x = snap(x), y = snap(y), width = 180f, height = 24f, fillHex = "#38BDF8", strokeHex = "#38BDF8", strokeWidth = 0f, text = "→", fontSize = 20f, cornerRadius = 2f)
            DesignTool.TEXT -> DesignNode(type = DesignNodeType.TEXT, name = "Text", x = snap(x), y = snap(y), width = 200f, height = 44f, fillHex = "#00000000", strokeWidth = 0f, text = "Double-click to edit", fontSize = 18f, fontWeight = 600, textColorHex = "#F8FAFC")
            DesignTool.BUTTON -> DesignNode(type = DesignNodeType.BUTTON, name = "Button", x = snap(x), y = snap(y), width = 150f, height = 44f, fillHex = "#6366F1", strokeWidth = 0f, text = "Action", fontSize = 14f, fontWeight = 600, cornerRadius = 12f)
            DesignTool.STICKY_NOTE -> DesignNode(type = DesignNodeType.STICKY_NOTE, name = "Sticky Note", x = snap(x), y = snap(y), width = 180f, height = 150f, fillHex = "#FEF08A", strokeHex = "#EAB308", textColorHex = "#1E293B", text = "New note...", fontSize = 14f, cornerRadius = 8f)
            DesignTool.IMAGE -> DesignNode(type = DesignNodeType.IMAGE, name = "Image", x = snap(x), y = snap(y), width = 220f, height = 150f, fillHex = "#1E293B", strokeHex = "#475569", text = "Image Placeholder", textColorHex = "#94A3B8", cornerRadius = 12f)
            else -> return
        }
        _state.update { current ->
            pushHistory(current.nodes)
            current.copy(
                nodes = current.nodes + node,
                selectedNodeIds = setOf(node.id),
                activeTool = DesignTool.SELECT,
                canUndo = undoStack.isNotEmpty(),
                canRedo = false
            )
        }
    }

    fun addFreehandStroke(points: List<DesignPoint>, colorHex: String = "#38BDF8", strokeWidth: Float = 3f) {
        if (points.size < 2) return
        val minX = points.minOf { it.x }
        val minY = points.minOf { it.y }
        val maxX = points.maxOf { it.x }
        val maxY = points.maxOf { it.y }
        val rel = points.map { DesignPoint(it.x - minX, it.y - minY) }
        val node = DesignNode(
            type = DesignNodeType.PEN_STROKE,
            name = "Sketch",
            x = minX,
            y = minY,
            width = max(12f, maxX - minX),
            height = max(12f, maxY - minY),
            fillHex = "#00000000",
            strokeHex = colorHex,
            strokeWidth = strokeWidth,
            pathPoints = rel
        )
        _state.update { current ->
            pushHistory(current.nodes)
            current.copy(
                nodes = current.nodes + node,
                selectedNodeIds = setOf(node.id),
                canUndo = undoStack.isNotEmpty(),
                canRedo = false
            )
        }
    }

    fun deleteSelected() {
        val ids = _state.value.selectedNodeIds
        if (ids.isEmpty()) return
        _state.update { current ->
            pushHistory(current.nodes)
            current.copy(
                nodes = current.nodes.filterNot { it.id in ids },
                selectedNodeIds = emptySet(),
                canUndo = undoStack.isNotEmpty(),
                canRedo = false
            )
        }
    }

    fun duplicateSelected() {
        val ids = _state.value.selectedNodeIds
        if (ids.isEmpty()) return
        _state.update { current ->
            pushHistory(current.nodes)
            val copies = current.nodes.filter { it.id in ids }.map {
                it.copy(
                    id = UUID.randomUUID().toString().take(8),
                    name = "${it.name} Copy",
                    x = it.x + 24f,
                    y = it.y + 24f
                )
            }
            current.copy(
                nodes = current.nodes + copies,
                selectedNodeIds = copies.map { it.id }.toSet(),
                canUndo = undoStack.isNotEmpty(),
                canRedo = false
            )
        }
    }

    fun moveNode(id: String, dx: Float, dy: Float, recordHistory: Boolean = false) {
        _state.update { current ->
            val targetIds = if (id in current.selectedNodeIds) current.selectedNodeIds else setOf(id)
            if (recordHistory) pushHistory(current.nodes)
            current.copy(
                nodes = current.nodes.map { n ->
                    if (n.id in targetIds && !n.isLocked) {
                        n.copy(x = n.x + dx, y = n.y + dy)
                    } else n
                },
                canUndo = undoStack.isNotEmpty(),
                canRedo = if (recordHistory) false else current.canRedo
            )
        }
    }

    fun resizeNode(id: String, newWidth: Float, newHeight: Float) {
        _state.update { current ->
            current.copy(
                nodes = current.nodes.map { n ->
                    if (n.id == id && !n.isLocked) {
                        n.copy(
                            width = max(16f, newWidth),
                            height = max(4f, newHeight)
                        )
                    } else n
                }
            )
        }
    }

    fun updateSelected(transform: (DesignNode) -> DesignNode) {
        val ids = _state.value.selectedNodeIds
        if (ids.isEmpty()) return
        _state.update { current ->
            pushHistory(current.nodes)
            current.copy(
                nodes = current.nodes.map { if (it.id in ids && !it.isLocked) transform(it) else it },
                canUndo = undoStack.isNotEmpty(),
                canRedo = false
            )
        }
    }

    fun updateNodeText(id: String, text: String) {
        _state.update { current ->
            current.copy(nodes = current.nodes.map { if (it.id == id) it.copy(text = text) else it })
        }
    }

    fun updateNodeColor(id: String, fillHex: String) = updateSelected { if (it.id == id) it.copy(fillHex = fillHex) else it }
    fun updateNodeOpacity(id: String, opacity: Float) = updateSelected { if (it.id == id) it.copy(opacity = opacity.coerceIn(0.05f, 1f)) else it }
    fun updateNodeCornerRadius(id: String, radius: Float) = updateSelected { if (it.id == id) it.copy(cornerRadius = radius.coerceIn(0f, 999f)) else it }
    fun updateNodeRotation(id: String, degrees: Float) = updateSelected { if (it.id == id) it.copy(rotation = ((degrees % 360f) + 360f) % 360f) else it }

    fun moveLayerUp(id: String) {
        _state.update { current ->
            val list = current.nodes.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx in 0 until list.lastIndex) {
                pushHistory(current.nodes)
                val item = list.removeAt(idx)
                list.add(idx + 1, item)
            }
            current.copy(nodes = list, canUndo = undoStack.isNotEmpty(), canRedo = false)
        }
    }

    fun moveLayerDown(id: String) {
        _state.update { current ->
            val list = current.nodes.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx > 0) {
                pushHistory(current.nodes)
                val item = list.removeAt(idx)
                list.add(idx - 1, item)
            }
            current.copy(nodes = list, canUndo = undoStack.isNotEmpty(), canRedo = false)
        }
    }

    fun bringToFront(id: String) {
        _state.update { current ->
            val list = current.nodes.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx in 0 until list.lastIndex) {
                pushHistory(current.nodes)
                val item = list.removeAt(idx)
                list.add(item)
            }
            current.copy(nodes = list, canUndo = undoStack.isNotEmpty(), canRedo = false)
        }
    }

    fun sendToBack(id: String) {
        _state.update { current ->
            val list = current.nodes.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx > 0) {
                pushHistory(current.nodes)
                val item = list.removeAt(idx)
                list.add(0, item)
            }
            current.copy(nodes = list, canUndo = undoStack.isNotEmpty(), canRedo = false)
        }
    }

    fun toggleLock(id: String) {
        _state.update { current ->
            current.copy(nodes = current.nodes.map { if (it.id == id) it.copy(isLocked = !it.isLocked) else it })
        }
    }

    fun toggleVisibility(id: String) {
        _state.update { current ->
            current.copy(nodes = current.nodes.map { if (it.id == id) it.copy(isVisible = !it.isVisible) else it })
        }
    }

    fun alignSelected(option: AlignOption) {
        val selected = _state.value.selectedNodes
        if (selected.isEmpty()) return
        val minX = if (selected.size > 1) selected.minOf { it.x } else 0f
        val maxX = if (selected.size > 1) selected.maxOf { it.x + it.width } else _state.value.canvasWidth
        val minY = if (selected.size > 1) selected.minOf { it.y } else 0f
        val maxY = if (selected.size > 1) selected.maxOf { it.y + it.height } else _state.value.canvasHeight
        val centerX = (minX + maxX) / 2f
        val centerY = (minY + maxY) / 2f
        updateSelected { n ->
            when (option) {
                AlignOption.LEFT -> n.copy(x = minX)
                AlignOption.CENTER_H -> n.copy(x = centerX - n.width / 2f)
                AlignOption.RIGHT -> n.copy(x = maxX - n.width)
                AlignOption.TOP -> n.copy(y = minY)
                AlignOption.CENTER_V -> n.copy(y = centerY - n.height / 2f)
                AlignOption.BOTTOM -> n.copy(y = maxY - n.height)
            }
        }
    }

    fun distributeSelected(option: DistributeOption) {
        val selected = _state.value.selectedNodes
        if (selected.size < 3) return
        _state.update { current ->
            pushHistory(current.nodes)
            val updates = mutableMapOf<String, DesignNode>()
            if (option == DistributeOption.HORIZONTAL) {
                val sorted = selected.sortedBy { it.x }
                val firstX = sorted.first().x
                val lastX = sorted.last().x
                val step = (lastX - firstX) / (sorted.size - 1)
                sorted.forEachIndexed { i, n -> updates[n.id] = n.copy(x = firstX + step * i) }
            } else {
                val sorted = selected.sortedBy { it.y }
                val firstY = sorted.first().y
                val lastY = sorted.last().y
                val step = (lastY - firstY) / (sorted.size - 1)
                sorted.forEachIndexed { i, n -> updates[n.id] = n.copy(y = firstY + step * i) }
            }
            current.copy(
                nodes = current.nodes.map { updates[it.id] ?: it },
                canUndo = undoStack.isNotEmpty(),
                canRedo = false,
                statusMessage = "Distributed ${option.label}"
            )
        }
    }

    fun applyTemplate(template: DesignTemplate) {
        _state.update { current ->
            pushHistory(current.nodes)
            current.copy(
                projectName = template.name,
                nodes = template.nodes,
                selectedNodeIds = emptySet(),
                canUndo = undoStack.isNotEmpty(),
                canRedo = false,
                statusMessage = "Loaded template: ${template.name}"
            )
        }
    }

    fun newCanvas() {
        _state.update { current ->
            pushHistory(current.nodes)
            current.copy(
                projectId = UUID.randomUUID().toString().take(8),
                projectName = "Untitled Canvas",
                nodes = DesignTemplates.all.first { it.id == "blank-board" }.nodes,
                selectedNodeIds = emptySet(),
                comments = emptyList(),
                panX = 0f,
                panY = 0f,
                zoom = 1f,
                canUndo = undoStack.isNotEmpty(),
                canRedo = false,
                statusMessage = "Created new canvas"
            )
        }
    }

    fun clearCanvas() {
        _state.update { current ->
            pushHistory(current.nodes)
            current.copy(nodes = emptyList(), selectedNodeIds = emptySet(), canUndo = undoStack.isNotEmpty(), canRedo = false)
        }
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        _state.update { current ->
            redoStack.addLast(current.nodes)
            current.copy(
                nodes = prev,
                selectedNodeIds = current.selectedNodeIds.filter { id -> prev.any { it.id == id } }.toSet(),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        _state.update { current ->
            undoStack.addLast(current.nodes)
            current.copy(
                nodes = next,
                selectedNodeIds = current.selectedNodeIds.filter { id -> next.any { it.id == id } }.toSet(),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun updateZoom(newZoom: Float) {
        _state.update { it.copy(zoom = newZoom.coerceIn(0.2f, 4f)) }
    }

    fun updatePan(dx: Float, dy: Float) {
        _state.update { it.copy(panX = it.panX + dx, panY = it.panY + dy) }
    }

    fun resetViewport() {
        _state.update { it.copy(zoom = 1f, panX = 0f, panY = 0f) }
    }

    fun toggleGrid() = _state.update { it.copy(showGrid = !it.showGrid) }
    fun toggleSnapToGrid() = _state.update { it.copy(snapToGrid = !it.snapToGrid) }
    fun togglePreviewMode() = _state.update { it.copy(previewMode = !it.previewMode) }
    fun toggleTheme() = _state.update {
        it.copy(themeMode = if (it.themeMode == DesignThemeMode.DARK) DesignThemeMode.PITCH else DesignThemeMode.DARK)
    }

    fun setProjectName(name: String) = _state.update { it.copy(projectName = name) }

    fun addComment(text: String, x: Float, y: Float, targetNodeId: String? = null) {
        if (text.isBlank()) return
        val comment = DesignComment(text = text.trim(), x = x, y = y, targetNodeId = targetNodeId)
        _state.update { current ->
            current.copy(
                comments = current.comments + comment,
                activeCommentId = comment.id,
                statusMessage = "Comment added"
            )
        }
    }

    fun focusComment(id: String?) {
        _state.update { it.copy(activeCommentId = id) }
    }

    fun resolveComment(id: String) {
        _state.update { current ->
            current.copy(comments = current.comments.map { if (it.id == id) it.copy(resolved = !it.resolved) else it })
        }
    }

    fun deleteComment(id: String) {
        _state.update { current ->
            current.copy(comments = current.comments.filterNot { it.id == id }, activeCommentId = null)
        }
    }

    fun applyQuickEdit(preset: QuickEditPreset) {
        when (preset.id) {
            "redesign" -> updateSelected { it.copy(cornerRadius = 18f, strokeHex = "#6366F1", strokeWidth = 1.5f) }
            "accent" -> updateSelected { it.copy(fillHex = "#6366F1", textColorHex = "#FFFFFF", strokeWidth = 0f) }
            "glass" -> updateSelected { it.copy(fillHex = "#1E222B", strokeHex = "#334155", opacity = 0.92f, cornerRadius = 16f) }
            "compact" -> updateSelected { it.copy(width = max(48f, it.width * 0.85f), height = max(28f, it.height * 0.85f)) }
        }
        _state.update { it.copy(statusMessage = "Applied ${preset.label}") }
    }

    fun importNodesFromJson(json: String, replaceExisting: Boolean = false): Int {
        val parsed = DesignCodeExporter.parseNodesFromJson(json)
        if (parsed.isEmpty()) {
            _state.update { it.copy(statusMessage = "No valid nodes found in JSON") }
            return 0
        }
        _state.update { current ->
            pushHistory(current.nodes)
            val next = if (replaceExisting) parsed else current.nodes + parsed
            current.copy(
                nodes = next,
                selectedNodeIds = parsed.map { it.id }.toSet(),
                canUndo = undoStack.isNotEmpty(),
                canRedo = false,
                statusMessage = "Imported ${parsed.size} editable elements"
            )
        }
        return parsed.size
    }

    fun startOrStopLocalCall() {
        _state.update { current ->
            if (current.liveCall.status == LiveCallStatus.IDLE) {
                current.copy(liveCall = LiveCallState(status = LiveCallStatus.LIVE, lastCaption = "Live design call connected."))
            } else {
                current.copy(liveCall = LiveCallState(status = LiveCallStatus.IDLE))
            }
        }
    }

    fun toggleLiveCallMute() {
        _state.update { current ->
            current.copy(liveCall = current.liveCall.copy(isMuted = !current.liveCall.isMuted))
        }
    }

    fun pushLiveCallCaption(caption: String) {
        _state.update { current ->
            current.copy(liveCall = current.liveCall.copy(lastCaption = caption))
        }
    }

    fun saveProjectLocally(): String? {
        return runCatching {
            val s = _state.value
            val json = DesignCodeExporter.exportJson(s.nodes, s.comments, s.projectName)
            val file = File(storageDir, "${s.projectId}.json")
            file.writeText(json)
            refreshRecentProjects()
            _state.update { it.copy(statusMessage = "Saved ${s.projectName}") }
            file.absolutePath
        }.getOrNull()
    }

    fun loadProjectLocally(filePath: String): Boolean {
        return runCatching {
            val file = File(filePath)
            if (!file.exists()) return false
            val json = file.readText()
            val parsed = DesignCodeExporter.parseNodesFromJson(json)
            val nameMatch = Regex("\"projectName\"\\s*:\\s*\"([^\"]+)\"").find(json)?.groupValues?.get(1)
            _state.update { current ->
                pushHistory(current.nodes)
                current.copy(
                    projectId = file.nameWithoutExtension,
                    projectName = nameMatch ?: file.nameWithoutExtension,
                    nodes = parsed,
                    selectedNodeIds = emptySet(),
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = false,
                    statusMessage = "Opened ${nameMatch ?: file.name}"
                )
            }
            true
        }.getOrDefault(false)
    }

    fun refreshRecentProjects() {
        val list = runCatching {
            storageDir.listFiles { f -> f.isFile && f.extension.equals("json", ignoreCase = true) }
                ?.sortedByDescending { it.lastModified() }
                ?.take(10)
                ?.map { f ->
                    DesignProjectSummary(
                        id = f.nameWithoutExtension,
                        name = f.nameWithoutExtension,
                        filePath = f.absolutePath,
                        updatedAtMs = f.lastModified()
                    )
                }
                .orEmpty()
        }.getOrDefault(emptyList())
        _state.update { it.copy(recentProjects = list) }
    }
}
