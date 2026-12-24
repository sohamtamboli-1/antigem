package ai.antigem.ui.design

import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure Kotlin / Multiplatform exporter & AI JSON importer.
 * Zero org.json or Android SDK imports — works on Android (:app) and Windows/macOS/Linux (:desktopApp).
 */
object DesignCodeExporter {

    fun export(nodes: List<DesignNode>, format: ExportFormat): String = when (format) {
        ExportFormat.COMPOSE -> exportCompose(nodes)
        ExportFormat.HTML_TAILWIND -> exportHtmlTailwind(nodes)
        ExportFormat.JSON_TOKENS -> exportJsonTokens(nodes)
    }

    fun exportCompose(nodes: List<DesignNode>): String {
        val visible = nodes.filter { it.visible }
        val sb = StringBuilder()
        sb.appendLine("@Composable")
        sb.appendLine("fun GeneratedDesignScreen() {")
        sb.appendLine("    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF141414))) {")
        visible.forEach { n ->
            val bg = hexToComposeColor(n.fillHex)
            val stroke = hexToComposeColor(n.strokeHex)
            val textColor = hexToComposeColor(n.textColorHex)
            val shape = if (n.type == DesignNodeType.CIRCLE) "CircleShape" else "RoundedCornerShape(${n.cornerRadius.roundToInt()}.dp)"
            val baseMod = StringBuilder()
                .append("Modifier")
                .append(".offset(x = ${n.x.roundToInt()}.dp, y = ${n.y.roundToInt()}.dp)")
                .append(".size(width = ${n.width.roundToInt()}.dp, height = ${n.height.roundToInt()}.dp)")
            if (abs(n.rotationDeg) > 0.1f) baseMod.append(".rotate(${formatTwoDecimals(n.rotationDeg)}f)")
            if (n.opacity < 0.99f) baseMod.append(".alpha(${formatTwoDecimals(n.opacity)}f)")
            if (n.fillHex != "#00000000" && n.type != DesignNodeType.PEN_STROKE && n.type != DesignNodeType.LINE && n.type != DesignNodeType.ARROW) {
                baseMod.append(".background(Color($bg), $shape)")
            }
            if (n.strokeWidth > 0f && n.strokeHex != "#00000000" && n.type != DesignNodeType.PEN_STROKE) {
                baseMod.append(".border(${n.strokeWidth.roundToInt().coerceAtLeast(1)}.dp, Color($stroke), $shape)")
            }
            sb.appendLine("        // ${n.name} (${n.type.label})")
            when (n.type) {
                DesignNodeType.TEXT -> {
                    val weight = if (n.fontBold) ", fontWeight = FontWeight.Bold" else ""
                    sb.appendLine("        Text(text = \"${escapeJson(n.text)}\", color = Color($textColor), fontSize = ${n.fontSize.roundToInt()}.sp$weight, modifier = $baseMod)")
                }
                DesignNodeType.DIVIDER, DesignNodeType.LINE -> {
                    sb.appendLine("        Box(modifier = $baseMod.background(Color($stroke)))")
                }
                DesignNodeType.PEN_STROKE -> {
                    sb.appendLine("        // Vector path with ${n.strokePoints.size} points (${n.strokeHex})")
                }
                else -> {
                    sb.appendLine("        Box(modifier = $baseMod, contentAlignment = Alignment.Center) {")
                    if (n.text.isNotBlank()) {
                        val weight = if (n.fontBold) ", fontWeight = FontWeight.SemiBold" else ""
                        sb.appendLine("            Text(text = \"${escapeJson(n.text)}\", color = Color($textColor), fontSize = ${n.fontSize.roundToInt()}.sp$weight)")
                    }
                    sb.appendLine("        }")
                }
            }
        }
        sb.appendLine("    }")
        sb.appendLine("}")
        return sb.toString()
    }

    fun exportHtmlTailwind(nodes: List<DesignNode>): String {
        val visible = nodes.filter { it.visible }
        val maxW = (visible.maxOfOrNull { it.x + it.width } ?: 390f).roundToInt().coerceAtLeast(320)
        val maxH = (visible.maxOfOrNull { it.y + it.height } ?: 844f).roundToInt().coerceAtLeast(480)
        val sb = StringBuilder()
        sb.appendLine("<!DOCTYPE html>")
        sb.appendLine("<html lang=\"en\">")
        sb.appendLine("<head>")
        sb.appendLine("  <meta charset=\"UTF-8\" />")
        sb.appendLine("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\" />")
        sb.appendLine("  <title>AntiGem Design Export</title>")
        sb.appendLine("  <script src=\"https://cdn.tailwindcss.com\"></script>")
        sb.appendLine("</head>")
        sb.appendLine("<body class=\"bg-[#141414] min-h-screen flex items-center justify-center p-6\">")
        sb.appendLine("  <div class=\"relative overflow-hidden\" style=\"width:${maxW}px;height:${maxH}px;\">")
        visible.forEach { n ->
            if (n.type == DesignNodeType.PEN_STROKE && n.strokePoints.size > 1) {
                val pts = n.strokePoints.joinToString(" ") { "${(it.x - n.x).roundToInt()},${(it.y - n.y).roundToInt()}" }
                sb.appendLine("    <svg class=\"absolute\" style=\"left:${n.x.roundToInt()}px;top:${n.y.roundToInt()}px;width:${n.width.roundToInt().coerceAtLeast(1)}px;height:${n.height.roundToInt().coerceAtLeast(1)}px;\"><polyline points=\"$pts\" fill=\"none\" stroke=\"${n.strokeHex}\" stroke-width=\"${n.strokeWidth}\" stroke-linecap=\"round\" stroke-linejoin=\"round\"/></svg>")
            } else if (n.type == DesignNodeType.ARROW || n.type == DesignNodeType.LINE) {
                val rot = if (abs(n.rotationDeg) > 0.1f) "transform:rotate(${formatTwoDecimals(n.rotationDeg)}deg);" else ""
                sb.appendLine("    <div class=\"absolute flex items-center\" style=\"left:${n.x.roundToInt()}px;top:${n.y.roundToInt()}px;width:${n.width.roundToInt()}px;height:${n.height.roundToInt().coerceAtLeast(4)}px;$rot\"><div style=\"flex:1;height:${n.strokeWidth.roundToInt().coerceAtLeast(2)}px;background:${n.strokeHex};\"></div>${if (n.type == DesignNodeType.ARROW) "<span style=\"color:${n.strokeHex};font-size:18px;line-height:1;\">▶</span>" else ""}</div>")
            } else {
                val radius = if (n.type == DesignNodeType.CIRCLE) "9999px" else "${n.cornerRadius.roundToInt()}px"
                val style = buildString {
                    append("left:${n.x.roundToInt()}px;top:${n.y.roundToInt()}px;")
                    append("width:${n.width.roundToInt()}px;height:${n.height.roundToInt()}px;")
                    append("border-radius:$radius;")
                    append("opacity:${formatTwoDecimals(n.opacity)};")
                    if (abs(n.rotationDeg) > 0.1f) append("transform:rotate(${formatTwoDecimals(n.rotationDeg)}deg);")
                    if (n.fillHex != "#00000000") append("background:${n.fillHex};")
                    if (n.strokeWidth > 0f && n.strokeHex != "#00000000") append("border:${n.strokeWidth.roundToInt().coerceAtLeast(1)}px solid ${n.strokeHex};")
                    append("color:${n.textColorHex};font-size:${n.fontSize.roundToInt()}px;")
                    if (n.fontBold) append("font-weight:600;")
                }
                val align = if (n.type == DesignNodeType.TEXT) "items-center" else "items-center justify-center text-center"
                sb.appendLine("    <div class=\"absolute flex $align px-3 whitespace-pre-line\" style=\"$style\">${escapeHtml(n.text)}</div>")
            }
        }
        sb.appendLine("  </div>")
        sb.appendLine("</body>")
        sb.appendLine("</html>")
        return sb.toString()
    }

    fun exportJsonTokens(nodes: List<DesignNode>, projectName: String = "Untitled Canvas"): String {
        val colors = nodes.flatMap { listOf(it.fillHex, it.strokeHex, it.textColorHex) }
            .filter { it.isNotBlank() && it != "#00000000" }
            .distinct()
        val radii = nodes.map { it.cornerRadius.roundToInt() }.distinct().sorted()
        val sb = StringBuilder()
        sb.appendLine("{")
        sb.appendLine("  \"projectName\": \"${escapeJson(projectName)}\",")
        sb.appendLine("  \"palette\": {")
        colors.forEachIndexed { idx, hex ->
            val comma = if (idx < colors.lastIndex) "," else ""
            sb.appendLine("    \"color_${idx + 1}\": \"${escapeJson(hex)}\"$comma")
        }
        sb.appendLine("  },")
        sb.appendLine("  \"radii\": [${radii.joinToString(", ")}],")
        sb.appendLine("  \"nodes\": [")
        nodes.forEachIndexed { idx, n ->
            val comma = if (idx < nodes.lastIndex) "," else ""
            sb.append(nodeToJson(n, indent = "    "))
            sb.appendLine(comma)
        }
        sb.appendLine("  ]")
        sb.append("}")
        return sb.toString()
    }

    /**
     * Parses AI-generated or locally saved JSON nodes back into live editable [DesignNode] objects.
     * Supports flat JSON objects with keys: name, type, x, y, width, height, fill, stroke, cornerRadius, text, textColor, fontSize, fontBold, rotationDeg.
     */
    fun parseNodesFromJson(rawJson: String): List<DesignNode> {
        val objRegex = Regex("\\{[^{}]*\"type\"[^{}]*\\}")
        return objRegex.findAll(rawJson).mapNotNull { match ->
            val block = match.value
            val typeName = extractString(block, "type") ?: return@mapNotNull null
            val type = DesignNodeType.entries.firstOrNull { it.name.equals(typeName, ignoreCase = true) }
                ?: DesignNodeType.RECTANGLE
            DesignNode(
                id = extractString(block, "id") ?: "ai_${UUID.randomUUID().toString().take(6)}",
                type = type,
                name = extractString(block, "name") ?: type.label,
                x = extractFloat(block, "x") ?: 60f,
                y = extractFloat(block, "y") ?: 80f,
                width = (extractFloat(block, "width") ?: 180f).coerceAtLeast(24f),
                height = (extractFloat(block, "height") ?: 60f).coerceAtLeast(4f),
                rotationDeg = extractFloat(block, "rotationDeg") ?: 0f,
                fillHex = extractString(block, "fill") ?: "#242424",
                strokeHex = extractString(block, "stroke") ?: "#3F3F3F",
                strokeWidth = extractFloat(block, "strokeWidth") ?: 1f,
                cornerRadius = extractFloat(block, "cornerRadius") ?: 14f,
                opacity = (extractFloat(block, "opacity") ?: 1f).coerceIn(0.1f, 1f),
                text = (extractString(block, "text") ?: "").replace("\\n", "\n"),
                textColorHex = extractString(block, "textColor") ?: "#F5F2EC",
                fontSize = extractFloat(block, "fontSize") ?: 14f,
                fontBold = extractBoolean(block, "fontBold") ?: false,
                visible = extractBoolean(block, "visible") ?: true,
                locked = extractBoolean(block, "locked") ?: false,
                groupId = extractString(block, "groupId")
            )
        }.toList()
    }

    fun buildAiRefinementPrompt(
        nodes: List<DesignNode>,
        comments: List<DesignComment> = emptyList(),
        userGoal: String = "Polish layout, hierarchy, spacing, and accessibility"
    ): String {
        val openComments = comments.filter { !it.resolved }
        return buildString {
            appendLine("Refine this UI/UX design from AntiGem Design Canvas.")
            appendLine("Goal: $userGoal")
            appendLine("Return ONLY a JSON object with a \"nodes\" array so I can import editable elements directly onto the canvas.")
            if (openComments.isNotEmpty()) {
                appendLine()
                appendLine("Open review comments to address:")
                openComments.forEachIndexed { idx, c ->
                    val target = nodes.firstOrNull { it.id == c.nodeId }?.name ?: "Canvas (${c.x.roundToInt()}, ${c.y.roundToInt()})"
                    appendLine("${idx + 1}. [$target]: ${c.text}")
                }
            }
            appendLine()
            appendLine("```json")
            appendLine(exportJsonTokens(nodes))
            appendLine("```")
        }
    }

    fun buildTargetedEditPrompt(node: DesignNode, instruction: String): String {
        return buildString {
            appendLine("Apply a surgical UI/UX change to ONLY this specific element on the AntiGem Design Canvas:")
            appendLine("Target element: ${node.name} (${node.type.label}, id=${node.id})")
            appendLine("Requested change: $instruction")
            appendLine("Return updated JSON for this node so it can be imported back as an editable element.")
            appendLine()
            appendLine("```json")
            appendLine(nodeToJson(node, indent = ""))
            appendLine("```")
        }
    }

    fun buildCommentPrompt(comment: DesignComment, targetNode: DesignNode?): String {
        val scope = targetNode?.let { "${it.name} (${it.type.label}, id=${it.id})" }
            ?: "Canvas position (${comment.x.roundToInt()}, ${comment.y.roundToInt()})"
        return buildString {
            appendLine("Address this pinned design review comment from AntiGem Design Canvas:")
            appendLine("Location: $scope")
            appendLine("Comment: ${comment.text}")
            if (targetNode != null) {
                appendLine()
                appendLine("```json")
                appendLine(nodeToJson(targetNode, indent = ""))
                appendLine("```")
            }
        }
    }

    private fun extractString(block: String, key: String): String? =
        Regex("\"$key\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").find(block)?.groupValues?.get(1)
            ?.replace("\\\"", "\"")?.replace("\\\\", "\\")

    private fun extractFloat(block: String, key: String): Float? =
        Regex("\"$key\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)").find(block)?.groupValues?.get(1)?.toFloatOrNull()

    private fun extractBoolean(block: String, key: String): Boolean? =
        Regex("\"$key\"\\s*:\\s*(true|false)").find(block)?.groupValues?.get(1)?.toBooleanStrictOrNull()

    private fun nodeToJson(n: DesignNode, indent: String): String {
        val inner = "$indent  "
        return buildString {
            appendLine("$indent{")
            appendLine("$inner\"id\": \"${escapeJson(n.id)}\",")
            appendLine("$inner\"name\": \"${escapeJson(n.name)}\",")
            appendLine("$inner\"type\": \"${n.type.name}\",")
            appendLine("$inner\"x\": ${n.x.roundToInt()},")
            appendLine("$inner\"y\": ${n.y.roundToInt()},")
            appendLine("$inner\"width\": ${n.width.roundToInt()},")
            appendLine("$inner\"height\": ${n.height.roundToInt()},")
            appendLine("$inner\"rotationDeg\": ${formatTwoDecimals(n.rotationDeg)},")
            appendLine("$inner\"fill\": \"${escapeJson(n.fillHex)}\",")
            appendLine("$inner\"stroke\": \"${escapeJson(n.strokeHex)}\",")
            appendLine("$inner\"strokeWidth\": ${formatTwoDecimals(n.strokeWidth)},")
            appendLine("$inner\"cornerRadius\": ${n.cornerRadius.roundToInt()},")
            appendLine("$inner\"opacity\": ${formatTwoDecimals(n.opacity)},")
            appendLine("$inner\"text\": \"${escapeJson(n.text)}\",")
            appendLine("$inner\"textColor\": \"${escapeJson(n.textColorHex)}\",")
            appendLine("$inner\"fontSize\": ${n.fontSize.roundToInt()},")
            appendLine("$inner\"fontBold\": ${n.fontBold},")
            appendLine("$inner\"visible\": ${n.visible},")
            appendLine("$inner\"locked\": ${n.locked}")
            append("$indent}")
        }
    }

    private fun formatTwoDecimals(value: Float): String {
        val scaled = (value * 100f).roundToInt()
        val whole = scaled / 100
        val frac = abs(scaled % 100)
        return if (frac < 10) "$whole.0$frac" else "$whole.$frac"
    }

    private fun hexToComposeColor(hex: String): String {
        val clean = hex.trim().removePrefix("#").uppercase()
        return when (clean.length) {
            6 -> "0xFF$clean"
            8 -> "0x$clean"
            else -> "0xFF2A2A2A"
        }
    }

    private fun escapeJson(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    private fun escapeHtml(raw: String): String =
        raw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
}
