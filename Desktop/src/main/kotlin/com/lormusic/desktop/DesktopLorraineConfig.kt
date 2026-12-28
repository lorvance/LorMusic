package com.lormusic.desktop

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.launch
import java.io.File

enum class DesktopLorraineProvider(
    val id: String,
    val displayName: String,
    val endpoint: String,
    val defaultModel: String
) {
    GROQ("groq", "Groq", "https://api.groq.com/openai/v1/chat/completions", "llama-3.3-70b-versatile"),
    OPENROUTER("openrouter", "OpenRouter", "https://openrouter.ai/api/v1/chat/completions", "google/gemini-2.0-flash-001"),
    GOOGLE("google", "Google", "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions", "gemini-2.5-flash"),
    DEEPSEEK("deepseek", "DeepSeek", "https://api.deepseek.com/chat/completions", "deepseek-chat"),
    ZAI("zai", "z.ai", "https://api.z.ai/api/paas/v4/chat/completions", "glm-4.5-flash"),
    OPENAI("openai", "OpenAI", "https://api.openai.com/v1/chat/completions", "gpt-4o-mini");

    companion object {
        fun fromId(id: String?): DesktopLorraineProvider = entries.firstOrNull { it.id == id } ?: GROQ
    }
}

enum class DesktopReasoningLevel(val id: String, val label: String, val maxTokens: Int) {
    LOW("low", "Лёгкий", 900),
    MEDIUM("medium", "Средний", 1800),
    HIGH("high", "Высокий", 3200);
    companion object {
        fun fromId(id: String?): DesktopReasoningLevel = entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

object DesktopLorraineStore {
    const val SHORT_LIMIT = 40_000
    const val LONG_LIMIT = 150_000
    private const val SHORT_WINDOW_MS = 3L * 3_600_000L
    private const val LONG_WINDOW_MS = 5L * 24L * 3_600_000L

    private val file get() = File(dataDir, "lorraine_config.json")
    private var loaded = false

    var useOwnKey by mutableStateOf(false); private set
    var provider by mutableStateOf(DesktopLorraineProvider.GROQ); private set
    var apiKey by mutableStateOf(""); private set
    var customModel by mutableStateOf(""); private set
    var memoryEnabled by mutableStateOf(true); private set
    var webSearchEnabled by mutableStateOf(true); private set
    var reasoningLevel by mutableStateOf(DesktopReasoningLevel.MEDIUM); private set
    var customInstructions by mutableStateOf<List<String>>(emptyList()); private set
    var memories by mutableStateOf<List<String>>(emptyList()); private set
    var limitsIntroSeen by mutableStateOf(false); private set
    private var shortUsed by mutableStateOf(0)
    private var shortResetAt by mutableStateOf(0L)
    private var longUsed by mutableStateOf(0)
    private var longResetAt by mutableStateOf(0L)

    fun ensureLoaded() {
        if (loaded) return
        loaded = true
        if (file.isFile) {
            runCatching {
                val obj = JSONObject(file.readText())
                useOwnKey = obj.optBoolean("useOwnKey", false)
                provider = DesktopLorraineProvider.fromId(obj.optString("provider"))
                apiKey = obj.optString("apiKey", "")
                customModel = obj.optString("customModel", "")
                memoryEnabled = obj.optBoolean("memoryEnabled", true)
                webSearchEnabled = obj.optBoolean("webSearchEnabled", true)
                reasoningLevel = DesktopReasoningLevel.fromId(obj.optString("reasoningLevel", "medium"))
                limitsIntroSeen = obj.optBoolean("limitsIntroSeen", false)
                shortUsed = obj.optInt("shortUsed", 0).coerceAtLeast(0)
                shortResetAt = obj.optLong("shortResetAt", 0L)
                longUsed = obj.optInt("longUsed", 0).coerceAtLeast(0)
                longResetAt = obj.optLong("longResetAt", 0L)
                val inst = obj.optJSONArray("instructions")
                if (inst != null) customInstructions = List(inst.length()) { inst.optString(it) }.filter { it.isNotBlank() }
                val mem = obj.optJSONArray("memories")
                if (mem != null) memories = List(mem.length()) { mem.optString(it) }.filter { it.isNotBlank() }
            }
        }
        rollover()
    }

    private fun save() {
        runCatching {
            file.parentFile?.mkdirs()
            val obj = JSONObject()
                .put("useOwnKey", useOwnKey)
                .put("provider", provider.id)
                .put("apiKey", apiKey)
                .put("customModel", customModel)
                .put("memoryEnabled", memoryEnabled)
                .put("webSearchEnabled", webSearchEnabled)
                .put("reasoningLevel", reasoningLevel.id)
                .put("limitsIntroSeen", limitsIntroSeen)
                .put("shortUsed", shortUsed)
                .put("shortResetAt", shortResetAt)
                .put("longUsed", longUsed)
                .put("longResetAt", longResetAt)
                .put("instructions", JSONArray(customInstructions))
                .put("memories", JSONArray(memories))
            file.writeText(obj.toString(2))
        }
    }

    private fun rollover(now: Long = System.currentTimeMillis()) {
        var changed = false
        if (shortResetAt > 0L && now >= shortResetAt) { shortUsed = 0; shortResetAt = 0L; changed = true }
        if (longResetAt > 0L && now >= longResetAt) { longUsed = 0; longResetAt = 0L; changed = true }
        if (changed) save()
    }

    fun isUsingOwnKey(): Boolean { ensureLoaded(); return useOwnKey && apiKey.isNotBlank() }
    fun shortRemainingPercent(): Int { ensureLoaded(); rollover(); return if (isUsingOwnKey()) 100 else (((SHORT_LIMIT - shortUsed).coerceAtLeast(0) * 100f) / SHORT_LIMIT).toInt().coerceIn(0, 100) }
    fun longRemainingPercent(): Int { ensureLoaded(); rollover(); return if (isUsingOwnKey()) 100 else (((LONG_LIMIT - longUsed).coerceAtLeast(0) * 100f) / LONG_LIMIT).toInt().coerceIn(0, 100) }
    fun isLimited(): Boolean { ensureLoaded(); rollover(); return !isUsingOwnKey() && (shortUsed >= SHORT_LIMIT || longUsed >= LONG_LIMIT) }
    fun shortResetMs(): Long { ensureLoaded(); rollover(); return (shortResetAt - System.currentTimeMillis()).coerceAtLeast(0L) }
    fun longResetMs(): Long { ensureLoaded(); rollover(); return (longResetAt - System.currentTimeMillis()).coerceAtLeast(0L) }

    fun recordTokens(tokens: Int) {
        ensureLoaded()
        if (isUsingOwnKey()) return
        val now = System.currentTimeMillis()
        rollover(now)
        if (shortResetAt <= 0L) shortResetAt = now + SHORT_WINDOW_MS
        if (longResetAt <= 0L) longResetAt = now + LONG_WINDOW_MS
        shortUsed = (shortUsed + tokens.coerceAtLeast(120)).coerceAtMost(SHORT_LIMIT)
        longUsed = (longUsed + tokens.coerceAtLeast(120)).coerceAtMost(LONG_LIMIT)
        save()
    }

    fun updateOwnKey(enabled: Boolean) { ensureLoaded(); useOwnKey = enabled; save() }
    fun updateProvider(p: DesktopLorraineProvider) { ensureLoaded(); provider = p; save() }
    fun updateApiKey(k: String) { ensureLoaded(); apiKey = k.trim(); save() }
    fun updateCustomModel(m: String) { ensureLoaded(); customModel = m.trim(); save() }
    fun updateMemory(enabled: Boolean) { ensureLoaded(); memoryEnabled = enabled; save() }
    fun updateWebSearch(enabled: Boolean) { ensureLoaded(); webSearchEnabled = enabled; save() }
    fun updateReasoningLevel(level: DesktopReasoningLevel) { ensureLoaded(); reasoningLevel = level; save() }
    fun resetLimitsNow() { ensureLoaded(); shortUsed = 0; shortResetAt = 0L; longUsed = 0; longResetAt = 0L; save() }
    fun markIntroSeen() { ensureLoaded(); limitsIntroSeen = true; save() }
    fun addInstruction(s: String) { ensureLoaded(); val c = s.trim(); if (c.isNotEmpty()) { customInstructions = (customInstructions + c).distinct().take(30); save() } }
    fun removeInstruction(i: Int) { ensureLoaded(); if (i in customInstructions.indices) { customInstructions = customInstructions.filterIndexed { idx, _ -> idx != i }; save() } }
    fun addMemory(fact: String) { ensureLoaded(); if (!memoryEnabled) return; val c = fact.trim(); if (c.length >= 3 && memories.none { it.equals(c, true) }) { memories = (memories + c).takeLast(60); save() } }
    fun removeMemory(i: Int) { ensureLoaded(); if (i in memories.indices) { memories = memories.filterIndexed { idx, _ -> idx != i }; save() } }
    fun clearMemories() { ensureLoaded(); memories = emptyList(); save() }
}

@Composable
internal fun DesktopLorraineSettingsSection() {
    LaunchedEffect(Unit) { DesktopLorraineStore.ensureLoaded() }
    var newInst by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }

    SettingsGroup("Ассистент Lorraine") {
        val scope = rememberCoroutineScope()
        val resets = DesktopLorAccount.currentUser?.limitResets ?: 0
        Text(
            "3-часовой лимит: ${DesktopLorraineStore.shortRemainingPercent()}% · 5-дневный лимит: ${DesktopLorraineStore.longRemainingPercent()}%",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        if (DesktopLorAccount.isLoggedIn) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Сбросы лимитов: $resets", style = MaterialTheme.typography.bodySmall)
                if (resets > 0) {
                    FilledTonalButton(onClick = { scope.launch { DesktopLorAccount.useLorraineLimitReset() } }) {
                        Text("Сбросить лимит")
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Рассуждение:", style = MaterialTheme.typography.bodySmall)
            DesktopReasoningLevel.entries.forEach { lvl ->
                FilterChip(
                    selected = DesktopLorraineStore.reasoningLevel == lvl,
                    onClick = { DesktopLorraineStore.updateReasoningLevel(lvl) },
                    label = { Text(lvl.label) }
                )
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(t("Свой API-ключ"))
            Switch(DesktopLorraineStore.useOwnKey, DesktopLorraineStore::updateOwnKey)
        }
        if (DesktopLorraineStore.useOwnKey) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DesktopLorraineProvider.entries.forEach { p ->
                    FilterChip(
                        selected = DesktopLorraineStore.provider == p,
                        onClick = { DesktopLorraineStore.updateProvider(p) },
                        label = { Text(p.displayName) }
                    )
                }
            }
            OutlinedTextField(
                value = DesktopLorraineStore.apiKey,
                onValueChange = DesktopLorraineStore::updateApiKey,
                label = { Text("API Key (${DesktopLorraineStore.provider.displayName})") },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = { TextButton({ showKey = !showKey }) { Text(if (showKey) "Hide" else "Show") } },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = DesktopLorraineStore.customModel,
                onValueChange = DesktopLorraineStore::updateCustomModel,
                label = { Text("Model (${DesktopLorraineStore.provider.defaultModel})") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(t("Память"))
            Switch(DesktopLorraineStore.memoryEnabled, DesktopLorraineStore::updateMemory)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(t("Поиск в интернете"))
            Switch(DesktopLorraineStore.webSearchEnabled, DesktopLorraineStore::updateWebSearch)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = newInst,
                onValueChange = { newInst = it },
                placeholder = { Text(t("Пользовательская инструкция")) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            FilledTonalIconButton(onClick = { if (newInst.isNotBlank()) { DesktopLorraineStore.addInstruction(newInst); newInst = "" } }) {
                Icon(Icons.Rounded.Add, null)
            }
        }
        DesktopLorraineStore.customInstructions.forEachIndexed { i, item ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("• $item", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                IconButton({ DesktopLorraineStore.removeInstruction(i) }) { Icon(Icons.Rounded.Delete, null) }
            }
        }
        if (DesktopLorraineStore.memories.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${t("Память")} (${DesktopLorraineStore.memories.size})", fontWeight = FontWeight.SemiBold)
                TextButton({ DesktopLorraineStore.clearMemories() }) { Text(t("Очистить")) }
            }
            DesktopLorraineStore.memories.forEachIndexed { i, mem ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("• $mem", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    IconButton({ DesktopLorraineStore.removeMemory(i) }) { Icon(Icons.Rounded.Delete, null) }
                }
            }
        }
    }
}
