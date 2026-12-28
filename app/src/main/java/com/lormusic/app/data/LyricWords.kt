package com.lormusic.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lormusic.app.model.LyricLine

internal object LyricWords {
    var state by mutableIntStateOf(0)
    var working by mutableStateOf<String?>(null)
    val done: Set<String> = emptySet()
    fun linesOf(raw: String): List<LyricLine> = emptyList()
    fun textOf(lines: List<LyricLine>): String = ""
}
