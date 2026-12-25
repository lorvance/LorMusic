package com.lormusic.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

private fun splitDesktopTableRow(raw: String): List<String> =
    raw.trim().removePrefix("|").removeSuffix("|").split('|').map { it.trim() }

@Composable
internal fun LorraineMarkdown(text: String, copy: (String) -> Unit, save: (String, String) -> Unit) {
    val palette = MaterialTheme.colorScheme
    val codeBg = palette.surfaceContainerHighest.copy(alpha = 0.7f)
    val blocks = text.split("```")
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEachIndexed { index, block ->
            if (index % 2 == 1) {
                val type = block.substringBefore('\n', "").trim()
                val code = block.substringAfter('\n', block).trimEnd()
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = palette.surfaceContainerHigh) {
                    Column(Modifier.padding(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(type.ifBlank { "Text" }, Modifier.weight(1f))
                            IconButton({ copy(code) }) { Icon(Icons.Filled.ContentCopy, t("Копировать")) }
                            IconButton({ save(type, code) }) { Icon(Icons.Filled.FileDownload, t("Скачать файл")) }
                        }
                        HorizontalDivider()
                        Text(code, Modifier.horizontalScroll(rememberScrollState()).padding(8.dp), fontFamily = FontFamily.Monospace)
                    }
                }
            } else {
                val lines = block.trim().lines()
                var row = 0
                while (row < lines.size) {
                    val line = lines[row]
                    if (line.contains('|') && lines.getOrNull(row + 1)?.trim()?.matches(Regex("^[|:\\s-]+$")) == true && lines.getOrNull(row + 1)?.contains('-') == true) {
                        val rawTable = listOf(line) + lines.drop(row + 2).takeWhile { it.contains('|') }
                        val parsedRows = rawTable.map(::splitDesktopTableRow)
                        val colCount = (parsedRows.maxOfOrNull { it.size } ?: 1).coerceAtLeast(1)
                        val normalizedRows = parsedRows.map { r ->
                            if (r.size >= colCount) r.take(colCount) else r + List(colCount - r.size) { "" }
                        }
                        val colAvgLengths = IntArray(colCount) { c ->
                            normalizedRows.map { it[c].replace("**", "").replace("`", "").length }.average().toInt().coerceAtLeast(6)
                        }
                        val dividerColor = palette.outlineVariant.copy(alpha = 0.45f)
                        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = palette.surfaceContainer) {
                            if (colCount <= 3) {
                                val minW = if (colCount == 2) 0.34f else 0.24f
                                val maxW = if (colCount == 2) 0.66f else 0.52f
                                val sum = colAvgLengths.sum().toFloat().coerceAtLeast(1f)
                                val weights = colAvgLengths.map { (it / sum).coerceIn(minW, maxW) }
                                Column(Modifier.fillMaxWidth()) {
                                    normalizedRows.forEachIndexed { rowIdx, cells ->
                                        val isHeader = rowIdx == 0
                                        Row(
                                            Modifier.fillMaxWidth().background(if (isHeader) palette.surfaceContainerHigh else Color.Transparent).padding(horizontal = 4.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            cells.forEachIndexed { colIdx, cellText ->
                                                Text(
                                                    text = markdownInline(cellText, codeBg),
                                                    modifier = Modifier.weight(weights[colIdx]).padding(horizontal = 8.dp, vertical = 7.dp),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isHeader) FontWeight.SemiBold else FontWeight.Normal
                                                )
                                            }
                                        }
                                        if (rowIdx < normalizedRows.lastIndex) HorizontalDivider(color = dividerColor)
                                    }
                                }
                            } else {
                                val colWidths = colAvgLengths.map { len -> (len * 7 + 44).coerceIn(112, 196).dp }
                                Column(Modifier.horizontalScroll(rememberScrollState())) {
                                    normalizedRows.forEachIndexed { rowIdx, cells ->
                                        val isHeader = rowIdx == 0
                                        Row(
                                            Modifier.background(if (isHeader) palette.surfaceContainerHigh else Color.Transparent).padding(horizontal = 4.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            cells.forEachIndexed { colIdx, cellText ->
                                                Text(
                                                    text = markdownInline(cellText, codeBg),
                                                    modifier = Modifier.width(colWidths[colIdx]).padding(horizontal = 8.dp, vertical = 7.dp),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isHeader) FontWeight.SemiBold else FontWeight.Normal
                                                )
                                            }
                                        }
                                        if (rowIdx < normalizedRows.lastIndex) HorizontalDivider(color = dividerColor)
                                    }
                                }
                            }
                        }
                        row += rawTable.size + 1
                    } else {
                        if (line.isNotBlank()) {
                            val heading = line.startsWith("#")
                            val body = line.replace(Regex("^#{1,6} "), "").replace(Regex("^[-*] "), "• ")
                            Text(markdownInline(body, codeBg),
                                style = if (heading) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                                fontWeight = if (heading) FontWeight.Bold else null)
                        }
                        row++
                    }
                }
            }
        }
    }
}

private val inlineMarkdown = Regex("`([^`]+)`|\\*\\*(.+?)\\*\\*|~~(.+?)~~|\\*([^*]+)\\*|\\[([^]]+)]\\(([^)]+)\\)")

private fun markdownInline(text: String, codeBg: Color) = buildAnnotatedString {
    var offset = 0
    for (token in inlineMarkdown.findAll(text)) {
        append(text.substring(offset, token.range.first))
        val style = when {
            token.groups[1] != null -> SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg)
            token.groups[2] != null -> SpanStyle(fontWeight = FontWeight.Bold)
            token.groups[3] != null -> SpanStyle(textDecoration = TextDecoration.LineThrough)
            token.groups[4] != null -> SpanStyle(fontStyle = FontStyle.Italic)
            else -> SpanStyle(textDecoration = TextDecoration.Underline)
        }
        withStyle(style) { append(token.groupValues.drop(1).first { it.isNotEmpty() }) }
        offset = token.range.last + 1
    }
    append(text.substring(offset))
}
