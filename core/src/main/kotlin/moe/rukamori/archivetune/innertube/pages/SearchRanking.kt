/*
 * ArchiveTune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package moe.rukamori.archivetune.innertube.pages

import moe.rukamori.archivetune.innertube.models.AlbumItem
import moe.rukamori.archivetune.innertube.models.ArtistItem
import moe.rukamori.archivetune.innertube.models.EpisodeItem
import moe.rukamori.archivetune.innertube.models.PlaylistItem
import moe.rukamori.archivetune.innertube.models.PodcastItem
import moe.rukamori.archivetune.innertube.models.SongItem
import moe.rukamori.archivetune.innertube.models.YTItem
import moe.rukamori.archivetune.innertube.utils.SearchRelevance

object SearchRanking {
    private const val MAX_CHANNELS_ON_TOP = 3
    private const val MAX_EXTRA_MATCHES = 5

    fun score(
        query: String,
        item: YTItem,
    ): Int {
        val people =
            when (item) {
                is SongItem -> item.artists.map { it.name }
                is AlbumItem -> item.artists.orEmpty().map { it.name }
                is PlaylistItem -> listOfNotNull(item.author?.name)
                is PodcastItem -> listOfNotNull(item.author?.name)
                is EpisodeItem -> listOfNotNull(item.podcast?.name)
                is ArtistItem -> emptyList()
            }
        return SearchRelevance.score(query, item.title, people)
    }

    /**
     * Reorders the "All" results: clear matches come first, matching channels are added to the top
     * section, and if that section holds no clear match at all, matches from further down are
     * brought up into it.
     *
     * @param topTitle title of the top section in [sections]; it is created when missing
     */
    fun rank(
        query: String,
        topTitle: String,
        sections: List<SearchSummary>,
        channels: List<ArtistItem>,
    ): List<SearchSummary> {
        val top = sections.firstOrNull { it.title == topTitle }?.items.orEmpty()
        val others = sections.filterNot { it.title == topTitle }

        val artistIds = top.filterIsInstance<ArtistItem>().map { it.id }.toSet()
        val artistNames = top.filterIsInstance<ArtistItem>().map { SearchRelevance.key(it.title) }.toSet()
        val matchingChannels =
            channels
                .filter { score(query, it) >= SearchRelevance.STRONG }
                .filterNot { it.id in artistIds || SearchRelevance.key(it.title) in artistNames }
                .let { SearchRelevance.promote(it) { channel -> score(query, channel) } }
                .take(MAX_CHANNELS_ON_TOP)

        val extras =
            if (top.any { score(query, it) >= SearchRelevance.STRONG }) {
                emptyList()
            } else {
                others
                    .flatMap { it.items }
                    .filter { score(query, it) >= SearchRelevance.STRONG }
                    .distinctBy { it.id }
                    .take(MAX_EXTRA_MATCHES)
            }

        val rankedTop =
            SearchRelevance.promote((top + matchingChannels + extras).distinctBy { it.id }) { score(query, it) }

        return buildList {
            if (rankedTop.isNotEmpty()) add(SearchSummary(title = topTitle, items = rankedTop))
            others.forEach { section ->
                add(section.copy(items = SearchRelevance.promote(section.items) { score(query, it) }))
            }
        }
    }
}
