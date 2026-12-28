package com.lormusic.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.lormusic.app.model.Song

@Composable
internal fun AnimatedCover(
    song: Song,
    playing: Boolean,
    modifier: Modifier = Modifier
) {
    // Static SongArtwork beneath provides crisp cover art in LorMusic
}
