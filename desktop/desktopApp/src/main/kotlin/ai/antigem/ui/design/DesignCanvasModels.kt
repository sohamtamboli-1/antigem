package ai.antigem.ui.design

import androidx.compose.ui.graphics.Color
import java.util.UUID

enum class DesignTool(val label: String, val shortcut: String) {
    SELECT("Select", "V"),
    HAND("Hand", "H"),
    FRAME("Frame", "F"),
    RECTANGLE("Rectangle", "R"),
    CIRCLE("Ellipse", "O"),
    LINE("Line", "L"),
    ARROW("Arrow", "Shift+L"),
    TEXT("Text", "T"),
    STICKY_NOTE("Sticky", "S"),
    IMAGE("Image", "I"),
    PEN("Pen", "P"),
    BUTTON("Button", "B"),
    COMMENT("Comment", "C")
}

enum class DesignNodeType {
    FRAME,
    RECTANGLE,
    CIRCLE,
    LINE,
    ARROW,
    TEXT,
    BUTTON,
    STICKY_NOTE,
    IMAGE,
    CARD,
    INPUT,
    PEN_STROKE
}

enum class DesignThemeMode(val label: String) {
    DARK("Dark"),
    PITCH("Pitch")
}

enum class ExportFormat(val label: String, val extension: String) {
    COMPOSE("Compose", "kt"),
    HTML("HTML + Tailwind", "html"),
    JSON("JSON", "json")
}

enum class AlignOption(val label: String) {
    LEFT("Left"),
    CENTER_H("Center H"),
    RIGHT("Right"),
    TOP("Top"),
    CENTER_V("Center V"),
    BOTTOM("Bottom")
}

enum class DistributeOption(val label: String) {
    HORIZONTAL("Distribute H"),
    VERTICAL("Distribute V")
}

enum class LiveCallStatus {
    IDLE,
    CONNECTING,
    LIVE
}

data class DesignPoint(
    val x: Float,
    val y: Float
)

data class DesignNode(
    val id: String = UUID.randomUUID().toString().take(8),
    val type: DesignNodeType = DesignNodeType.RECTANGLE,
    val name: String = "Element",
    val x: Float = 80f,
    val y: Float = 80f,
    val width: Float = 160f,
    val height: Float = 64f,
    val rotation: Float = 0f,
    val fillHex: String = "#2B313C",
    val strokeHex: String = "#4B5563",
    val strokeWidth: Float = 1f,
    val textColorHex: String = "#F8FAFC",
    val text: String = "",
    val fontSize: Float = 14f,
    val fontWeight: Int = 500,
    val cornerRadius: Float = 12f,
    val opacity: Float = 1f,
    val isLocked: Boolean = false,
    val isVisible: Boolean = true,
    val groupId: String? = null,
    val imageUrl: String? = null,
    val pathPoints: List<DesignPoint> = emptyList()
)

data class DesignComment(
    val id: String = UUID.randomUUID().toString().take(8),
    val author: String = "You",
    val text: String,
    val x: Float,
    val y: Float,
    val targetNodeId: String? = null,
    val resolved: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

data class DesignTemplate(
    val id: String,
    val name: String,
    val description: String,
    val nodes: List<DesignNode>
)

data class DevicePreset(
    val id: String,
    val label: String,
    val width: Float,
    val height: Float
)

data class QuickEditPreset(
    val id: String,
    val label: String,
    val promptHint: String
)

data class LiveCallState(
    val status: LiveCallStatus = LiveCallStatus.IDLE,
    val isMuted: Boolean = false,
    val lastCaption: String = ""
)

data class DesignProjectSummary(
    val id: String,
    val name: String,
    val filePath: String,
    val updatedAtMs: Long
)

data class DesignCanvasState(
    val projectId: String = "default-canvas",
    val projectName: String = "Untitled Canvas",
    val nodes: List<DesignNode> = emptyList(),
    val selectedNodeIds: Set<String> = emptySet(),
    val comments: List<DesignComment> = emptyList(),
    val activeCommentId: String? = null,
    val activeTool: DesignTool = DesignTool.SELECT,
    val zoom: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val showGrid: Boolean = true,
    val snapToGrid: Boolean = true,
    val gridSize: Float = 8f,
    val themeMode: DesignThemeMode = DesignThemeMode.DARK,
    val previewMode: Boolean = false,
    val canvasWidth: Float = 1440f,
    val canvasHeight: Float = 900f,
    val liveCall: LiveCallState = LiveCallState(),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val statusMessage: String? = null,
    val recentProjects: List<DesignProjectSummary> = emptyList()
) {
    val selectedNodeId: String?
        get() = selectedNodeIds.firstOrNull()

    val selectedNode: DesignNode?
        get() = selectedNodeId?.let { id -> nodes.find { it.id == id } }

    val selectedNodes: List<DesignNode>
        get() = nodes.filter { it.id in selectedNodeIds }

    val unresolvedCommentsCount: Int
        get() = comments.count { !it.resolved }
}

object DesignPalettePresets {
    val swatches = listOf(
        "#111318", "#1E222B", "#2B313C", "#3B82F6",
        "#6366F1", "#8B5CF6", "#EC4899", "#EF4444",
        "#F59E0B", "#10B981", "#06B6D4", "#F8FAFC"
    )

    val stickyColors = listOf(
        "#FEF08A", "#BBF7D0", "#BFDBFE", "#FBCFE8", "#FED7AA"
    )

    val devicePresets = listOf(
        DevicePreset("phone", "Phone", 390f, 844f),
        DevicePreset("tablet", "Tablet", 834f, 1194f),
        DevicePreset("desktop", "Desktop", 1440f, 900f),
        DevicePreset("slide", "Slide 16:9", 1280f, 720f)
    )

    val quickEdits = listOf(
        QuickEditPreset("redesign", "Modernize", "Refine spacing, rounded corners, and contrast"),
        QuickEditPreset("accent", "Accent Pop", "Apply crisp indigo accent and light text"),
        QuickEditPreset("glass", "Soft Card", "Convert into a soft dark elevated card"),
        QuickEditPreset("compact", "Tighten", "Make element more compact and balanced")
    )
}

object DesignTemplates {
    val all: List<DesignTemplate> = listOf(
        DesignTemplate(
            id = "blank-board",
            name = "Blank Board",
            description = "Clean infinite Figma-style grid",
            nodes = listOf(
                DesignNode(
                    id = "frame-main",
                    type = DesignNodeType.FRAME,
                    name = "Artboard 1",
                    x = 120f,
                    y = 80f,
                    width = 960f,
                    height = 600f,
                    fillHex = "#181B22",
                    strokeHex = "#2D3340",
                    cornerRadius = 16f
                )
            )
        ),
        DesignTemplate(
            id = "dashboard-wire",
            name = "App Dashboard",
            description = "Sidebar, KPI cards, and hero chart frame",
            nodes = listOf(
                DesignNode("dash-frame", DesignNodeType.FRAME, "Dashboard", 80f, 60f, 960f, 620f, fillHex = "#13161C", strokeHex = "#2B3240", cornerRadius = 18f),
                DesignNode("dash-side", DesignNodeType.RECTANGLE, "Sidebar", 100f, 80f, 190f, 580f, fillHex = "#1A1E27", strokeHex = "#2B3240", cornerRadius = 14f),
                DesignNode("dash-title", DesignNodeType.TEXT, "Header Title", 320f, 96f, 360f, 44f, fillHex = "#00000000", strokeWidth = 0f, text = "Design Workspace", fontSize = 26f, fontWeight = 700, textColorHex = "#F8FAFC"),
                DesignNode("dash-cta", DesignNodeType.BUTTON, "Primary CTA", 860f, 92f, 150f, 42f, fillHex = "#6366F1", strokeWidth = 0f, text = "+ New Board", fontSize = 14f, fontWeight = 600, cornerRadius = 10f),
                DesignNode("dash-kpi1", DesignNodeType.CARD, "KPI Active", 320f, 168f, 210f, 120f, fillHex = "#1E222B", strokeHex = "#334155", text = "Active Flows\n24", fontSize = 16f, cornerRadius = 16f),
                DesignNode("dash-kpi2", DesignNodeType.CARD, "KPI Reviews", 550f, 168f, 210f, 120f, fillHex = "#1E222B", strokeHex = "#334155", text = "Open Notes\n8", fontSize = 16f, cornerRadius = 16f),
                DesignNode("dash-kpi3", DesignNodeType.CARD, "KPI Ready", 780f, 168f, 230f, 120f, fillHex = "#1E222B", strokeHex = "#334155", text = "Exports\n12", fontSize = 16f, cornerRadius = 16f),
                DesignNode("dash-note", DesignNodeType.STICKY_NOTE, "Review Note", 1070f, 100f, 190f, 160f, fillHex = "#FEF08A", strokeHex = "#EAB308", textColorHex = "#1E293B", text = "Align KPI cards\nto 8px grid\nbefore handoff", fontSize = 13f, cornerRadius = 8f)
            )
        ),
        DesignTemplate(
            id = "mobile-login",
            name = "Mobile Login",
            description = "Clean phone artboard with inputs and CTA",
            nodes = listOf(
                DesignNode("mob-frame", DesignNodeType.FRAME, "iPhone 15", 220f, 60f, 390f, 760f, fillHex = "#0F1218", strokeHex = "#334155", cornerRadius = 36f),
                DesignNode("mob-logo", DesignNodeType.CIRCLE, "Brand Mark", 375f, 150f, 80f, 80f, fillHex = "#6366F1", strokeWidth = 0f, text = "AG", fontSize = 22f, fontWeight = 700),
                DesignNode("mob-title", DesignNodeType.TEXT, "Title", 260f, 260f, 310f, 44f, fillHex = "#00000000", strokeWidth = 0f, text = "Welcome Back", fontSize = 26f, fontWeight = 700),
                DesignNode("mob-email", DesignNodeType.INPUT, "Email Field", 252f, 340f, 326f, 52f, fillHex = "#1E222B", strokeHex = "#334155", text = "you@domain.com", textColorHex = "#94A3B8", cornerRadius = 12f),
                DesignNode("mob-pass", DesignNodeType.INPUT, "Password Field", 252f, 412f, 326f, 52f, fillHex = "#1E222B", strokeHex = "#334155", text = "••••••••••", textColorHex = "#94A3B8", cornerRadius = 12f),
                DesignNode("mob-btn", DesignNodeType.BUTTON, "Sign In Button", 252f, 496f, 326f, 52f, fillHex = "#6366F1", strokeWidth = 0f, text = "Sign In", fontSize = 15f, fontWeight = 600, cornerRadius = 14f)
            )
        )
    )
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF2B313C)): Color {
    val clean = hex.trim().removePrefix("#")
    return try {
        when (clean.length) {
            6 -> Color(clean.toLong(16) or 0xFF000000L)
            8 -> Color(clean.toLong(16))
            else -> fallback
        }
    } catch (_: NumberFormatException) {
        fallback
    }
}

fun colorToHex(color: Color, includeAlpha: Boolean = false): String {
    val a = (color.alpha * 255f).toInt().coerceIn(0, 255)
    val r = (color.red * 255f).toInt().coerceIn(0, 255)
    val g = (color.green * 255f).toInt().coerceIn(0, 255)
    val b = (color.blue * 255f).toInt().coerceIn(0, 255)
    return if (includeAlpha) {
        String.format("#%02X%02X%02X%02X", a, r, g, b)
    } else {
        String.format("#%02X%02X%02X", r, g, b)
    }
}
