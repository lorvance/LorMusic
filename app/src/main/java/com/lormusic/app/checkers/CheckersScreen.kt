package com.lormusic.app.checkers

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lormusic.app.Haptic
import com.lormusic.app.beta190Text
import com.lormusic.app.haptic
import com.lormusic.app.model.LocalStrings
import com.lormusic.app.ui.components.FullWindowDialog
import com.lormusic.app.ui.components.IosBackChevron
import com.lormusic.app.ui.components.LocalDialogBottomInset
import com.lormusic.app.ui.components.LocalDialogTopInset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

/** Checkers against the cat, over the whole screen. */
@Composable
internal fun CheckersDialog(close: () -> Unit) = FullWindowDialog(onDismissRequest = close, whole = true) { CheckersTable(LocalDialogTopInset.current, LocalDialogBottomInset.current, close) }

/** The way in: the head of the cat looks out of a card. */
@Composable
internal fun CheckersCard(open: () -> Unit) = Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF274059), Color(0xFF16202D)))).clickable(onClick = open).padding(start = 18.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f).padding(vertical = 14.dp)) {
        Text(beta190Text("Шашки с котом", "Checkers with the cat", "Шашки з котом", "Dame mit der Katze", "Warcaby z kotem"), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text(beta190Text("Он думает сам, без интернета", "It thinks for itself, offline", "Він думає сам, без інтернету", "Sie denkt selbst, offline", "Myśli sam, bez internetu"), color = Color.White.copy(alpha = .65f), fontSize = 14.sp)
    }
    val pieces = catPieces()
    Canvas(Modifier.size(92.dp, 78.dp).clip(RoundedCornerShape(12.dp))) { val u = size.width / 660f; translate(-182 * u, -34 * u) { scale(u, u, Offset.Zero) { with(Cat) { cat(pieces, CatPose(1f, Offset(-.7f, .1f))) } } } }
}

private val GROUND = listOf(Color(0xFF1C2A3A), Color(0xFF131B27), Color(0xFF0C1119)); private val GOLD = Color(0xFFF3C35A); private val LIGHT = Color(0xFFEBD6B1); private val DARK = Color(0xFF8A5A3B)

private fun isCheckersRewardsActive(): Boolean {
    val deadline = java.util.Calendar.getInstance().apply {
        set(2027, java.util.Calendar.JANUARY, 2, 0, 0, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    return System.currentTimeMillis() < deadline
}

@Composable
internal fun CheckersTable(top: androidx.compose.ui.unit.Dp, bottom: androidx.compose.ui.unit.Dp, close: () -> Unit) {
    val context = LocalContext.current; val game = remember { Game(context) }; DisposableEffect(game) { onDispose { game.close() } }
    LaunchedEffect(game) { while (true) { snapshotFlow { game.turn == -1 && !game.busy && game.result == null }.first { it }; game.answer() } }
    val initialWon = remember { game.won }
    val rewardsActive = remember { isCheckersRewardsActive() }
    val accountWins = com.lormusic.app.data.LorAccountManager.currentUser?.checkersWins ?: 0
    val displayWins = maxOf(game.won, accountWins)
    val badgeAwardedToast = beta190Text("Получен бейдж «Обыграл кота в шашки»!", "Badge unlocked: Beat the Cat in Checkers!", "Отримано бейдж «Обіграв кота в шашки»!", "Abzeichen erhalten: Katze in Dame besiegt!", "Zdobyto odznakę: Pokonał kota w warcaby!")
    val resetAwardedToast = beta190Text("Получен +1 сброс лимита Lorraine!", "+1 Lorraine limit reset unlocked!", "Отримано +1 скидання ліміту Lorraine!", "+1 Lorraine-Limit-Reset erhalten!", "Zdobyto +1 reset limitu Lorraine!")
    val videoAvatarToast = beta190Text("Открыты видео-аватары (GIF/видео до 30 сек)!", "Video avatars unlocked (GIF/video up to 30s)!", "Відкрито відео-аватари (GIF/відео до 30 сек)!", "Video-Avatare freigeschaltet (bis 30 Sek.)!", "Odblokowano awatary wideo (do 30 s)!")
    val tripleNickToast = beta190Text("Открыт 3-цветный ник, RGB-палитра и выбор сложности!", "3-color nick, full RGB palette & difficulty picker unlocked!", "Відкрито 3-колірний нік, RGB-палітру та вибір складності!", "3-Farben-Nick, RGB-Palette & Schwierigkeitswahl freigeschaltet!", "Odblokowano 3-kolorowy nick, paletę RGB i wybór poziomu!")
    LaunchedEffect(game.won) {
        if (rewardsActive && game.won > initialWon && com.lormusic.app.data.LorAccountManager.isLoggedIn) {
            com.lormusic.app.data.LorAccountManager.recordCheckersWin(context).onSuccess { res ->
                when {
                    res.badgeAwarded -> android.widget.Toast.makeText(context, badgeAwardedToast, android.widget.Toast.LENGTH_LONG).show()
                    res.resetAwarded -> android.widget.Toast.makeText(context, resetAwardedToast, android.widget.Toast.LENGTH_LONG).show()
                    res.wins == 15 -> android.widget.Toast.makeText(context, videoAvatarToast, android.widget.Toast.LENGTH_LONG).show()
                    res.wins == 20 -> android.widget.Toast.makeText(context, tripleNickToast, android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    var rules by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(GROUND)).padding(top = top, bottom = bottom), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Round(LocalStrings.current.back, close) { IosBackChevron(Modifier.padding(end = 2.dp), Color.White) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(beta190Text("Шашки", "Checkers", "Шашки", "Dame", "Warcaby"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                val lvlLabel = when (game.level) {
                    Level.EASY -> beta190Text("Котёнок", "Kitten", "Кошеня", "Kätzchen", "Kociak")
                    Level.MIDDLE -> beta190Text("Кот", "Cat", "Кіт", "Katze", "Kot")
                    Level.HARD -> beta190Text("Кот учёный", "Scholar Cat", "Кіт учений", "Gelehrte Katze", "Uczony kot")
                }
                Text(
                    beta190Text("Ты", "You", "Ти", "Du", "Ty") + " ${game.won} : ${game.lost} " + lvlLabel,
                    color = Color.White.copy(alpha = .72f),
                    fontSize = 13.sp
                )
            }
            Round(beta190Text("Правила", "Rules", "Правила", "Regeln", "Zasady"), { rules = true }) { Icon(Icons.Filled.HelpOutline, null, tint = Color.White) }
        }
        if (rewardsActive) {
            CheckersRewardsBar(wins = displayWins)
        }
        if (displayWins >= 20 || !rewardsActive) {
            CheckersDifficultySelector(current = game.level, onSelect = { game.level(it) })
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            if (maxWidth > maxHeight * 1.25f) Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) { Stage(game, Modifier.weight(1f).fillMaxHeight()); Below(game, Modifier.width(300.dp).padding(end = 20.dp)) }
            else Column(Modifier.fillMaxSize()) { Stage(game, Modifier.weight(1f).fillMaxWidth()); Below(game, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) }
        }
    }
    if (rules) Rules { rules = false }
}

@Composable
private fun Round(label: String, tap: () -> Unit, on: Boolean = true, inside: @Composable () -> Unit) =
    Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = if (on) .12f else .05f)).clickable(on, onClick = tap).semantics { contentDescription = label }, Alignment.Center) { CompositionLocalProvider(LocalContentColor provides Color.White.copy(alpha = if (on) 1f else .35f)) { inside() } }

@Composable
private fun CheckersDifficultySelector(current: Level, onSelect: (Level) -> Unit) {
    val options = listOf(
        Level.EASY to beta190Text("Котёнок", "Kitten", "Кошеня", "Kätzchen", "Kociak"),
        Level.MIDDLE to beta190Text("Кот", "Cat", "Кіт", "Katze", "Kot"),
        Level.HARD to beta190Text("Кот учёный", "Scholar Cat", "Кіт учений", "Gelehrte Katze", "Uczony kot")
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { (lvl, label) ->
            val selected = current == lvl
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) GOLD else Color.White.copy(alpha = 0.08f))
                    .clickable { onSelect(lvl) }
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (selected) Color(0xFF2A1C05) else Color.White.copy(alpha = 0.82f),
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CheckersRewardsBar(wins: Int) {
    val tier2 = wins >= 10
    val allDone = wins >= 20
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = when {
                    allDone -> beta190Text("Все награды собраны!", "All rewards unlocked!", "Усі нагороди зібрано!", "Alle Belohnungen freigeschaltet!", "Wszystkie nagrody zdobyte!")
                    tier2 -> beta190Text("Уровень 2 · Награды", "Tier 2 · Rewards", "Рівень 2 · Нагороди", "Stufe 2 · Belohnungen", "Poziom 2 · Nagrody")
                    else -> beta190Text("Награды до 2 января", "Rewards until Jan 2", "Нагороди до 2 січня", "Belohnungen bis 2. Jan.", "Nagrody do 2 sty")
                },
                color = GOLD,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (tier2) "${wins.coerceAtMost(20)} / 20" else "${wins.coerceAtMost(10)} / 10",
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        LinearProgressIndicator(
            progress = { if (tier2) ((wins - 10) / 10f).coerceIn(0f, 1f) else (wins / 10f).coerceIn(0f, 1f) },
            color = GOLD,
            trackColor = Color.White.copy(alpha = 0.14f),
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
        )
        if (!tier2) {
            val badgeDone = wins >= 5
            val resetDone = wins >= 10
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (badgeDone) Color(0xFF45277A) else Color.White.copy(alpha = 0.06f))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    com.lormusic.app.ui.components.LorBadgeEmblem(accent = Color(0xFFB388FF), size = 15.dp, santaHat = true)
                    Text(
                        text = (if (badgeDone) "✓ " else "5: ") + beta190Text("Бейдж кота", "Cat badge", "Бейдж кота", "Katzen-Abzeichen", "Odznaka kota"),
                        color = if (badgeDone) Color(0xFFE0C8FF) else Color.White.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (resetDone) Color(0xFF1F4E3D) else Color.White.copy(alpha = 0.06f))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = (if (resetDone) "✓ " else "10: ") + beta190Text("+1 сброс Lorraine", "+1 Lorraine reset", "+1 скид. Lorraine", "+1 Lorraine-Reset", "+1 reset Lorraine"),
                        color = if (resetDone) Color(0xFF9EF0C5) else Color.White.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        } else {
            val vidDone = wins >= 15
            val rgbDone = wins >= 20
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (vidDone) Color(0xFF1F4E5F) else Color.White.copy(alpha = 0.06f))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = (if (vidDone) "✓ " else "15: ") + beta190Text("Видео-аватар", "Video avatar", "Відео-аватар", "Video-Avatar", "Awatar wideo"),
                        color = if (vidDone) Color(0xFF9CE8FF) else Color.White.copy(alpha = 0.82f),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (rgbDone) Color(0xFF5A2D5C) else Color.White.copy(alpha = 0.06f))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = (if (rgbDone) "✓ " else "20: ") + beta190Text("3-цветный ник + RGB", "3-color nick + RGB", "3-кол. нік + RGB", "3-Farben + RGB", "3 kolory + RGB"),
                        color = if (rgbDone) Color(0xFFF5B8FF) else Color.White.copy(alpha = 0.82f),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** Where everything is on the canvas. The cat sits behind the board, its paws on the edge of it. */
private class Places(size: Size, density: Float) {
    val rim = 13 * density
    val board: Rect; val square: Float; val unit: Float; val cat: Offset
    init {
        val side = minOf(size.width - 20 * density, size.height * .665f, 620 * density); val high = (size.height - side).coerceAtMost(330 * density)
        val y = ((size.height - side - high) / 2).coerceAtLeast(0f) + high; board = Rect(Offset((size.width - side) / 2, y), Size(side, side)); square = (side - 2 * rim) / 8
        unit = (high + 6 * density) / (Cat.BOTTOM - Cat.TOP + 12); cat = Offset(size.width * .40f - 512 * unit, y + 9 * density - Cat.BOTTOM * unit)
    }
    val origin get() = board.topLeft + Offset(rim, rim)
    fun at(o: Offset) = origin + o * square
    fun square(p: Offset): Offset = (p - origin) / square
    fun index(p: Offset): Int { val o = square(p); return if (o.x in 0f..8f && o.y in 0f..8f) o.y.toInt().coerceAtMost(7) * 8 + o.x.toInt().coerceAtMost(7) else -1 }
}

@Composable
private fun Stage(game: Game, modifier: Modifier) {
    val pieces = catPieces(); val view = LocalView.current; val scope = rememberCoroutineScope()
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { val began = withFrameNanos { it }; while (true) withFrameNanos { time.floatValue = (it - began) / 1e9f } }
    var held by remember { mutableIntStateOf(-1) }; var finger by remember { mutableStateOf(Offset.Zero) }
    val thinking = game.mood == Mood.THINKING
    val lookTo = when { game.idea != null -> game.idea!!.let { if (thinking) it.to else it.from }.let { Offset(it % 8 + .5f, it / 8 + .5f) }; held >= 0 -> finger; game.chosen >= 0 -> Offset(game.chosen % 8 + .5f, game.chosen / 8 + .5f); else -> null }
    val look by animateOffsetAsState(lookTo?.let { Offset(((it.x - 3.4f) / 4f).coerceIn(-1f, 1f), (.25f + it.y / 9f).coerceIn(0f, 1f)) } ?: if (thinking) Offset(.5f, -.7f) else Offset(0f, .1f), spring(.8f, 190f), label = "look")
    val soft = spring<Float>(.6f, 180f)
    val smile by animateFloatAsState(if (game.mood == Mood.HAPPY || game.mood == Mood.WON) 1f else 0f, tween(200), label = "smile")
    val wide by animateFloatAsState(when (game.mood) { Mood.OUCH -> .62f; Mood.THINKING -> .9f; Mood.PLAYING -> 1.1f; else -> 1f }, soft, label = "wide")
    val tilt by animateFloatAsState(when (game.mood) { Mood.THINKING -> if ((game.idea?.to ?: 0) % 8 < 4) -5f else 5f; Mood.PLAYING -> 3f; Mood.OUCH -> -3f; Mood.LOST -> -6f; Mood.HAPPY -> 4f; else -> 0f }, spring(.55f, 90f), label = "tilt")
    val down by animateFloatAsState(when (game.mood) { Mood.LOST -> 26f; Mood.OUCH -> -6f; Mood.PLAYING -> 10f; else -> 0f }, soft, label = "down")
    val lids by animateFloatAsState(when (game.mood) { Mood.LOST -> .48f; Mood.THINKING -> .22f; else -> 0f }, tween(260), label = "lids")
    val status = status(game)
    val seen = remember { mutableStateOf(Places(Size(1f, 1f), 1f)) }
    Box(modifier.semantics { contentDescription = status; liveRegion = LiveRegionMode.Polite }) {
        Canvas(Modifier.fillMaxSize().pointerInput(game) {
            awaitEachGesture {
                val down1 = awaitFirstDown(); val s = seen.value; val i = s.index(down1.position)
                if (i < 0 || game.busy || game.turn != 1) return@awaitEachGesture
                val chosen = game.chosen
                if (chosen >= 0) game.targets(chosen).firstOrNull { it.to == i }?.let { m -> view.haptic(Haptic.SNAP); scope.launch { game.play(m) }; return@awaitEachGesture }
                if (game.targets(i).isEmpty()) { if (game.board[i] > 0) view.haptic(Haptic.OFF); game.chosen = -1; return@awaitEachGesture }
                view.haptic(Haptic.TICK); game.chosen = i; var moved = 0f
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down1.id } ?: break
                    if (!change.pressed) break
                    moved += change.positionChange().getDistance(); if (moved > viewConfiguration.touchSlop) { finger = s.square(change.position); held = i; change.consume() }
                }
                if (held >= 0) {
                    val to = s.index(s.at(finger)); val m = game.targets(i).firstOrNull { it.to == to }; val from = finger; held = -1
                    if (m != null) { view.haptic(Haptic.SNAP); scope.launch { game.play(m, from) } }
                } else if (chosen == i) game.chosen = -1
            }
        }) {
            val s = Places(size, density); if (s.board != seen.value.board) seen.value = s
            val t = time.floatValue
            drawCircle(Brush.radialGradient(listOf(Color(0x553E6C97), Color.Transparent), s.cat + Offset(512f, 480f) * s.unit, 560 * s.unit), 560 * s.unit, s.cat + Offset(512f, 480f) * s.unit)
            val ring = (System.nanoTime() - game.bell) / 1e9f; val won = game.mood == Mood.WON; val happy = game.mood == Mood.HAPPY || won
            val pose = CatPose(t, look, maxOf(Cat.blink(t), lids), smile, wide, tilt + if (won) sin(t * 7f) * 3f else 0f, down, if (happy) kotlin.math.abs(sin(t * if (won) 6f else 9f)) * 20f * smile else 0f, if (won) (t % 1.05f) else ring.coerceAtMost(9f),
                if (thinking) maxOf(0f, sin(t * 2 * PI.toFloat() * 1.5f)) * (if (t % 2.6f < 1.35f) 17f else 0f) else 0f)
            translate(s.cat.x, s.cat.y) { scale(s.unit, s.unit, Offset.Zero) { with(Cat) { cat(pieces, pose) } } }
            table(s, game, held, finger, t)
            val shoulder = s.cat + Offset(Cat.SHOULDER.x, Cat.SHOULDER.y - pose.hop) * s.unit
            // The pads rest on the upper half of the man, so that it is seen which one it is.
            with(Cat) { arm(pieces, shoulder, s.at(game.paw.value) - Offset(0f, s.square * (.34f + .16f * game.height.value)), s.unit, game.reach.value, pose.tap) }
        }
        Bubble(game, Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 12.dp).widthIn(max = 158.dp))
    }
}

/** What the cat says. While it thinks, the moves which it considers go by. */
@Composable
private fun Bubble(game: Game, modifier: Modifier) {
    val idea = game.idea; val mood = game.mood; val seed = game.phraseSeed; val taken = game.lastTakenCount
    fun pick(list: List<String>): String = list[(seed.coerceAtLeast(0)) % list.size]
    val words = when (mood) {
        Mood.THINKING -> pick(listOf(
            beta190Text("Хм, а если так?", "Hm, what if?", "Хм, а якщо так?", "Hm, und wenn so?", "Hm, a gdyby tak?"),
            beta190Text("Дай подумать, мяу…", "Let me think, meow…", "Дай подумати, няв…", "Lass mich überlegen…", "Daj pomyśleć, miau…"),
            beta190Text("Так-так, что тут у нас…", "Now let's see…", "Так-так, що тут у нас…", "Mal sehen…", "Zobaczmy…"),
            beta190Text("Усы подсказывают ход!", "My whiskers sense a move!", "Вуса підказують хід!", "Meine Schnurrhaare wissen's!", "Wąsy podpowiadają ruch!"),
            beta190Text("Интересная позиция…", "Interesting position…", "Цікава позиція…", "Interessante Stellung…", "Ciekawa pozycja…")
        ))
        Mood.HAPPY -> if (taken >= 2) {
            pick(listOf(
                beta190Text("Комбо! Сразу $taken съел!", "Combo! Took $taken at once!", "Комбо! Одразу $taken з'їв!", "Kombo! Gleich $taken!", "Kombo! Aż $taken naraz!"),
                beta190Text("Мур-р! Вот это улов!", "Purr! What a catch!", "Мур-р! Оце улов!", "Schnurr! Was für ein Fang!", "Mrrr! Ale zdobycz!"),
                beta190Text("Оп-па, целую горсть забрал!", "Whoa, grabbed a handful!", "Оп-па, цілу жменю забрав!", "Zack, eine ganze Handvoll!", "Hop, cała garść moja!")
            ))
        } else {
            pick(listOf(
                beta190Text("Мяу! Съел", "Meow! Got it", "Няв! З'їв", "Miau! Geschlagen", "Miau! Zbite"),
                beta190Text("Цап-царап! Моя!", "Snatched! Mine!", "Цап-царап! Моя!", "Schnapp! Meins!", "Chap! Moje!"),
                beta190Text("Вкусная шашка!", "Tasty checker!", "Смачна шашка!", "Leckerer Stein!", "Smaczny pionek!"),
                beta190Text("Не зевай, мяу!", "Stay sharp, meow!", "Не зівай, няв!", "Pass auf, miau!", "Nie śpij, miau!"),
                beta190Text("Попалась!", "Caught one!", "Попалась!", "Erwischt!", "Mam cię!")
            ))
        }
        Mood.OUCH -> if (taken >= 2) {
            pick(listOf(
                beta190Text("Ой, мои шашки!!", "Oh no, my checkers!!", "Ой, мої шашки!!", "Oh nein, meine Steine!!", "Oj, moje pionki!!"),
                beta190Text("Мяууу! Сразу $taken за ход?!", "Meooow! $taken in one move?!", "Няяяв! Одразу $taken за хід?!", "Miauuu! $taken auf einmal?!", "Miauuu! Aż $taken w jednym ruchu?!"),
                beta190Text("Эй, это уже грабёж!", "Hey, that's robbery!", "Гей, це вже грабіж!", "Hey, das ist Raub!", "Hej, to już rozbój!"),
                beta190Text("Усы в шоке… целую пачку унёс!", "Whiskers shocked… took a whole bunch!", "Вуса в шоці… цілу пачку забрав!", "Schnurrhaare geschockt!", "Wąsy w szoku… tyle naraz!"),
                beta190Text("Оставь мне хоть чем ходить!", "Leave me something to play with!", "Залиш мені хоч чим ходити!", "Lass mir noch was übrig!", "Zostaw mi chociaż czym grać!"),
                beta190Text("Катастрофа! Моя армия тает!", "Disaster! My army is vanishing!", "Катастрофа! Моя армія тане!", "Katastrophe! Meine Armee!", "Katastrofa! Moja armia topnieje!")
            ))
        } else {
            pick(listOf(
                beta190Text("Ой! Моя шашка", "Oh! My checker", "Ой! Моя шашка", "Oh! Mein Stein", "Oj! Mój pionek"),
                beta190Text("Эй, она мне ещё нужна была!", "Hey, I still needed that!", "Гей, вона мені ще була потрібна!", "Hey, den brauchte ich noch!", "Hej, jeszcze mi był potrzebny!"),
                beta190Text("Хитрый ход… мяу!", "Clever move… meow!", "Хитрий хід… няв!", "Cleverer Zug… miau!", "Sprytny ruch… miau!"),
                beta190Text("Ладно-ладно, я запомнил!", "Alright, I'll remember that!", "Гаразд, я запам'ятав!", "Na gut, das merk ich mir!", "Dobra, zapamiętam to!"),
                beta190Text("Опять ты меня подловил…", "You caught me again…", "Знову ти мене підловив…", "Schon wieder erwischt…", "Znowu mnie złapałeś…"),
                beta190Text("Фыр! Минус одна…", "Hiss! Down one…", "Фир! Мінус одна…", "Pff! Einer weg…", "Pff! Jeden mniej…")
            ))
        }
        Mood.WON -> pick(listOf(
            beta190Text("Мур-р, я выиграл!", "Purr, I won!", "Мур-р, я виграв!", "Schnurr, gewonnen!", "Mrrr, wygrałem!"),
            beta190Text("Кошачий гений победил!", "Feline genius wins!", "Котячий геній переміг!", "Katzen-Genie gewinnt!", "Koci geniusz wygrywa!"),
            beta190Text("Победа за пушистым!", "Victory for the fluff!", "Перемога за пухнастим!", "Sieg für die Katze!", "Zwycięstwo dla futrzaka!"),
            beta190Text("Мяу! Попробуешь ещё?", "Meow! Try again?", "Няв! Спробуєш ще?", "Miau! Nochmal?", "Miau! Spróbujesz jeszcze?")
        ))
        Mood.LOST -> pick(listOf(
            beta190Text("Ты победил. Реванш?", "You won. Again?", "Ти переміг. Реванш?", "Du hast gewonnen. Revanche?", "Wygrałeś. Rewanż?"),
            beta190Text("Эх, переиграл кота!", "Aww, you outplayed the cat!", "Ех, переграв кота!", "Ach, die Katze ausgetrickst!", "Ech, ograłeś kota!"),
            beta190Text("Мои лапки сегодня не те…", "My paws are off today…", "Мої лапки сьогодні не ті…", "Meine Pfoten heute…", "Moje łapki dziś słabsze…"),
            beta190Text("Заслуженная победа, мяу!", "Well deserved win, meow!", "Заслужена перемога, няв!", "Verdienter Sieg, miau!", "Zasłużona wygrana, miau!")
        ))
        Mood.EVEN -> pick(listOf(
            beta190Text("Ничья. Ещё раз?", "A draw. Again?", "Нічия. Ще раз?", "Remis. Nochmal?", "Remis. Jeszcze raz?"),
            beta190Text("Боевая ничья, мяу!", "Hard-fought draw, meow!", "Бойова нічия, няв!", "Starkes Remis, miau!", "Zacięty remis, miau!"),
            beta190Text("Мы равны! Давай реванш?", "We're even! Rematch?", "Ми рівні! Давай реванш?", "Gleichstand! Revanche?", "Remis! Rewanż?")
        ))
        else -> null
    }
    AnimatedVisibility(words != null, modifier, scaleIn(spring(.6f, 420f), .4f, androidx.compose.ui.graphics.TransformOrigin(0f, 1f)) + fadeIn(), scaleOut(tween(160), .6f, androidx.compose.ui.graphics.TransformOrigin(0f, 1f)) + fadeOut(tween(160))) {
        var kept by remember { mutableStateOf(words.orEmpty()) }; if (words != null) kept = words
        Column(Modifier.clip(RoundedCornerShape(20.dp, 20.dp, 20.dp, 5.dp)).background(Color(0xF2F6F1E8)).padding(horizontal = 14.dp, vertical = 9.dp)) {
            Text(kept, color = Color(0xFF2B241D), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            if (mood == Mood.THINKING) Row(Modifier.padding(top = 2.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                AnimatedContent(idea?.toString().orEmpty(), transitionSpec = { (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut()) }, label = "idea") { Text(it.replace("-", " → ").replace("x", " × "), color = Color(0xFF9A5B1C), fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                val run = rememberInfiniteTransition(label = "dots"); val at by run.animateFloat(0f, 1f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "dots")
                Canvas(Modifier.size(24.dp, 10.dp)) { for (i in 0..2) { val up = maxOf(0f, sin((at - i * .16f) * 2 * PI.toFloat())); drawCircle(Color(0xFF7B6B59), size.height * .22f, Offset(size.width * (.15f + .35f * i), size.height * (.72f - .42f * up))) } }
            }
        }
    }
}

@Composable
private fun status(game: Game) = when {
    game.result == 1 -> beta190Text("Ты выиграл!", "You won!", "Ти виграв!", "Du hast gewonnen!", "Wygrałeś!")
    game.result == -1 -> beta190Text("Кот выиграл", "The cat won", "Кіт виграв", "Die Katze hat gewonnen", "Kot wygrał")
    game.result == 0 -> beta190Text("Ничья", "A draw", "Нічия", "Remis", "Remis")
    game.mood == Mood.PLAYING -> beta190Text("Кот ходит", "The cat moves", "Кіт ходить", "Die Katze zieht", "Ruch kota")
    game.turn == -1 -> beta190Text("Кот думает…", "The cat is thinking…", "Кіт думає…", "Die Katze denkt nach …", "Kot myśli…")
    game.moves.any { it.taken.isNotEmpty() } -> beta190Text("Твой ход: нужно бить", "Your move: you must take", "Твій хід: треба бити", "Dein Zug: Schlagzwang", "Twój ruch: musisz bić")
    else -> beta190Text("Твой ход", "Your move", "Твій хід", "Dein Zug", "Twój ruch")
}

@Composable
private fun Below(game: Game, modifier: Modifier) = Column(modifier, Arrangement.spacedBy(10.dp)) {
    val view = LocalView.current
    AnimatedContent(status(game), Modifier.fillMaxWidth(), transitionSpec = { fadeIn() togetherWith fadeOut() }, contentAlignment = Alignment.Center, label = "status") { Text(it, Modifier.fillMaxWidth(), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Round(beta190Text("Вернуть ход", "Take back", "Повернути хід", "Zug zurück", "Cofnij ruch"), { view.haptic(Haptic.TAP); game.undo() }, game.mayUndo) { Icon(Icons.AutoMirrored.Filled.Undo, null) }
        Button({ view.haptic(Haptic.TAP); game.again(1) }, Modifier.weight(1f).height(48.dp), !game.busy, CircleShape, ButtonDefaults.buttonColors(if (game.result != null) GOLD else Color.White.copy(alpha = .14f), if (game.result != null) Color(0xFF2A1C05) else Color.White, Color.White.copy(alpha = .07f), Color.White.copy(alpha = .4f)), contentPadding = PaddingValues(horizontal = 10.dp)) {
            Icon(Icons.Filled.Refresh, null, Modifier.size(20.dp)); Spacer(Modifier.width(6.dp)); Text(if (game.result != null) beta190Text("Реванш", "Again", "Реванш", "Revanche", "Rewanż") else beta190Text("Новая игра", "New game", "Нова гра", "Neues Spiel", "Nowa gra"), maxLines = 1)
        }
        Round(beta190Text("Кот ходит первым", "The cat begins", "Кіт ходить першим", "Die Katze beginnt", "Zaczyna kot"), { view.haptic(Haptic.TAP); game.again(-1) }, !game.busy) { Icon(Icons.Filled.Pets, null) }
        Round(beta190Text("Звук", "Sound", "Звук", "Ton", "Dźwięk"), { game.loud(!game.loud) }) { Icon(if (game.loud) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff, null) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Rules(close: () -> Unit) = ModalBottomSheet(close, containerColor = Color(0xFF1D2735), contentColor = Color.White) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).navigationBarsPadding().padding(bottom = 22.dp), Arrangement.spacedBy(12.dp)) {
        Text(beta190Text("Правила", "Rules", "Правила", "Regeln", "Zasady"), fontSize = 24.sp, fontWeight = FontWeight.Bold)
        for (line in listOf(
            beta190Text("Классические русские шашки 8×8: у каждого по 12 шашек на тёмных клетках. Ты играешь белыми и ходишь первым.", "Classic Russian checkers 8×8: 12 pieces each on dark squares. You play white and move first.", "Класичні російські шашки 8×8: по 12 шашок на темних клітинках. Ти граєш білими і ходиш першим.", "Klassisches russisches Dame 8×8: 12 Steine auf dunklen Feldern. Du spielst Weiß und beginnst.", "Klasyczne warcaby rosyjskie 8×8: po 12 pionków na ciemnych polach. Grasz białymi i zaczynasz."),
            beta190Text("Простая шашка ходит вперёд по диагонали на одну свободную клетку. Бить обязательно — и можно бить назад! Если есть несколько вариантов боя, можно выбрать любой.", "A man moves forward diagonally by one square. Capturing is mandatory — including backward! When multiple captures exist, you may pick any.", "Проста шашка ходить вперед по діагоналі на одну клітинку. Бити обов'язково — і можна бити назад! За кількох варіантів можна обрати будь-який.", "Ein Stein zieht ein Feld diagonal vorwärts. Schlagen ist Pflicht — auch rückwärts! Bei mehreren Optionen darfst du frei wählen.", "Pionek rusza się o jedno pole po skosie do przodu. Bicie jest obowiązkowe — także do tyłu! Możesz wybrać dowolne bicie."),
            beta190Text("Дойдя до последней линии, шашка становится дамкой (даже во время серии взятий — и сразу продолжает бить как дамка). Дамка ходит и бьёт на любое число клеток по диагонали.", "Reaching the far edge promotes a man to a flying king (even mid-capture, continuing immediately as a king). A king moves and captures any distance diagonally.", "Дійшовши до останньої лінії, шашка стає дамкою (навіть під час серії взяттів). Дамка ходить і б'є на будь-яку кількість клітинок по діагоналі.", "Am anderen Rand wird ein Stein zur fliegenden Dame (auch mitten in einer Schlagserie). Sie zieht und schlägt beliebig weit diagonal.", "Po dotarciu do ostatniej linii pionek staje się damką (nawet w trakcie bicia). Damka rusza się i bije na dowolną odległość po skosie."),
            beta190Text("Ничья: троекратное повторение позиции или 15 ходов без взятий и ходов простыми шашками. Сложность кота адаптируется: победа повышает (Котёнок → Кот → Кот учёный), поражение понижает.", "Draw: threefold repetition or 15 moves without captures or man moves. Difficulty adapts automatically: win to climb (Kitten → Cat → Scholar Cat), lose to drop.", "Нічия: триразове повторення позиції або 15 ходів без взяттів. Складність кота адаптується: перемога підвищує (Кошеня → Кіт → Кіт учений), поразка знижує.", "Remis: dreifache Wiederholung oder 15 Züge ohne Schlagen. Die Schwierigkeit passt sich automatisch an (Kätzchen ↔ Katze ↔ Gelehrte Katze).", "Remis: trzykrotne powtórzenie lub 15 ruchów bez bicia. Poziom trudności dostosowuje się automatycznie (Kociak ↔ Kot ↔ Uczony kot)."),
        )) Text(line, fontSize = 16.sp, lineHeight = 22.sp)
    }
}

private fun DrawScope.table(s: Places, game: Game, held: Int, finger: Offset, time: Float) {
    val b = s.board; val r = CornerRadius(16 * density)
    drawRoundRect(Color.Black.copy(alpha = .35f), b.topLeft + Offset(0f, 7 * density), b.size, r)
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF6B4027), Color(0xFF4A2A19)), b.top, b.bottom), b.topLeft, b.size, r); drawRoundRect(Color(0x33FFE2B8), b.topLeft, b.size, r, Stroke(1.2f * density))
    for (i in 0 until 64) drawRect(if (Board.dark(i)) DARK else LIGHT, s.at(Offset((i % 8).toFloat(), (i / 8).toFloat())), Size(s.square + .5f, s.square + .5f))
    // Grain of the wood.
    for (n in 0 until 26) { val y = s.origin.y + s.square * 8 * ((n * 37 % 26) / 26f); drawLine(Color.Black.copy(alpha = .035f), Offset(s.origin.x, y), Offset(s.origin.x + s.square * 8, y + s.square * .12f * ((n % 5) - 2)), 1.4f * density) }
    fun square(i: Int, c: Color) = drawRect(c, s.at(Offset((i % 8).toFloat(), (i / 8).toFloat())), Size(s.square, s.square))
    fun middle(i: Int) = s.at(Offset(i % 8 + .5f, i / 8 + .5f))
    game.last?.squares?.let { square(it.first(), GOLD.copy(alpha = .20f)); square(it.last(), GOLD.copy(alpha = .34f)) }
    val chosen = game.chosen; if (chosen >= 0) square(chosen, GOLD.copy(alpha = .45f))
    val pulse = .5f + .5f * sin(time * 4f)
    if (!game.busy && chosen < 0 && game.moves.firstOrNull()?.taken?.isNotEmpty() == true) for (m in game.moves) drawCircle(GOLD.copy(alpha = .35f + .4f * pulse), s.square * .475f, middle(m.from), style = Stroke(3 * density))
    if (chosen >= 0) for (m in game.targets(chosen)) { for (x in m.squares.drop(1)) drawCircle(GOLD.copy(alpha = if (x == m.to) .85f else .4f), s.square * (if (x == m.to) .16f + .03f * pulse else .09f), middle(x)); for (x in m.taken) drawCircle(Color(0xFFE5533D).copy(alpha = .8f), s.square * .47f, middle(x), style = Stroke(2.5f * density)) }
    for (i in 0 until 64) { val p = game.board[i]; if (p == 0 || i == game.lifted || i == held || i in game.going) continue; man(middle(i), s.square * .41f, p, 0f, 1f) }
    for ((i, p) in game.going) man(middle(i), s.square * .41f * (.5f + .5f * game.fade.value), p, 0f, game.fade.value)
    if (game.lifted >= 0) game.board[game.lifted].let { if (it != 0) man(s.at(game.air.value), s.square * .41f, it, game.height.value, 1f) }
    if (held >= 0 && game.lifted < 0) game.board[held].let { if (it != 0) man(s.at(finger) - Offset(0f, s.square * .35f), s.square * .41f, it, 1f, 1f) }
}

/** One man: a turned piece of wood with a rim. Those of the cat are dark and carry a paw, a king has a crown. */
private fun DrawScope.man(at: Offset, r0: Float, piece: Int, up: Float, alpha: Float) {
    val mine = piece > 0; val r = r0 * (1 + .1f * up); val c = at - Offset(0f, r * .16f * up)
    drawCircle(Color.Black.copy(alpha = .38f * alpha * (1 - .4f * up)), r * (1f + .06f * up), at + Offset(0f, r * (.12f + .3f * up)))
    val side = if (mine) Color(0xFFC79F6A) else Color(0xFF1C1614); val face = if (mine) listOf(Color(0xFFFFF4DC), Color(0xFFEBCB97)) else listOf(Color(0xFF57483F), Color(0xFF2C221E))
    drawCircle(side.copy(alpha = alpha), r, c + Offset(0f, r * .09f)); drawCircle(Brush.verticalGradient(face, c.y - r, c.y + r), r, c, alpha)
    val line = if (mine) Color(0xFFB98A50) else Color(0xFF8B7768)
    drawCircle(line.copy(alpha = .55f * alpha), r * .80f, c, style = Stroke(r * .06f)); drawCircle(Color.White.copy(alpha = .22f * alpha), r * .97f, c, style = Stroke(r * .04f))
    if (kotlin.math.abs(piece) == 2) {
        val w = r * .5f; val h = r * .38f
        drawPath(Path().apply { moveTo(c.x - w, c.y - h * .75f); lineTo(c.x - w * .48f, c.y - h * .02f); lineTo(c.x, c.y - h * 1.15f); lineTo(c.x + w * .48f, c.y - h * .02f); lineTo(c.x + w, c.y - h * .75f); lineTo(c.x + w * .78f, c.y + h); lineTo(c.x - w * .78f, c.y + h); close() }, (if (mine) Color(0xFFD08A1D) else GOLD).copy(alpha = alpha))
    } else if (!mine) {
        val ink = Color(0xFFBFA793).copy(alpha = .8f * alpha)
        drawOval(ink, c + Offset(-r * .24f, -r * .02f), Size(r * .48f, r * .38f)); for ((x, y) in listOf(-.34f to -.10f, -.13f to -.30f, .13f to -.30f, .34f to -.10f)) drawCircle(ink, r * .095f, c + Offset(x * r, y * r))
    } else drawCircle(line.copy(alpha = .35f * alpha), r * .42f, c, style = Stroke(r * .05f))
}
