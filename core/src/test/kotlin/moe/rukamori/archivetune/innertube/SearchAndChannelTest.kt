package moe.rukamori.archivetune.innertube

import kotlinx.serialization.json.Json
import moe.rukamori.archivetune.innertube.models.Artist
import moe.rukamori.archivetune.innertube.models.ArtistItem
import moe.rukamori.archivetune.innertube.models.SongItem
import moe.rukamori.archivetune.innertube.pages.ChannelPages
import moe.rukamori.archivetune.innertube.pages.SearchRanking
import moe.rukamori.archivetune.innertube.pages.SearchSummary
import moe.rukamori.archivetune.innertube.utils.ChannelLink
import moe.rukamori.archivetune.innertube.utils.SearchRelevance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val ID = "UC1234567890abcdefghijkl"

class SearchAndChannelTest {
    @Test
    fun recognisesChannelLinks() {
        assertEquals(ChannelLink.Id(ID), ChannelLink.parse("https://www.youtube.com/channel/$ID"))
        assertEquals(ChannelLink.Id(ID), ChannelLink.parse(" music.youtube.com/channel/$ID?si=abc "))
        assertEquals(ChannelLink.Id(ID), ChannelLink.parse("https://music.youtube.com/browse/$ID"))
        assertEquals(
            ChannelLink.Address("https://www.youtube.com/@SomeChannel"),
            ChannelLink.parse("https://youtube.com/@SomeChannel/videos?si=x"),
        )
        assertEquals(
            ChannelLink.Address("https://www.youtube.com/c/Name"),
            ChannelLink.parse("m.youtube.com/c/Name"),
        )
        assertEquals(
            ChannelLink.Address("https://www.youtube.com/user/Name"),
            ChannelLink.parse("http://www.youtube.com/user/Name/"),
        )
    }

    @Test
    fun leavesOtherTextAlone() {
        assertNull(ChannelLink.parse("some channel name"))
        assertNull(ChannelLink.parse("@SomeChannel"))
        assertNull(ChannelLink.parse("https://www.youtube.com/watch?v=abcdefghijk"))
        assertNull(ChannelLink.parse("https://youtu.be/abcdefghijk"))
        assertNull(ChannelLink.parse("https://www.youtube.com/playlist?list=PL123"))
        assertNull(ChannelLink.parse("https://example.com/@SomeChannel"))
        assertNull(ChannelLink.parse("look at https://www.youtube.com/@SomeChannel"))
    }

    @Test
    fun scoresMatches() {
        assertEquals(SearchRelevance.EXACT, SearchRelevance.score("twoset violin", "TwoSetViolin"))
        assertEquals(SearchRelevance.EXACT, SearchRelevance.score("Beyoncé", "beyonce"))
        assertEquals(SearchRelevance.STRONG, SearchRelevance.score("blinding lights", "Blinding Lights (Remix)"))
        assertEquals(SearchRelevance.STRONG, SearchRelevance.score("weeknd blinding lig", "Blinding Lights", listOf("The Weeknd")))
        assertEquals(SearchRelevance.STRONG, SearchRelevance.score("米津", "米津玄師"))
        assertEquals(SearchRelevance.NONE, SearchRelevance.score("art", "Heart of Glass"))
        assertEquals(SearchRelevance.NONE, SearchRelevance.score("lofi study beats", "Completely Different"))
        assertEquals(SearchRelevance.NONE, SearchRelevance.score("  ", "Anything"))
    }

    @Test
    fun putsMatchingChannelAheadOfUnrelatedResults() {
        val unrelated = song("a", "Something Else", "Nobody")
        val related = song("b", "Night Drive mix", "Night Drive")
        val channel = ArtistItem(id = ID, title = "Night Drive", thumbnail = null, shuffleEndpoint = null, radioEndpoint = null)

        val ranked =
            SearchRanking.rank(
                query = "night drive",
                topTitle = "Top results",
                sections = listOf(SearchSummary("Top results", listOf(unrelated)), SearchSummary("Songs", listOf(unrelated, related))),
                channels = listOf(channel),
            )

        assertEquals(listOf(ID, "b", "a"), ranked[0].items.map { it.id })
        assertEquals(listOf("b", "a"), ranked[1].items.map { it.id })
    }

    @Test
    fun keepsYouTubeOrderWhenNothingMatches() {
        val items = listOf(song("a", "One", "X"), song("b", "Two", "Y"))
        val ranked = SearchRanking.rank("lyrics about rain", "Top results", listOf(SearchSummary("Top results", items)), emptyList())
        assertEquals(listOf("a", "b"), ranked.single().items.map { it.id })
    }

    @Test
    fun readsChannelSearchResults() {
        val response =
            Json.parseToJsonElement(
                """
                {"contents":{"deeply":[{"nested":{"channelRenderer":{
                    "channelId":"$ID",
                    "title":{"simpleText":"Some Channel"},
                    "subscriberCountText":{"simpleText":"@somechannel"},
                    "videoCountText":{"runs":[{"text":"1.2K "},{"text":"subscribers"}]},
                    "thumbnail":{"thumbnails":[{"url":"//img/small","width":88},{"url":"//img/large","width":176}]}
                }}}]}}
                """,
            )

        val channel = ChannelPages.searchResults(response).single()

        assertEquals(ID, channel.id)
        assertEquals("Some Channel", channel.title)
        assertEquals("https://img/large", channel.thumbnail)
        assertEquals("@somechannel • 1.2K subscribers", channel.details)
    }

    @Test
    fun readsResolvedAddresses() {
        val channel = Json.parseToJsonElement("""{"endpoint":{"browseEndpoint":{"browseId":"$ID"}}}""")
        val redirect = Json.parseToJsonElement("""{"endpoint":{"urlEndpoint":{"url":"https://www.youtube.com/@x"}}}""")

        assertEquals(ID, ChannelPages.resolvedChannelId(channel))
        assertNull(ChannelPages.resolvedChannelId(redirect))
        assertEquals("https://www.youtube.com/@x", ChannelPages.redirectUrl(redirect))
    }

    private fun song(
        id: String,
        title: String,
        artist: String,
    ) = SongItem(id = id, title = title, artists = listOf(Artist(name = artist, id = null)), thumbnail = "")
}
