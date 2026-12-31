package com.lormusic.app

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lormusic.app.ui.components.SnowfallState
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

/** New Year 2027 greeting + live countdown timer before Jan 1, 2027, and festive wishes from Jan 1, 2027 onward. */
@Composable
fun LorraineNewYearGreeting(
    language: String,
    nickname: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val cleanNick = nickname.trim()
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val target2027Ms = remember {
        Calendar.getInstance().apply {
            set(2027, Calendar.JANUARY, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val remainingMs = (target2027Ms - nowMs).coerceAtLeast(0L)
    val isNewYearYet = remainingMs == 0L

    val seed = remember { Random.nextInt(100) }
    val titleText = remember(isNewYearYet, cleanNick, language, seed) {
        if (isNewYearYet) {
            val optsRu = buildList {
                add("С Новым годом!")
                add("С Новым 2027 годом!")
                if (cleanNick.isNotBlank()) {
                    add("С Новым годом, $cleanNick!")
                    add("С Новым 2027 годом, $cleanNick!")
                }
            }
            val optsEn = buildList {
                add("Happy New Year!")
                add("Happy New Year 2027!")
                if (cleanNick.isNotBlank()) add("Happy New Year, $cleanNick!")
            }
            val list = if (language.equals("en", true)) optsEn else optsRu
            list[seed % list.size]
        } else {
            val optsRu = buildList {
                add("С наступающим Новым годом!")
                add("До 2027 совсем чуть-чуть!")
                if (cleanNick.isNotBlank()) {
                    add("С наступающим, $cleanNick!")
                    add("Волшебного вечера, $cleanNick!")
                }
            }
            val optsEn = buildList {
                add("Happy New Year's Eve!")
                if (cleanNick.isNotBlank()) add("Almost 2027, $cleanNick!")
            }
            val list = if (language.equals("en", true)) optsEn else optsRu
            list[seed % list.size]
        }
    }

    val subtitleText = remember(isNewYearYet, language, seed) {
        if (isNewYearYet) {
            val optsRu = listOf(
                "Пусть 2027 подарит любимую музыку, вдохновение и тёплые моменты ✨",
                "Желаем громких хитов, ярких открытий и волшебного настроения в 2027 ❄️",
                "Пусть каждый день нового года звучит идеально. С праздником! ✨"
            )
            if (language.equals("en", true)) {
                "Wishing you unforgettable music, warmth, and bright moments in 2027 ✨"
            } else optsRu[seed % optsRu.size]
        } else {
            val optsRu = listOf(
                "Загадай желание или спроси что угодно у Lorraine в эту волшебную ночь ✨",
                "Включай любимые треки — встречаем 2027 вместе ❄️",
                "Новогоднее настроение уже здесь. Чем займёмся до полуночи? ✨"
            )
            if (language.equals("en", true)) {
                "Make a wish or ask Lorraine anything on this magical night ✨"
            } else optsRu[seed % optsRu.size]
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = titleText,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = colors.onBackground,
            textAlign = TextAlign.Center
        )

        if (!isNewYearYet) {
            val totalSec = remainingMs / 1000L
            val days = totalSec / 86400L
            val hrs = (totalSec % 86400L) / 3600L
            val mins = (totalSec % 3600L) / 60L
            val secs = totalSec % 60L
            val clockStr = if (days > 0L) {
                "%dд %02d:%02d:%02d".format(days, hrs, mins, secs)
            } else {
                "%02d:%02d:%02d".format(hrs, mins, secs)
            }
            val caption = if (language.equals("en", true)) "Until 2027" else "До Нового 2027 года"
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.primary.copy(alpha = 0.14f),
                border = BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.32f),
                            colors.primary.copy(alpha = 0.45f),
                            Color.White.copy(alpha = 0.32f)
                        )
                    )
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = caption,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        text = clockStr,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp,
                        color = colors.onBackground
                    )
                }
            }
        }

        Text(
            text = subtitleText,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    }
}

/** Hooks the device accelerometer into AkeHook's SnowfallState so shaking the phone knocks snow off the '+' button! */
@Composable
fun SnowPhoneShakeEffect(
    state: SnowfallState,
    targetName: String,
    active: Boolean
) {
    if (!active) return
    val context = LocalContext.current
    DisposableEffect(context, state, targetName, active) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var lastShakeMs = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val v = event?.values ?: return
                val g = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
                val net = abs(g - SensorManager.GRAVITY_EARTH)
                val now = System.currentTimeMillis()
                if (net > 5.5f && now - lastShakeMs > 300L) {
                    lastShakeMs = now
                    val d = state.simulation.drift(targetName)
                    state.simulation.shake(targetName, d.width / 2f, v[0] * 4f, 18f, touched = true)
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (sm != null && accel != null) {
            sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sm?.unregisterListener(listener)
        }
    }
}
