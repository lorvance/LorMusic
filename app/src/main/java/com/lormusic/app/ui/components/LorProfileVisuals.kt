package com.lormusic.app.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

private data class LorBadgeStyle(
    val label: String,
    val accent: Color,
    val fill: Color,
    val description: String = "",
    val subtitle: String = "",
    val santaHat: Boolean = false
)

@Composable
private fun badgeStyleFor(id: String): LorBadgeStyle? = when (id.lowercase()) {
    "author" -> LorBadgeStyle(
        label = com.lormusic.app.model.betaText("Автор проекта", "Project Author", "Автор проєкту", "Projektautor", "Autor projektu"),
        accent = Color(0xFF7BB5F9),
        fill = Color(0xFF13233A),
        description = com.lormusic.app.model.betaText(
            "Создатель и главный разработчик LorMusic. Открывает доступ к инструментам автора и бета-функциям.",
            "Creator and lead developer of LorMusic. Grants access to author tools and beta features.",
            "Творець і головний розробник LorMusic. Відкриває доступ до інструментів автора та бета-функцій.",
            "Schöpfer und Hauptentwickler von LorMusic. Bietet Zugang zu Autoren-Tools und Beta-Funktionen.",
            "Twórca i główny deweloper LorMusic. Daje dostęp do narzędzi autora i funkcji beta."
        )
    )
    "coauthor" -> LorBadgeStyle(
        label = com.lormusic.app.model.betaText("Соавтор проекта", "Project Co-author", "Співавтор проєкту", "Projekt-Co-Autor", "Współautor projektu"),
        accent = Color(0xFFF5B731),
        fill = Color(0xFF2A1D06),
        description = com.lormusic.app.model.betaText(
            "Ключевой участник разработки LorMusic, помогающий развивать приложение и его функции.",
            "Key contributor helping build and shape LorMusic and its features.",
            "Ключовий учасник розробки LorMusic, що допомагає розвивати додаток і його функції.",
            "Wichtiger Mitwirkender, der LorMusic und seine Funktionen mitentwickelt.",
            "Kluczowy współtwórca pomagający rozwijać LorMusic i jego funkcje."
        )
    )
    "supporter" -> LorBadgeStyle(
        label = com.lormusic.app.model.betaText("Поддержавший проект", "Project Supporter", "Підтримав проєкт", "Projekt-Unterstützer", "Wspierający projekt"),
        accent = Color(0xFFF26B8A),
        fill = Color(0xFF2B121B),
        description = com.lormusic.app.model.betaText(
            "Выдаётся за ценную поддержку и вклад в развитие сообщества LorMusic.",
            "Awarded for valuable support and contributions to the LorMusic community.",
            "Видається за цінну підтримку та внесок у розвиток спільноти LorMusic.",
            "Verliehen für wertvolle Unterstützung und Beiträge zur LorMusic-Community.",
            "Przyznawana za cenne wsparcie i wkład w społeczność LorMusic."
        )
    )
    "beta" -> LorBadgeStyle(
        label = com.lormusic.app.model.betaText("Бета-тестер", "Beta Tester", "Бета-тестер", "Beta-Tester", "Beta-tester"),
        accent = Color(0xFF36D38A),
        fill = Color(0xFF0B281B),
        description = com.lormusic.app.model.betaText(
            "Участник тестирования новых версий LorMusic. Открывает доступ к разделу бета-функций.",
            "Helps test upcoming LorMusic releases. Unlocks access to experimental beta features.",
            "Учасник тестування нових версій LorMusic. Відкриває доступ до розділу бета-функцій.",
            "Hilft beim Testen neuer LorMusic-Versionen. Schaltet experimentelle Beta-Funktionen frei.",
            "Pomaga testować nowe wersje LorMusic. Odblokowuje dostęp do funkcji beta."
        )
    )
    "cat_checkers" -> LorBadgeStyle(
        label = com.lormusic.app.model.betaText("Обыграл кота в шашки", "Beat the Cat in Checkers", "Обіграв кота в шашки", "Katze in Dame besiegt", "Pokonał kota w warcaby"),
        accent = Color(0xFFB388FF),
        fill = Color(0xFF21123A),
        subtitle = com.lormusic.app.model.betaText("ивент до 2 января", "event until Jan 2", "івент до 2 січня", "Event bis 2. Jan.", "wydarzenie do 2 sty"),
        description = com.lormusic.app.model.betaText(
            "Эксклюзивный новогодний значок за 5 побед над котом в мини-игре «Шашки» (доступен до 00:00 2 января).",
            "Exclusive New Year badge earned for beating the cat 5 times in Checkers (available until Jan 2, 00:00).",
            "Ексклюзивний новорічний значок за 5 перемог над котом у міні-грі «Шашки» (доступний до 00:00 2 січня).",
            "Exklusives Neujahrsabzeichen für 5 Siege gegen die Katze in Dame (verfügbar bis 2. Januar, 00:00).",
            "Ekskluzywna noworoczna odznaka za 5 zwycięstw z kotem w Warcabach (dostępna do 2 stycznia, 00:00)."
        ),
        santaHat = true
    )
    else -> null
}

@Composable
fun LorBadgeEmblem(
    accent: Color,
    size: Dp = 18.dp,
    santaHat: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.42f
        // Scalloped 8-lobe badge silhouette
        for (i in 0 until 8) {
            val angle = Math.toRadians(i * 45.0)
            val lx = cx + (r * 0.42f * kotlin.math.cos(angle)).toFloat()
            val ly = cy + (r * 0.42f * kotlin.math.sin(angle)).toFloat()
            drawCircle(color = accent, radius = r * 0.62f, center = Offset(lx, ly))
        }
        drawCircle(color = accent, radius = r * 0.72f, center = Offset(cx, cy))
        // 3 dark audio waveform bars inside
        val barColor = Color(0xFF111318)
        val bw = w * 0.085f
        val cr = CornerRadius(bw / 2f, bw / 2f)
        drawRoundRect(barColor, Offset(cx - bw * 2.1f, cy - h * 0.12f), Size(bw, h * 0.24f), cr)
        drawRoundRect(barColor, Offset(cx - bw * 0.5f, cy - h * 0.21f), Size(bw, h * 0.42f), cr)
        drawRoundRect(barColor, Offset(cx + bw * 1.1f, cy - h * 0.14f), Size(bw, h * 0.28f), cr)
        if (santaHat) {
            // Snug festive Santa hat perched on top-left lobe
            val hatPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.14f, h * 0.34f)
                quadraticTo(w * 0.16f, h * 0.04f, w * 0.44f, h * 0.07f)
                quadraticTo(w * 0.56f, h * 0.11f, w * 0.62f, h * 0.22f)
                quadraticTo(w * 0.38f, h * 0.18f, w * 0.14f, h * 0.34f)
                close()
            }
            drawPath(hatPath, color = Color(0xFFE53935))
            // Soft curved white fur brim along the hat base
            val brimPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.16f, h * 0.34f)
                quadraticTo(w * 0.38f, h * 0.19f, w * 0.61f, h * 0.23f)
            }
            drawPath(
                path = brimPath,
                color = Color.White,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = w * 0.11f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            )
            // White pom-pom hanging cleanly on the left tip
            drawCircle(color = Color.White, radius = w * 0.095f, center = Offset(w * 0.11f, h * 0.37f))
        }
    }
}

@Composable
private fun LorBadgeInfoDialog(
    style: LorBadgeStyle,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerHigh,
            tonalElevation = 10.dp,
            border = androidx.compose.foundation.BorderStroke(1.2.dp, style.accent.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                style.accent.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    style.accent.copy(alpha = 0.28f),
                                    style.accent.copy(alpha = 0.04f)
                                )
                            )
                        )
                        .border(1.2.dp, style.accent.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    LorBadgeEmblem(accent = style.accent, size = 50.dp, santaHat = style.santaHat)
                }
                Text(
                    text = style.label,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                if (style.subtitle.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = style.fill,
                        border = androidx.compose.foundation.BorderStroke(1.dp, style.accent.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = style.subtitle,
                            color = style.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
                if (style.description.isNotBlank()) {
                    Text(
                        text = style.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = style.accent,
                        contentColor = Color(0xFF101318)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = com.lormusic.app.model.betaText("Понятно", "Got it", "Зрозуміло", "Verstanden", "Rozumiem"),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun LorUserBadge(
    badgeId: String,
    compact: Boolean = false,
    emblemSize: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    val style = badgeStyleFor(badgeId) ?: return
    var showInfo by remember(badgeId) { mutableStateOf(false) }
    if (showInfo) {
        LorBadgeInfoDialog(style = style, onDismiss = { showInfo = false })
    }
    if (compact) {
        LorBadgeEmblem(
            accent = style.accent,
            size = emblemSize,
            santaHat = style.santaHat,
            modifier = modifier
                .clip(CircleShape)
                .clickable { showInfo = true }
        )
        return
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(style.fill)
            .border(1.1.dp, style.accent.copy(alpha = 0.85f), RoundedCornerShape(50))
            .clickable { showInfo = true }
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LorBadgeEmblem(accent = style.accent, size = 18.dp, santaHat = style.santaHat)
        Column {
            Text(
                text = style.label,
                color = style.accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            if (style.subtitle.isNotBlank()) {
                Text(
                    text = style.subtitle,
                    color = style.accent.copy(alpha = 0.65f),
                    fontSize = 9.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LorUserBadgesRow(
    badges: List<String>,
    compact: Boolean = false,
    centered: Boolean = true,
    emblemSize: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    if (badges.isEmpty()) return
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp, if (centered) Alignment.CenterHorizontally else Alignment.Start),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        badges.forEach { badge ->
            LorUserBadge(badgeId = badge, compact = compact, emblemSize = emblemSize)
        }
    }
}


fun parseHexColorOrNull(hex: String?): Color? {
    val clean = hex?.trim()?.removePrefix("#") ?: return null
    if (clean.length != 6) return null
    val rgb = clean.toLongOrNull(16) ?: return null
    return Color((0xFF000000L or rgb).toInt())
}

@Composable
fun ColoredNicknameText(
    name: String,
    colorStart: String,
    colorEnd: String,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    fontWeight: FontWeight = FontWeight.SemiBold,
    defaultColor: Color = MaterialTheme.colorScheme.onSurface,
    maxLines: Int = 1,
    modifier: Modifier = Modifier,
    colorMid: String = ""
) {
    val c1 = parseHexColorOrNull(colorStart)
    val cMid = parseHexColorOrNull(colorMid)
    val c2 = parseHexColorOrNull(colorEnd)
    val finalStyle = when {
        c1 != null && cMid != null && c2 != null -> style.copy(
            fontWeight = fontWeight,
            brush = Brush.horizontalGradient(listOf(c1, cMid, c2))
        )
        c1 != null && c2 != null -> style.copy(
            fontWeight = fontWeight,
            brush = Brush.horizontalGradient(listOf(c1, c2))
        )
        c1 != null -> style.copy(
            fontWeight = fontWeight,
            color = c1
        )
        else -> style.copy(
            fontWeight = fontWeight,
            color = defaultColor
        )
    }
    Text(
        text = name,
        style = finalStyle,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

val NICK_PALETTE_HEX = listOf(
    "#FFFFFF", "#7BB5F9", "#38BDF8", "#36D38A",
    "#A3E635", "#FACC15", "#F5B731", "#FB923C",
    "#F26B8A", "#F43F5E", "#E879F9", "#A78BFA"
)

@Composable
fun NicknameColorPickerDialog(
    displayName: String,
    initialStart: String,
    initialEnd: String,
    initialMid: String = "",
    allowTripleAndRgb: Boolean = false,
    onApply: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val initialMode = when {
        allowTripleAndRgb && initialStart.isNotBlank() && initialMid.isNotBlank() && initialEnd.isNotBlank() -> 3
        initialStart.isNotBlank() && initialEnd.isNotBlank() -> 2
        initialStart.isNotBlank() -> 1
        else -> 0
    }
    var mode by remember { mutableIntStateOf(initialMode) }
    var color1 by remember { mutableStateOf(initialStart.ifBlank { "#7BB5F9" }) }
    var colorMid by remember { mutableStateOf(initialMid.ifBlank { "#E879F9" }) }
    var color2 by remember { mutableStateOf(initialEnd.ifBlank { "#F26B8A" }) }
    var activeSlot by remember { mutableIntStateOf(0) }

    val previewStart = if (mode == 0) "" else color1
    val previewMid = if (mode == 3) colorMid else ""
    val previewEnd = if (mode >= 2) color2 else ""

    BlurredAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(com.lormusic.app.model.betaText("Цветной никнейм", "Colored nickname", "Кольоровий нікнейм", "Farbiger Spitzname", "Kolorowy nick"), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ColoredNicknameText(
                            name = displayName.ifBlank { "LorMusic" },
                            colorStart = previewStart,
                            colorMid = previewMid,
                            colorEnd = previewEnd,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                val modes = buildList {
                    add(com.lormusic.app.model.betaText("Обычный", "Default", "Звичайний", "Standard", "Zwykły"))
                    add(com.lormusic.app.model.betaText("Цвет", "Color", "Колір", "Farbe", "Kolor"))
                    add(com.lormusic.app.model.betaText("2 цвета", "2 colors", "2 кольори", "2 Farben", "2 kolory"))
                    if (allowTripleAndRgb) {
                        add(com.lormusic.app.model.betaText("3 цвета", "3 colors", "3 кольори", "3 Farben", "3 kolory"))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    modes.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = mode == idx,
                            onClick = {
                                mode = idx
                                if (activeSlot >= idx) activeSlot = 0
                            },
                            label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (mode >= 1) {
                    if (allowTripleAndRgb) {
                        // Slot selector when mode >= 2
                        if (mode >= 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val slotCount = if (mode == 3) 3 else 2
                                val slotColors = if (mode == 3) listOf(color1, colorMid, color2) else listOf(color1, color2)
                                val slotLabels = if (mode == 3) {
                                    listOf("1", "2", "3")
                                } else {
                                    listOf(
                                        com.lormusic.app.model.lText("Первый", "First", "Перший", "Erste", "Pierwszy"),
                                        com.lormusic.app.model.lText("Второй", "Second", "Другий", "Zweite", "Drugi")
                                    )
                                }
                                repeat(slotCount) { idx ->
                                    val c = parseHexColorOrNull(slotColors[idx]) ?: Color.White
                                    FilterChip(
                                        selected = activeSlot == idx,
                                        onClick = { activeSlot = idx },
                                        leadingIcon = {
                                            Box(Modifier.size(14.dp).clip(CircleShape).background(c))
                                        },
                                        label = { Text(slotLabels[idx], fontSize = 11.sp, maxLines = 1) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        } else {
                            activeSlot = 0
                        }

                        val curHex = when {
                            mode == 3 && activeSlot == 1 -> colorMid
                            (mode == 2 && activeSlot == 1) || (mode == 3 && activeSlot == 2) -> color2
                            else -> color1
                        }
                        fun updateActiveHex(hex: String) {
                            when {
                                mode == 3 && activeSlot == 1 -> colorMid = hex
                                (mode == 2 && activeSlot == 1) || (mode == 3 && activeSlot == 2) -> color2 = hex
                                else -> color1 = hex
                            }
                        }

                        val (rVal, gVal, bVal) = hexToRgb(curHex, Triple(123, 181, 249))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "RGB · $curHex",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColorOrNull(curHex) ?: Color.White)
                                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("R", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFF6B6B), modifier = Modifier.width(18.dp))
                                Slider(
                                    value = rVal.toFloat(),
                                    onValueChange = { updateActiveHex(colorToHex(it.toInt(), gVal, bVal)) },
                                    valueRange = 0f..255f,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("G", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF51CF66), modifier = Modifier.width(18.dp))
                                Slider(
                                    value = gVal.toFloat(),
                                    onValueChange = { updateActiveHex(colorToHex(rVal, it.toInt(), bVal)) },
                                    valueRange = 0f..255f,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("B", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5C7CFA), modifier = Modifier.width(18.dp))
                                Slider(
                                    value = bVal.toFloat(),
                                    onValueChange = { updateActiveHex(colorToHex(rVal, gVal, it.toInt())) },
                                    valueRange = 0f..255f,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        PaletteRow(selectedHex = curHex, onSelect = { updateActiveHex(it) })
                    } else {
                        Text(
                            text = if (mode == 2) com.lormusic.app.model.lText("Первый цвет", "First color", "Перший колір", "Erste Farbe", "Pierwszy kolor") else com.lormusic.app.model.lText("Цвет никнейма", "Nickname color", "Колір нікнейму", "Nickname-Farbe", "Kolor pseudonimu"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        PaletteRow(selectedHex = color1, onSelect = { color1 = it })
                        if (mode == 2) {
                            Text(
                                text = com.lormusic.app.model.betaText("Второй цвет", "Second color", "Другий колір", "Zweite Farbe", "Drugi kolor"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            PaletteRow(selectedHex = color2, onSelect = { color2 = it })
                        }
                        Text(
                            text = com.lormusic.app.model.betaText(
                                "3-цветный градиент и полная RGB-палитра открываются за 20 побед в шашках",
                                "3-color gradient & full RGB palette unlock at 20 wins in Checkers",
                                "3-колірний градієнт і повна RGB-палітра відкриваються за 20 перемог у шашках",
                                "3-Farben-Verlauf & volle RGB-Palette ab 20 Dame-Siegen",
                                "3-kolorowy gradient i pełna paleta RGB od 20 wygranych w warcabach"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(previewStart, previewMid, previewEnd) }) {
                Text(com.lormusic.app.model.betaText("Применить", "Apply", "Застосувати", "Anwenden", "Zastosuj"), fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(com.lormusic.app.model.betaText("Отмена", "Cancel", "Скасувати", "Abbrechen", "Anuluj")) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaletteRow(selectedHex: String, onSelect: (String) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NICK_PALETTE_HEX.forEach { hex ->
            val col = parseHexColorOrNull(hex) ?: Color.White
            val selected = selectedHex.equals(hex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(col)
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.25f),
                        shape = CircleShape
                    )
                    .clickable { onSelect(hex) }
            )
        }
    }
}


@Composable
fun QrCodeImage(
    payload: String,
    size: Dp = 210.dp,
    modifier: Modifier = Modifier
) {
    val bmp = remember(payload) {
        runCatching {
            val px = 512
            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, px, px)
            val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
            for (x in 0 until px) {
                for (y in 0 until px) {
                    bitmap.setPixel(x, y, if (matrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                }
            }
            bitmap
        }.getOrNull()
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        modifier = modifier.size(size)
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.Center) {
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "QR",
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                CircularProgressIndicator(color = Color.Black)
            }
        }
    }
}

fun profileBackgroundBrush(bgStart: String, bgEnd: String, defaultBg: Color): Brush {
    val c1 = parseHexColorOrNull(bgStart)
    val c2 = parseHexColorOrNull(bgEnd)
    return when {
        c1 != null && c2 != null -> Brush.verticalGradient(listOf(c1, c2))
        c1 != null -> Brush.verticalGradient(listOf(c1, c1.copy(alpha = 0.85f)))
        else -> Brush.verticalGradient(listOf(defaultBg, defaultBg))
    }
}

private fun colorToHex(r: Int, g: Int, b: Int): String =
    String.format("#%02X%02X%02X", r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))

private fun hexToRgb(hex: String, fallback: Triple<Int, Int, Int>): Triple<Int, Int, Int> {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6) return fallback
    val v = clean.toIntOrNull(16) ?: return fallback
    return Triple((v shr 16) and 0xFF, (v shr 8) and 0xFF, v and 0xFF)
}

@Composable
fun ProfileBackgroundColorPickerDialog(
    initialStart: String,
    initialEnd: String,
    onApply: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val initialMode = when {
        initialStart.isNotBlank() && initialEnd.isNotBlank() -> 2
        initialStart.isNotBlank() -> 1
        else -> 0
    }
    var mode by remember { mutableIntStateOf(initialMode) }
    var activeSlot by remember { mutableIntStateOf(0) } // 0 = color1, 1 = color2

    val rgb1Init = remember { hexToRgb(initialStart, Triple(28, 36, 62)) }
    val rgb2Init = remember { hexToRgb(initialEnd, Triple(54, 22, 58)) }
    var r1 by remember { mutableIntStateOf(rgb1Init.first) }
    var g1 by remember { mutableIntStateOf(rgb1Init.second) }
    var b1 by remember { mutableIntStateOf(rgb1Init.third) }

    var r2 by remember { mutableIntStateOf(rgb2Init.first) }
    var g2 by remember { mutableIntStateOf(rgb2Init.second) }
    var b2 by remember { mutableIntStateOf(rgb2Init.third) }

    val hex1 = colorToHex(r1, g1, b1)
    val hex2 = colorToHex(r2, g2, b2)
    val previewStart = if (mode == 0) "" else hex1
    val previewEnd = if (mode == 2) hex2 else ""

    BlurredAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(com.lormusic.app.model.betaText("Фон профиля", "Profile background", "Фон профілю", "Profilhintergrund", "Tło profilu"), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(profileBackgroundBrush(previewStart, previewEnd, MaterialTheme.colorScheme.background))
                        .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (mode) {
                            0 -> com.lormusic.app.model.lText("Стандартный фон", "Default background", "Стандартний фон", "Standard-Hintergrund", "Domyślne tło")
                            1 -> hex1
                            else -> "$hex1 → $hex2"
                        },
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        com.lormusic.app.model.betaText("Обычный", "Default", "Звичайний", "Standard", "Zwykły"),
                        com.lormusic.app.model.betaText("1 цвет", "1 color", "1 колір", "1 Farbe", "1 kolor"),
                        com.lormusic.app.model.betaText("Градиент", "Gradient", "Градієнт", "Verlauf", "Gradient")
                    ).forEachIndexed { idx, label ->
                        FilterChip(
                            selected = mode == idx,
                            onClick = {
                                mode = idx
                                if (idx != 2) activeSlot = 0
                            },
                            label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (mode == 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = activeSlot == 0,
                            onClick = { activeSlot = 0 },
                            label = { Text("${com.lormusic.app.model.betaText("Цвет 1", "Color 1", "Колір 1", "Farbe 1", "Kolor 1")} ($hex1)", fontSize = 11.sp, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = activeSlot == 1,
                            onClick = { activeSlot = 1 },
                            label = { Text("${com.lormusic.app.model.betaText("Цвет 2", "Color 2", "Колір 2", "Farbe 2", "Kolor 2")} ($hex2)", fontSize = 11.sp, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (mode >= 1) {
                    val curR = if (activeSlot == 0) r1 else r2
                    val curG = if (activeSlot == 0) g1 else g2
                    val curB = if (activeSlot == 0) b1 else b2

                    RgbSliderRow("R", curR, Color(0xFFEF5350)) { v -> if (activeSlot == 0) r1 = v else r2 = v }
                    RgbSliderRow("G", curG, Color(0xFF66BB6A)) { v -> if (activeSlot == 0) g1 = v else g2 = v }
                    RgbSliderRow("B", curB, Color(0xFF42A5F5)) { v -> if (activeSlot == 0) b1 = v else b2 = v }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(previewStart, previewEnd) }) {
                Text(com.lormusic.app.model.betaText("Применить", "Apply", "Застосувати", "Anwenden", "Zastosuj"), fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(com.lormusic.app.model.betaText(com.lormusic.app.model.betaText("Отмена", "Cancel", "Скасувати", "Abbrechen", "Anuluj"), "Cancel", "Скасувати", "Abbrechen", "Anuluj")) }
        }
    )
}

@Composable
private fun RgbSliderRow(label: String, value: Int, tint: Color, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, fontWeight = FontWeight.Bold, color = tint, modifier = Modifier.width(16.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(thumbColor = tint, activeTrackColor = tint),
            modifier = Modifier.weight(1f)
        )
        Text(value.toString().padStart(3, ' '), fontSize = 12.sp, modifier = Modifier.width(30.dp))
    }
}
