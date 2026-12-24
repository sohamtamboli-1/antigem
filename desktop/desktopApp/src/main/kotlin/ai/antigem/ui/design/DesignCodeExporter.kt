package ai.antigem.ui.design

/**
 * Pure-Kotlin exporter & AI JSON importer (zero org.json / Android dependencies).
 * Works identically on Android and Windows/Linux/macOS Compose Desktop.
 */
object DesignCodeExporter {

    fun export(
        format: ExportFormat,
        nodes: List<DesignNode>,
        comments: List<DesignComment> = emptyList(),
        projectName: String = "Untitled Canvas"
    ): String = when (format) {
        ExportFormat.COMPOSE -> exportCompose(nodes, comments, projectName)
        ExportFormat.HTML -> exportHtmlTailwind(nodes, comments, projectName)
        ExportFormat.JSON -> exportJson(nodes, comments, projectName)
    }

    fun exportCompose(
        nodes: List<DesignNode>,
        comments: List<DesignComment> = emptyList(),
        projectName: String = "Untitled Canvas"
    ): String = buildString {
        val safeName = projectName.replace(Regex("[^A-Za-z0-9]"), "").ifEmpty { "DesignCanvas" }
        appendLine("// Generated from AntiGem Design Canvas: $projectName")
        appendLine("import androidx.compose.foundation.background")
        appendLine("import androidx.compose.foundation.border")
        appendLine("import androidx.compose.foundation.layout.*")
        appendLine("import androidx.compose.foundation.shape.CircleShape")
        appendLine("import androidx.compose.foundation.shape.RoundedCornerShape")
        appendLine("import androidx.compose.material3.Text")
        appendLine("import androidx.compose.runtime.Composable")
        appendLine("import androidx.compose.ui.Alignment")
        appendLine("import androidx.compose.ui.Modifier")
        appendLine("import androidx.compose.ui.draw.alpha")
        appendLine("import androidx.compose.ui.draw.rotate")
        appendLine("import androidx.compose.ui.graphics.Color")
        appendLine("import androidx.compose.ui.text.font.FontWeight")
        appendLine("import androidx.compose.ui.unit.dp")
        appendLine("import androidx.compose.ui.unit.sp")
        appendLine()
        appendLine("@Composable")
        appendLine("fun ${safeName}Screen() {")
        appendLine("    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0E1015))) {")
        for (node in nodes.filter { it.isVisible }) {
            val fill = formatComposeColor(node.fillHex)
            val stroke = formatComposeColor(node.strokeHex)
            val textColor = formatComposeColor(node.textColorHex)
            val shapeExpr = if (node.type == DesignNodeType.CIRCLE) "CircleShape" else "RoundedCornerShape(${node.cornerRadius.toInt()}.dp)"
            val borderClause = if (node.strokeWidth > 0f) ".border(${node.strokeWidth.toInt()}.dp, $stroke, $shapeExpr)" else ""
            val rotateClause = if (node.rotation != 0f) ".rotate(${node.rotation}f)" else ""
            val alphaClause = if (node.opacity < 0.99f) ".alpha(${node.opacity}f)" else ""
            appendLine("        // ${node.name} (${node.type.name})")
            appendLine("        Box(")
            appendLine("            modifier = Modifier")
            appendLine("                .offset(x = ${node.x.toInt()}.dp, y = ${node.y.toInt()}.dp)")
            appendLine("                .size(width = ${node.width.toInt()}.dp, height = ${node.height.toInt()}.dp)")
            appendLine("                $rotateClause$alphaClause".trimEnd())
            appendLine("                .background($fill, $shapeExpr)$borderClause,")
            appendLine("            contentAlignment = Alignment.Center")
            appendLine("        ) {")
            if (node.text.isNotBlank()) {
                val esc = escapeKotlin(node.text)
                appendLine("            Text(\"$esc\", color = $textColor, fontSize = ${node.fontSize.toInt()}.sp, fontWeight = FontWeight(${node.fontWeight}))")
            }
            appendLine("        }")
        }
        if (comments.isNotEmpty()) {
            appendLine("        // Review comments: ${comments.size}")
        }
        appendLine("    }")
        appendLine("}")
    }

    fun exportHtmlTailwind(
        nodes: List<DesignNode>,
        comments: List<DesignComment> = emptyList(),
        projectName: String = "Untitled Canvas"
    ): String = buildString {
        appendLine("<!DOCTYPE html>")
        appendLine("<html lang=\"en\">")
        appendLine("<head>")
        appendLine("  <meta charset=\"UTF-8\" />")
        appendLine("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\" />")
        appendLine("  <title>${escapeHtml(projectName)}</title>")
        appendLine("  <script src=\"https://cdn.tailwindcss.com\"></script>")
        appendLine("</head>")
        appendLine("<body class=\"bg-[#0E1015] text-slate-100 min-h-screen overflow-auto\">")
        appendLine("  <div class=\"relative w-[1440px] h-[900px]\">")
        for (node in nodes.filter { it.isVisible }) {
            val radius = if (node.type == DesignNodeType.CIRCLE) "9999px" else "${node.cornerRadius.toInt()}px"
            val border = if (node.strokeWidth > 0f) "border:${node.strokeWidth}px solid ${node.strokeHex};" else ""
            val transform = if (node.rotation != 0f) "transform:rotate(${node.rotation}deg);" else ""
            appendLine(
                "    <div style=\"position:absolute;left:${node.x.toInt()}px;top:${node.y.toInt()}px;" +
                    "width:${node.width.toInt()}px;height:${node.height.toInt()}px;" +
                    "background:${node.fillHex};$border border-radius:$radius;opacity:${node.opacity};" +
                    "color:${node.textColorHex};font-size:${node.fontSize.toInt()}px;font-weight:${node.fontWeight};" +
                    "display:flex;align-items:center;justify-content:center;padding:8px;white-space:pre-wrap;$transform\">" +
                    "${escapeHtml(node.text)}</div>"
            )
        }
        if (comments.isNotEmpty()) {
            appendLine("    <!-- Review comments: ${comments.size} -->")
        }
        appendLine("  </div>")
        appendLine("</body>")
        appendLine("</html>")
    }

    fun exportJson(
        nodes: List<DesignNode>,
        comments: List<DesignComment> = emptyList(),
        projectName: String = "Untitled Canvas"
    ): String = buildString {
        appendLine("{")
        appendLine("  \"projectName\": \"${escapeJson(projectName)}\",")
        appendLine("  \"version\": 3,")
        appendLine("  \"nodes\": [")
        nodes.forEachIndexed { idx, n ->
            val pts = n.pathPoints.joinToString(",") { "{\"x\":${it.x},\"y\":${it.y}}" }
            append("    {")
            append("\"id\":\"${escapeJson(n.id)}\",")
            append("\"type\":\"${n.type.name}\",")
            append("\"name\":\"${escapeJson(n.name)}\",")
            append("\"x\":${n.x},\"y\":${n.y},\"width\":${n.width},\"height\":${n.height},")
            append("\"rotation\":${n.rotation},")
            append("\"fillHex\":\"${escapeJson(n.fillHex)}\",")
            append("\"strokeHex\":\"${escapeJson(n.strokeHex)}\",")
            append("\"strokeWidth\":${n.strokeWidth},")
            append("\"textColorHex\":\"${escapeJson(n.textColorHex)}\",")
            append("\"text\":\"${escapeJson(n.text)}\",")
            append("\"fontSize\":${n.fontSize},\"fontWeight\":${n.fontWeight},")
            append("\"cornerRadius\":${n.cornerRadius},\"opacity\":${n.opacity},")
            append("\"isLocked\":${n.isLocked},\"isVisible\":${n.isVisible},")
            append("\"groupId\":${if (n.groupId != null) "\"${escapeJson(n.groupId)}\"" else "null"},")
            append("\"imageUrl\":${if (n.imageUrl != null) "\"${escapeJson(n.imageUrl)}\"" else "null"},")
            append("\"pathPoints\":[$pts]")
            append("}")
            if (idx < nodes.lastIndex) append(",")
            appendLine()
        }
        appendLine("  ],")
        appendLine("  \"comments\": [")
        comments.forEachIndexed { idx, c ->
            append("    {")
            append("\"id\":\"${escapeJson(c.id)}\",")
            append("\"author\":\"${escapeJson(c.author)}\",")
            append("\"text\":\"${escapeJson(c.text)}\",")
            append("\"x\":${c.x},\"y\":${c.y},")
            append("\"targetNodeId\":${if (c.targetNodeId != null) "\"${escapeJson(c.targetNodeId)}\"" else "null"},")
            append("\"resolved\":${c.resolved},\"timestampMs\":${c.timestampMs}")
            append("}")
            if (idx < comments.lastIndex) append(",")
            appendLine()
        }
        appendLine("  ]")
        appendLine("}")
    }

    /**
     * Parses AI-generated or saved JSON into editable [DesignNode] objects.
     * Supports both full project JSON (`{"nodes":[...]}`) and raw JSON arrays (`[...]`).
     */
    fun parseNodesFromJson(json: String): List<DesignNode> {
        val result = mutableListOf<DesignNode>()
        val objectRegex = Regex("\\{[^{}]*\"type\"[^{}]*\\}")
        val matches = objectRegex.findAll(json)
        for (match in matches) {
            val block = match.value
            val typeStr = extractString(block, "type") ?: continue
            val type = runCatching { DesignNodeType.valueOf(typeStr.uppercase()) }.getOrDefault(DesignNodeType.RECTANGLE)
            result.add(
                DesignNode(
                    id = extractString(block, "id") ?: java.util.UUID.randomUUID().toString().take(8),
                    type = type,
                    name = extractString(block, "name") ?: type.name.lowercase().replaceFirstChar { it.uppercase() },
                    x = extractFloat(block, "x") ?: 100f,
                    y = extractFloat(block, "y") ?: 100f,
                    width = extractFloat(block, "width") ?: 160f,
                    height = extractFloat(block, "height") ?: 64f,
                    rotation = extractFloat(block, "rotation") ?: 0f,
                    fillHex = extractString(block, "fillHex") ?: "#2B313C",
                    strokeHex = extractString(block, "strokeHex") ?: "#4B5563",
                    strokeWidth = extractFloat(block, "strokeWidth") ?: 1f,
                    textColorHex = extractString(block, "textColorHex") ?: "#F8FAFC",
                    text = extractString(block, "text") ?: "",
                    fontSize = extractFloat(block, "fontSize") ?: 14f,
                    fontWeight = (extractFloat(block, "fontWeight") ?: 500f).toInt(),
                    cornerRadius = extractFloat(block, "cornerRadius") ?: 12f,
                    opacity = (extractFloat(block, "opacity") ?: 1f).coerceIn(0f, 1f),
                    isLocked = extractBoolean(block, "isLocked") ?: false,
                    isVisible = extractBoolean(block, "isVisible") ?: true,
                    groupId = extractString(block, "groupId"),
                    imageUrl = extractString(block, "imageUrl")
                )
            )
        }
        return result
    }

    private fun extractString(block: String, key: String): String? {
        val regex = Regex("\"$key\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"")
        val raw = regex.find(block)?.groupValues?.get(1) ?: return null
        return raw.replace("\\n", "\n").replace("\\\"", "\"").replace("\\\\", "\\")
    }

    private fun extractFloat(block: String, key: String): Float? {
        val regex = Regex("\"$key\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)")
        return regex.find(block)?.groupValues?.get(1)?.toFloatOrNull()
    }

    private fun extractBoolean(block: String, key: String): Boolean? {
        val regex = Regex("\"$key\"\\s*:\\s*(true|false)")
        return regex.find(block)?.groupValues?.get(1)?.toBooleanStrictOrNull()
    }

    private fun formatComposeColor(hex: String): String {
        val clean = hex.trim().removePrefix("#").uppercase()
        return when (clean.length) {
            6 -> "Color(0xFF$clean)"
            8 -> "Color(0x$clean)"
            else -> "Color(0xFF2B313C)"
        }
    }

    private fun escapeJson(s: String): String = s
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "")

    private fun escapeKotlin(s: String): String = s
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("$", "\\$")

    private fun escapeHtml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
