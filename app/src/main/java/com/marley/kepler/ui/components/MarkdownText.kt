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

private fun splitMarkdownBlocks(raw: String): List<MdBlock> {
    val lines = raw.lines()
    val out = mutableListOf<MdBlock>()
    val para = mutableListOf<String>()
    var inCode = false
    var codeLang = ""
    val codeLines = mutableListOf<String>()

    fun flushPara() {
        if (para.isNotEmpty()) {
            out += MdBlock.Paragraph(para.toList())
            para.clear()
        }
    }

    for (line in lines) {
        val t = line.trimStart()
        if (t.startsWith("```")) {
            if (!inCode) {
                flushPara()
                inCode = true
                codeLang = t.removePrefix("```").trim()
                codeLines.clear()
            } else {
                inCode = false
                out += MdBlock.Code(codeLang, codeLines.joinToString("\n"))
                codeLines.clear()
                codeLang = ""
            }
        } else if (inCode) {
            codeLines += line
        } else if (line.isBlank()) {
            flushPara()
        } else {
            para += line
        }
    }
    if (inCode && codeLines.isNotEmpty()) {
        out += MdBlock.Code(codeLang, codeLines.joinToString("\n"))
    }
    flushPara()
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
