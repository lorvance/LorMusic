package com.lormusic.app.data

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object ExplicitLyricsDetector {
    private const val PREFS = "lor_explicit_cache_v1"
    private var loaded = false

    val explicitIds = mutableStateMapOf<String, Boolean>()

    // Matches common Russian and English profanity / explicit terms in lyrics
    private val explicitRegex = Regex(
        pattern = """(?i)(?:^|[^\p{L}\p{N}])(?:fuck\w*|motherfuck\w*|shit\w*|bitch\w*|nigg\w*|cunt\w*|pussy|asshole\w*|dickhead\w*|whore\w*|slut\w*|bastard\w*|cocksuck\w*|бля+|блят\w*|блять\w*|бляд\w*|сук[аиуео]\w*|сучк\w*|ху[йяюеё]\w*|наху[йя]\w*|поху[йя]\w*|пизд\w*|еба[лтнвш]\w*|ебу\w*|ёб\w*|ебл\w*|уёб\w*|выеб\w*|заеб\w*|отъеб\w*|разъеб\w*|пидор\w*|пидар\w*|гандон\w*|мудак\w*|мудил\w*|шлюх\w*|долбоёб\w*|долбоеб\w*)(?:$|[^\p{L}\p{N}])""",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)
    )

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        p.all.forEach { (k, v) ->
            if (v is Boolean) explicitIds[k] = v
        }
    }

    fun isExplicit(songId: String): Boolean = explicitIds[songId] == true

    fun containsExplicitText(lyrics: String): Boolean {
        if (lyrics.isBlank()) return false
        return explicitRegex.containsMatchIn(lyrics)
    }

    fun analyzeLyrics(context: Context, songId: String, lyrics: String): Boolean {
        load(context)
        if (lyrics.isBlank()) return explicitIds[songId] == true
        val flag = containsExplicitText(lyrics)
        if (explicitIds[songId] != flag) {
            explicitIds[songId] = flag
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(songId, flag)
                .apply()
        }
        return flag
    }
}

@Composable
fun ExplicitBadge(
    songId: String,
    modifier: Modifier = Modifier
) {
    if (!ExplicitLyricsDetector.isExplicit(songId)) return
    Box(
        modifier = modifier
            .size(15.dp)
            .clip(RoundedCornerShape(3.5.dp))
            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.24f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "E",
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
