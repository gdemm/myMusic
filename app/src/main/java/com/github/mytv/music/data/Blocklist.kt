package com.github.mytv.music.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** fork: 随便听听屏蔽名单。歌曲按 source:id 和歌名+歌手双记，换平台同名歌也拦；歌手按拆分后的名字记。 */
data class Blocklist(
    val songs: Set<String> = emptySet(),
    val artists: Set<String> = emptySet(),
) {
    fun isBlocked(song: Song): Boolean {
        if (song.key in songs) return true
        if (titleArtistKey(song) in songs) return true
        return splitNames(song.artist).any { norm(it) in artists }
    }

    fun filter(list: List<Song>): List<Song> =
        if (songs.isEmpty() && artists.isEmpty()) list else list.filterNot { isBlocked(it) }

    companion object {
        fun norm(value: String): String = value.trim().lowercase().replace(Regex("\\s+"), " ")
        fun titleArtistKey(song: Song): String = "ta:${norm(song.name)}|${norm(song.artist)}"
        fun splitNames(value: String): List<String> =
            value.split('/', '、', ',', '，', ';', '；').map { it.trim() }
                .filter { it.isNotEmpty() && it != "未知歌手" }
    }
}

private val Context.blocklistDataStore by preferencesDataStore("blocklist")

class BlocklistStore(context: Context) {
    private val dataStore = context.blocklistDataStore
    private val songsKey = stringSetPreferencesKey("blocked_songs")
    private val artistsKey = stringSetPreferencesKey("blocked_artists")

    val state: Flow<Blocklist> = dataStore.data.map { values ->
        Blocklist(values[songsKey] ?: emptySet(), values[artistsKey] ?: emptySet())
    }

    suspend fun blockSong(song: Song) {
        dataStore.edit { values ->
            values[songsKey] = (values[songsKey] ?: emptySet()) + song.key + Blocklist.titleArtistKey(song)
        }
    }

    suspend fun blockArtist(song: Song) {
        val names = Blocklist.splitNames(song.artist).map { Blocklist.norm(it) }
        if (names.isEmpty()) return
        dataStore.edit { values ->
            values[artistsKey] = (values[artistsKey] ?: emptySet()) + names
        }
    }
}
