package com.github.mytv.music

import com.github.mytv.music.data.Blocklist
import com.github.mytv.music.data.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlocklistTest {
    private val song = Song(id = "1", name = "歌", artist = "甲 / 乙", source = "netease")

    @Test fun blockedByKeyAndTitleArtist() {
        assertTrue(Blocklist(songs = setOf(song.key)).isBlocked(song))
        assertTrue(Blocklist(songs = setOf(Blocklist.titleArtistKey(song)))
            .isBlocked(song.copy(id = "9", source = "qq")))
    }

    @Test fun blockedByArtist() {
        assertTrue(Blocklist(artists = setOf("乙")).isBlocked(song))
        assertFalse(Blocklist(artists = setOf("丙")).isBlocked(song))
    }

    @Test fun filterKeepsOthers() {
        val other = Song(id = "2", name = "另一首", artist = "丙", source = "netease")
        assertEquals(listOf(other), Blocklist(songs = setOf(song.key)).filter(listOf(song, other)))
    }
}
