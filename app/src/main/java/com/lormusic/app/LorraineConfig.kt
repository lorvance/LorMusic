package com.lormusic.app

import android.content.Context
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray

enum class LorraineApiProvider(
    val id: String,
    val displayName: String,
    val endpoint: String,
    val defaultModel: String,
    val defaultVisionModel: String
) {
    GROQ(
        id = "groq",
        displayName = "Groq",
        endpoint = "https://api.groq.com/openai/v1/chat/completions",
        defaultModel = "llama-3.3-70b-versatile",
        defaultVisionModel = "meta-llama/llama-4-scout-17b-16e-instruct"
    ),
    OPENROUTER(
        id = "openrouter",
        displayName = "OpenRouter",
        endpoint = "https://openrouter.ai/api/v1/chat/completions",
        defaultModel = "google/gemini-2.0-flash-001",
        defaultVisionModel = "google/gemini-2.0-flash-001"
    ),
    GOOGLE(
        id = "google",
        displayName = "Google",
        endpoint = "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
        defaultModel = "gemini-2.5-flash",
        defaultVisionModel = "gemini-2.5-flash"
    ),
    DEEPSEEK(
        id = "deepseek",
        displayName = "DeepSeek",
        endpoint = "https://api.deepseek.com/chat/completions",
        defaultModel = "deepseek-chat",
        defaultVisionModel = "deepseek-chat"
    ),
    ZAI(
        id = "zai",
        displayName = "z.ai",
        endpoint = "https://api.z.ai/api/paas/v4/chat/completions",
        defaultModel = "glm-4.5-flash",
        defaultVisionModel = "glm-4.5v"
    ),
    OPENAI(
        id = "openai",
        displayName = "OpenAI",
        endpoint = "https://api.openai.com/v1/chat/completions",
        defaultModel = "gpt-4o-mini",
        defaultVisionModel = "gpt-4o-mini"
    );

    companion object {
        fun fromId(id: String?): LorraineApiProvider =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: GROQ
    }
}

data class LorraineLimitsSnapshot(
    val shortUsedTokens: Int,
    val shortLimitTokens: Int,
    val shortResetMs: Long,
    val longUsedTokens: Int,
    val longLimitTokens: Int,
    val longResetMs: Long,
    val bypassedByOwnKey: Boolean
) {
    val shortRemainingTokens: Int get() = (shortLimitTokens - shortUsedTokens).coerceAtLeast(0)
    val longRemainingTokens: Int get() = (longLimitTokens - longUsedTokens).coerceAtLeast(0)

    val hourlyRemainingFraction: Float
        get() = (shortRemainingTokens.toFloat() / shortLimitTokens.toFloat()).coerceIn(0f, 1f)

    val threeDayRemainingFraction: Float
        get() = (longRemainingTokens.toFloat() / longLimitTokens.toFloat()).coerceIn(0f, 1f)

    val shortRemainingPercent: Int
        get() = if (bypassedByOwnKey) 100 else (hourlyRemainingFraction * 100f).toInt().coerceIn(0, 100)

    val longRemainingPercent: Int
        get() = if (bypassedByOwnKey) 100 else (threeDayRemainingFraction * 100f).toInt().coerceIn(0, 100)

    val hourlyResetMs: Long get() = shortResetMs
    val threeDayResetMs: Long get() = longResetMs

    val isHourlyExhausted: Boolean get() = !bypassedByOwnKey && shortUsedTokens >= shortLimitTokens
    val isThreeDayExhausted: Boolean get() = !bypassedByOwnKey && longUsedTokens >= longLimitTokens
    val isLimited: Boolean get() = isHourlyExhausted || isThreeDayExhausted
}

enum class LorraineServerModel(
    val id: String,
    val shortName: String,
    val titleRu: String,
    val titleEn: String,
    val descRu: String,
    val descEn: String
) {
    GEMMA_2_9B(
        id = "gemma-2-9b",
        shortName = "Gemma 2",
        titleRu = "Gemma 2 9B",
        titleEn = "Gemma 2 9B",
        descRu = "Локальная модель на сервере LorMusic",
        descEn = "Local model on LorMusic server"
    ),
    GPT_OSS(
        id = "gpt-oss-120b",
        shortName = "GPT-OSS",
        titleRu = "GPT-OSS",
        titleEn = "GPT-OSS",
        descRu = "Быстрая облачная модель",
        descEn = "Fast cloud model"
    );

    fun title(lang: String): String = if (lang.equals("en", true)) titleEn else titleRu
    fun desc(lang: String): String = when (lang.lowercase()) {
        "en" -> descEn
        "uk" -> if (this == GEMMA_2_9B) "Локальна модель на сервері LorMusic" else "Швидка хмарна модель"
        "de" -> if (this == GEMMA_2_9B) "Lokales Modell auf dem LorMusic-Server" else "Schnelles Cloud-Modell"
        "pl" -> if (this == GEMMA_2_9B) "Lokalny model na serwerze LorMusic" else "Szybki model chmurowy"
        "kk" -> if (this == GEMMA_2_9B) "LorMusic серверіндегі локалды модель" else "Жылдам бұлтты модель"
        else -> descRu
    }

    companion object {
        fun fromId(raw: String?): LorraineServerModel =
            entries.firstOrNull { it.id == raw } ?: GPT_OSS
    }
}

enum class LorraineReasoningLevel(
    val id: String,
    val labelRu: String,
    val descRu: String,
    val maxTokens: Int
) {
    LOW("low", "Лёгкий", "Быстрые и краткие ответы", 900),
    MEDIUM("medium", "Средний", "Баланс скорости и глубины", 1800),
    HIGH("high", "Высокий", "Глубокий пошаговый анализ", 3200);

    fun label(lang: String): String = when (this) {
        LOW -> when (lang.lowercase()) {
            "en" -> "Light"
            "uk" -> "Легкий"
            "de" -> "Leicht"
            "pl" -> "Lekki"
            "kk" -> "Жеңіл"
            else -> labelRu
        }
        MEDIUM -> when (lang.lowercase()) {
            "en" -> "Medium"
            "uk" -> "Середній"
            "de" -> "Mittel"
            "pl" -> "Średni"
            "kk" -> "Орташа"
            else -> labelRu
        }
        HIGH -> when (lang.lowercase()) {
            "en" -> "High"
            "uk" -> "Високий"
            "de" -> "Hoch"
            "pl" -> "Wysoki"
            "kk" -> "Жоғары"
            else -> labelRu
        }
    }

    fun desc(lang: String): String = when (this) {
        LOW -> when (lang.lowercase()) {
            "en" -> "Fast and concise answers"
            "uk" -> "Швидкі та стислі відповіді"
            "de" -> "Schnelle und knappe Antworten"
            "pl" -> "Szybkie i zwięzłe odpowiedzi"
            "kk" -> "Жылдам әрі қысқа жауаптар"
            else -> descRu
        }
        MEDIUM -> when (lang.lowercase()) {
            "en" -> "Balance of speed and depth"
            "uk" -> "Баланс швидкості та глибини"
            "de" -> "Balance aus Tempo und Tiefe"
            "pl" -> "Balans szybkości i głębi"
            "kk" -> "Жылдамдық пен тереңдік теңгерімі"
            else -> descRu
        }
        HIGH -> when (lang.lowercase()) {
            "en" -> "Deep step-by-step analysis"
            "uk" -> "Глибокий покроковий аналіз"
            "de" -> "Tiefe Schritt-für-Schritt-Analyse"
            "pl" -> "Głęboka analiza krok po kroku"
            "kk" -> "Терең қадамдық талдау"
            else -> descRu
        }
    }

    companion object {
        fun fromId(raw: String?): LorraineReasoningLevel =
            entries.firstOrNull { it.id == raw } ?: MEDIUM
    }
}

object LorraineStore {
    const val SHORT_TOKEN_LIMIT = 40_000
    const val LONG_TOKEN_LIMIT = 150_000
    private const val SHORT_WINDOW_MS = 3L * 3_600_000L
    private const val LONG_WINDOW_MS = 5L * 24L * 3_600_000L
    private const val PREFS_NAME = "lorraine_config_v1"

    private var loaded = false
    private var loadedAccountKey: String = ""

    private fun currentAccountKey(): String =
        com.lormusic.app.data.LorAccountManager.currentUser?.id?.takeIf { it.isNotBlank() } ?: "guest"

    private fun limitKey(base: String, accountKey: String = currentAccountKey()): String =
        "${base}_${accountKey}"

    var useCustomApiKey by mutableStateOf(false)
        private set
    var apiProvider by mutableStateOf(LorraineApiProvider.GROQ)
        private set
    var apiKey by mutableStateOf("")
        private set
    var customModel by mutableStateOf("")
        private set
    var memoryEnabled by mutableStateOf(true)
        private set
    var webSearchEnabled by mutableStateOf(true)
        private set
    var customInstructions by mutableStateOf<List<String>>(emptyList())
        private set
    var memories by mutableStateOf<List<String>>(emptyList())
        private set
    var limitsIntroSeen by mutableStateOf(true)
        private set
    var reasoningLevel by mutableStateOf(LorraineReasoningLevel.MEDIUM)
        private set
    var selectedServerModel by mutableStateOf(LorraineServerModel.GPT_OSS)
        private set
    private var shortUsedTokens by mutableStateOf(0)
    private var shortWindowResetAt by mutableStateOf(0L)
    private var longUsedTokens by mutableStateOf(0)
    private var longWindowResetAt by mutableStateOf(0L)

    fun ensureLoaded(context: Context) {
        val accKey = currentAccountKey()
        if (loaded && loadedAccountKey == accKey) return
        val firstLoad = !loaded
        loaded = true
        loadedAccountKey = accKey
        val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (firstLoad) {
            useCustomApiKey = p.getBoolean("use_custom_api_key", false)
            apiProvider = LorraineApiProvider.fromId(p.getString("api_provider", "groq"))
            apiKey = p.getString("api_key", "").orEmpty()
            customModel = p.getString("custom_model", "").orEmpty()
            memoryEnabled = p.getBoolean("memory_enabled", true)
            webSearchEnabled = p.getBoolean("web_search_enabled", true)
            customInstructions = decodeStringList(p.getString("custom_instructions", "[]"))
            memories = decodeStringList(p.getString("memories", "[]"))
            limitsIntroSeen = p.getBoolean("limits_intro_seen_v192", false)
            reasoningLevel = LorraineReasoningLevel.fromId(p.getString("reasoning_level", "medium"))
            selectedServerModel = LorraineServerModel.fromId(p.getString("server_model", "gpt-oss-120b"))
        }
        shortUsedTokens = p.getInt(limitKey("short_used_tokens", accKey), 0).coerceAtLeast(0)
        shortWindowResetAt = p.getLong(limitKey("short_window_reset_at", accKey), 0L)
        longUsedTokens = p.getInt(limitKey("long_used_tokens", accKey), 0).coerceAtLeast(0)
        longWindowResetAt = p.getLong(limitKey("long_window_reset_at", accKey), 0L)
        rolloverIfExpired(context, System.currentTimeMillis())
    }

    fun reloadForAccount(context: Context) {
        loadedAccountKey = ""
        ensureLoaded(context)
    }

    fun resetLimitsNow(context: Context) {
        ensureLoaded(context)
        shortUsedTokens = 0
        shortWindowResetAt = 0L
        longUsedTokens = 0
        longWindowResetAt = 0L
        persistLimits(context)
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            com.lormusic.app.data.LorCloudSync.pushLorraineLimits(context)
        }
    }

    private fun persistLimits(context: Context) {
        val accKey = currentAccountKey()
        prefs(context).edit()
            .putInt(limitKey("short_used_tokens", accKey), shortUsedTokens)
            .putLong(limitKey("short_window_reset_at", accKey), shortWindowResetAt)
            .putInt(limitKey("long_used_tokens", accKey), longUsedTokens)
            .putLong(limitKey("long_window_reset_at", accKey), longWindowResetAt)
            .apply()
    }

    fun exportLimitsJson(context: Context): org.json.JSONObject {
        ensureLoaded(context)
        rolloverIfExpired(context, System.currentTimeMillis())
        return org.json.JSONObject()
            .put("short_used_tokens", shortUsedTokens)
            .put("short_window_reset_at", shortWindowResetAt)
            .put("long_used_tokens", longUsedTokens)
            .put("long_window_reset_at", longWindowResetAt)
    }

    fun applyRemoteLimitsJson(context: Context, obj: org.json.JSONObject) {
        ensureLoaded(context)
        val now = System.currentTimeMillis()
        rolloverIfExpired(context, now)
        val rShortUsed = obj.optInt("short_used_tokens", 0).coerceIn(0, SHORT_TOKEN_LIMIT)
        val rShortReset = obj.optLong("short_window_reset_at", 0L)
        val rLongUsed = obj.optInt("long_used_tokens", 0).coerceIn(0, LONG_TOKEN_LIMIT)
        val rLongReset = obj.optLong("long_window_reset_at", 0L)

        if (rShortReset > now) {
            if (shortWindowResetAt <= now) {
                shortUsedTokens = rShortUsed
                shortWindowResetAt = rShortReset
            } else {
                shortUsedTokens = maxOf(shortUsedTokens, rShortUsed)
                shortWindowResetAt = maxOf(shortWindowResetAt, rShortReset)
            }
        }
        if (rLongReset > now) {
            if (longWindowResetAt <= now) {
                longUsedTokens = rLongUsed
                longWindowResetAt = rLongReset
            } else {
                longUsedTokens = maxOf(longUsedTokens, rLongUsed)
                longWindowResetAt = maxOf(longWindowResetAt, rLongReset)
            }
        }
        persistLimits(context)
    }

    private fun rolloverIfExpired(context: Context, nowMs: Long) {
        var changed = false
        if (shortWindowResetAt > 0L && nowMs >= shortWindowResetAt) {
            shortUsedTokens = 0
            shortWindowResetAt = 0L
            changed = true
        }
        if (longWindowResetAt > 0L && nowMs >= longWindowResetAt) {
            longUsedTokens = 0
            longWindowResetAt = 0L
            changed = true
        }
        if (changed) {
            persistLimits(context)
        }
    }

    fun updateUseCustomApiKey(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        useCustomApiKey = enabled
        prefs(context).edit().putBoolean("use_custom_api_key", enabled).apply()
    }

    fun updateApiProvider(context: Context, provider: LorraineApiProvider) {
        ensureLoaded(context)
        apiProvider = provider
        prefs(context).edit().putString("api_provider", provider.id).apply()
    }

    fun updateApiKey(context: Context, key: String) {
        ensureLoaded(context)
        apiKey = key.trim()
        prefs(context).edit().putString("api_key", apiKey).apply()
    }

    fun updateCustomModel(context: Context, model: String) {
        ensureLoaded(context)
        customModel = model.trim()
        prefs(context).edit().putString("custom_model", customModel).apply()
    }

    fun updateMemoryEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        memoryEnabled = enabled
        prefs(context).edit().putBoolean("memory_enabled", enabled).apply()
    }

    fun updateWebSearchEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        webSearchEnabled = enabled
        prefs(context).edit().putBoolean("web_search_enabled", enabled).apply()
    }

    fun addInstruction(context: Context, text: String) {
        ensureLoaded(context)
        val clean = text.trim().take(300)
        if (clean.isEmpty()) return
        customInstructions = (customInstructions + clean).distinct().take(30)
        prefs(context).edit().putString("custom_instructions", encodeStringList(customInstructions)).apply()
    }

    fun removeInstruction(context: Context, index: Int) {
        ensureLoaded(context)
        if (index !in customInstructions.indices) return
        customInstructions = customInstructions.filterIndexed { i, _ -> i != index }
        prefs(context).edit().putString("custom_instructions", encodeStringList(customInstructions)).apply()
    }

    fun addMemory(context: Context, fact: String) {
        ensureLoaded(context)
        if (!memoryEnabled) return
        val clean = fact.trim().take(240)
        if (clean.length < 3) return
        if (memories.any { it.equals(clean, ignoreCase = true) }) return
        memories = (memories + clean).takeLast(60)
        prefs(context).edit().putString("memories", encodeStringList(memories)).apply()
    }

    fun removeMemory(context: Context, index: Int) {
        ensureLoaded(context)
        if (index !in memories.indices) return
        memories = memories.filterIndexed { i, _ -> i != index }
        prefs(context).edit().putString("memories", encodeStringList(memories)).apply()
    }

    fun clearMemories(context: Context) {
        ensureLoaded(context)
        memories = emptyList()
        prefs(context).edit().putString("memories", "[]").apply()
    }

    fun markLimitsIntroSeen(context: Context) {
        ensureLoaded(context)
        limitsIntroSeen = true
        prefs(context).edit().putBoolean("limits_intro_seen_v192", true).apply()
    }

    fun updateReasoningLevel(context: Context, level: LorraineReasoningLevel) {
        ensureLoaded(context)
        reasoningLevel = level
        prefs(context).edit().putString("reasoning_level", level.id).apply()
    }

    fun updateSelectedServerModel(context: Context, model: LorraineServerModel) {
        ensureLoaded(context)
        selectedServerModel = model
        prefs(context).edit().putString("server_model", model.id).apply()
    }

    fun markChatInteraction(context: Context, onHome: Boolean) {
        prefs(context).edit()
            .putLong("last_chat_interaction_ms", System.currentTimeMillis())
            .putBoolean("on_new_chat_home", onHome)
            .apply()
    }

    fun shouldStartOnNewChatHome(context: Context): Boolean {
        val p = prefs(context)
        if (p.getBoolean("on_new_chat_home", false)) return true
        val last = p.getLong("last_chat_interaction_ms", 0L)
        if (last <= 0L) return false
        return (System.currentTimeMillis() - last) >= 2L * 3_600_000L
    }

    fun isUsingOwnKey(): Boolean = useCustomApiKey && apiKey.isNotBlank()

    fun estimateTokens(promptChars: Int, replyChars: Int, imageCount: Int = 0): Int {
        val textTokens = ((promptChars + replyChars) / 3).coerceAtLeast(120)
        return (textTokens + imageCount * 750).coerceAtLeast(120)
    }

    fun recordTokens(context: Context, tokens: Int) {
        ensureLoaded(context)
        if (isUsingOwnKey()) return
        val add = tokens.coerceAtLeast(1)
        val now = System.currentTimeMillis()
        rolloverIfExpired(context, now)
        if (shortWindowResetAt <= 0L) shortWindowResetAt = now + SHORT_WINDOW_MS
        if (longWindowResetAt <= 0L) longWindowResetAt = now + LONG_WINDOW_MS
        shortUsedTokens = (shortUsedTokens + add).coerceAtMost(SHORT_TOKEN_LIMIT)
        longUsedTokens = (longUsedTokens + add).coerceAtMost(LONG_TOKEN_LIMIT)
        persistLimits(context)
    }

    fun snapshot(context: Context, nowMs: Long = System.currentTimeMillis()): LorraineLimitsSnapshot {
        ensureLoaded(context)
        rolloverIfExpired(context, nowMs)
        val shortReset = if (shortWindowResetAt > nowMs && shortUsedTokens > 0) (shortWindowResetAt - nowMs) else 0L
        val longReset = if (longWindowResetAt > nowMs && longUsedTokens > 0) (longWindowResetAt - nowMs) else 0L
        return LorraineLimitsSnapshot(
            shortUsedTokens = shortUsedTokens,
            shortLimitTokens = SHORT_TOKEN_LIMIT,
            shortResetMs = shortReset,
            longUsedTokens = longUsedTokens,
            longLimitTokens = LONG_TOKEN_LIMIT,
            longResetMs = longReset,
            bypassedByOwnKey = isUsingOwnKey()
        )
    }

    fun formatDuration(ms: Long, lang: String): String {
        val totalMin = ((ms + 59_999L) / 60_000L).coerceAtLeast(1L)
        val days = totalMin / (24L * 60L)
        val hours = (totalMin % (24L * 60L)) / 60L
        val mins = totalMin % 60L
        return when (lang) {
            "ru" -> when {
                days > 0 -> "${days} д ${hours} ч"
                hours > 0 -> "${hours} ч ${mins} мин"
                else -> "${mins} мин"
            }
            "kk" -> when {
                days > 0 -> "${days} к ${hours} сағ"
                hours > 0 -> "${hours} сағ ${mins} мин"
                else -> "${mins} мин"
            }
            "uk" -> when {
                days > 0 -> "${days} д ${hours} год"
                hours > 0 -> "${hours} год ${mins} хв"
                else -> "${mins} хв"
            }
            "de" -> when {
                days > 0 -> "${days} T ${hours} Std"
                hours > 0 -> "${hours} Std ${mins} Min"
                else -> "${mins} Min"
            }
            "pl" -> when {
                days > 0 -> "${days} d ${hours} godz"
                hours > 0 -> "${hours} godz ${mins} min"
                else -> "${mins} min"
            }
            else -> when {
                days > 0 -> "${days}d ${hours}h"
                hours > 0 -> "${hours}h ${mins}m"
                else -> "${mins}m"
            }
        }
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun encodeStringList(list: List<String>): String = JSONArray(list).toString()

    private fun decodeStringList(raw: String?): List<String> = runCatching {
        val arr = JSONArray(raw ?: "[]")
        List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
    }.getOrDefault(emptyList())

    private fun encodeLongList(list: List<Long>): String = JSONArray(list).toString()

    private fun decodeLongList(raw: String?): List<Long> = runCatching {
        val arr = JSONArray(raw ?: "[]")
        List(arr.length()) { arr.optLong(it, 0L) }.filter { it > 0L }
    }.getOrDefault(emptyList())
}
