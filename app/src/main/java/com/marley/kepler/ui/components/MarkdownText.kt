package com.marley.kepler.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private sealed interface MdBlock {
    data class Paragraph(val lines: List<String>) : MdBlock
    data class Code(val lang: String, val code: String) : MdBlock
    data object Divider : MdBlock
    data class Table(val rows: List<List<String>>) : MdBlock
}

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
) {
    val blocks = splitMarkdownBlocks(markdown)
    val clipboard = LocalClipboardManager.current
    val linkColor = MaterialTheme.colorScheme.primary
    val codeBg = MaterialTheme.colorScheme.surfaceVariant

    SelectionContainer(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            blocks.forEach { block ->
                when (block) {
                    is MdBlock.Code -> {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        block.lang.ifBlank { "código" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    IconButton(
                                        onClick = { clipboard.setText(AnnotatedString(block.code)) },
                                        modifier = Modifier.size(24.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.ContentCopy,
                                            contentDescription = "Copiar código",
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = block.code,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                )
                            }
                        }
                    }
                    is MdBlock.Divider -> androidx.compose.material3.HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                    is MdBlock.Table -> {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                block.rows.forEachIndexed { rIdx, cols ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        cols.forEach { cell ->
                                            Text(
                                                text = renderInline(cell.trim(), linkColor, codeBg),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (rIdx == 0) FontWeight.SemiBold else FontWeight.Normal,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    is MdBlock.Paragraph -> {
                        block.lines.forEach { line ->
                            val trimmed = line.trimStart()
                            when {
                                trimmed.startsWith("### ") -> Text(
                                    text = renderInline(trimmed.removePrefix("### "), linkColor, codeBg),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                trimmed.startsWith("## ") -> Text(
                                    text = renderInline(trimmed.removePrefix("## "), linkColor, codeBg),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                trimmed.startsWith("# ") -> Text(
                                    text = renderInline(trimmed.removePrefix("# "), linkColor, codeBg),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                trimmed.startsWith("> ") -> Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = renderInline(trimmed.removePrefix("> "), linkColor, codeBg),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontStyle = FontStyle.Italic,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> Text(
                                    text = renderInline("• " + trimmed.drop(2), linkColor, codeBg),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                else -> Text(
                                    text = renderInline(line, linkColor, codeBg),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun isTableSeparatorLine(line: String): Boolean {
    val t = line.trim()
    return t.contains('|') && t.replace("|", "").replace("-", "").replace(":", "").isBlank()
}

private fun parseTableRow(line: String): List<String> {
    return line.trim().trim('|').split('|').map { it.trim() }
}

private fun splitMarkdownBlocks(raw: String): List<MdBlock> {
    val lines = raw.lines()
    val out = mutableListOf<MdBlock>()
    val para = mutableListOf<String>()
    val tableRows = mutableListOf<List<String>>()
    var inCode = false
    var fenceChar = '`'
    var fenceLen = 3
    var codeLang = ""
    val codeLines = mutableListOf<String>()

    fun flushPara() {
        if (para.isNotEmpty()) {
            out += MdBlock.Paragraph(para.toList())
            para.clear()
        }
    }

    fun flushTable() {
        if (tableRows.isNotEmpty()) {
            out += MdBlock.Table(tableRows.toList())
            tableRows.clear()
        }
    }

    for (line in lines) {
        val t = line.trimStart()
        val fenceMatch = Regex("^(`{3,}|~{3,})(.*)$").find(t)
        if (inCode) {
            if (fenceMatch != null) {
                val marker = fenceMatch.groupValues[1]
                val rest = fenceMatch.groupValues[2].trim()
                if (marker[0] == fenceChar && marker.length >= fenceLen && rest.isEmpty()) {
                    inCode = false
                    out += MdBlock.Code(codeLang, codeLines.joinToString("\n"))
                    codeLines.clear()
                    codeLang = ""
                    continue
                }
            }
            codeLines += line
            continue
        }
        if (fenceMatch != null) {
            flushPara()
            flushTable()
            val marker = fenceMatch.groupValues[1]
            inCode = true
            fenceChar = marker[0]
            fenceLen = marker.length
            codeLang = fenceMatch.groupValues[2].trim()
            codeLines.clear()
        } else if (t.matches(Regex("^(-{3,}|\\*{3,}|_{3,})\\s*$"))) {
            flushPara()
            flushTable()
            out += MdBlock.Divider
        } else if (t.contains('|') && (t.startsWith('|') || tableRows.isNotEmpty())) {
            flushPara()
            if (!isTableSeparatorLine(t)) {
                tableRows += parseTableRow(t)
            }
        } else if (line.isBlank()) {
            flushPara()
            flushTable()
        } else {
            flushTable()
            para += line
        }
    }
    if (inCode) {
        out += MdBlock.Code(codeLang, codeLines.joinToString("\n"))
    }
    flushPara()
    flushTable()
    return out
}

private val INLINE_TOKEN_RE = Regex(
    """(\*\*[^*]+\*\*|\*[^*]+\*|`[^`]+`|\[[^\]]+]\(https?://[^)]+\)|https?://[^\s)]+)"""
)

private fun renderInline(
    text: String,
    linkColor: androidx.compose.ui.graphics.Color,
    codeBg: androidx.compose.ui.graphics.Color,
): AnnotatedString {
    return buildAnnotatedString {
        var cursor = 0
        for (match in INLINE_TOKEN_RE.findAll(text)) {
            if (match.range.first > cursor) {
                append(text.substring(cursor, match.range.first))
            }
            val token = match.value
            when {
                token.startsWith("**") && token.endsWith("**") && token.length > 4 -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(token.substring(2, token.length - 2))
                    }
                }
                token.startsWith("*") && token.endsWith("*") && token.length > 2 -> {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(token.substring(1, token.length - 1))
                    }
                }
                token.startsWith("`") && token.endsWith("`") && token.length > 2 -> {
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg)) {
                        append(" ${token.substring(1, token.length - 1)} ")
                    }
                }
                token.startsWith("[") && token.contains("](") && token.endsWith(")") -> {
                    val split = token.indexOf("](")
                    val label = token.substring(1, split)
                    val url = token.substring(split + 2, token.length - 1)
                    withLink(
                        LinkAnnotation.Url(
                            url = url,
                            styles = TextLinkStyles(
                                style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
                            ),
                        )
                    ) {
                        append(label)
                    }
                }
                token.startsWith("http://") || token.startsWith("https://") -> {
                    withLink(
                        LinkAnnotation.Url(
                            url = token,
                            styles = TextLinkStyles(
                                style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
                            ),
                        )
                    ) {
                        append(token)
                    }
                }
                else -> append(token)
            }
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            append(text.substring(cursor))
        }
    }
}
