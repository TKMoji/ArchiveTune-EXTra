package moe.rukamori.archivetune.ui.component

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import moe.rukamori.archivetune.db.MusicDatabase
import moe.rukamori.archivetune.innertube.YouTube
import moe.rukamori.archivetune.innertube.models.AlbumItem
import moe.rukamori.archivetune.innertube.models.PlaylistItem
import moe.rukamori.archivetune.innertube.models.SongItem
import moe.rukamori.archivetune.innertube.models.YTItem
import moe.rukamori.archivetune.models.toMediaMetadata
import moe.rukamori.archivetune.playback.DownloadUtil
import moe.rukamori.archivetune.ui.utils.HeaderDownloadItem
import moe.rukamori.archivetune.ui.utils.sendAddMissingDownloads

/** The songs behind a selection, and how many selected items could not be loaded. */
data class SelectedSongs(
    val songs: List<SongItem>,
    val failedItems: Int,
)

/**
 * Loads every song of the selected songs, albums and playlists, and saves them to the database
 * so they can be downloaded or added to a playlist.
 */
suspend fun loadSelectedSongs(
    database: MusicDatabase,
    items: List<YTItem>,
): SelectedSongs =
    withContext(Dispatchers.IO) {
        var failed = 0
        val songs =
            items.flatMap { item ->
                val found =
                    when (item) {
                        is SongItem -> listOf(item)
                        is AlbumItem -> YouTube.album(item.id).getOrNull()?.songs
                        is PlaylistItem -> allPlaylistSongs(item.id)
                        else -> null
                    }
                if (found.isNullOrEmpty()) failed++
                found.orEmpty()
            }.distinctBy { it.id }
        database.withTransaction { songs.forEach { insert(it.toMediaMetadata()) } }
        SelectedSongs(songs, failed)
    }

/** A playlist is delivered in pages, so keeps asking until there are none left. */
private suspend fun allPlaylistSongs(playlistId: String): List<SongItem>? {
    val page = YouTube.playlist(playlistId).getOrNull() ?: return null
    val songs = page.songs.toMutableList()
    var continuation = page.songsContinuation
    val visited = mutableSetOf<String>()
    while (continuation != null && visited.add(continuation)) {
        val next = YouTube.playlistContinuation(continuation, playlistId).getOrNull() ?: break
        songs += next.songs
        continuation = next.continuation
    }
    return songs
}

fun downloadSongs(
    context: Context,
    downloadUtil: DownloadUtil,
    songs: List<SongItem>,
) {
    sendAddMissingDownloads(
        context,
        songs.map { HeaderDownloadItem(it.id, it.title) },
        downloadUtil.downloads.value,
    )
}

/** Song ids of albums already in the library, in the order selected. */
suspend fun librarySongIds(
    database: MusicDatabase,
    albumIds: List<String>,
): List<String> = albumIds.flatMap { albumId -> database.albumSongs(albumId).first().map { it.id } }.distinct()

/** Downloads albums already in the library. */
suspend fun downloadLibraryAlbums(
    context: Context,
    database: MusicDatabase,
    downloadUtil: DownloadUtil,
    albumIds: List<String>,
) {
    for (albumId in albumIds) {
        val songs = database.albumSongs(albumId).first()
        sendAddMissingDownloads(
            context,
            songs.map { HeaderDownloadItem(it.id, it.song.title) },
            downloadUtil.downloads.value,
        )
    }
}
