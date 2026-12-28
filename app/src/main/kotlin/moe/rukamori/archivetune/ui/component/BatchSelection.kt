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

/** Downloads every song in the selected songs, albums and playlists. Returns how many items failed. */
suspend fun downloadSelected(
    context: Context,
    database: MusicDatabase,
    downloadUtil: DownloadUtil,
    items: List<YTItem>,
): Int {
    var failed = 0
    for (item in items) {
        val songs =
            withContext(Dispatchers.IO) {
                when (item) {
                    is SongItem -> listOf(item)
                    is AlbumItem -> YouTube.album(item.id).getOrNull()?.songs
                    is PlaylistItem -> YouTube.playlist(item.id).getOrNull()?.songs
                    else -> null
                }
            }
        if (songs.isNullOrEmpty()) {
            failed++
            continue
        }
        database.transaction { songs.forEach { insert(it.toMediaMetadata()) } }
        sendAddMissingDownloads(
            context,
            songs.map { HeaderDownloadItem(it.id, it.title) },
            downloadUtil.downloads.value,
        )
    }
    return failed
}

/** The same for albums already in the library. */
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
