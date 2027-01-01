package com.lormusic.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lormusic.app.RemoteUrlImage
import com.lormusic.app.data.LorAccountManager
import com.lormusic.app.data.LorFriendUser
import com.lormusic.app.data.LorSocialManager
import com.lormusic.app.model.Song
import com.lormusic.app.model.betaText
import com.lormusic.app.ui.screens.IdenticonAvatar
import kotlinx.coroutines.launch

sealed class LorShareTarget {
    data class Track(val song: Song, val shareUrl: String?) : LorShareTarget()
    data class Artist(val name: String, val avatarUrl: String?, val shareText: String) : LorShareTarget()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LorShareBottomSheet(
    target: LorShareTarget,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    var friends by remember { mutableStateOf(LorSocialManager.cachedFriends.value) }
    val sentFriendIds = remember { mutableStateListOf<String>() }

    LaunchedEffect(Unit) {
        if (LorAccountManager.isLoggedIn) {
            friends = LorSocialManager.fetchFriends().friends
        }
    }

    val shareText = when (target) {
        is LorShareTarget.Track -> {
            val base = "${target.song.artist} — ${target.song.title}"
            if (!target.shareUrl.isNullOrBlank()) "$base\n${target.shareUrl}" else base
        }
        is LorShareTarget.Artist -> target.shareText
    }
    val copyUrl = when (target) {
        is LorShareTarget.Track -> target.shareUrl ?: "${target.song.artist} — ${target.song.title}"
        is LorShareTarget.Artist -> target.shareText
    }

    val isPureMy = LocalPureMaterialYou.current
    val appBlur = LocalAppBlurEnabled.current
    val activeHaze = SongActionAnchor.playerHaze ?: LocalAppHazeState.current
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = sheetShape,
        containerColor = if (!isPureMy && appBlur && activeHaze != null) Color.Transparent else colors.surfaceContainerHigh,
        contentColor = colors.onSurface,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        dragHandle = null
    ) {
        val sheetMod = if (!isPureMy && appBlur && activeHaze != null) {
            Modifier
                .clip(sheetShape)
                .hazeEffect(
                    state = activeHaze,
                    style = HazeStyle(
                        backgroundColor = colors.surfaceContainerHigh,
                        blurRadius = 34.dp,
                        tint = HazeTint(colors.surfaceContainerHigh.copy(alpha = 0.80f))
                    )
                )
                .border(
                    1.dp,
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.05f))),
                    sheetShape
                )
        } else {
            Modifier.background(colors.surfaceContainerHigh.copy(alpha = 0.96f), sheetShape)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(sheetMod)
                .navigationBarsPadding()
                .padding(top = 12.dp, start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.onSurfaceVariant.copy(alpha = 0.4f))
            )
            // Preview header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (target) {
                    is LorShareTarget.Track -> {
                        SongArtwork(
                            seed = target.song.coverColorSeed,
                            albumArtUri = target.song.albumArtUri,
                            songUri = target.song.uri,
                            cornerRadius = 14.dp,
                            modifier = Modifier.size(52.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(target.song.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(target.song.artist, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    is LorShareTarget.Artist -> {
                        if (!target.avatarUrl.isNullOrBlank()) {
                            RemoteUrlImage(url = target.avatarUrl, contentDescription = target.name, contentScale = ContentScale.Crop, modifier = Modifier.size(52.dp).clip(CircleShape))
                        } else {
                            Surface(shape = CircleShape, color = colors.primaryContainer, modifier = Modifier.size(52.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Person, null, tint = colors.onPrimaryContainer)
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(target.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(betaText("Профиль артиста", "Artist profile", "Профіль виконавця", "Künstlerprofil", "Profil wykonawcy"), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }

            // Send directly to LorMusic Friends
            if (LorAccountManager.isLoggedIn && friends.isNotEmpty()) {
                val sentLabel = betaText("Отправлено", "Sent", "Надіслано", "Gesendet", "Wysłano")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = betaText("Отправить другу в LorMusic", "Send to a LorMusic friend", "Надіслати другу в LorMusic", "An LorMusic-Freund senden", "Wyślij znajomemu w LorMusic"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(friends, key = { it.id }) { friend: LorFriendUser ->
                            val alreadySent = friend.id in sentFriendIds
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .width(68.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = !alreadySent) {
                                        scope.launch {
                                            val res = when (target) {
                                                is LorShareTarget.Track -> LorSocialManager.sendDmTrack(friend.id, target.song)
                                                is LorShareTarget.Artist -> LorSocialManager.sendDmArtist(friend.id, target.name, target.avatarUrl)
                                            }
                                            res.onSuccess {
                                                sentFriendIds.add(friend.id)
                                                Toast.makeText(context, "$sentLabel: ${friend.nickname}", Toast.LENGTH_SHORT).show()
                                            }.onFailure { err ->
                                                Toast.makeText(context, err.message ?: "Error", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Box(modifier = Modifier.size(50.dp)) {
                                    if (friend.avatarUrl.isNotBlank()) {
                                        RemoteUrlImage(url = friend.avatarUrl, contentDescription = friend.nickname, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(CircleShape))
                                    } else {
                                        IdenticonAvatar(identiconId = friend.identiconId, size = 50.dp)
                                    }
                                    if (alreadySent) {
                                        Box(
                                            modifier = Modifier.fillMaxSize().clip(CircleShape).background(colors.primary.copy(alpha = 0.85f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.Check, null, tint = colors.onPrimary, modifier = Modifier.size(24.dp))
                                        }
                                    }
                                }
                                Text(
                                    text = friend.nickname,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    color = colors.onSurface
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))

            // Action buttons: Copy + Android "Другое"
            val copiedMsg = betaText("Скопировано", "Copied", "Скопійовано", "Kopiert", "Skopiowano")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("LorMusic", copyUrl))
                        Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceContainerHighest,
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.ContentCopy, null, tint = colors.onSurface, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = betaText("Копировать", "Copy", "Копіювати", "Kopieren", "Kopiuj"),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(intent, "LorMusic"))
                        onDismiss()
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = colors.primaryContainer,
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.MoreHoriz, null, tint = colors.onPrimaryContainer, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = betaText("Другое", "Other", "Інше", "Andere", "Inne"),
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onPrimaryContainer,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
