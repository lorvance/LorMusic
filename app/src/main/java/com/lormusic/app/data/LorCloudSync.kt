package com.lormusic.app.data

import android.content.Context
import com.lormusic.app.LorraineHistory
import com.lormusic.app.LorraineStore
import com.lormusic.app.LorraineThread
import com.lormusic.app.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object LorCloudSync {

    private fun isRemoteStreamingId(id: String): Boolean =
        id.startsWith("yt_") || id.startsWith("sc_")

    private fun isRemoteStreamingSong(song: Song): Boolean =
        !song.isLocal && (
            song.isRemoteYt || song.isRemoteSc ||
                song.id.startsWith("yt_") || song.id.startsWith("sc_") ||
                song.uri.startsWith("yt://") || song.uri.startsWith("sc://")
            )

    private fun encodeRemoteSong(song: Song): JSONObject = JSONObject()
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

    private fun decodeRemoteSong(obj: JSONObject): Song? {
        val id = obj.optString("id").ifBlank { return null }
        val title = obj.optString("title").ifBlank { return null }
        val uri = obj.optString("uri").ifBlank { return null }
        val isSc = obj.optBoolean("isRemoteSc", id.startsWith("sc_") || uri.startsWith("sc://"))
        val isYt = obj.optBoolean("isRemoteYt", id.startsWith("yt_") || uri.startsWith("yt://"))
        if (!isSc && !isYt) return null
        return Song(
            id = id,
            title = title,
            artist = obj.optString("artist", ""),
            album = obj.optString("album", if (isSc) "SoundCloud" else "LorMusic"),
            durationMs = obj.optLong("durationMs", 0L),
            uri = uri,
            coverColorSeed = obj.optInt("coverColorSeed", title.hashCode()),
            albumArtUri = obj.optString("albumArtUri", "").takeIf { it.isNotBlank() },
            isLocal = false,
            isRemoteYt = isYt,
            isRemoteSc = isSc
        )
    }

    internal suspend fun pushLorraineChats(context: Context, chats: List<LorraineThread>): Boolean {
        if (!LorAccountManager.isLoggedIn) return false
        return withContext(Dispatchers.IO) {
            runCatching {
                val history = LorraineHistory(context)
                val raw = String(history.encode(chats), Charsets.UTF_8)
                LorAccountManager.pushSyncJson("lorraine_chats", JSONObject(raw))
            }.getOrDefault(false)
        }
    }

    internal suspend fun pullAndMergeLorraineChats(context: Context): List<LorraineThread>? {
        if (!LorAccountManager.isLoggedIn) return null
        return withContext(Dispatchers.IO) {
            runCatching {
                val resp = LorAccountManager.pullSyncJson("lorraine_chats") ?: return@runCatching null
                val dataObj = resp.optJSONObject("data") ?: return@runCatching null
                val history = LorraineHistory(context)
                val remote = history.decode(dataObj.toString())
                val local = history.load()
                val byId = LinkedHashMap<String, LorraineThread>()
                (remote + local).forEach { thread ->
                    val existing = byId[thread.id]
                    if (existing == null || thread.turns.size > existing.turns.size) {
                        byId[thread.id] = thread
                    }
                }
                val merged = byId.values.toList()
                history.save(merged)
                merged
            }.getOrNull()
        }
    }

    suspend fun pushLorraineLimits(context: Context): Boolean {
        if (!LorAccountManager.isLoggedIn) return false
        return withContext(Dispatchers.IO) {
            runCatching {
                val payload = LorraineStore.exportLimitsJson(context)
                LorAccountManager.pushSyncJson("lorraine_limits", payload)
            }.getOrDefault(false)
        }
    }

    suspend fun pullLorraineLimits(context: Context): Boolean {
        if (!LorAccountManager.isLoggedIn) return false
        return withContext(Dispatchers.IO) {
            runCatching {
                val resp = LorAccountManager.pullSyncJson("lorraine_limits") ?: return@runCatching false
                val data = resp.optJSONObject("data") ?: return@runCatching false
                LorraineStore.applyRemoteLimitsJson(context, data)
                true
            }.getOrDefault(false)
        }
    }

    /**
     * Syncs ONLY YouTube Music & SoundCloud tracks (history, favorites, playlists + full remote track metadata).
     * Local device files are intentionally excluded from cloud sync.
     */
    suspend fun pushLibrary(context: Context): Boolean {
        if (!LorAccountManager.isLoggedIn) return false
        return withContext(Dispatchers.IO) {
            runCatching {
                val prefs = PreferencesRepository(context)
                val remoteRecentIds = prefs.getRecentlyPlayedIds().filter(::isRemoteStreamingId).take(120)
                val ytFavs = prefs.getYtFavoriteIds().filter(::isRemoteStreamingId)
                val scFavs = prefs.getScFavoriteIds().filter(::isRemoteStreamingId)
                val uniFavs = prefs.getUnifiedFavoriteIds().filter(::isRemoteStreamingId)

                val allRemoteSongs = (prefs.getSavedYtSongs() + prefs.getSavedScSongs())
                    .filter(::isRemoteStreamingSong)
                    .distinctBy { it.id }
                    .take(300)

                val playlistsArr = JSONArray().apply {
                    prefs.getCustomPlaylists().orEmpty().forEach { pl ->
                        val remoteIds = pl.songIds.filter(::isRemoteStreamingId)
                        if (remoteIds.isNotEmpty() || pl.isUnified) {
                            put(
                                JSONObject()
                                    .put("id", pl.id)
                                    .put("name", pl.name)
                                    .put("songIds", JSONArray(remoteIds))
                                    .put("coverColorSeed", pl.coverColorSeed)
                                    .put("isUnified", pl.isUnified)
                            )
                        }
                    }
                }

                val songsArr = JSONArray().apply {
                    allRemoteSongs.forEach { put(encodeRemoteSong(it)) }
                }

                val payload = JSONObject()
                    .put("recent_ids", JSONArray(remoteRecentIds))
                    .put("yt_favorites", JSONArray(ytFavs))
                    .put("sc_favorites", JSONArray(scFavs))
                    .put("unified_favorites", JSONArray(uniFavs))
                    .put("playlists", playlistsArr)
                    .put("remote_songs", songsArr)

                LorAccountManager.pushSyncJson("library_sync_v2", payload)
            }.getOrDefault(false)
        }
    }

    suspend fun pullLibrary(context: Context): Boolean {
        if (!LorAccountManager.isLoggedIn) return false
        return withContext(Dispatchers.IO) {
            runCatching {
                val resp = LorAccountManager.pullSyncJson("library_sync_v2") ?: return@runCatching false
                val data = resp.optJSONObject("data") ?: return@runCatching false
                val prefs = PreferencesRepository(context)

                fun jsonStrings(key: String): List<String> {
                    val arr = data.optJSONArray(key) ?: return emptyList()
                    return List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() && isRemoteStreamingId(it) }
                }

                // 1. Merge remote Song metadata so titles, artists, covers and URIs appear on every device
                val songsArr = data.optJSONArray("remote_songs")
                if (songsArr != null && songsArr.length() > 0) {
                    val remoteYt = mutableListOf<Song>()
                    val remoteSc = mutableListOf<Song>()
                    for (i in 0 until songsArr.length()) {
                        val obj = songsArr.optJSONObject(i) ?: continue
                        val s = decodeRemoteSong(obj) ?: continue
                        if (s.isRemoteSc) remoteSc.add(s) else remoteYt.add(s)
                    }
                    if (remoteYt.isNotEmpty()) {
                        val mergedYt = (remoteYt + prefs.getSavedYtSongs()).distinctBy { it.id }.take(250)
                        prefs.saveYtSongs(mergedYt)
                    }
                    if (remoteSc.isNotEmpty()) {
                        val mergedSc = (remoteSc + prefs.getSavedScSongs()).distinctBy { it.id }.take(250)
                        prefs.saveScSongs(mergedSc)
                    }
                }

                // 2. Merge remote recent IDs (keep real listening order, remote YT/SC only)
                val remoteRecents = jsonStrings("recent_ids")
                if (remoteRecents.isNotEmpty()) {
                    val localRemote = prefs.getRecentlyPlayedIds().filter(::isRemoteStreamingId)
                    val mergedRecents = (remoteRecents + localRemote).distinct().take(60)
                    prefs.saveRecentlyPlayedIds(mergedRecents)
                }

                // 3. Merge remote favorites (YT + SC only)
                val mergedYtFav = prefs.getYtFavoriteIds() + jsonStrings("yt_favorites")
                val mergedScFav = prefs.getScFavoriteIds() + jsonStrings("sc_favorites")
                val mergedUniFav = prefs.getUnifiedFavoriteIds() + jsonStrings("unified_favorites")
                prefs.saveYtFavoriteIds(mergedYtFav)
                prefs.saveScFavoriteIds(mergedScFav)
                prefs.saveUnifiedFavoriteIds(mergedUniFav)

                // 4. Merge remote playlists
                val plArr = data.optJSONArray("playlists")
                if (plArr != null && plArr.length() > 0) {
                    val existing = prefs.getCustomPlaylists().orEmpty().associateBy { it.id }.toMutableMap()
                    for (i in 0 until plArr.length()) {
                        val obj = plArr.optJSONObject(i) ?: continue
                        val id = obj.optString("id").ifBlank { continue }
                        val name = obj.optString("name").ifBlank { continue }
                        val sArr = obj.optJSONArray("songIds")
                        val songIds = if (sArr != null) {
                            List(sArr.length()) { sArr.optString(it) }.filter { it.isNotBlank() && isRemoteStreamingId(it) }
                        } else emptyList()
                        val seed = obj.optInt("coverColorSeed", name.hashCode())
                        val unified = obj.optBoolean("isUnified", false)
                        val cur = existing[id]
                        if (cur == null) {
                            existing[id] = StoredPlaylistData(
                                id = id,
                                name = name,
                                songIds = songIds,
                                coverColorSeed = seed,
                                isUnified = unified
                            )
                        } else {
                            existing[id] = cur.copy(name = name, songIds = (cur.songIds + songIds).distinct())
                        }
                    }
                    prefs.saveCustomPlaylists(existing.values.toList())
                }
                true
            }.getOrDefault(false)
        }
    }

    suspend fun pushSettingsBackup(context: Context): Boolean {
        if (!LorAccountManager.isLoggedIn) return false
        return withContext(Dispatchers.IO) {
            runCatching {
                val prefs = PreferencesRepository(context)
                val jsonStr = prefs.exportBackupJson()
                LorAccountManager.pushSyncJson("settings_backup", JSONObject(jsonStr))
            }.getOrDefault(false)
        }
    }

    suspend fun pullSettingsBackup(context: Context): Boolean {
        if (!LorAccountManager.isLoggedIn) return false
        return withContext(Dispatchers.IO) {
            runCatching {
                val resp = LorAccountManager.pullSyncJson("settings_backup") ?: return@runCatching false
                val data = resp.optJSONObject("data") ?: return@runCatching false
                val prefs = PreferencesRepository(context)
                prefs.importBackupJson(data.toString())
            }.getOrDefault(false)
        }
    }

    fun pushAchievementsAsync(context: Context) {
        if (!LorAccountManager.isLoggedIn) return
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            pushAchievements(context)
        }
    }

    suspend fun pushAchievements(context: Context): Boolean {
        if (!LorAccountManager.isLoggedIn) return false
        return withContext(Dispatchers.IO) {
            runCatching {
                val json = com.lormusic.app.Achievements.of(context).exportCloudJson()
                LorAccountManager.pushSyncJson("achievements_sync", json)
            }.getOrDefault(false)
        }
    }

    suspend fun pullAchievements(context: Context): Boolean {
        if (!LorAccountManager.isLoggedIn) return false
        return withContext(Dispatchers.IO) {
            runCatching {
                val resp = LorAccountManager.pullSyncJson("achievements_sync") ?: return@runCatching false
                val data = resp.optJSONObject("data") ?: return@runCatching false
                withContext(Dispatchers.Main) {
                    com.lormusic.app.Achievements.of(context).applyCloudJson(data)
                }
                true
            }.getOrDefault(false)
        }
    }
}
