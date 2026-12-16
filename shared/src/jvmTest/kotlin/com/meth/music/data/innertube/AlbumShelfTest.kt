package com.meth.music.data.innertube

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class AlbumShelfTest {
    @Test
    fun onlyTheAlbumTrackShelfSuppliesPlayableRows() {
        fun row(id: String, name: String) = """
            {"musicResponsiveListItemRenderer":{
              "playlistItemData":{"videoId":"$id"},
              "flexColumns":[{"musicResponsiveListItemFlexColumnRenderer":{
                "text":{"runs":[{"text":"$name"}]}
              }}]
            }}
        """.trimIndent()

        val album = Json.parseToJsonElement("""
            {"contents":{
              "musicResponsiveHeaderRenderer":{
                "title":{"runs":[{"text":"Views"}]},
                "subtitle":{"runs":[{"text":"Album • Drake • 2016"}]}
              },
              "sectionListRenderer":{"contents":[
                {"musicShelfRenderer":{"contents":[${row("feel-no-ways", "Feel No Ways")}]}},
                {"musicShelfRenderer":{"contents":[${row("recommendation", "Related track")}]}}
              ]}
            }}
        """.trimIndent())
        val track = assertNotNull(InnertubeParser.parseAlbumShelf(album)).songs.single()
        assertEquals("feel-no-ways", track.videoId)
        assertEquals("Drake", track.artist)
    }
}
