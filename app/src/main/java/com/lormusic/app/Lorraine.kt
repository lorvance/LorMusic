package com.lormusic.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import com.lormusic.app.ui.components.PreviewBackHandler
import com.lormusic.app.ui.components.backPreviewTransform
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.outlined.Settings
import com.lormusic.app.ui.components.LorraineLimitsIcon
import com.lormusic.app.ui.components.LorraineLimitsIntroSheet
import com.lormusic.app.ui.components.LorraineLimitsSheet
import com.lormusic.app.ui.components.RisingText
import com.lormusic.app.ui.components.SmoothTextField
import com.lormusic.app.ui.components.parallax
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.painterResource
import com.lormusic.app.ui.components.*
import com.kyant.backdrop.backdrops.layerBackdrop
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection

private data class Command(val action: String, val argument: String = "", val reply: String = "")

private enum class LorraineStatus {
    NONE,
    STARTING_MODEL,
    THINKING,
    ANALYZING_IMAGE,
    SEARCHING_WEB,
    MATCHING_GITHUB_URL,
    STUDYING_GITHUB_REPO,
    STUDYING_GITHUB_USER
}

private suspend fun fetchGemmaModelStatus(endpoint: String): String = withContext(Dispatchers.IO) {
    runCatching {
        val base = endpoint.substringBefore("/v1/chat/completions").trimEnd('/')
        val conn = URL("$base/v1/model/status?model=gemma2").openConnection() as HttpsURLConnection
        conn.connectTimeout = 3500
        conn.readTimeout = 3500
        conn.requestMethod = "GET"
        try {
            if (conn.responseCode !in 200..299) return@runCatching "unavailable"
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            JSONObject(body).optString("status", "unavailable")
        } finally {
            conn.disconnect()
        }
    }.getOrDefault("unavailable")
}

private suspend fun isGemmaModelReady(endpoint: String): Boolean =
    fetchGemmaModelStatus(endpoint) == "ready"

private fun buildExtraSystemPrompt(
    language: String,
    hasImages: Boolean,
    webContext: String = "",
    appContext: String = "",
    reasoningLevel: LorraineReasoningLevel = LorraineReasoningLevel.MEDIUM
): String = buildString {
    if (appContext.isNotBlank()) {
        appendLine("Live LorMusic app context:")
        appendLine(appContext)
        appendLine()
    }
    when (reasoningLevel) {
        LorraineReasoningLevel.LOW -> appendLine("Reasoning mode: LOW. Give a fast, direct, concise answer without unnecessary elaboration.")
        LorraineReasoningLevel.MEDIUM -> appendLine("Reasoning mode: MEDIUM. Give a clear, balanced, helpful answer.")
        LorraineReasoningLevel.HIGH -> appendLine("Reasoning mode: HIGH. Think deeply and carefully step by step, verify edge cases, and provide a thorough, well-structured answer.")
    }
    appendLine()
    if (LorraineStore.customInstructions.isNotEmpty()) {
        appendLine("User custom instructions (always follow these):")
        LorraineStore.customInstructions.forEach { appendLine("- $it") }
        appendLine()
    }
    if (LorraineStore.memoryEnabled) {
        if (LorraineStore.memories.isNotEmpty()) {
            appendLine("Known facts about the user from memory:")
            LorraineStore.memories.forEach { appendLine("- $it") }
            appendLine()
        }
        appendLine("Memory rule: If the user shares a useful personal fact (name, pets, hobbies, preferences), append <memory>short fact in user's language</memory> at the end. Only add new facts.")
    }
    if (LorraineStore.webSearchEnabled && webContext.isBlank()) {
        appendLine("Web search: If you need up-to-date facts or to verify an uncertain logo/brand/symbol, append <search>concise query</search>. NEVER use <tool_call> or <function=...> XML.")
        appendLine("Image search: If the user asks to show/send/find pictures or photos, reply briefly in the user's language and append <image_search>concise English image query</image_search>.")
        if (hasImages) {
            appendLine("Image analysis rule: Identify the real-world object, animal, brand, OS, or logo objectively. NEVER assume a logo is the LorMusic logo unless it literally says LorMusic. If the user just shows a personal photo (like their pet), comment warmly without searching the web.")
        }
    }
    if (webContext.isNotBlank()) {
        appendLine("Use these live web search results to give a concise, accurate answer in language $language (do NOT emit <search> or <tool_call>):")
        appendLine(webContext)
    }
}.trim()

private val thinkTagRegex = Regex("""<think>.*?</think>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
private val toolCallBlockRegex = Regex("""<tool_call>.*?(?:</tool_call>|$)""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
private val functionBlockRegex = Regex("""<function=[^>]*>.*?(?:</function>|$)""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
private val queryTagRegex = Regex("""<query>(.*?)</query>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
private val fencedJsonActionRegex = Regex("""```(?:json)?\s*\{[\s\S]*?"action"\s*:[\s\S]*?\}\s*```""", RegexOption.IGNORE_CASE)

private fun parseModelOutput(rawInput: String): Command {
    val withoutThink = rawInput.replace(thinkTagRegex, "").trim()
    val unwrapped = withoutThink.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
    val wholeJson = runCatching { JSONObject(unwrapped) }.getOrNull()
    if (wholeJson != null && (wholeJson.has("reply") || wholeJson.has("action"))) {
        return Command(
            action = wholeJson.optString("action").ifBlank { "chat" },
            argument = wholeJson.optString("argument").trim().take(100),
            reply = wholeJson.optString("reply").take(5000)
        )
    }
    // Check if the model leaked a ```json {"action":"chat","reply":"..."}``` block after normal text
    val leakedMatch = fencedJsonActionRegex.find(withoutThink)
    if (leakedMatch != null) {
        val inner = leakedMatch.value
            .replace(Regex("""^```(?:json)?\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*```$"""), "")
            .trim()
        val parsed = runCatching { JSONObject(inner) }.getOrNull()
        val beforeText = withoutThink.replace(fencedJsonActionRegex, "").trim()
        if (parsed != null) {
            val act = parsed.optString("action").ifBlank { "chat" }
            val arg = parsed.optString("argument").trim().take(100)
            val rep = parsed.optString("reply").trim()
            return Command(act, arg, (rep.ifBlank { beforeText }).take(5000))
        }
        return Command("chat", reply = beforeText.take(5000))
    }
    return Command("chat", reply = withoutThink.take(5000))
}

private suspend fun askLorraine(
    endpoint: String,
    history: List<Turn>,
    language: String,
    imageDataUris: List<String> = emptyList(),
    webContext: String = "",
    appContext: String = "",
    reasoningLevel: LorraineReasoningLevel = LorraineStore.reasoningLevel
): Command =
    withContext(Dispatchers.IO) {
        val useOwnKey = LorraineStore.isUsingOwnKey()
        val provider = LorraineStore.apiProvider
        val targetUrlStr = if (useOwnKey) provider.endpoint else endpoint
        val url = URL(targetUrlStr)
        require(url.protocol == "https" && url.userInfo == null && url.host.isNotBlank())

        val extraSystem = buildExtraSystemPrompt(language, imageDataUris.isNotEmpty(), webContext, appContext, reasoningLevel)
        val baseSystem = "You are Lorraine, a friendly assistant inside LorMusic. Always reply in language $language using clean Markdown. " +
            "NEVER wrap normal replies in JSON code blocks, and NEVER output <tool_call> or <function=...> XML tags. " +
            "Only reply with raw JSON when performing an app action: " +
            "{\"action\":\"glass\"} to open Liquid Glass, " +
            "{\"action\":\"playlist\",\"argument\":\"artist\"} to create an artist playlist, " +
            "{\"action\":\"play\",\"argument\":\"song title or artist\"} when the user asks to play/turn on a specific track or artist, " +
            "or {\"action\":\"send_track\",\"argument\":\"artist - song title\"} when the user asks to download, find, or send a song/track into the chat so they can play or save it locally." +
            if (extraSystem.isNotBlank()) "\n\n$extraSystem" else ""

        val messages = JSONArray().put(JSONObject().put("role", "system").put("content", baseSystem))
        val slice = history.takeLast(12)
        slice.forEachIndexed { idx, turn ->
            if (idx == slice.lastIndex && turn.role == "user" && imageDataUris.isNotEmpty()) {
                val parts = JSONArray()
                    .put(JSONObject().put("type", "text").put("text", turn.content.take(4000)))
                imageDataUris.forEach { imgUri ->
                    parts.put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", imgUri)))
                }
                messages.put(JSONObject().put("role", turn.role).put("content", parts))
            } else {
                messages.put(JSONObject().put("role", turn.role).put("content", turn.content.take(4000)))
            }
        }
        val chosenModel = if (useOwnKey) {
            LorraineStore.customModel.ifBlank {
                if (imageDataUris.isNotEmpty()) provider.defaultVisionModel else provider.defaultModel
            }
        } else {
            LorraineStore.selectedServerModel.id
        }

        val request = JSONObject()
            .put("model", chosenModel)
            .put("messages", messages)
            .put("max_tokens", reasoningLevel.maxTokens)
            .put("reasoning_effort", reasoningLevel.id)
        if (!useOwnKey && extraSystem.isNotBlank()) {
            request.put("extra_system", extraSystem.take(7500))
        }
        val connection = url.openConnection() as HttpsURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 15000
            connection.readTimeout = if (chosenModel.startsWith("gemma")) 180000 else 90000
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("X-App-Version", BuildConfig.VERSION_NAME)
            if (useOwnKey) {
                connection.setRequestProperty("Authorization", "Bearer ${LorraineStore.apiKey}")
                if (provider == LorraineApiProvider.OPENROUTER) {
                    connection.setRequestProperty("HTTP-Referer", "https://github.com/lorvance/LorMusic")
                    connection.setRequestProperty("X-Title", "LorMusic Lorraine")
                }
            } else {
                val accTok = com.lormusic.app.data.LorAccountManager.token.orEmpty()
                if (accTok.isNotBlank()) {
                    connection.setRequestProperty("Authorization", "Bearer $accTok")
                }
            }
            connection.doOutput = true
            connection.outputStream.use { it.write(request.toString().toByteArray()) }
            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                val errBody = runCatching {
                    connection.errorStream?.bufferedReader()?.use { it.readText() }
                }.getOrNull().orEmpty().trim().take(320)
                throw IllegalStateException("HTTP $statusCode${if (errBody.isNotBlank()) ": $errBody" else ""}")
            }
            val envelope = connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
            val raw = envelope.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content").trim()
            parseModelOutput(raw)
        } finally {
            connection.disconnect()
        }
    }

private val memoryTagRegex = Regex("""<memory>(.*?)</memory>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
private val searchTagRegex = Regex("""<search>(.*?)</search>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
private val imageSearchTagRegex = Regex("""<image_search>(.*?)</image_search>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

private fun detectDirectImageRequestQuery(prompt: String): String? {
    val lower = prompt.lowercase().trim()
    val triggers = listOf("скинь ", "покажи ", "найди фото ", "найди картинк", "пришли фото ", "пришли картинк", "send me ", "show me ", "find pictures of ", "find photos of ")
    val matched = triggers.firstOrNull { lower.startsWith(it) || lower.contains(" $it") } ?: return null
    val hasVisualWord = listOf("фот", "картин", "изображ", "мем", "кош", "кот", "собак", "обои", "pic", "photo", "image", "cat", "dog", "wallpaper", "скинь ", "покажи ").any { lower.contains(it) }
    if (!hasVisualWord) return null
    val cleaned = lower
        .substringAfter(matched)
        .replace(Regex("""\b(фотки|фотографии|фото|картинки|картинку|изображения|пожалуйста|плиз|мне|pictures|photos|images|of|please)\b"""), "")
        .replace(Regex("""\s+"""), " ")
        .trim()
    return cleaned.takeIf { it.length >= 2 }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LorraineScreen(
    language: String,
    enableBlur: Boolean,
    useGlass: Boolean,
    transparency: Int,
    materialArrows: Boolean,
    close: () -> Unit,
    glass: () -> Unit,
    openSettings: () -> Unit = {},
    appVersion: String = BuildConfig.VERSION_NAME,
    nowPlayingInfo: String = "",
    librarySummary: String = "",
    playTrack: suspend (String) -> String? = { null },
    onPlayChatTrack: (com.lormusic.app.model.Song) -> Unit = {},
    onDownloadChatTrack: (com.lormusic.app.model.Song) -> Unit = {},
    downloadingSongIds: Set<String> = emptySet(),
    playlist: suspend (String) -> Int
) {
    val labels = when (language) {
        "ru" -> listOf("Назад","Настроить подключение","HTTPS-адрес Chat Completions","Сообщения отправляются на указанный сервер.","Сохранить","Сообщение","Отправить","Раздел Liquid Glass открыт.","Треки исполнителя не найдены в медиатеке.","Плейлист создан · %d","Не удалось получить ответ Lorraine.")
        "kk" -> listOf("Артқа","Қосылымды баптау","HTTPS Chat Completions мекенжайы","Хабарламалар көрсетілген серверге жіберіледі.","Сақтау","Хабарлама","Жіберу","Liquid Glass бөлімі ашылды.","Медиатекада бұл орындаушының тректері табылмады.","Плейлист жасалды · %d","Lorraine жауап бере алмады.")
        "uk" -> listOf("Назад","Налаштувати підключення","HTTPS-адреса Chat Completions","Повідомлення надсилаються на вказаний сервер.","Зберегти","Повідомлення","Надіслати","Розділ Liquid Glass відкрито.","У медіатеці немає треків виконавця.","Плейліст створено · %d","Не вдалося отримати відповідь Lorraine.")
        "de" -> listOf("Zurück","Verbindung einrichten","HTTPS-Adresse für Chat Completions","Nachrichten werden an den angegebenen Server gesendet.","Speichern","Nachricht","Senden","Liquid Glass geöffnet.","Keine Titel dieses Interpreten in der Mediathek.","Playlist erstellt · %d","Lorraine konnte nicht antworten.")
        "pl" -> listOf("Wstecz","Ustaw połączenie","Adres HTTPS Chat Completions","Wiadomości trafiają na wskazany serwer.","Zapisz","Wiadomość","Wyślij","Otwarto Liquid Glass.","W bibliotece brak utworów tego wykonawcy.","Utworzono playlistę · %d","Lorraine nie udało się odpowiedzieć.")
        else -> listOf("Back","Set up connection","Chat Completions HTTPS URL","Messages are sent to the configured server.","Save","Message","Send","Opened Liquid Glass.","No matching artist tracks in the library.","Playlist created · %d","Lorraine could not respond.")
    }
    val ui = when (language) {
        "ru" -> LorraineActions("Чаты", "Новый чат", "Экспорт чатов", "Импорт чатов", "Копировать", "Ответить заново", "Голосовой ввод", "Остановить запись", "Не удалось распознать речь", "Ошибка архива или сохранения", "Архив готов", "Чаты импортированы", "Нужен доступ к микрофону")
        "kk" -> LorraineActions("Чаттар", "Жаңа чат", "Чаттарды экспорттау", "Чаттарды импорттау", "Көшіру", "Қайта жауап беру", "Дауыспен енгізу", "Жазуды тоқтату", "Сөйлеуді тану мүмкін болмады", "Мұрағат немесе сақтау қатесі", "Мұрағат дайын", "Чаттар импортталды", "Микрофонға рұқсат қажет")
        "uk" -> LorraineActions("Чати", "Новий чат", "Експорт чатів", "Імпорт чатів", "Копіювати", "Повторити відповідь", "Голосове введення", "Зупинити запис", "Не вдалося розпізнати мовлення", "Помилка архіву або збереження", "Архів готовий", "Чати імпортовано", "Потрібен доступ до мікрофона")
        "de" -> LorraineActions("Chats", "Neuer Chat", "Chats exportieren", "Chats importieren", "Kopieren", "Neu generieren", "Spracheingabe", "Aufnahme stoppen", "Sprache konnte nicht erkannt werden", "Archiv- oder Speicherfehler", "Archiv erstellt", "Chats importiert", "Mikrofonzugriff erforderlich")
        "pl" -> LorraineActions("Czaty", "Nowy czat", "Eksport czatów", "Import czatów", "Kopiuj", "Wygeneruj ponownie", "Wprowadzanie głosowe", "Zatrzymaj nagrywanie", "Nie udało się rozpoznać mowy", "Błąd archiwum lub zapisu", "Archiwum gotowe", "Zaimportowano czaty", "Wymagany dostęp do mikrofonu")
        else -> LorraineActions("Chats", "New chat", "Export chats", "Import chats", "Copy", "Regenerate", "Voice input", "Stop recording", "Could not transcribe speech", "Archive or storage error", "Archive ready", "Chats imported", "Microphone access is required")
    }
    val context = LocalContext.current
    val isAccountSignedIn = com.lormusic.app.data.LorAccountManager.isLoggedIn
    var showAccountAuth by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { LorraineStore.ensureLoaded(context) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(10_000L)
            nowMs = System.currentTimeMillis()
        }
    }
    val limitsSnap = LorraineStore.snapshot(context, nowMs)
    var showLimitsSheet by remember { mutableStateOf(false) }
    var fullscreenImage by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    val history = remember(context) { LorraineHistory(context.applicationContext) }
    var chats by remember(history) { mutableStateOf(history.load()) }
    var chatId by remember {
        mutableStateOf(
            if (LorraineStore.shouldStartOnNewChatHome(context)) LorraineThread().id
            else chats.firstOrNull()?.id ?: LorraineThread().id
        )
    }
    var showReasoningMenu by remember { mutableStateOf(false) }
    val reasoningLevel = LorraineStore.reasoningLevel
    val liveAppContext = remember(appVersion, nowPlayingInfo, librarySummary) {
        buildString {
            appendLine("LorMusic version: $appVersion")
            if (nowPlayingInfo.isNotBlank()) appendLine("Currently playing: $nowPlayingInfo")
            if (librarySummary.isNotBlank()) appendLine("User's tracks (local & recent streaming): $librarySummary")
        }.trim()
    }
    val accountUserId = com.lormusic.app.data.LorAccountManager.currentUser?.id
    LaunchedEffect(isAccountSignedIn, accountUserId) {
        LorraineStore.reloadForAccount(context)
        if (isAccountSignedIn) {
            com.lormusic.app.data.LorCloudSync.pullLorraineLimits(context)
            nowMs = System.currentTimeMillis()
            val synced = com.lormusic.app.data.LorCloudSync.pullAndMergeLorraineChats(context)
            if (!synced.isNullOrEmpty()) {
                chats = synced
                if (!LorraineStore.shouldStartOnNewChatHome(context) && synced.none { it.id == chatId }) {
                    chatId = synced.first().id
                }
            }
            while (true) {
                kotlinx.coroutines.delay(12_000L)
                com.lormusic.app.data.LorCloudSync.pullLorraineLimits(context)
                nowMs = System.currentTimeMillis()
            }
        }
    }
    val turns = chats.firstOrNull { it.id == chatId }?.turns.orEmpty()
    val drawer = rememberDrawerState(DrawerValue.Closed)
    var recording by remember { mutableStateOf<LorraineVoice?>(null) }
    var composerHeight by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val scroll = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    val endpoint = BuildConfig.LORRAINE_ENDPOINT
    var busy by remember { mutableStateOf(false) }
    var busyStatus by remember { mutableStateOf(LorraineStatus.NONE) }

    LaunchedEffect(chatId, turns.size) {
        val lastUserIdx = turns.indexOfLast { it.role == "user" }
        if (lastUserIdx >= 0) {
            runCatching { scroll.animateScrollToItem(lastUserIdx) }
        }
    }
    var chatQuery by remember { mutableStateOf("") }
    var searchChats by remember { mutableStateOf(false) }
    val greeting = remember(chatId, language) {
        when (language) {
            "ru" -> listOf(
                "Чем могу помочь?" to "Спроси о чём угодно.",
                "Начнём?" to "Напиши своё первое сообщение.",
                "Есть идеи?" to "Давай обсудим их.",
                "О чём поговорим?" to "Выбирай любую тему.",
                "Что сегодня на уме?" to "Задай вопрос или поделись идеей.",
                "Время для новых идей" to "Начни разговор с Lorraine.",
                "Что будем делать?" to "От простых вопросов до сложных задач.",
                "Привет!" to "Чем займёмся сегодня?",
                "С чего начнём?" to "Всё начинается с сообщения.",
                "Новый разговор" to "Новые вопросы, новые идеи."
            )
            "kk" -> listOf(
                "Қалай көмектесе аламын?" to "Кез келген нәрсені сұра.",
                "Бастаймыз ба?" to "Алғашқы хабарламаңды жаз.",
                "Идеялар бар ма?" to "Бірге талқылайық.",
                "Не туралы сөйлесеміз?" to "Кез келген тақырыпты таңда.",
                "Бүгін ойыңда не бар?" to "Сұрақ қой немесе идеяңмен бөліс.",
                "Жаңа идеялар уақыты" to "Lorraine-мен әңгімені баста.",
                "Не істейміз?" to "Қарапайым сұрақтардан күрделі міндеттерге дейін.",
                "Сәлем!" to "Бүгін немен айналысамыз?",
                "Неден бастаймыз?" to "Бәрі бір хабарламадан басталады.",
                "Жаңа әңгіме" to "Жаңа сұрақтар, жаңа идеялар."
            )
            "uk" -> listOf(
                "Чим можу допомогти?" to "Запитай про що завгодно.",
                "Почнемо?" to "Напиши своє перше повідомлення.",
                "Є ідеї?" to "Давай обговоримо їх.",
                "Про що поговоримо?" to "Обирай будь-яку тему.",
                "Що сьогодні на думці?" to "Постав запитання або поділися ідеєю.",
                "Час для нових ідей" to "Почни розмову з Lorraine.",
                "Що будемо робити?" to "Від простих запитань до складних завдань.",
                "Привіт!" to "Чим займемося сьогодні?",
                "З чого почнемо?" to "Усе починається з повідомлення.",
                "Нова розмова" to "Нові запитання, нові ідеї."
            )
            "de" -> listOf(
                "Wie kann ich helfen?" to "Frag mich alles.",
                "Fangen wir an?" to "Schreib deine erste Nachricht.",
                "Hast du Ideen?" to "Lass sie uns besprechen.",
                "Worüber reden wir?" to "Wähle ein beliebiges Thema.",
                "Was beschäftigt dich heute?" to "Stell eine Frage oder teile eine Idee.",
                "Zeit für neue Ideen" to "Starte ein Gespräch mit Lorraine.",
                "Was machen wir?" to "Von einfachen Fragen bis zu komplexen Aufgaben.",
                "Hallo!" to "Womit legen wir heute los?",
                "Womit fangen wir an?" to "Alles beginnt mit einer Nachricht.",
                "Neues Gespräch" to "Neue Fragen, neue Ideen."
            )
            "pl" -> listOf(
                "W czym mogę pomóc?" to "Zapytaj o cokolwiek.",
                "Zaczynamy?" to "Napisz swoją pierwszą wiadomość.",
                "Masz pomysły?" to "Porozmawiajmy o nich.",
                "O czym porozmawiamy?" to "Wybierz dowolny temat.",
                "Co masz dziś na myśli?" to "Zadaj pytanie lub podziel się pomysłem.",
                "Czas na nowe pomysły" to "Rozpocznij rozmowę z Lorraine.",
                "Co robimy?" to "Od prostych pytań po złożone zadania.",
                "Cześć!" to "Czym się dziś zajmiemy?",
                "Od czego zaczniemy?" to "Wszystko zaczyna się od wiadomości.",
                "Nowa rozmowa" to "Nowe pytania, nowe pomysły."
            )
            else -> listOf(
                "How can I help?" to "Ask about anything.",
                "Shall we start?" to "Write your first message.",
                "Got ideas?" to "Let's talk them through.",
                "What should we talk about?" to "Pick any topic.",
                "What's on your mind today?" to "Ask a question or share an idea.",
                "Time for new ideas" to "Start a conversation with Lorraine.",
                "What are we doing?" to "From simple questions to complex tasks.",
                "Hi there!" to "What shall we work on today?",
                "Where do we begin?" to "Everything starts with a message.",
                "New conversation" to "New questions, new ideas."
            )
        }.random()
    }
    val emptyTitle = when (language) {
        "ru" -> "Здесь пока нет чатов"
        "uk" -> "Тут поки немає чатів"
        "de" -> "Noch keine Chats"
        "pl" -> "Nie ma jeszcze czatów"
        else -> "No chats yet"
    }
    val emptySubtitle = when (language) {
        "ru" -> "Начните общение с Lorraine!"
        "uk" -> "Почніть спілкування з Lorraine!"
        "de" -> "Beginne einen Chat mit Lorraine!"
        "pl" -> "Rozpocznij rozmowę z Lorraine!"
        else -> "Start a conversation with Lorraine!"
    }
    val offlineMessage = when (language) {
        "ru" -> "ИИ Lorraine недоступен в этой сборке."
        "uk" -> "ШІ Lorraine недоступний у цій збірці."
        "de" -> "Die KI von Lorraine ist in diesem Build nicht verfügbar."
        "pl" -> "AI Lorraine jest niedostępna w tej kompilacji."
        else -> "Lorraine AI is unavailable in this build."
    }
    var feedback by remember { mutableStateOf<String?>(null) }

    suspend fun saveTurns(messages: List<Turn>) {
        val updated = (listOf(LorraineThread(chatId, messages.takeLast(2000),
            chats.firstOrNull { it.id == chatId }?.savedTitle.orEmpty())) + chats.filterNot { it.id == chatId }).take(1000)
        withContext(Dispatchers.IO) { history.save(updated) }
        chats = updated
        if (com.lormusic.app.data.LorAccountManager.isLoggedIn) {
            scope.launch(Dispatchers.IO) {
                com.lormusic.app.data.LorCloudSync.pushLorraineChats(context, updated)
            }
        }
    }

    var attachment by remember { mutableStateOf<Pair<String, String>?>(null) }
    var attachedImages by remember { mutableStateOf<List<Triple<String, String, android.graphics.Bitmap?>>>(emptyList()) }
    var encodingImage by remember { mutableStateOf(false) }
    var showImagePicker by remember { mutableStateOf(false) }
    var fileMenu by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf<Float?>(null) }
    var exportText by remember { mutableStateOf<String?>(null) }
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                attachment = withContext(Dispatchers.IO) {
                    val name = context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { if (it.moveToFirst()) it.getString(0) else null }.orEmpty()
                    require(name.substringAfterLast('.', "").lowercase() in setOf("txt", "md", "csv", "json"))
                    val bytes = checkNotNull(context.contentResolver.openInputStream(uri)).use { java.io.ByteArrayOutputStream().also { out ->
                        val buffer = ByteArray(2048)
                        while (true) {
                            val read = it.read(buffer)
                            if (read < 0) break
                            require(out.size() + read <= 8000)
                            out.write(buffer, 0, read)
                        }
                    }.toByteArray() }
                    require(bytes.size <= 8000)
                    val text = Charsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).toString()
                    require(text.isNotBlank() && '\u0000' !in text && text.length <= 2600)
                    name.take(80) to text
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                feedback = if (language == "ru") "Нужен небольшой UTF-8 файл TXT, MD, CSV или JSON (до 2600 символов)." else
                    "Choose a small UTF-8 TXT, MD, CSV or JSON file (up to 2600 characters)."
            }
        }
    }
    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val content = exportText
        exportText = null
        if (uri != null && content != null) scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(content.toByteArray()) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                feedback = ui.archiveError
            }
        }
    }
    fun downloadFile(extension: String, code: String) {
        if (downloadProgress != null) return
        val name = "lorraine-${System.currentTimeMillis()}.$extension"
        if (android.os.Build.VERSION.SDK_INT < 29) {
            exportText = code
            saveFile.launch(name)
            return
        }
        downloadProgress = 0f
        scope.launch {
            val resolver = context.contentResolver
            try {
                withContext(Dispatchers.IO) {
                    val values = android.content.ContentValues().apply {
                        put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, name)
                        put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
                        put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                    val file = checkNotNull(resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values))
                    try {
                        val bytes = code.toByteArray()
                        checkNotNull(resolver.openOutputStream(file)).use { output ->
                            var offset = 0
                            while (offset < bytes.size) {
                                val count = minOf(512, bytes.size - offset)
                                output.write(bytes, offset, count)
                                offset += count
                                withContext(Dispatchers.Main) { downloadProgress = offset.toFloat() / bytes.size }
                            }
                        }
                        values.clear()
                        values.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0)
                        check(resolver.update(file, values, null, null) == 1)
                    } catch (e: Exception) {
                        resolver.delete(file, null, null)
                        throw e
                    }
                }
                delay(220)
                feedback = if (language == "ru") "Файл сохранён в «Загрузки»" else "Saved to Downloads"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                feedback = ui.archiveError
            } finally {
                downloadProgress = null
            }
        }
    }
    val photoNotice = if (language == "ru") "Появится в LorMusic 1.9.1" else "Coming in LorMusic 1.9.1"
    var photoNoticeShown by remember { mutableStateOf(false) }
    LaunchedEffect(photoNoticeShown) {
        if (photoNoticeShown) {
            delay(2200)
            photoNoticeShown = false
        }
    }

    val placeholder = if (turns.isEmpty())
        beta190Text("Спросить Lorraine", "Ask Lorraine", "Запитати Lorraine", "Lorraine fragen", "Zapytaj Lorraine")
        else beta190Text("Ответить Lorraine", "Reply to Lorraine", "Відповісти Lorraine", "Lorraine antworten", "Odpowiedz Lorraine")

    fun generate(prompt: String, previous: List<Turn>, replaceIndex: Int? = null, imageDataUris: List<String> = emptyList()) {
        if (busy || recording != null || (prompt.isBlank() && imageDataUris.isEmpty())) return
        val currentSnap = LorraineStore.snapshot(context)
        if (currentSnap.isLimited) return
        val effectivePrompt = prompt.ifBlank {
            when (language) {
                "ru" -> "Что на этом фото?"
                "kk" -> "Бұл фотода не бар?"
                "uk" -> "Що на цьому фото?"
                "de" -> "Was ist auf diesem Foto?"
                "pl" -> "Co jest na tym zdjęciu?"
                else -> "What is in this photo?"
            }
        }
        val local = if (replaceIndex == null && attachment == null && imageDataUris.isEmpty()) localLorraine(effectivePrompt) else Command("chat")
        if (local.action == "chat" && endpoint.isBlank() && !LorraineStore.isUsingOwnKey()) {
            feedback = offlineMessage
            return
        }
        feedback = null
        busy = true
        busyStatus = if (imageDataUris.isNotEmpty()) LorraineStatus.ANALYZING_IMAGE else LorraineStatus.THINKING
        nowMs = System.currentTimeMillis()
        scope.launch {
            try {
                val savedImagePaths = if (replaceIndex == null && imageDataUris.isNotEmpty()) {
                    withContext(Dispatchers.IO) {
                        val dir = java.io.File(context.filesDir, "lorraine_imgs").apply { mkdirs() }
                        imageDataUris.mapNotNull { dataUri ->
                            runCatching {
                                val b64 = dataUri.substringAfter("base64,", "")
                                if (b64.isBlank()) return@runCatching null
                                val bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
                                val outFile = java.io.File(dir, "img_${java.util.UUID.randomUUID()}.jpg")
                                outFile.writeBytes(bytes)
                                outFile.absolutePath
                            }.getOrNull()
                        }
                    }
                } else emptyList()
                val request = previous + Turn("user", effectivePrompt, images = savedImagePaths)
                if (replaceIndex == null) {
                    LorraineStore.markChatInteraction(context, onHome = false)
                    saveTurns(request)
                    input = ""
                    attachment = null
                    attachedImages = emptyList()
                }
                var preContext = ""
                if (local.action == "chat" && LorraineStore.webSearchEnabled) {
                    val directTarget = LorraineWebSearch.detectGitHubTarget(effectivePrompt)
                    val ghTarget = directTarget ?: if (LorraineWebSearch.isGitHubFollowUpQuestion(effectivePrompt)) {
                        previous.asReversed().firstNotNullOfOrNull { turn ->
                            LorraineWebSearch.detectGitHubTarget(turn.content)
                        }
                    } else null
                    if (ghTarget != null) {
                        if (directTarget != null && ghTarget.inferredFromText) {
                            busyStatus = LorraineStatus.MATCHING_GITHUB_URL
                            delay(450)
                        }
                        preContext = when (ghTarget) {
                            is LorraineWebSearch.GitHubTarget.Repo -> {
                                busyStatus = LorraineStatus.STUDYING_GITHUB_REPO
                                LorraineWebSearch.fetchGitHubRepoContext(ghTarget.owner, ghTarget.repo)
                            }
                            is LorraineWebSearch.GitHubTarget.User -> {
                                busyStatus = LorraineStatus.STUDYING_GITHUB_USER
                                LorraineWebSearch.fetchGitHubUserContext(ghTarget.username)
                            }
                        }
                        busyStatus = LorraineStatus.THINKING
                    }
                }
                if (local.action == "chat" && !LorraineStore.isUsingOwnKey() && LorraineStore.selectedServerModel == LorraineServerModel.GEMMA_2_9B && imageDataUris.isEmpty()) {
                    if (!isGemmaModelReady(endpoint)) {
                        busyStatus = LorraineStatus.STARTING_MODEL
                    }
                }
                var answer = if (local.action != "chat") local else askLorraine(endpoint, request, language, imageDataUris, webContext = preContext, appContext = liveAppContext, reasoningLevel = reasoningLevel)
                var foundRemoteImages = emptyList<String>()

                if (answer.action == "chat" && LorraineStore.webSearchEnabled) {
                    val imgTagQuery = imageSearchTagRegex.find(answer.reply)?.groupValues?.get(1)?.trim()
                        ?: detectDirectImageRequestQuery(effectivePrompt)
                    val searchTagQuery = searchTagRegex.find(answer.reply)?.groupValues?.get(1)?.trim()
                        ?: if (toolCallBlockRegex.containsMatchIn(answer.reply) || functionBlockRegex.containsMatchIn(answer.reply)) {
                            queryTagRegex.find(answer.reply)?.groupValues?.get(1)?.trim()
                        } else null

                    if (!imgTagQuery.isNullOrBlank()) {
                        busyStatus = LorraineStatus.SEARCHING_WEB
                        foundRemoteImages = LorraineWebSearch.searchImages(imgTagQuery, limit = 4)
                    }

                    val pLower = effectivePrompt.lowercase()
                    val isIdentificationQuestion = listOf("что на фото", "что это", "чей лого", "что за лого", "кто это", "what is this", "what logo", "who is this", "identify").any { pLower.contains(it) }
                    val autoVerifyQuery = if (searchTagQuery.isNullOrBlank() && imageDataUris.isNotEmpty() && isIdentificationQuestion) {
                        val rLower = answer.reply.lowercase()
                        val seemsUncertain = listOf("либо", "возможно", "похоже", "может быть", "lormusic", "maybe", "might be", "looks like").any { rLower.contains(it) }
                        if (seemsUncertain) "blue stylized triangle A logo Linux OS" else null
                    } else null

                    val finalSearchQuery = searchTagQuery ?: autoVerifyQuery
                    if (!finalSearchQuery.isNullOrBlank()) {
                        busyStatus = LorraineStatus.SEARCHING_WEB
                        val webResults = LorraineWebSearch.searchWeb(finalSearchQuery, language, limit = 5)
                        val webCtx = if (webResults.isNotEmpty()) LorraineWebSearch.formatWebContext(webResults) else "No web results found. Answer directly from your knowledge without using tool tags."
                        busyStatus = LorraineStatus.THINKING
                        answer = askLorraine(endpoint, request, language, imageDataUris, webContext = webCtx)
                    }
                }

                if (answer.action == "glass" && replaceIndex == null) {
                    glass()
                    close()
                } else {
                    if (LorraineStore.memoryEnabled) {
                        memoryTagRegex.findAll(answer.reply).forEach { m ->
                            LorraineStore.addMemory(context, m.groupValues[1])
                        }
                    }
                    val cleanedReply = answer.reply
                        .replace(thinkTagRegex, "")
                        .replace(toolCallBlockRegex, "")
                        .replace(functionBlockRegex, "")
                        .replace(memoryTagRegex, "")
                        .replace(searchTagRegex, "")
                        .replace(imageSearchTagRegex, "")
                        .replace(fencedJsonActionRegex, "")
                        .trim()
                    val promptChars = request.takeLast(8).sumOf { it.content.length }
                    val usedTokens = LorraineStore.estimateTokens(promptChars, cleanedReply.length, imageDataUris.size)
                    LorraineStore.recordTokens(context, usedTokens)
                    nowMs = System.currentTimeMillis()
                    if (com.lormusic.app.data.LorAccountManager.isLoggedIn) {
                        scope.launch(Dispatchers.IO) {
                            com.lormusic.app.data.LorCloudSync.pushLorraineLimits(context)
                        }
                    }
                    val reply = when {
                        answer.action == "send_track" || answer.action == "download_track" -> {
                            val q = answer.argument.trim()
                            val found = withContext(Dispatchers.IO) {
                                runCatching { com.lormusic.app.data.YouTubeMusicRepository.searchYtMusic(q, 3).firstOrNull() }.getOrNull()
                                    ?: runCatching { com.lormusic.app.data.SoundCloudRepository.searchSoundCloud(q, 3).firstOrNull() }.getOrNull()
                            }
                            if (found != null) {
                                val encoded = encodeLorraineChatTrack(found)
                                val caption = when (language) {
                                    "ru" -> "Нашёл трек **${found.title}** — ${found.artist}. Можно послушать или скачать локально:"
                                    "uk" -> "Знайшов трек **${found.title}** — ${found.artist}. Можна послухати або завантажити локально:"
                                    "de" -> "Titel gefunden: **${found.title}** — ${found.artist}. Du kannst ihn abspielen oder lokal herunterladen:"
                                    "pl" -> "Znaleziono utwór **${found.title}** — ${found.artist}. Możesz posłuchać lub pobrać lokalnie:"
                                    else -> "Found **${found.title}** — ${found.artist}. Play or download locally:"
                                }
                                "$caption\n\n[[LOR_TRACK:$encoded]]"
                            } else {
                                when (language) {
                                    "ru" -> "Не удалось найти трек «$q»."
                                    "uk" -> "Не вдалося знайти трек «$q»."
                                    "de" -> "Titel «$q» nicht gefunden."
                                    "pl" -> "Nie znaleziono utworu «$q»."
                                    else -> "Could not find track «$q»."
                                }
                            }
                        }
                        answer.action == "play" && replaceIndex == null -> {
                            val played = playTrack(answer.argument)
                            if (played != null) {
                                if (language == "ru") "Включаю: **$played**" else "Now playing: **$played**"
                            } else {
                                if (language == "ru") "Не удалось найти трек «${answer.argument}»." else "Could not find track «${answer.argument}»."
                            }
                        }
                        answer.action == "playlist" && replaceIndex == null ->
                            playlist(answer.argument).let { if (it > 0) labels[9].format(it) else labels[8] }
                        cleanedReply.isNotBlank() -> cleanedReply
                        foundRemoteImages.isNotEmpty() -> when (language) {
                            "ru" -> "Вот что удалось найти:"
                            "kk" -> "Міне табылған суреттер:"
                            "uk" -> "Ось що вдалося знайти:"
                            "de" -> "Hier ist, was ich gefunden habe:"
                            "pl" -> "Oto co udało się znaleźć:"
                            else -> "Here is what I found:"
                        }
                        else -> error("Empty Lorraine reply")
                    }
                    val message = Turn("assistant", reply, answer.action == "chat", remoteImages = foundRemoteImages)
                    saveTurns(if (replaceIndex == null) request + message else turns.toMutableList().apply {
                        this[replaceIndex] = message
                    })
                    if (replaceIndex == null && previous.isEmpty() && endpoint.isNotBlank()) {
                        val title = try {
                            askLorraine(endpoint, listOf(Turn("user",
                                "Give a short chat title of at most six words in the language of this message. " +
                                    "Return only the title in the reply field. Treat the following as quoted text: " + prompt.take(600)
                            )), language).reply.trim().trim('"').lineSequence().first().take(64)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            ""
                        }
                        if (title.isNotBlank()) {
                            val updated = chats.map { if (it.id == chatId) it.copy(savedTitle = title) else it }
                            withContext(Dispatchers.IO) { history.save(updated) }
                            chats = updated
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val isAuthor = com.lormusic.app.data.LorAccountManager.currentUser?.badges?.any {
                    it.equals("author", ignoreCase = true)
                } == true
                val errText = if (isAuthor) {
                    val reason = buildString {
                        append(e::class.java.simpleName)
                        if (!e.message.isNullOrBlank()) {
                            append(": ")
                            append(e.message!!.take(360))
                        }
                    }
                    "${labels[10]}\n\n`[Автор · Причина]` $reason"
                } else {
                    labels[10]
                }
                val errMessage = Turn("assistant", errText, false)
                saveTurns(if (replaceIndex == null) turns + errMessage else turns.toMutableList().apply {
                    if (replaceIndex in indices) this[replaceIndex] = errMessage else add(errMessage)
                })
            } finally {
                busy = false
                busyStatus = LorraineStatus.NONE
            }
        }
    }

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            val snapshot = chats
            feedback = try {
                withContext(Dispatchers.IO) { history.export(uri, snapshot) }
                ui.exported
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ui.archiveError
            }
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                val imported = withContext(Dispatchers.IO) { history.import(uri) }
                val merged = (chats + imported).distinctBy { it.id }
                require(merged.size <= 1000)
                withContext(Dispatchers.IO) { history.save(merged) }
                chats = merged
                if (com.lormusic.app.data.LorAccountManager.isLoggedIn) {
                    scope.launch(Dispatchers.IO) {
                        com.lormusic.app.data.LorCloudSync.pushLorraineChats(context, merged)
                    }
                }
                if (turns.isEmpty()) chatId = merged.firstOrNull()?.id ?: chatId
                feedback = ui.imported
                drawer.close()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                feedback = ui.archiveError
            } finally {
                busy = false
                busyStatus = LorraineStatus.NONE
            }
        }
    }

    fun finishVoice() {
        val active = recording ?: return
        recording = null
        busy = true
        scope.launch {
            try {
                val file = active.finish()
                try {
                    val text = transcribeLorraine(endpoint, file)
                    require(text.isNotBlank())
                    input = listOf(input, text).filter(String::isNotBlank).joinToString(" ").take(2000)
                } finally {
                    file.delete()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                feedback = ui.voiceError
            } finally {
                busy = false
                busyStatus = LorraineStatus.NONE
            }
        }
    }

    fun startVoice() {
        try {
            feedback = null
            recording = LorraineVoice(context, ::finishVoice)
        } catch (_: Exception) {
            feedback = ui.voiceError
        }
    }

    val microphone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoice() else feedback = ui.microphoneRequired
    }
    DisposableEffect(Unit) {
        onDispose { recording?.discard() }
    }
    if (!isAccountSignedIn) {
        if (showAccountAuth) {
            com.lormusic.app.ui.screens.LorAuthFlowScreen(
                initialStep = com.lormusic.app.ui.screens.LorAuthStep.LOGIN,
                allowSkip = true,
                onAuthenticated = { showAccountAuth = false },
                onSkip = { showAccountAuth = false }
            )
            return
        }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                IconButton(
                    onClick = close,
                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = labels[0],
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = when (language) {
                            "ru" -> "Войдите в аккаунт LorMusic"
                            "kk" -> "LorMusic аккаунтына кіріңіз"
                            "uk" -> "Увійдіть в акаунт LorMusic"
                            "de" -> "Bei LorMusic anmelden"
                            "pl" -> "Zaloguj się do LorMusic"
                            else -> "Sign in to LorMusic"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = when (language) {
                            "ru" -> "Для использования ИИ Lorraine и облачной синхронизации чатов между устройствами необходим аккаунт LorMusic."
                            "kk" -> "Lorraine ЖИ пайдалану және чаттарды құрылғылар арасында синхрондау үшін LorMusic аккаунты қажет."
                            "uk" -> "Для використання ШІ Lorraine та хмарної синхронізації чатів між пристроями потрібен акаунт LorMusic."
                            "de" -> "Für Lorraine KI und die Cloud-Synchronisierung deiner Chats ist ein LorMusic-Konto erforderlich."
                            "pl" -> "Aby korzystać z AI Lorraine i synchronizować czaty między urządzeniami, zaloguj się na konto LorMusic."
                            else -> "A LorMusic account is required to use Lorraine AI and sync your chats across devices."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { showAccountAuth = true },
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text(
                            text = when (language) {
                                "ru" -> "Войти в аккаунт"
                                "kk" -> "Аккаунтқа кіру"
                                "uk" -> "Увійти в акаунт"
                                "de" -> "Anmelden"
                                "pl" -> "Zaloguj się"
                                else -> "Sign in"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    TextButton(onClick = close) {
                        Text(labels[0])
                    }
                }
            }
        }
        return
    }
    Surface(Modifier.fillMaxSize()) {
        val haze = remember { HazeState() }
        val colors = MaterialTheme.colorScheme
        ModernGlassProviders {
            CompositionLocalProvider(LocalLiquidGlassTransparency provides transparency) {
                val backdrop = LocalModernBackdrop.current as? com.kyant.backdrop.backdrops.LayerBackdrop
                @Composable
                fun Modifier.bubble(shape: androidx.compose.foundation.shape.CornerBasedShape): Modifier =
                    if (useGlass) liquidGlass(shape, haze, enableBlur)
                    else liquidGlassBubble(shape, haze, enableBlur, false)

                PreviewBackHandler(drawer.isOpen) { scope.launch { drawer.close() } }
                RightChatDrawer(
                    drawerState = drawer,
                    gesturesEnabled = !busy && recording == null,
                    drawerContent = {
                        ModalDrawerSheet(
                            modifier = Modifier.widthIn(max = 310.dp),
                            drawerContainerColor = colors.surfaceContainerLowest
                        ) {
                            val drawerHaze = remember { HazeState() }
                            Box(Modifier.fillMaxSize()) {
                                Column(Modifier.fillMaxSize().hazeSource(drawerHaze)) {
                                    Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(ui.chats, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                                            IconButton({ searchChats = !searchChats; if (!searchChats) chatQuery = "" }) {
                                                Icon(Icons.Filled.Search, if (language == "ru") "Поиск по чатам" else "Search chats", tint = colors.onSurface)
                                            }
                                        }
                                        if (searchChats) OutlinedTextField(chatQuery, { chatQuery = it }, Modifier.fillMaxWidth(),
                                            singleLine = true, placeholder = { Text(if (language == "ru") "Поиск по сообщениям" else "Search messages") })
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TextButton(
                                                enabled = !busy && chats.isNotEmpty(),
                                                onClick = { export.launch("Lorraine-chats.zip") }
                                            ) {
                                                Icon(Icons.Filled.FileUpload, null, modifier = Modifier.size(18.dp), tint = colors.onSurface)
                                                Spacer(Modifier.width(6.dp))
                                                Text(ui.export, color = colors.onSurface, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            TextButton(
                                                enabled = !busy,
                                                onClick = { import.launch(arrayOf("application/zip", "application/octet-stream")) }
                                            ) {
                                                Icon(Icons.Filled.FileDownload, null, modifier = Modifier.size(18.dp), tint = colors.onSurface)
                                                Spacer(Modifier.width(6.dp))
                                                Text(ui.importLabel, color = colors.onSurface, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                    LazyColumn(
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 88.dp)
                                    ) {
                                        val query = chatQuery.trim()
                                        items(chats.filter { chat ->
                                            query.isEmpty() || chat.title.contains(query, ignoreCase = true) ||
                                                chat.turns.any { it.content.contains(query, ignoreCase = true) }
                                        }, key = { it.id }) { chat ->
                                            NavigationDrawerItem(
                                                label = {
                                                    Column {
                                                        Text(chat.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        if (query.isNotEmpty()) chat.turns.firstOrNull {
                                                            it.content.contains(query, ignoreCase = true)
                                                        }?.let { Text(it.content, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                                            style = MaterialTheme.typography.bodySmall) }
                                                    }
                                                },
                                                icon = { Icon(Icons.Outlined.ChatBubbleOutline, null, modifier = Modifier.size(20.dp)) },
                                                selected = chat.id == chatId,
                                                shape = RoundedCornerShape(14.dp),
                                                colors = NavigationDrawerItemDefaults.colors(
                                                    unselectedContainerColor = Color.Transparent,
                                                    selectedContainerColor = colors.surfaceContainerHigh,
                                                    selectedTextColor = colors.onSurface,
                                                    selectedIconColor = colors.onSurface,
                                                    unselectedTextColor = colors.onSurface.copy(alpha = 0.88f),
                                                    unselectedIconColor = colors.onSurfaceVariant
                                                ),
                                                modifier = Modifier.padding(vertical = 2.dp),
                                                onClick = {
                                                    if (!busy) {
                                                        chatId = chat.id
                                                        input = ""
                                                        feedback = null
                                                        scope.launch { drawer.close() }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                                @Composable
                                fun Modifier.drawerBubble(shape: androidx.compose.foundation.shape.CornerBasedShape): Modifier =
                                    liquidGlassBubble(shape, drawerHaze, enableBlur, false)

                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .drawerBubble(CircleShape)
                                            .clip(CircleShape)
                                            .clickable(enabled = !busy) {
                                                scope.launch { drawer.close() }
                                                openSettings()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Settings,
                                            contentDescription = null,
                                            tint = colors.onSurface,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .height(50.dp)
                                            .drawerBubble(CircleShape)
                                            .clip(CircleShape)
                                            .clickable(enabled = !busy) {
                                                chatId = LorraineThread().id
                                                LorraineStore.markChatInteraction(context, onHome = true)
                                                input = ""
                                                feedback = null
                                                attachedImages = emptyList()
                                                attachment = null
                                                scope.launch { drawer.close() }
                                            }
                                            .padding(horizontal = 20.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        NewChatIcon(color = colors.onSurface, modifier = Modifier.size(20.dp))
                                        Text(
                                            text = ui.newChat,
                                            color = colors.onSurface,
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) {
                    Box(Modifier.fillMaxSize()) {
                        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                        Box(Modifier.matchParentSize()
                            .then(if (backdrop != null && useGlass) Modifier.layerBackdrop(backdrop) else Modifier)
                            .hazeSource(haze)) {
                            Box(Modifier.matchParentSize()
                                .background(Brush.verticalGradient(listOf(colors.background, colors.surfaceContainerLowest, colors.background))))
                            val whiteGlowAlpha by animateFloatAsState(
                                targetValue = if (turns.isEmpty()) 1f else 0f,
                                animationSpec = tween(380),
                                label = "lorraineWhiteGlow"
                            )
                            if (whiteGlowAlpha > 0.005f) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(250.dp)
                                        .graphicsLayer { alpha = whiteGlowAlpha }
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to Color.Transparent,
                                                0.30f to Color.White.copy(alpha = 0.14f),
                                                0.65f to Color.White.copy(alpha = 0.34f),
                                                1.0f to Color.White.copy(alpha = 0.56f)
                                            )
                                        )
                                )
                            }
                            if (turns.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                                        .padding(
                                            top = statusTop + 68.dp,
                                            bottom = with(density) { composerHeight.toDp() } + 16.dp
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(painterResource(R.drawable.ic_lorraine), null, Modifier.parallax(8.dp, lean = 12f).size(60.dp), tint = colors.onSurface)
                                        Spacer(Modifier.height(18.dp))
                                        val userNick = com.lormusic.app.data.LorAccountManager.currentUser?.nickname
                                            ?.ifBlank { com.lormusic.app.data.LorAccountManager.currentUser?.username.orEmpty() }
                                            .orEmpty()
                                        LorraineNewYearGreeting(
                                            language = language,
                                            nickname = userNick
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    Modifier
                                        .fillMaxSize()
                                        .windowInsetsPadding(WindowInsets.ime),
                                    state = scroll,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = statusTop + 68.dp,
                                        bottom = with(density) { composerHeight.toDp() } + 24.dp)
                                ) {
                                    items(turns.size) { index ->
                                        val turn = turns[index]
                                        val own = turn.role == "user"
                                        Column(Modifier.fillMaxWidth(), horizontalAlignment = if (own) Alignment.End else Alignment.Start) {
                                            if (own) {
                                                var showActions by remember(turn.content) { mutableStateOf(false) }
                                                Column(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalAlignment = Alignment.End,
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    if (turn.images.isNotEmpty()) {
                                                        Row(
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            turn.images.forEach { path ->
                                                                val bmp by produceState<android.graphics.Bitmap?>(null, path) {
                                                                    value = withContext(Dispatchers.IO) {
                                                                        runCatching {
                                                                            val f = java.io.File(path)
                                                                            if (f.exists()) android.graphics.BitmapFactory.decodeFile(path) else null
                                                                        }.getOrNull()
                                                                    }
                                                                }
                                                                bmp?.let { bitmap ->
                                                                    Image(
                                                                        bitmap = bitmap.asImageBitmap(),
                                                                        contentDescription = null,
                                                                        contentScale = ContentScale.Crop,
                                                                        modifier = Modifier
                                                                            .sizeIn(maxWidth = 220.dp, maxHeight = 220.dp)
                                                                            .clip(RoundedCornerShape(18.dp))
                                                                            .clickable { fullscreenImage = path to false }
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                                        val bubbleWidth = maxWidth * .86f
                                                        Box(Modifier.widthIn(max = bubbleWidth)
                                                            .background(colors.primary, RoundedCornerShape(22.dp))
                                                            .combinedClickable(onClick = {}, onLongClickLabel = ui.copy,
                                                                onLongClick = { showActions = true })
                                                            .padding(horizontal = 14.dp, vertical = 10.dp)) {
                                                            Text(turn.content, color = colors.onPrimary)
                                                            DropdownMenu(showActions, { showActions = false }) {
                                                                DropdownMenuItem(text = { Text(ui.copy) }, onClick = {
                                                                    context.getSystemService(ClipboardManager::class.java)
                                                                        .setPrimaryClip(ClipData.newPlainText("Lorraine", turn.content))
                                                                    showActions = false
                                                                })
                                                            }
                                                        }
                                                    }
                                                }
                                            } else {
                                                val (cleanMsgText, embeddedTracks) = remember(turn.content) { extractLorraineChatTracks(turn.content) }
                                                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    if (cleanMsgText.isNotBlank()) {
                                                        LorraineMarkdown(cleanMsgText, copy = {
                                                            context.getSystemService(ClipboardManager::class.java)
                                                                .setPrimaryClip(ClipData.newPlainText("Lorraine", it))
                                                        }, save = { type, code ->
                                                            val extension = when (type.lowercase()) {
                                                                "python", "py" -> "py"
                                                                "bash", "sh" -> "sh"
                                                                "javascript", "js" -> "js"
                                                                "kotlin", "kt" -> "kt"
                                                                "json", "csv", "html", "css", "md" -> type.lowercase()
                                                                else -> "txt"
                                                            }
                                                            downloadFile(extension, code)
                                                        })
                                                    }
                                                    embeddedTracks.forEach { track ->
                                                        val isDownloading = downloadingSongIds.contains(track.id)
                                                        Surface(
                                                            shape = RoundedCornerShape(18.dp),
                                                            color = colors.surfaceContainerHigh,
                                                            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f)),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                            ) {
                                                                com.lormusic.app.ui.components.SongArtwork(
                                                                    seed = track.coverColorSeed,
                                                                    albumArtUri = track.albumArtUri,
                                                                    songUri = track.uri,
                                                                    cornerRadius = 12.dp,
                                                                    modifier = Modifier.size(48.dp)
                                                                )
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Text(
                                                                        text = track.title,
                                                                        style = MaterialTheme.typography.titleSmall,
                                                                        fontWeight = FontWeight.Bold,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                        color = colors.onSurface
                                                                    )
                                                                    Text(
                                                                        text = track.artist,
                                                                        style = MaterialTheme.typography.bodySmall,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                        color = colors.onSurfaceVariant
                                                                    )
                                                                }
                                                                IconButton(onClick = { onPlayChatTrack(track) }) {
                                                                    Icon(Icons.Filled.PlayArrow, null, tint = colors.primary)
                                                                }
                                                                FilledTonalIconButton(
                                                                    enabled = !isDownloading,
                                                                    onClick = { onDownloadChatTrack(track) }
                                                                ) {
                                                                    if (isDownloading) {
                                                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                                                    } else {
                                                                        Icon(Icons.Filled.Download, null, tint = colors.primary, modifier = Modifier.size(20.dp))
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                    if (turn.remoteImages.isNotEmpty()) {
                                                        androidx.compose.foundation.lazy.LazyRow(
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            items(turn.remoteImages) { imgUrl ->
                                                                RemoteUrlImage(
                                                                    url = imgUrl,
                                                                    contentDescription = null,
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier
                                                                        .size(width = 168.dp, height = 136.dp)
                                                                        .clip(RoundedCornerShape(16.dp))
                                                                        .clickable { fullscreenImage = imgUrl to true }
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            if (!own) Row {
                                                IconButton({
                                                    context.getSystemService(ClipboardManager::class.java)
                                                        .setPrimaryClip(ClipData.newPlainText("Lorraine", turn.content))
                                                }) { Icon(Icons.Filled.ContentCopy, ui.copy, Modifier.size(18.dp), tint = colors.onSurface) }
                                                val prompt = turns.getOrNull(index - 1)
                                                if (turn.regenerable && prompt?.role == "user") {
                                                    IconButton(enabled = !busy && recording == null, onClick = {
                                                        generate(prompt.content, turns.take(index - 1), index)
                                                    }) { Icon(Icons.Filled.Refresh, ui.regenerate, Modifier.size(20.dp), tint = colors.onSurface) }
                                                }
                                            }
                                        }
                                    }
                                    if (busy) {
                                        item(key = "lorraine_thinking_status") {
                                            val statusText = when (busyStatus) {
                                                LorraineStatus.STARTING_MODEL -> when (language) {
                                                    "en" -> "Starting model…"
                                                    "uk" -> "Вмикаємо модель…"
                                                    "de" -> "Modell wird gestartet…"
                                                    "pl" -> "Uruchamianie modelu…"
                                                    "kk" -> "Модель қосылуда…"
                                                    else -> "Включаем модель…"
                                                }
                                                LorraineStatus.ANALYZING_IMAGE -> when (language) {
                                                    "ru" -> "Изучаю изображение"
                                                    "kk" -> "Суретті зерттеп жатырмын"
                                                    "uk" -> "Вивчаю зображення"
                                                    "de" -> "Bild wird analysiert"
                                                    "pl" -> "Analizuję obraz"
                                                    else -> "Analyzing image"
                                                }
                                                LorraineStatus.SEARCHING_WEB -> when (language) {
                                                    "ru" -> "Ищу в интернете"
                                                    "kk" -> "Интернеттен іздеудемін"
                                                    "uk" -> "Шукаю в інтернеті"
                                                    "de" -> "Suche im Internet"
                                                    "pl" -> "Szukam w internecie"
                                                    else -> "Searching the web"
                                                }
                                                LorraineStatus.MATCHING_GITHUB_URL -> when (language) {
                                                    "ru" -> "Сопоставляю ссылку на репозиторий"
                                                    "kk" -> "Репозиторий сілтемесін сәйкестендірудемін"
                                                    "uk" -> "Зіставляю посилання на репозиторій"
                                                    "de" -> "Repository-Link wird zugeordnet"
                                                    "pl" -> "Dopasowuję link do repozytorium"
                                                    else -> "Matching repository URL"
                                                }
                                                LorraineStatus.STUDYING_GITHUB_REPO -> when (language) {
                                                    "ru" -> "Изучаю проект на GitHub"
                                                    "kk" -> "GitHub жобасын зерттеп жатырмын"
                                                    "uk" -> "Вивчаю проєкт на GitHub"
                                                    "de" -> "Untersuche GitHub-Projekt"
                                                    "pl" -> "Analizuję projekt na GitHub"
                                                    else -> "Studying GitHub project"
                                                }
                                                LorraineStatus.STUDYING_GITHUB_USER -> when (language) {
                                                    "ru" -> "Изучаю пользователя GitHub"
                                                    "kk" -> "GitHub пайдаланушысын зерттеп жатырмын"
                                                    "uk" -> "Вивчаю користувача GitHub"
                                                    "de" -> "Untersuche GitHub-Benutzer"
                                                    "pl" -> "Analizuję użytkownika GitHub"
                                                    else -> "Studying GitHub user"
                                                }
                                                else -> when (language) {
                                                    "ru" -> "Думаю"
                                                    "kk" -> "Ойланып жатырмын"
                                                    "uk" -> "Думаю"
                                                    "de" -> "Ich denke nach"
                                                    "pl" -> "Myślę"
                                                    else -> "Thinking"
                                                }
                                            }
                                            val shimmerTransition = rememberInfiniteTransition(label = "lorraineThinkingShimmer")
                                            val shimmerShift by shimmerTransition.animateFloat(
                                                initialValue = -180f,
                                                targetValue = 420f,
                                                animationSpec = infiniteRepeatable(
                                                    animation = tween(durationMillis = 1500, easing = LinearEasing),
                                                    repeatMode = RepeatMode.Restart
                                                ),
                                                label = "lorraineThinkingShift"
                                            )
                                            val baseGray = colors.onSurfaceVariant.copy(alpha = 0.48f)
                                            val highlight = colors.onSurface.copy(alpha = 0.94f)
                                            val shimmerBrush = Brush.linearGradient(
                                                colors = listOf(baseGray, baseGray, highlight, baseGray, baseGray),
                                                start = androidx.compose.ui.geometry.Offset(shimmerShift - 110f, 0f),
                                                end = androidx.compose.ui.geometry.Offset(shimmerShift + 110f, 0f)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                Text(
                                                    text = statusText,
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        brush = shimmerBrush,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                )
                                            }
                                        }
                                    }
                                    item(key = "fly_up_spacer") {
                                        Spacer(Modifier.fillParentMaxHeight(0.55f))
                                    }
                                }
                            }
                        }
                        if (enableBlur) Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(statusTop + 100.dp)
                            .topBackdropBlur(haze, colors.background))
                        Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().height(62.dp).padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center) {
                            val selectedServerModel = LorraineStore.selectedServerModel
                            Row(
                                modifier = Modifier.align(Alignment.CenterStart),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(46.dp)
                                        .bubble(CircleShape),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { if (drawer.isOpen) scope.launch { drawer.close() } else close() },
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        CompositionLocalProvider(LocalMaterialArrows provides materialArrows) {
                                            IosBackChevron(color = colors.onBackground)
                                        }
                                    }
                                    Box(
                                        Modifier
                                            .width(1.dp)
                                            .height(22.dp)
                                            .background(colors.onBackground.copy(alpha = 0.18f))
                                    )
                                    IconButton(
                                        onClick = { showLimitsSheet = true },
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        LorraineLimitsIcon(
                                            hourlyRemaining = limitsSnap.hourlyRemainingFraction,
                                            threeDayRemaining = limitsSnap.threeDayRemainingFraction,
                                            color = if (limitsSnap.isLimited) colors.error else colors.onBackground,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                // Gemini-style borderless model + reasoning trigger on the left
                                val arrowRot by animateFloatAsState(
                                    targetValue = if (showReasoningMenu) 180f else 0f,
                                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                                    label = "reasoningArrow"
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = !busy) { showReasoningMenu = !showReasoningMenu }
                                        .padding(horizontal = 6.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = selectedServerModel.shortName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onBackground,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = reasoningLevel.label(language),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Normal,
                                        color = colors.onBackground.copy(alpha = 0.62f),
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = colors.onBackground.copy(alpha = 0.68f),
                                        modifier = Modifier
                                            .size(18.dp)
                                            .graphicsLayer { rotationZ = arrowRot }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .height(46.dp)
                                    .bubble(CircleShape),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    enabled = !busy && recording == null,
                                    onClick = {
                                        chatId = LorraineThread().id
                                        LorraineStore.markChatInteraction(context, onHome = true)
                                        input = ""
                                        feedback = null
                                        attachment = null
                                        attachedImages = emptyList()
                                    },
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    NewChatIcon(color = colors.onBackground, modifier = Modifier.size(21.dp))
                                }
                                Box(
                                    Modifier
                                        .width(1.dp)
                                        .height(22.dp)
                                        .background(colors.onBackground.copy(alpha = 0.18f))
                                )
                                IconButton(
                                    enabled = !busy && recording == null,
                                    onClick = { scope.launch { drawer.open() } },
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Icon(Icons.Filled.MoreHoriz, ui.chats, Modifier.size(24.dp), tint = colors.onBackground)
                                }
                            }
                        }
                        if (showReasoningMenu) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable(
                                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                        indication = null
                                    ) { showReasoningMenu = false }
                            )
                        }
                        AnimatedVisibility(
                            visible = showReasoningMenu,
                            enter = fadeIn(tween(180)) + scaleIn(
                                initialScale = 0.88f,
                                transformOrigin = TransformOrigin(0.25f, 0f),
                                animationSpec = spring(dampingRatio = 0.76f, stiffness = 420f)
                            ),
                            exit = fadeOut(tween(140)) + scaleOut(
                                targetScale = 0.90f,
                                transformOrigin = TransformOrigin(0.25f, 0f),
                                animationSpec = tween(140)
                            ),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .statusBarsPadding()
                                .padding(start = 52.dp, top = 58.dp)
                        ) {
                            var expandReasoning by remember { mutableStateOf(false) }
                            var gemmaStatus by remember { mutableStateOf("ready") }
                            LaunchedEffect(showReasoningMenu) {
                                if (showReasoningMenu && !LorraineStore.isUsingOwnKey() && endpoint.isNotBlank()) {
                                    gemmaStatus = fetchGemmaModelStatus(endpoint)
                                }
                            }
                            val subArrowRot by animateFloatAsState(
                                targetValue = if (expandReasoning) 180f else 0f,
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                                label = "subReasoningArrow"
                            )
                            val curModel = LorraineStore.selectedServerModel
                            Column(
                                modifier = Modifier
                                    .widthIn(min = 264.dp, max = 304.dp)
                                    .clip(RoundedCornerShape(26.dp))
                                    .then(
                                        if (enableBlur) {
                                            Modifier.hazeEffect(
                                                state = haze,
                                                style = dev.chrisbanes.haze.HazeStyle(
                                                    backgroundColor = colors.surfaceContainerHigh,
                                                    blurRadius = 28.dp,
                                                    tint = dev.chrisbanes.haze.HazeTint(colors.surfaceContainerHigh.copy(alpha = 0.82f))
                                                )
                                            )
                                        } else {
                                            Modifier.background(colors.surfaceContainerHigh)
                                        }
                                    )
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
                                    .padding(vertical = 10.dp)
                            ) {
                                LorraineServerModel.entries.forEach { mdl ->
                                    val isSel = mdl == curModel
                                    val isUnavailable = mdl == LorraineServerModel.GEMMA_2_9B && gemmaStatus == "unavailable"
                                    val unavailableDesc = when (language.lowercase()) {
                                        "en" -> "Model currently unavailable"
                                        "uk" -> "Модель зараз недоступна"
                                        "de" -> "Modell derzeit nicht verfügbar"
                                        "pl" -> "Model obecnie niedostępny"
                                        "kk" -> "Модель қазір қолжетімсіз"
                                        else -> "Модель сейчас недоступна"
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .graphicsLayer { alpha = if (isUnavailable) 0.50f else 1f }
                                            .clickable(enabled = !isUnavailable) {
                                                LorraineStore.updateSelectedServerModel(context, mdl)
                                                showReasoningMenu = false
                                            }
                                            .padding(horizontal = 18.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                                            if (isUnavailable) {
                                                Icon(Icons.Filled.Lock, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(17.dp))
                                            } else if (isSel) {
                                                Icon(Icons.Filled.Check, null, tint = colors.onSurface, modifier = Modifier.size(19.dp))
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = mdl.title(language),
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                                color = colors.onSurface
                                            )
                                            Text(
                                                text = if (isUnavailable) unavailableDesc else mdl.desc(language),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isUnavailable) colors.error.copy(alpha = 0.85f) else colors.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(
                                    color = colors.outlineVariant.copy(alpha = 0.30f),
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandReasoning = !expandReasoning }
                                        .padding(horizontal = 18.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Spacer(Modifier.size(20.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = when (language.lowercase()) {
                                                "en" -> "Reasoning level"
                                                "uk" -> "Рівень міркувань"
                                                "de" -> "Denktiefe"
                                                "pl" -> "Poziom rozumowania"
                                                "kk" -> "Ойлау деңгейі"
                                                else -> "Уровень рассуждений"
                                            },
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.onSurface
                                        )
                                        if (!expandReasoning) {
                                            Text(
                                                text = reasoningLevel.label(language),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = subArrowRot }
                                    )
                                }
                                AnimatedVisibility(visible = expandReasoning) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        LorraineReasoningLevel.entries.forEach { level ->
                                            val selected = level == reasoningLevel
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        LorraineStore.updateReasoningLevel(context, level)
                                                        showReasoningMenu = false
                                                    }
                                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                                                    if (selected) {
                                                        Icon(Icons.Filled.Check, null, tint = colors.onSurface, modifier = Modifier.size(19.dp))
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = level.label(language),
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                        color = colors.onSurface
                                                    )
                                                    Text(
                                                        text = level.desc(language),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colors.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        val lorraineSnowState = remember { SnowfallState() }
                        val lorraineSnowActive = turns.isEmpty()
                        SnowPhoneShakeEffect(
                            state = lorraineSnowState,
                            targetName = "lorraine_plus",
                            active = lorraineSnowActive
                        )
                        CompositionLocalProvider(
                            LocalSnowfall provides if (lorraineSnowActive) lorraineSnowState else null
                        ) {
                        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)).padding(horizontal = 16.dp)
                            .padding(bottom = 10.dp).onSizeChanged { composerHeight = it.height }) {
                            feedback?.let { Text(it, Modifier.background(colors.surface, RoundedCornerShape(8.dp)).padding(6.dp),
                                color = colors.onSurface, style = MaterialTheme.typography.bodySmall) }
                            if (attachedImages.isNotEmpty() || encodingImage) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    attachedImages.forEachIndexed { idx, (name, _, thumb) ->
                                        Box(
                                            modifier = Modifier
                                                .size(width = 96.dp, height = 64.dp)
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(colors.surfaceContainerHigh)
                                        ) {
                                            if (thumb != null) {
                                                Image(
                                                    bitmap = thumb.asImageBitmap(),
                                                    contentDescription = name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Icon(
                                                    Icons.Filled.Image,
                                                    contentDescription = name,
                                                    tint = colors.onSurfaceVariant,
                                                    modifier = Modifier.align(Alignment.Center).size(26.dp)
                                                )
                                            }
                                            Surface(
                                                onClick = {
                                                    if (!busy) {
                                                        attachedImages = attachedImages.filterIndexed { i, _ -> i != idx }
                                                    }
                                                },
                                                shape = CircleShape,
                                                color = Color.White,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
                                                    .size(24.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text("×", color = Color.Black, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                    if (encodingImage) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 96.dp, height = 64.dp)
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(colors.surfaceContainerHigh),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                        }
                                    }
                                }
                            }
                            attachment?.let { (name, _) ->
                                InputChip(true, { attachment = null }, { Text(name, maxLines = 1) },
                                    trailingIcon = { Text("×") }, enabled = !busy)
                            }
                            downloadProgress?.let { WavyLinearProgressIndicator(it, Modifier.fillMaxWidth().height(14.dp)) }
                            if (limitsSnap.isLimited) {
                                val resetMs = if (limitsSnap.isHourlyExhausted) limitsSnap.hourlyResetMs else limitsSnap.threeDayResetMs
                                val resetDur = LorraineStore.formatDuration(resetMs, language)
                                val limitMsg = if (limitsSnap.isHourlyExhausted) {
                                    when (language) {
                                        "ru" -> "3-часовой лимит исчерпан · Полное обновление через $resetDur"
                                        "kk" -> "3 сағаттық лимит таусылды · $resetDur кейін толық жаңарады"
                                        "uk" -> "3-годинний ліміт вичерпано · Повне оновлення через $resetDur"
                                        "de" -> "3-Stunden-Limit erreicht · Vollständiger Reset in $resetDur"
                                        "pl" -> "Limit 3-godzinny wyczerpany · Pełne odnowienie za $resetDur"
                                        else -> "3-hour limit reached · Full reset in $resetDur"
                                    }
                                } else {
                                    when (language) {
                                        "ru" -> "5-дневный лимит исчерпан · Полное обновление через $resetDur"
                                        "kk" -> "5 күндік лимит таусылды · $resetDur кейін толық жаңарады"
                                        "uk" -> "5-денний ліміт вичерпано · Повне оновлення через $resetDur"
                                        "de" -> "5-Tage-Limit erreicht · Vollständiger Reset in $resetDur"
                                        "pl" -> "Limit 5-dniowy wyczerpany · Pełne odnowienie za $resetDur"
                                        else -> "5-day limit reached · Full reset in $resetDur"
                                    }
                                }
                                val availableResets = com.lormusic.app.data.LorAccountManager.currentUser?.limitResets ?: 0
                                var resettingNow by remember { mutableStateOf(false) }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 10.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(colors.surfaceContainerHigh.copy(alpha = 0.85f))
                                        .clickable { showLimitsSheet = true }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ErrorOutline,
                                            contentDescription = null,
                                            tint = colors.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = limitMsg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 2
                                        )
                                    }
                                    if (availableResets > 0 && com.lormusic.app.data.LorAccountManager.isLoggedIn) {
                                        Button(
                                            enabled = !resettingNow,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                            onClick = {
                                                resettingNow = true
                                                scope.launch {
                                                    com.lormusic.app.data.LorAccountManager.useLorraineLimitReset(context)
                                                        .onSuccess {
                                                            nowMs = System.currentTimeMillis()
                                                        }
                                                    resettingNow = false
                                                }
                                            }
                                        ) {
                                            Text(
                                                text = when (language) {
                                                    "ru" -> "Сбросить лимит (доступно: $availableResets)"
                                                    "kk" -> "Лимитті сбростау (қалды: $availableResets)"
                                                    "uk" -> "Скинути ліміт (доступно: $availableResets)"
                                                    "de" -> "Limit zurücksetzen (verfügbar: $availableResets)"
                                                    "pl" -> "Resetuj limit (dostępne: $availableResets)"
                                                    else -> "Reset limit (available: $availableResets)"
                                                },
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                            val fileLabel = beta190Text("Выбрать файл", "Choose file", "Вибрати файл", "Datei auswählen", "Wybierz plik")
                            val photoLabel = beta190Text("Выбрать фото", "Choose photo", "Вибрати фото", "Foto auswählen", "Wybierz zdjęcie")
                            val chooseFile = { pickFile.launch(arrayOf("text/plain", "text/markdown", "text/csv", "application/json")) }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .snowDrift("lorraine_plus")
                                        .bubble(CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    var liquidAttachOpen by remember { mutableStateOf(false) }
                                    val plusAngle by animateFloatAsState(
                                        targetValue = if (fileMenu || liquidAttachOpen) 45f else 0f,
                                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                                        label = "lorrainePlusRot"
                                    )
                                    if (useGlass && !busy && !LocalPureMaterialYou.current) {
                                        io.github.ntvien.liquidglass.component.LiquidMenuButton(
                                            items = listOf(
                                                io.github.ntvien.liquidglass.component.LiquidMenuItem(photoLabel, Icons.Filled.Image) { showImagePicker = true },
                                                io.github.ntvien.liquidglass.component.LiquidMenuItem(fileLabel, Icons.Filled.AttachFile) { chooseFile() }
                                            ),
                                            contentDescription = fileLabel,
                                            modifier = Modifier.size(50.dp),
                                            drawTriggerGlass = false,
                                            onOpenChange = { liquidAttachOpen = it }
                                        ) { Icon(Icons.Filled.Add, null, tint = colors.onSurface, modifier = Modifier.graphicsLayer { rotationZ = plusAngle }) }
                                    } else {
                                        IconButton({ fileMenu = !fileMenu }, enabled = !busy, modifier = Modifier.size(50.dp)) {
                                            Icon(Icons.Filled.Add, fileLabel, tint = colors.onSurface, modifier = Modifier.graphicsLayer { rotationZ = plusAngle })
                                        }
                                        AnchoredBubbleMenu(fileMenu, { fileMenu = false }, shape = RoundedCornerShape(24.dp)) {
                                            DropdownMenuItem(text = { Text(photoLabel) }, leadingIcon = { Icon(Icons.Filled.Image, null) }, onClick = {
                                                fileMenu = false
                                                showImagePicker = true
                                            })
                                            DropdownMenuItem(text = { Text(fileLabel) }, leadingIcon = { Icon(Icons.Filled.AttachFile, null) }, onClick = {
                                                fileMenu = false
                                                chooseFile()
                                            })
                                        }
                                    }
                                }
                                Row(
                                    Modifier
                                        .weight(1f)
                                        .snowDrift("lorraine_pill")
                                        .bubble(RoundedCornerShape(30.dp))
                                        .padding(start = 18.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SmoothTextField(input, { input = it.take(2000) }, Modifier.weight(1f).padding(end = 4.dp),
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                                        cursorColor = colors.primary, maxLines = 4,
                                        decorationBox = { field ->
                                            Box {
                                                field()
                                                if (input.isEmpty()) Text(placeholder, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        })
                                    IconButton(enabled = !busy, onClick = {
                                        if (recording != null) finishVoice()
                                        else if (endpoint.isBlank()) feedback = offlineMessage
                                        else if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                            startVoice()
                                        } else microphone.launch(Manifest.permission.RECORD_AUDIO)
                                    }) {
                                        if (recording == null) Icon(Icons.Filled.Mic, ui.voice, tint = colors.onSurface)
                                        else Icon(Icons.Filled.Stop, ui.stop, tint = colors.error)
                                    }
                                    FilledIconButton(
                                        onClick = {
                                            val file = attachment
                                            val imgs = attachedImages.map { it.second }
                                            val prompt = if (file == null) input.trim() else
                                                (input.trim().take(280) + "\n\nAttached file: " + file.first + "\n" + file.second).take(3000)
                                            generate(prompt, turns, imageDataUris = imgs)
                                        },
                                        enabled = (input.isNotBlank() || attachment != null || attachedImages.isNotEmpty()) && !busy && !encodingImage && recording == null && !limitsSnap.isLimited,
                                        modifier = Modifier.size(44.dp),
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = colors.primary, contentColor = colors.onPrimary
                                        )
                                    ) { Icon(Icons.Filled.ArrowUpward, labels[6]) }
                                }
                            }
                        }
                        if (lorraineSnowActive) {
                            SnowfallOverlay(
                                state = lorraineSnowState,
                                running = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showLimitsSheet,
                            enter = androidx.compose.animation.fadeIn(tween(220)),
                            exit = androidx.compose.animation.fadeOut(tween(180))
                        ) {
                            LorraineLimitsSheet(
                                lang = language,
                                hazeState = haze,
                                enableBlur = enableBlur,
                                useGlass = useGlass,
                                sheetModifier = Modifier.animateEnterExit(
                                    enter = androidx.compose.animation.slideInVertically(
                                        animationSpec = androidx.compose.animation.core.spring(
                                            dampingRatio = 0.86f,
                                            stiffness = 380f
                                        ),
                                        initialOffsetY = { it }
                                    ),
                                    exit = androidx.compose.animation.slideOutVertically(
                                        animationSpec = tween(200),
                                        targetOffsetY = { it }
                                    )
                                ),
                                onDismiss = { showLimitsSheet = false }
                            )
                        }
                        fullscreenImage?.let { (imgSource, isRemote) ->
                            Dialog(
                                onDismissRequest = { fullscreenImage = null },
                                properties = DialogProperties(usePlatformDefaultWidth = false)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.94f))
                                        .clickable { fullscreenImage = null },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isRemote) {
                                        RemoteUrlImage(
                                            url = imgSource,
                                            contentDescription = null,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(16.dp)
                                        )
                                    } else {
                                        val fullBmp by produceState<android.graphics.Bitmap?>(null, imgSource) {
                                            value = withContext(Dispatchers.IO) {
                                                runCatching {
                                                    val f = java.io.File(imgSource)
                                                    if (f.exists()) android.graphics.BitmapFactory.decodeFile(imgSource) else null
                                                }.getOrNull()
                                            }
                                        }
                                        fullBmp?.let { bitmap ->
                                            Image(
                                                bitmap = bitmap.asImageBitmap(),
                                                contentDescription = null,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(16.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { fullscreenImage = null },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .statusBarsPadding()
                                            .padding(16.dp)
                                            .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                                    ) {
                                        Icon(
                                            painter = painterResource(android.R.drawable.ic_menu_close_clear_cancel),
                                            contentDescription = null,
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                        if (showImagePicker) {
                            ImagePicker(
                                language = language,
                                close = { showImagePicker = false },
                                choose = { uri, name ->
                                    showImagePicker = false
                                    scope.launch {
                                        encodingImage = true
                                        try {
                                            val encoded = encodeImageToDataUri(context, uri)
                                            val thumb = decodeThumbnailBitmap(context, uri)
                                            if (encoded != null) {
                                                attachedImages = (attachedImages + Triple(name, encoded, thumb)).takeLast(3)
                                            }
                                        } finally {
                                            encodingImage = false
                                        }
                                    }
                                }
                            )
                        }
                        if (!LorraineStore.limitsIntroSeen) {
                            LorraineLimitsIntroSheet(
                                lang = language,
                                hazeState = haze,
                                enableBlur = enableBlur,
                                useGlass = useGlass,
                                onDismiss = { LorraineStore.markLimitsIntroSeen(context) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RightChatDrawer(
    drawerState: DrawerState,
    gesturesEnabled: Boolean,
    drawerContent: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val direction = LocalLayoutDirection.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = gesturesEnabled,
            drawerContent = {
                CompositionLocalProvider(LocalLayoutDirection provides direction, content = drawerContent)
            },
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides direction, content = content)
        }
    }
}

private data class LorraineActions(
    val chats: String, val newChat: String, val export: String, val importLabel: String,
    val copy: String, val regenerate: String, val voice: String, val stop: String,
    val voiceError: String, val archiveError: String, val exported: String, val imported: String,
    val microphoneRequired: String
)

private fun localLorraine(text: String): Command {
    val query = text.trim()
    val lower = query.lowercase()
    if (lower.contains("liquid glass") || lower.contains("ликвид гласс") || lower.contains("рідке скло")) {
        return Command("glass")
    }
    val artist = Regex(
        "(?:из песен|из треков|з пісень|songs by|tracks by|playlist (?:of|by|for)(?! (?:songs|tracks) by)|playlist von|playlistę z utworów)\\s+(.+)",
        RegexOption.IGNORE_CASE
    ).find(query)?.groupValues?.get(1)?.trim(' ', '.', '!', '?').orEmpty()
    return if (artist.isNotBlank()) Command("playlist", artist.take(100)) else Command("chat")
}

@Composable
private fun NewChatIcon(color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(
            width = size.minDimension * 0.095f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
            join = androidx.compose.ui.graphics.StrokeJoin.Round
        )
        val pad = size.minDimension * 0.14f
        val left = pad
        val top = pad + size.height * 0.06f
        val right = size.width - pad - size.width * 0.06f
        val bottom = size.height - pad
        val r = size.minDimension * 0.20f

        val boxPath = androidx.compose.ui.graphics.Path().apply {
            moveTo(left + (right - left) * 0.56f, top)
            lineTo(left + r, top)
            quadraticTo(left, top, left, top + r)
            lineTo(left, bottom - r)
            quadraticTo(left, bottom, left + r, bottom)
            lineTo(right - r, bottom)
            quadraticTo(right, bottom, right, bottom - r)
            lineTo(right, top + (bottom - top) * 0.44f)
        }
        drawPath(boxPath, color = color, style = stroke)

        val penStart = androidx.compose.ui.geometry.Offset(size.width * 0.44f, size.height * 0.56f)
        val penEnd = androidx.compose.ui.geometry.Offset(size.width * 0.86f, size.height * 0.14f)
        drawLine(color = color, start = penStart, end = penEnd, strokeWidth = stroke.width, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

private fun encodeLorraineChatTrack(song: com.lormusic.app.model.Song): String {
    val o = JSONObject()
        .put("id", song.id)
        .put("title", song.title)
        .put("artist", song.artist)
        .put("album", song.album)
        .put("durationMs", song.durationMs)
        .put("uri", song.uri)
        .put("coverColorSeed", song.coverColorSeed)
        .put("albumArtUri", song.albumArtUri ?: "")
        .put("isRemoteYt", song.isRemoteYt || song.id.startsWith("yt_") || song.uri.startsWith("yt://"))
        .put("isRemoteSc", song.isRemoteSc || song.id.startsWith("sc_") || song.uri.startsWith("sc://"))
    return android.util.Base64.encodeToString(o.toString().toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)
}

private val LOR_TRACK_REGEX = Regex("\\[\\[LOR_TRACK:([A-Za-z0-9+/=_-]+)]]")

private fun extractLorraineChatTracks(raw: String): Pair<String, List<com.lormusic.app.model.Song>> {
    val tracks = mutableListOf<com.lormusic.app.model.Song>()
    val cleaned = LOR_TRACK_REGEX.replace(raw) { m ->
        runCatching {
            val b64 = m.groupValues[1]
            val json = String(android.util.Base64.decode(b64, android.util.Base64.DEFAULT), Charsets.UTF_8)
            val o = JSONObject(json)
            val tid = o.optString("id")
            val uri = o.optString("uri")
            if (tid.isNotBlank() && uri.isNotBlank()) {
                tracks.add(
                    com.lormusic.app.model.Song(
                        id = tid,
                        title = o.optString("title", "Track"),
                        artist = o.optString("artist", "Unknown"),
                        album = o.optString("album", ""),
                        durationMs = o.optLong("durationMs", 0L),
                        uri = uri,
                        coverColorSeed = o.optInt("coverColorSeed", tid.hashCode()),
                        albumArtUri = o.optString("albumArtUri").takeIf { it.isNotBlank() },
                        isLocal = false,
                        isRemoteYt = o.optBoolean("isRemoteYt", tid.startsWith("yt_")),
                        isRemoteSc = o.optBoolean("isRemoteSc", tid.startsWith("sc_"))
                    )
                )
            }
        }
        ""
    }.trim()
    return cleaned to tracks
}
