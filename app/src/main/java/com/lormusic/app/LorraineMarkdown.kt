package com.lormusic.app

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

private fun parseInlineMarkdown(text: String, codeBg: Color): AnnotatedString = buildAnnotatedString {
    var i = 0
    val n = text.length
    while (i < n) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(parseInlineMarkdown(text.substring(i + 2, end), codeBg))
                    }
                    i = end + 2
                } else {
                    append("**")
                    i += 2
                }
            }
            text.startsWith("__", i) -> {
                val end = text.indexOf("__", i + 2)
                if (end > i + 2) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(parseInlineMarkdown(text.substring(i + 2, end), codeBg))
                    }
                    i = end + 2
                } else {
                    append("__")
                    i += 2
                }
            }
            text.startsWith("~~", i) -> {
                val end = text.indexOf("~~", i + 2)
                if (end > i + 2) {
                    withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                        append(parseInlineMarkdown(text.substring(i + 2, end), codeBg))
                    }
                    i = end + 2
                } else {
                    append("~~")
                    i += 2
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg)) {
                        append(" ${text.substring(i + 1, end)} ")
                    }
                    i = end + 1
                } else {
                    append('`')
                    i++
                }
            }
            text[i] == '*' && (i + 1 < n && text[i + 1] != ' ') -> {
                val end = text.indexOf('*', i + 1)
                if (end > i + 1) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(parseInlineMarkdown(text.substring(i + 1, end), codeBg))
                    }
                    i = end + 1
                } else {
                    append('*')
                    i++
                }
            }
            text[i] == '[' -> {
                val closeBracket = text.indexOf(']', i + 1)
                if (closeBracket > i + 1 && closeBracket + 1 < n && text[closeBracket + 1] == '(') {
                    val closeParen = text.indexOf(')', closeBracket + 2)
                    if (closeParen > closeBracket + 2) {
                        val label = text.substring(i + 1, closeBracket)
                        withStyle(SpanStyle(textDecoration = TextDecoration.Underline, fontWeight = FontWeight.Medium)) {
                            append(label)
                        }
                        i = closeParen + 1
                    } else {
                        append('[')
                        i++
                    }
                } else {
                    append('[')
                    i++
                }
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}

private fun splitTableRow(raw: String): List<String> =
    raw.trim().removePrefix("|").removeSuffix("|").split('|').map { it.trim() }

@Composable
internal fun LorraineMarkdown(text: String, copy: (String) -> Unit, save: (String, String) -> Unit) {
    val palette = MaterialTheme.colorScheme
    val codeBg = palette.surfaceContainerHighest.copy(alpha = 0.7f)
    var previewHtml by remember { mutableStateOf<String?>(null) }

    previewHtml?.let { htmlSource ->
        LorraineHtmlPreviewDialog(
            html = htmlSource,
            onDismiss = { previewHtml = null }
        )
    }

    val blocks = text.split("```")
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEachIndexed { index, block ->
            if (index % 2 == 1) {
                val type = block.substringBefore('\n', "").trim()
                val code = block.substringAfter('\n', block).trimEnd()
                val isHtml = type.equals("html", ignoreCase = true) ||
                    type.equals("htm", ignoreCase = true) ||
                    code.contains("<!doctype html", ignoreCase = true) ||
                    code.contains("<html", ignoreCase = true)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surfaceContainerHigh
                ) {
                    Column(Modifier.padding(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(type.ifBlank { "Text" }, Modifier.weight(1f))
                            if (isHtml) {
                                TextButton(
                                    onClick = { previewHtml = code },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Filled.Visibility, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(beta190Text("Открыть", "Preview", "Відкрити", "Vorschau", "Podgląd"), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            IconButton({ copy(code) }) { Icon(Icons.Filled.ContentCopy, beta190Text("Копировать", "Copy", "Копіювати", "Kopieren", "Kopiuj")) }
                            IconButton({ save(type, code) }) { Icon(Icons.Filled.FileDownload, beta190Text("Скачать файл", "Download file", "Завантажити файл", "Datei herunterladen", "Pobierz plik")) }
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
                        val parsedRows = rawTable.map(::splitTableRow)
                        val colCount = (parsedRows.maxOfOrNull { it.size } ?: 1).coerceAtLeast(1)
                        val normalizedRows = parsedRows.map { r ->
                            if (r.size >= colCount) r.take(colCount) else r + List(colCount - r.size) { "" }
                        }
                        val colAvgLengths = IntArray(colCount) { c ->
                            val avg = normalizedRows.map { it[c].replace("**", "").replace("`", "").length }.average()
                            avg.toInt().coerceAtLeast(6)
                        }
                        val dividerColor = palette.outlineVariant.copy(alpha = 0.45f)

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surfaceContainer
                        ) {
                            if (colCount <= 3) {
                                val minW = if (colCount == 2) 0.34f else 0.24f
                                val maxW = if (colCount == 2) 0.66f else 0.52f
                                val sum = colAvgLengths.sum().toFloat().coerceAtLeast(1f)
                                val weights = colAvgLengths.map { (it / sum).coerceIn(minW, maxW) }
                                Column(Modifier.fillMaxWidth()) {
                                    normalizedRows.forEachIndexed { rowIdx, cells ->
                                        val isHeader = rowIdx == 0
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(if (isHeader) palette.surfaceContainerHigh else Color.Transparent)
                                                .padding(horizontal = 4.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            cells.forEachIndexed { colIdx, cellText ->
                                                Text(
                                                    text = parseInlineMarkdown(cellText, codeBg),
                                                    modifier = Modifier
                                                        .weight(weights[colIdx])
                                                        .padding(horizontal = 8.dp, vertical = 7.dp),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isHeader) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (isHeader) palette.onSurface else palette.onSurface.copy(alpha = 0.92f)
                                                )
                                            }
                                        }
                                        if (rowIdx < normalizedRows.lastIndex) {
                                            HorizontalDivider(color = dividerColor)
                                        }
                                    }
                                }
                            } else {
                                val colWidths = colAvgLengths.map { len -> (len * 7 + 44).coerceIn(112, 196).dp }
                                Column(Modifier.horizontalScroll(rememberScrollState())) {
                                    normalizedRows.forEachIndexed { rowIdx, cells ->
                                        val isHeader = rowIdx == 0
                                        Row(
                                            modifier = Modifier
                                                .background(if (isHeader) palette.surfaceContainerHigh else Color.Transparent)
                                                .padding(horizontal = 4.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            cells.forEachIndexed { colIdx, cellText ->
                                                Text(
                                                    text = parseInlineMarkdown(cellText, codeBg),
                                                    modifier = Modifier
                                                        .width(colWidths[colIdx])
                                                        .padding(horizontal = 8.dp, vertical = 7.dp),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isHeader) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (isHeader) palette.onSurface else palette.onSurface.copy(alpha = 0.92f)
                                                )
                                            }
                                        }
                                        if (rowIdx < normalizedRows.lastIndex) {
                                            HorizontalDivider(color = dividerColor)
                                        }
                                    }
                                }
                            }
                        }
                        row += rawTable.size + 1
                    } else {
                        if (line.isNotBlank()) {
                            val heading = line.startsWith("#")
                            val cleaned = line.trimStart('#').trimStart().replace(Regex("^[-*] "), "• ")
                            Text(
                                text = parseInlineMarkdown(cleaned, codeBg),
                                style = if (heading) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                                fontWeight = if (heading) FontWeight.Bold else null
                            )
                        }
                        row++
                    }
                }
            }
        }
    }
}

@android.annotation.SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LorraineHtmlPreviewDialog(
    html: String,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var webViewRef by remember { mutableStateOf<android.webkit.WebView?>(null) }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = null, tint = colors.onSurface)
                    }
                    Text(
                        text = "HTML Просмотр",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f).padding(start = 4.dp)
                    )
                    IconButton(onClick = { webViewRef?.reload() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = colors.onSurface)
                    }
                }
                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                androidx.compose.ui.viewinterop.AndroidView(
                    factory = { ctx ->
                        android.webkit.WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            webViewClient = android.webkit.WebViewClient()
                            webChromeClient = android.webkit.WebChromeClient()
                            loadDataWithBaseURL("https://lormusic.local/", html, "text/html", "UTF-8", null)
                            webViewRef = this
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            }
        }
    }
}
